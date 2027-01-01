package br.dakar.launcher

import android.app.Application
import android.os.SystemClock

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        // Segundos entre ligar a central e o processo deste app começar.
        // Mostra se ele abriu sozinho na partida e quanto demorou.
        processStartUptime = SystemClock.elapsedRealtime()
        // Música ao ligar a central (se a opção estiver ligada).
        br.dakar.launcher.dados.TocarAoLigar.iniciar(this)
    }

    companion object {
        var processStartUptime = 0L
    }
}
