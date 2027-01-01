package br.dakar.launcher.sistema

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle

/**
 * Tela invisível e instantânea que desfaz a tela dividida por completo.
 *
 * Ela é marcada como "não funciona em tela dividida" (resizeableActivity=false no manifesto).
 * Quando uma tela assim abre, o próprio Android desfaz a divisão e põe tudo em tela cheia,
 * inclusive apps de outros que estejam do lado esquerdo (o Dakar sozinho só consegue fechar
 * as próprias telas). Em seguida ela abre a tela inicial (ou o app pedido) e some.
 */
class SairDaDivisao : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val depois: Intent? = intent.getParcelableExtra(EXTRA_DEPOIS)
        val destino = depois ?: Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setPackage(packageName).also { home ->
            intent.getStringExtra(EXTRA_ACAO)?.let { home.putExtra(EXTRA_ACAO, it) }
        }
        try {
            startActivity(destino.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
        }
        finish()
        overridePendingTransition(0, 0)
    }

    companion object {
        const val EXTRA_DEPOIS = "br.dakar.launcher.DEPOIS"
        const val EXTRA_ACAO = "br.dakar.launcher.ACAO"

        /** Desfaz a divisão e abre a tela inicial (com uma ação, se houver) ou [depois]. */
        fun abrir(c: Context, acao: String? = null, depois: Intent? = null) {
            val i = Intent(c, SairDaDivisao::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            if (acao != null) i.putExtra(EXTRA_ACAO, acao)
            if (depois != null) i.putExtra(EXTRA_DEPOIS, depois)
            try {
                c.startActivity(i, Dividir.telaCheia())
            } catch (_: Exception) {
                c.startActivity(i)
            }
        }
    }
}
