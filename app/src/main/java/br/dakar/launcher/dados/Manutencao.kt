package br.dakar.launcher.dados

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import br.dakar.launcher.sistema.Prefs
import java.util.Calendar

/** Um item de manutenção: intervalo em km, quanto já rodou desde a troca e (no óleo) prazo em meses. */
data class ItemManutencao(
    val intervaloKm: Int,
    val metros: Double = 0.0,
    val trocaEm: Long = System.currentTimeMillis(),
    val meses: Int = 0, // 0 = sem prazo (só o óleo usa)
) {
    val kmRodados get() = metros / 1000.0
    val faltamKm get() = intervaloKm - kmRodados
    val fracao get() = (kmRodados / intervaloKm).coerceIn(0.0, 1.0)

    /** Quando vence pelo tempo (só se [meses] > 0). */
    val venceEm: Long?
        get() = if (meses <= 0) null else Calendar.getInstance().apply { timeInMillis = trocaEm; add(Calendar.MONTH, meses) }.timeInMillis

    val vencido get() = faltamKm <= 0 || (venceEm?.let { System.currentTimeMillis() >= it } ?: false)

    /** Perto de vencer: faltam 500 km ou 15 dias. */
    val perto get() = vencido || faltamKm <= 500 || (venceEm?.let { it - System.currentTimeMillis() < 15L * 24 * 3600 * 1000 } ?: false)
}

/**
 * Lembretes de manutenção: óleo e filtro de óleo, filtro de ar e filtro de combustível, cada um
 * com o seu intervalo. Os km vêm do GPS (o mesmo filtro dos trips), contando sempre que o carro
 * anda. Tudo fica só na central.
 */
object Manutencao {
    val nomes = listOf("Óleo e filtro de óleo", "Filtro de ar", "Filtro de combustível")
    private val padrao = listOf(10_000, 15_000, 20_000)
    val opcoesKm = listOf(5_000, 7_500, 10_000, 15_000, 20_000, 30_000)

    val itens = mutableStateListOf(ItemManutencao(10_000), ItemManutencao(15_000), ItemManutencao(20_000))

    /** Contagem ligada (de início, sim). Desligada, o GPS não conta para a manutenção. */
    var ligada by mutableStateOf(true)
        private set

    private var carregado = false

    fun carregar(c: Context) {
        if (carregado) return
        carregado = true
        val p = c.getSharedPreferences(Prefs.ARQUIVO, Context.MODE_PRIVATE)
        ligada = p.getBoolean("manut_ligada", true)
        for (i in 0..2) {
            itens[i] = ItemManutencao(
                intervaloKm = p.getInt("manut${i}_intervalo", padrao[i]),
                metros = java.lang.Double.longBitsToDouble(p.getLong("manut${i}_m", 0L)),
                trocaEm = p.getLong("manut${i}_troca", System.currentTimeMillis()),
                meses = p.getInt("manut${i}_meses", 0),
            )
        }
    }

    fun salvar(c: Context) {
        val e = c.getSharedPreferences(Prefs.ARQUIVO, Context.MODE_PRIVATE).edit()
        e.putBoolean("manut_ligada", ligada)
        for (i in 0..2) {
            val t = itens[i]
            e.putInt("manut${i}_intervalo", t.intervaloKm)
                .putLong("manut${i}_m", java.lang.Double.doubleToLongBits(t.metros))
                .putLong("manut${i}_troca", t.trocaEm)
                .putInt("manut${i}_meses", t.meses)
        }
        e.apply()
    }

    fun mudarLigada(c: Context, v: Boolean) {
        carregar(c); ligada = v; salvar(c); TripServico.atualizar(c)
    }

    fun mudarIntervalo(c: Context, i: Int, km: Int) {
        carregar(c); itens[i] = itens[i].copy(intervaloKm = km.coerceIn(500, 200_000)); salvar(c)
    }

    fun mudarRodados(c: Context, i: Int, km: Double) {
        carregar(c); itens[i] = itens[i].copy(metros = km.coerceIn(0.0, 500_000.0) * 1000); salvar(c)
    }

    fun mudarMeses(c: Context, i: Int, meses: Int) {
        carregar(c); itens[i] = itens[i].copy(meses = meses); salvar(c)
    }

    /** "Troquei": volta a zero e começa a contar de novo (o prazo em meses também recomeça). */
    fun troquei(c: Context, i: Int) {
        carregar(c); itens[i] = itens[i].copy(metros = 0.0, trocaEm = System.currentTimeMillis()); salvar(c)
    }

    /** Soma os metros andados (chamado pela contagem do GPS). */
    fun somar(metros: Double) {
        if (!ligada) return
        for (i in 0..2) itens[i] = itens[i].copy(metros = itens[i].metros + metros)
    }

    val algumPerto get() = ligada && itens.any { it.perto }

    /** Textos dos itens vencidos, para o aviso ao ligar ("Troca de óleo: passou 120 km"). */
    fun avisos(): List<String> = if (!ligada) emptyList() else itens.indices.filter { itens[it].vencido }.map { i ->
        val t = itens[i]
        val nome = listOf("Troca de óleo", "Troca do filtro de ar", "Troca do filtro de combustível")[i]
        if (t.faltamKm <= 0) "$nome: passou ${Trips.textoKmInteiro(-t.faltamKm)}" else "$nome: venceu o prazo"
    }
}
