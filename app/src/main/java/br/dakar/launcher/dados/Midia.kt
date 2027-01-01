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

    /**
     * Última música que tocou (nome, artista e capa), guardada só na central. Ao ligar o carro,
     * antes de o Spotify abrir, o widget mostra esta música; o play retoma de onde parou.
     */
    var ultimaTitulo by mutableStateOf("")
        private set
    var ultimaArtista by mutableStateOf("")
        private set
    var ultimaCapa by mutableStateOf<ImageBitmap?>(null)
        private set
    val temUltima get() = ultimaTitulo.isNotEmpty()

    private val prefs = ctx.getSharedPreferences(br.dakar.launcher.sistema.Prefs.ARQUIVO, Context.MODE_PRIVATE)
    private val arquivoCapa = java.io.File(ctx.filesDir, "ultima_capa.png")
    private var bitmapGuardado: Bitmap? = null

    init {
        ultimaTitulo = prefs.getString(ULTIMA_TITULO, "") ?: ""
        ultimaArtista = prefs.getString(ULTIMA_ARTISTA, "") ?: ""
        ultimaCapa = try {
            if (arquivoCapa.exists()) android.graphics.BitmapFactory.decodeFile(arquivoCapa.path)?.asImageBitmap() else null
        } catch (_: Throwable) {
            null
        }
    }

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

    fun anterior() {
        val t = controle?.transportControls
        if (t != null) t.skipToPrevious() else tecla(android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS)
    }

    fun proxima() {
        val t = controle?.transportControls
        if (t != null) t.skipToNext() else tecla(android.view.KeyEvent.KEYCODE_MEDIA_NEXT)
    }

    fun tocarPausar() {
        val t = controle?.transportControls
        if (t == null) {
            // Spotify ainda fechado (central acabou de ligar): o mesmo "play" de um botão
            // Bluetooth. O Android entrega ao último app de música, que retoma de onde parou.
            tecla(android.view.KeyEvent.KEYCODE_MEDIA_PLAY)
            tocando = true
            handler.postDelayed({ if (controle == null) teclaNoSpotify(android.view.KeyEvent.KEYCODE_MEDIA_PLAY) }, 4000)
            handler.postDelayed({ if (controle == null) tocando = false }, 9000)
            return
        }
        if (tocando) t.pause() else t.play()
        tocando = !tocando // responde na hora; a sessão confirma logo depois
    }

    /** Aperta uma tecla de mídia (como os botões do volante ou do Bluetooth). */
    private fun tecla(codigo: Int) {
        try {
            val am = ctx.getSystemService(android.media.AudioManager::class.java)
            val t = android.os.SystemClock.uptimeMillis()
            am.dispatchMediaKeyEvent(android.view.KeyEvent(t, t, android.view.KeyEvent.ACTION_DOWN, codigo, 0))
            am.dispatchMediaKeyEvent(android.view.KeyEvent(t, t, android.view.KeyEvent.ACTION_UP, codigo, 0))
        } catch (_: Exception) {
            teclaNoSpotify(codigo)
        }
    }

    /** Plano B: entrega a tecla direto ao Spotify (o receptor de botões de mídia dele). */
    private fun teclaNoSpotify(codigo: Int) {
        try {
            val base = android.content.Intent(android.content.Intent.ACTION_MEDIA_BUTTON).setPackage(SPOTIFY)
            val r = ctx.packageManager.queryBroadcastReceivers(base, 0).firstOrNull() ?: return
            val alvo = android.content.Intent(android.content.Intent.ACTION_MEDIA_BUTTON)
                .setComponent(ComponentName(r.activityInfo.packageName, r.activityInfo.name))
            val t = android.os.SystemClock.uptimeMillis()
            for (acao in listOf(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.ACTION_UP)) {
                ctx.sendBroadcast(android.content.Intent(alvo).putExtra(android.content.Intent.EXTRA_KEY_EVENT, android.view.KeyEvent(t, t, acao, codigo, 0)))
            }
        } catch (_: Exception) {
            // Sem Spotify: fica como está.
        }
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
        var reduzida: Bitmap? = null
        if (b !== bitmapAtual) {
            bitmapAtual = b
            reduzida = b?.let { reduzir(it) }
            capa = reduzida?.asImageBitmap()
        }
        if (m != null && titulo.isNotEmpty()) guardarUltima(reduzida ?: if (b == null) null else bitmapGuardado)
    }

    /** Guarda a música atual como "última" (só na central). */
    private fun guardarUltima(capaNova: Bitmap?) {
        if (titulo != ultimaTitulo || artista != ultimaArtista) {
            ultimaTitulo = titulo
            ultimaArtista = artista
            prefs.edit().putString(ULTIMA_TITULO, titulo).putString(ULTIMA_ARTISTA, artista).apply()
        }
        if (capaNova != null && capaNova !== bitmapGuardado) {
            bitmapGuardado = capaNova
            ultimaCapa = capaNova.asImageBitmap()
            Thread {
                try {
                    java.io.FileOutputStream(arquivoCapa).use { capaNova.compress(Bitmap.CompressFormat.PNG, 100, it) }
                } catch (_: Exception) {
                }
            }.start()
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
        private const val ULTIMA_TITULO = "ultima_titulo"
        private const val ULTIMA_ARTISTA = "ultima_artista"

        fun acessoLiberado(c: Context) =
            NotificationManagerCompat.getEnabledListenerPackages(c).contains(c.packageName)
    }
}
