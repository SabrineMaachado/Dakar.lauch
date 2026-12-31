package br.dakar.launcher.sistema

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import br.dakar.launcher.App
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Registro das últimas aberturas da tela inicial: mostra se ela abre sozinha ao ligar e quanto demora. */
object Aberturas {

    fun log(c: Context, i: Intent?) {
        val home = i?.hasCategory(Intent.CATEGORY_HOME) == true
        val entry = "${System.currentTimeMillis()}|${SystemClock.elapsedRealtime() / 1000}|${App.processStartUptime / 1000}|$home"
        val p = c.getSharedPreferences(Prefs.ARQUIVO, Context.MODE_PRIVATE)
        val old = p.getString(Prefs.ABERTURAS, "")!!.split(";").filter { it.isNotBlank() }
        p.edit().putString(Prefs.ABERTURAS, (listOf(entry) + old).take(8).joinToString(";")).apply()
    }

    /**
     * Da mais nova para a mais antiga. Quando o tempo desde que o sistema iniciou diminui em
     * relação à abertura anterior, a central reiniciou no meio: é a primeira depois de ligar.
     */
    fun rows(c: Context): List<Pair<String, String>> {
        val fmt = SimpleDateFormat("dd/MM HH:mm:ss", Locale("pt", "BR"))
        val p = c.getSharedPreferences(Prefs.ARQUIVO, Context.MODE_PRIVATE)
        val list = p.getString(Prefs.ABERTURAS, "")!!.split(";").map { it.split("|") }.filter { it.size >= 4 }
        val rows = list.mapIndexed { i, e ->
            val up = e[1].toLongOrNull() ?: 0
            val older = list.getOrNull(i + 1)?.get(1)?.toLongOrNull()
            val firstOfBoot = older == null || up < older
            val how = if (e[3] == "true") "pelo botão Início ou na partida" else "pelo ícone"
            val extra = if (firstOfBoot) " · o app iniciou ${e[2]} s depois de o sistema iniciar" else ""
            fmt.format(Date(e[0].toLong())) to "$how$extra"
        }
        return rows.ifEmpty { listOf("Nenhuma" to "") }
    }
}
