package br.dakar.launcher.dados

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import br.dakar.launcher.sistema.Prefs

/**
 * Toca a última música sozinho quando a central liga (opção dos Ajustes, ligada de início).
 *
 * "Ligar" é a central acabar de iniciar ou a tela voltar depois de ficar apagada por mais de um
 * minuto (como quando a central só dorme com o carro desligado). Espera 8 segundos e manda o
 * mesmo "play" de um botão Bluetooth; o Android entrega ao último app de música (o Spotify), que
 * retoma de onde parou. Se já estiver tocando alguma coisa (o rádio, por exemplo), não faz nada.
 */
object TocarAoLigar {
    private val handler = Handler(Looper.getMainLooper())
    private var apagouEm = 0L
    private var registrado = false

    fun ligado(c: Context) = c.getSharedPreferences(Prefs.ARQUIVO, Context.MODE_PRIVATE).getBoolean(Prefs.TOCAR_AO_LIGAR, true)

    /** Chamado quando o app começa (Application.onCreate). */
    fun iniciar(c: Context) {
        val app = c.applicationContext
        if (!registrado) {
            registrado = true
            val filtro = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
            }
            app.registerReceiver(object : BroadcastReceiver() {
                override fun onReceive(ctx: Context, i: Intent) {
                    when (i.action) {
                        Intent.ACTION_SCREEN_OFF -> apagouEm = SystemClock.elapsedRealtime()
                        Intent.ACTION_SCREEN_ON ->
                            if (apagouEm > 0 && SystemClock.elapsedRealtime() - apagouEm > 60_000) pedir(app)
                    }
                }
            }, filtro)
        }
        // A central acabou de iniciar (menos de 10 minutos ligada).
        if (SystemClock.elapsedRealtime() < 10 * 60_000L) pedir(app)
    }

    private fun pedir(c: Context) {
        if (!ligado(c)) return
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({
            val am = c.getSystemService(AudioManager::class.java)
            if (am.isMusicActive) { android.util.Log.i("DakarMusica", "já estava tocando"); return@postDelayed }
            android.util.Log.i("DakarMusica", "play enviado ao ligar")
            tecla(am, KeyEvent.KEYCODE_MEDIA_PLAY)
            // Plano B: se em 6 s nada tocou, entrega o "play" direto ao Spotify.
            handler.postDelayed({ if (!am.isMusicActive) teclaNoSpotify(c, KeyEvent.KEYCODE_MEDIA_PLAY) }, 6000)
        }, 8000)
    }

    private fun tecla(am: AudioManager, codigo: Int) {
        try {
            val t = SystemClock.uptimeMillis()
            am.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_DOWN, codigo, 0))
            am.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_UP, codigo, 0))
        } catch (_: Exception) {
        }
    }

    private fun teclaNoSpotify(c: Context, codigo: Int) {
        try {
            val base = Intent(Intent.ACTION_MEDIA_BUTTON).setPackage(Midia.SPOTIFY)
            val r = c.packageManager.queryBroadcastReceivers(base, 0).firstOrNull() ?: return
            val alvo = Intent(Intent.ACTION_MEDIA_BUTTON).setComponent(ComponentName(r.activityInfo.packageName, r.activityInfo.name))
            val t = SystemClock.uptimeMillis()
            for (acao in listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP)) {
                c.sendBroadcast(Intent(alvo).putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(t, t, acao, codigo, 0)))
            }
        } catch (_: Exception) {
        }
    }
}
