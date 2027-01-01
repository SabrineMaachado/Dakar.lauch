package br.dakar.launcher.sistema

import android.app.ActivityOptions
import android.os.Bundle
import android.os.SystemClock

/**
 * Tela dividida do Android 10: o painel do Dakar à esquerda e o navegador (Waze ou Maps) à direita.
 *
 * Não há função pública para isso no Android 10: usa a opção interna "modo de janela" de
 * [ActivityOptions] (a mesma que launchers de central usam), sem permissão especial e sem mexer
 * em nada do sistema. Se a central recusar, devolve null e o app abre em tela cheia.
 *
 * Por que o painel é outra tela ([br.dakar.launcher.LadoActivity]) e não a tela inicial: quando a
 * tela inicial fica ao lado de um app, o Android 10 encolhe o app numa faixa estreita. Com uma
 * tela comum do Dakar no lugar, a divisão fica do tamanho que se escolher.
 *
 * O painel abre primeiro, como tela "principal" à esquerda (o lado que o Android 10 usa em
 * paisagem); o navegador, aberto em seguida, fica à direita.
 */
object Dividir {
    private const val MODO_TELA_CHEIA = 1
    private const val MODO_DIVIDIDA_PRINCIPAL = 3
    private const val MODO_DIVIDIDA_SECUNDARIA = 4
    private const val CRIAR_A_ESQUERDA = 0
    private const val CRIAR_A_DIREITA = 1

    /** Fora do modo "ao lado" até o próximo início do app (botão "Tela inicial" do painel). */
    @Volatile var pausado = false

    /** Aviso para a tela inicial mostrar quando voltar (por exemplo, se a divisão falhou). */
    @Volatile var mensagem: String? = null

    /** Quando o modo foi pedido pela última vez; evita insistir se a central não dividir. */
    @Volatile var ultimaTentativa = 0L

    fun tentouAgora() {
        ultimaTentativa = SystemClock.elapsedRealtime()
    }

    fun tentouHaPouco(ms: Long = 8000) = SystemClock.elapsedRealtime() - ultimaTentativa < ms

    /** Abre a tela como a "principal" da divisão, à direita ou à esquerda. */
    fun opcoes(direita: Boolean = true): Bundle? = try {
        val o = ActivityOptions.makeBasic()
        ActivityOptions::class.java.getMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType)
            .invoke(o, MODO_DIVIDIDA_PRINCIPAL)
        try {
            ActivityOptions::class.java.getMethod("setSplitScreenCreateMode", Int::class.javaPrimitiveType)
                .invoke(o, if (direita) CRIAR_A_DIREITA else CRIAR_A_ESQUERDA)
        } catch (_: Exception) {
            // Sem esta opção o Android usa o lado padrão.
        }
        o.toBundle()
    } catch (_: Throwable) {
        null
    }

    /** Últimos passos da tela dividida (só na memória), mostrados no teste da central. */
    private val passos = ArrayDeque<String>()

    @Synchronized fun anotar(t: String) {
        val hora = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(java.util.Date())
        passos.addLast("$hora $t")
        android.util.Log.i("DakarDividir", t)
        while (passos.size > 14) passos.removeFirst()
    }

    @Synchronized fun passos(): String = passos.joinToString("\n").ifEmpty { "nenhum" }

    /** Abre a tela do lado "principal" da divisão (o esquerdo, no lugar do painel). */
    fun principal(): Bundle? = modo(MODO_DIVIDIDA_PRINCIPAL)

    /** Abre a tela do lado "secundário" da divisão (o direito, ao lado do painel). */
    fun secundaria(): Bundle? = modo(MODO_DIVIDIDA_SECUNDARIA)

    private fun modo(m: Int): Bundle? = try {
        // Dizer a tela (a principal) faz o Android respeitar o lado pedido: sem isso, um app aberto
        // a partir do lado esquerdo sempre vai para o direito.
        val o = ActivityOptions.makeBasic().setLaunchDisplayId(android.view.Display.DEFAULT_DISPLAY)
        ActivityOptions::class.java.getMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType).invoke(o, m)
        o.toBundle()
    } catch (_: Throwable) {
        null
    }

    /** Opções para abrir uma tela ocupando a tela toda (sai da divisão). */
    fun telaCheia(): Bundle? = try {
        val o = ActivityOptions.makeBasic()
        ActivityOptions::class.java.getMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType)
            .invoke(o, MODO_TELA_CHEIA)
        o.toBundle()
    } catch (_: Throwable) {
        null
    }
}
