package br.dakar.launcher.dados

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import br.dakar.launcher.sistema.Prefs
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Toca a última música sozinho quando a central liga (opção dos Ajustes, ligada de início).
 *
 * Como percebe que a central "ligou":
 * - a central acabou de iniciar (menos de 10 minutos ligada);
 * - o Dakar foi reaberto depois de mais de 1 minuto parado (a central fechou o app ao desligar);
 * - o relógio "pulou": a central dormiu com o carro desligado e acordou (o Dakar confere a cada
 *   5 segundos; dormindo, ele não confere, então a volta aparece como um salto no tempo);
 * - a tela voltou depois de mais de 1 minuto apagada.
 *
 * Como toca (para no primeiro que funcionar, e não faz nada se já estiver tocando algo):
 * 1. "play" direto no Spotify, se ele já estiver aberto; 2. o "play" de um botão Bluetooth;
 * 3. o "play" entregue direto ao Spotify; 4. abre o Spotify, dá o "play" e volta à tela inicial.
 */
object TocarAoLigar {
    private val handler = Handler(Looper.getMainLooper())
    private val relogio = Handler(Looper.getMainLooper())
    private var apagouEm = 0L
    private var registrado = false
    private var ultimoTique = 0L
    private val passos = ArrayDeque<String>()
    private val hora = SimpleDateFormat("HH:mm:ss", Locale.US)

    fun ligado(c: Context) = c.getSharedPreferences(Prefs.ARQUIVO, Context.MODE_PRIVATE).getBoolean(Prefs.TOCAR_AO_LIGAR, true)

    /** Os últimos passos, para a tela de Diagnóstico. */
    fun passos(): String = if (passos.isEmpty()) "nenhum ainda" else passos.joinToString("\n")

    private fun anotar(t: String) {
        android.util.Log.i("DakarMusica", t)
        passos.addLast(hora.format(Date()) + "  " + t)
        while (passos.size > 14) passos.removeFirst()
    }

