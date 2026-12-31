package br.dakar.launcher.sistema

import android.app.ActivityOptions
import android.os.Bundle

/**
 * Pede ao Android 10 para abrir um app na metade da tela (tela dividida), com a tela inicial
 * na outra metade. Não há função pública para isso no Android 10: usa a opção interna
 * "modo de janela" (a mesma que outros launchers de central usam). Se a central recusar,
 * devolve null e o app abre em tela cheia. Não mexe em nada do sistema.
 */
object Dividir {
    private const val WINDOWING_MODE_SPLIT_SCREEN_PRIMARY = 3
    private const val SPLIT_SCREEN_CREATE_MODE_TOP_OR_LEFT = 0

    fun opcoes(): Bundle? = try {
        val o = ActivityOptions.makeBasic()
        ActivityOptions::class.java.getMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType)
            .invoke(o, WINDOWING_MODE_SPLIT_SCREEN_PRIMARY)
        try {
            ActivityOptions::class.java.getMethod("setSplitScreenCreateMode", Int::class.javaPrimitiveType)
                .invoke(o, SPLIT_SCREEN_CREATE_MODE_TOP_OR_LEFT)
        } catch (_: Exception) {
            // Sem esta opção o Android usa o lado padrão.
        }
        o.toBundle()
    } catch (_: Throwable) {
        null
    }
}
