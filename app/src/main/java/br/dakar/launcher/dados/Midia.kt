package br.dakar.launcher.dados

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.app.NotificationManagerCompat
import androidx.core.graphics.scale

/**
 * Música tocando agora, lida da sessão de mídia do Android (a mesma que aparece na tela de
 * bloqueio). Prefere o Spotify; se ele não estiver aberto, usa o app que estiver tocando.
 * Não usa a API web do Spotify nem a internet.
 *
 * O Android só entrega as sessões a quem tem "acesso às notificações" ([Notificacoes]).
 */
class Midia(private val ctx: Context) {
    var liberado by mutableStateOf(false)
        private set
    var temSessao by mutableStateOf(false)
        private set
    var titulo by mutableStateOf("")
        private set
    var artista by mutableStateOf("")
        private set
    var capa by mutableStateOf<ImageBitmap?>(null)
        private set
    var tocando by mutableStateOf(false)
        private set
    var app by mutableStateOf("")
        private set

    private val msm = ctx.getSystemService(MediaSessionManager::class.java)
    private val componente = ComponentName(ctx, Notificacoes::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private var controle: MediaController? = null
    private var registrado = false
    private var bitmapAtual: Bitmap? = null

    private val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = lerMetadata(metadata)
        override fun onPlaybackStateChanged(state: PlaybackState?) = lerEstado(state)
        override fun onSessionDestroyed() = atualizar()
    }

    private val mudou = MediaSessionManager.OnActiveSessionsChangedListener { escolher(it.orEmpty()) }

    /** Chamar ao abrir a tela e quando o acesso pode ter mudado. */
    fun atualizar() {
        liberado = acessoLiberado(ctx)
        if (!liberado) {
            parar()
            return
        }
        try {
            if (!registrado) {
                msm.addOnActiveSessionsChangedListener(mudou, componente, handler)
                registrado = true
            }
            escolher(msm.getActiveSessions(componente))
        } catch (_: SecurityException) {
            // O serviço de notificações ainda não conectou; [Notificacoes] chama de novo quando conectar.
            liberado = false
            parar()
        }
    }

    fun parar() {
        if (registrado) {
            try { msm.removeOnActiveSessionsChangedListener(mudou) } catch (_: Exception) { }
            registrado = false
        }
        trocar(null)
    }

    fun anterior() = controle?.transportControls?.skipToPrevious() ?: Unit
    fun proxima() = controle?.transportControls?.skipToNext() ?: Unit

    fun tocarPausar() {
        val t = controle?.transportControls ?: return
        if (tocando) t.pause() else t.play()
        tocando = !tocando // responde na hora; a sessão confirma logo depois
    }

    private fun escolher(lista: List<MediaController>) {
        val c = lista.firstOrNull { it.packageName == SPOTIFY }
            ?: lista.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: lista.firstOrNull()
        if (c != null && c.sessionToken == controle?.sessionToken) {
            lerMetadata(c.metadata)
            lerEstado(c.playbackState)
            return
        }
        trocar(c)
    }

    private fun trocar(c: MediaController?) {
        controle?.let { try { it.unregisterCallback(callback) } catch (_: Exception) { } }
        controle = c
        c?.registerCallback(callback, handler)
        temSessao = c != null
        app = c?.packageName ?: ""
        lerMetadata(c?.metadata)
        lerEstado(c?.playbackState)
    }

    private fun lerMetadata(m: MediaMetadata?) {
        titulo = m?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: m?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE) ?: ""
        artista = m?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: m?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: m?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE) ?: ""
        val b = m?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: m?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: m?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        if (b !== bitmapAtual) {
            bitmapAtual = b
            capa = b?.let { reduzir(it).asImageBitmap() }
        }
    }

    private fun lerEstado(s: PlaybackState?) {
        tocando = s?.state == PlaybackState.STATE_PLAYING || s?.state == PlaybackState.STATE_BUFFERING
    }

    /** A capa aparece com no máximo 92 dp; guardar uma cópia pequena economiza memória. */
    private fun reduzir(b: Bitmap): Bitmap {
        val max = 256
        if (b.width <= max && b.height <= max) return b
        val k = max.toFloat() / maxOf(b.width, b.height)
        return try { b.scale((b.width * k).toInt().coerceAtLeast(1), (b.height * k).toInt().coerceAtLeast(1)) } catch (_: Exception) { b }
    }

    companion object {
        const val SPOTIFY = "com.spotify.music"

        fun acessoLiberado(c: Context) =
            NotificationManagerCompat.getEnabledListenerPackages(c).contains(c.packageName)
    }
}