    /** Chamado quando o app começa (Application.onCreate). */
    fun iniciar(c: Context) {
        val app = c.applicationContext
        if (registrado) return
        registrado = true
        val prefs = app.getSharedPreferences(Prefs.ARQUIVO, Context.MODE_PRIVATE)
        app.registerReceiver(object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, i: Intent) {
                when (i.action) {
                    Intent.ACTION_SCREEN_OFF -> apagouEm = SystemClock.elapsedRealtime()
                    Intent.ACTION_SCREEN_ON ->
                        if (apagouEm > 0 && SystemClock.elapsedRealtime() - apagouEm > 60_000) pedir(app, "tela voltou")
                }
            }
        }, IntentFilter().apply { addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_SCREEN_ON) })

        val parado = System.currentTimeMillis() - prefs.getLong("musica_tique", 0L)
        when {
            SystemClock.elapsedRealtime() < 10 * 60_000L -> pedir(app, "central iniciou")
            parado > 60_000 -> pedir(app, "Dakar reaberto após ${parado / 1000} s")
            else -> anotar("Dakar iniciou (sem tocar: estava ligado)")
        }
        // Confere o relógio a cada 5 s e guarda a hora a cada ~30 s.
        var n = 0
        val tique = object : Runnable {
            override fun run() {
                val agora = SystemClock.elapsedRealtime()
                if (ultimoTique > 0 && agora - ultimoTique > 45_000) pedir(app, "acordou após ${(agora - ultimoTique) / 1000} s")
                ultimoTique = agora
                if (n++ % 6 == 0) prefs.edit().putLong("musica_tique", System.currentTimeMillis()).apply()
                relogio.postDelayed(this, 5_000)
            }
        }
        relogio.post(tique)
    }

    private fun pedir(c: Context, motivo: String) {
        anotar("ligou: $motivo")
        handler.removeCallbacksAndMessages(null)
        if (!ligado(c)) {
            anotar("opção Música desligada")
            handler.postDelayed({ ajustarDia(c) }, 8_000)
            return
        }
        val am = c.getSystemService(AudioManager::class.java)
        val etapas = listOf<Pair<String, () -> Unit>>(
            "play direto no Spotify aberto" to { spotify(c)?.transportControls?.play() ?: anotar("  Spotify não estava aberto") },
            "play de botão Bluetooth" to { tecla(am, KeyEvent.KEYCODE_MEDIA_PLAY) },
            "play entregue ao Spotify" to { teclaNoSpotify(c, KeyEvent.KEYCODE_MEDIA_PLAY) },
            "abrindo o Spotify" to { abrirSpotifyETocar(c, am) },
        )
        fun etapa(k: Int) {
            if (am.isMusicActive) { anotar(if (k == 0) "já estava tocando" else "tocando"); return }
            if (k >= etapas.size) return
            anotar(etapas[k].first)
            try { etapas[k].second() } catch (e: Exception) { anotar("  erro: ${e.javaClass.simpleName}") }
            if (k < etapas.size - 1) handler.postDelayed({ etapa(k + 1) }, 5_000)
        }
        // Espera a central terminar de ligar (Bluetooth, áudio, volume dela) antes de tentar.
        handler.postDelayed({ ajustarDia(c); etapa(0) }, 8_000)
    }

    /** De dia (6h às 18h): brilho no máximo e volume 20 (opção dos Ajustes, ligada de início). */
    private fun ajustarDia(c: Context) {
        val prefs = c.getSharedPreferences(Prefs.ARQUIVO, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(Prefs.DIA_AO_LIGAR, true)) return
        val h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        if (h < 6 || h >= 18) { anotar("noite ($h h): brilho e volume ficam como estão"); return }
        val cr = c.contentResolver
        try {
            val antes = android.provider.Settings.System.getInt(cr, android.provider.Settings.System.SCREEN_BRIGHTNESS, -1)
            android.provider.Settings.System.putInt(cr, android.provider.Settings.System.SCREEN_BRIGHTNESS_MODE, android.provider.Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
            android.provider.Settings.System.putInt(cr, android.provider.Settings.System.SCREEN_BRIGHTNESS, 255)
            anotar("brilho: $antes → ${android.provider.Settings.System.getInt(cr, android.provider.Settings.System.SCREEN_BRIGHTNESS, -1)} (de 255)")
        } catch (e: Exception) {
            anotar("brilho: não deixou (${e.javaClass.simpleName})")
        }
        try {
            val am = c.getSystemService(AudioManager::class.java)
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            // A janela de volume da central vai até 40; se o Android usar outra escala, faz a proporção.
            val alvo = if (max >= 30) 20.coerceAtMost(max) else Math.round(max * 20 / 40f)
            val antes = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            am.setStreamVolume(AudioManager.STREAM_MUSIC, alvo, AudioManager.FLAG_SHOW_UI)
            anotar("volume: $antes → ${am.getStreamVolume(AudioManager.STREAM_MUSIC)} (máximo $max)")
        } catch (e: Exception) {
            anotar("volume: não deixou (${e.javaClass.simpleName})")
        }
    }

    private fun spotify(c: Context): MediaController? = try {
        c.getSystemService(MediaSessionManager::class.java)
            .getActiveSessions(ComponentName(c, Notificacoes::class.java))
            .firstOrNull { it.packageName == Midia.SPOTIFY }
    } catch (_: Exception) {
        null // sem o acesso às notificações
    }

    /** Último recurso: abre o Spotify (cria a sessão dele), dá o play e volta à tela inicial. */
    private fun abrirSpotifyETocar(c: Context, am: AudioManager) {
        val abrir = c.packageManager.getLaunchIntentForPackage(Midia.SPOTIFY) ?: run { anotar("  Spotify não instalado"); return }
        c.startActivity(abrir.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        handler.postDelayed({
            val s = spotify(c)
            if (s != null) s.transportControls.play() else tecla(am, KeyEvent.KEYCODE_MEDIA_PLAY)
            handler.postDelayed({
                anotar(if (am.isMusicActive) "tocando" else "não tocou")
                // Volta para o Dakar (a tela inicial).
                c.startActivity(
                    Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setPackage(c.packageName)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }, 2_500)
        }, 5_000)
    }

    private fun tecla(am: AudioManager, codigo: Int) {
        val t = SystemClock.uptimeMillis()
        am.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_DOWN, codigo, 0))
        am.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_UP, codigo, 0))
    }

    private fun teclaNoSpotify(c: Context, codigo: Int) {
        val base = Intent(Intent.ACTION_MEDIA_BUTTON).setPackage(Midia.SPOTIFY)
        val r = c.packageManager.queryBroadcastReceivers(base, 0).firstOrNull() ?: run { anotar("  sem receptor no Spotify"); return }
        val alvo = Intent(Intent.ACTION_MEDIA_BUTTON).setComponent(ComponentName(r.activityInfo.packageName, r.activityInfo.name))
        val t = SystemClock.uptimeMillis()
        for (acao in listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP)) {
            c.sendBroadcast(Intent(alvo).putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(t, t, acao, codigo, 0)))
        }
    }
}
