package br.dakar.launcher.dados

import android.content.Context
import android.location.Location
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.setValue
import br.dakar.launcher.sistema.Prefs
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.max

/** Um abastecimento do histórico do trip C. */
data class Abastecimento(val quando: Long, val km: Double, val litros: Double) {
    val kmPorLitro get() = if (litros > 0) km / litros else 0.0
}

/** Um trip: distância, tempo andando, velocidade máxima e se está contando. */
data class Trip(
    val metros: Double = 0.0,
    val segundos: Long = 0,
    val maxKmh: Double = 0.0,
    val ativo: Boolean = false,
) {
    val km get() = metros / 1000.0
    val mediaKmh get() = if (segundos < 30) 0.0 else km / (segundos / 3600.0)
}

/**
 * Trips A, B e C, calculados pelo GPS. Todos começam zerados; só conta o trip que foi ligado
 * (um toque). Vão de 0 a 99.999,9 km e, como no painel de um carro, voltam a zero depois disso.
 *
 * Tudo fica só na central: guarda os totais, nunca a posição.
 */
object Trips {
    val nomes = listOf("A", "B", "C")
    val lista = mutableStateListOf(Trip(), Trip(), Trip())

    /** Só no trip C: litros abastecidos, para a média de consumo (km/L). 0 = não informado. */
    var litrosC by mutableDoubleStateOf(0.0)
        private set

    /** km/L do trip C, ou null se os litros ainda não foram informados. */
    val kmPorLitroC: Double? get() = if (litrosC > 0.0) lista[2].km / litrosC else null

    /** Histórico de consumo (mais recente primeiro, até 30). */
    val historico = mutableStateListOf<Abastecimento>()

    /** Este tanque (desde o último zerar do C) já entrou no histórico: corrigir os litros atualiza. */
    private var cicloRegistrado = false

    /** Média geral de todo o histórico (total de km ÷ total de litros). */
    val mediaGeral: Double?
        get() {
            val l = historico.sumOf { it.litros }
            return if (l > 0) historico.sumOf { it.km } / l else null
        }

    fun definirLitrosC(c: Context, litros: Double) {
        carregar(c)
        litrosC = litros.coerceIn(0.0, 999.9)
        val km = lista[2].km
        if (litrosC > 0.0 && km > 0.0) {
            val novo = Abastecimento(System.currentTimeMillis(), km, litrosC)
            if (cicloRegistrado && historico.isNotEmpty()) historico[0] = novo else historico.add(0, novo)
            while (historico.size > 30) historico.removeAt(historico.size - 1)
            cicloRegistrado = true
        }
        salvar(c)
    }

    private const val LIMITE_M = 100_000_000.0 // 100.000 km: volta a zero
    private var carregado = false
    private var ultimo: Location? = null
    private var ultimoSalvo = 0L

    fun carregar(c: Context) {
        if (carregado) return
        carregado = true
        val p = c.getSharedPreferences(Prefs.ARQUIVO, Context.MODE_PRIVATE)
        for (i in 0..2) {
            lista[i] = Trip(
                metros = java.lang.Double.longBitsToDouble(p.getLong("trip${i}_m", 0L)),
                segundos = p.getLong("trip${i}_s", 0L),
                maxKmh = java.lang.Double.longBitsToDouble(p.getLong("trip${i}_max", 0L)),
                ativo = p.getBoolean("trip${i}_ativo", false),
            )
        }
        litrosC = java.lang.Double.longBitsToDouble(p.getLong("trip2_litros", 0L))
        cicloRegistrado = p.getBoolean("trip2_registrado", false)
        historico.clear()
        try {
            val a = org.json.JSONArray(p.getString("consumo_historico", "[]"))
            for (k in 0 until a.length()) {
                val o = a.getJSONObject(k)
                historico.add(Abastecimento(o.getLong("t"), o.getDouble("km"), o.getDouble("l")))
            }
        } catch (_: Exception) {
        }
    }

    fun salvar(c: Context) {
        val e = c.getSharedPreferences(Prefs.ARQUIVO, Context.MODE_PRIVATE).edit()
        for (i in 0..2) {
            val t = lista[i]
            e.putLong("trip${i}_m", java.lang.Double.doubleToLongBits(t.metros))
                .putLong("trip${i}_s", t.segundos)
                .putLong("trip${i}_max", java.lang.Double.doubleToLongBits(t.maxKmh))
                .putBoolean("trip${i}_ativo", t.ativo)
        }
        e.putLong("trip2_litros", java.lang.Double.doubleToLongBits(litrosC))
        e.putBoolean("trip2_registrado", cicloRegistrado)
        val a = org.json.JSONArray()
        for (h in historico) a.put(org.json.JSONObject().put("t", h.quando).put("km", h.km).put("l", h.litros))
        e.putString("consumo_historico", a.toString())
        e.apply()
        ultimoSalvo = SystemClock.elapsedRealtime()
    }

    val algumAtivo get() = lista.any { it.ativo }

    /** A contagem pelo GPS precisa rodar: um trip ligado ou a manutenção ligada. */
    fun precisaContar(c: Context): Boolean {
        carregar(c); Manutencao.carregar(c)
        return algumAtivo || Manutencao.ligada
    }

    /** Um toque: começa a contar (ou pausa, se já está contando). */
    fun alternar(c: Context, i: Int) {
        carregar(c)
        lista[i] = lista[i].copy(ativo = !lista[i].ativo)
        ultimo = null
        salvar(c)
        TripServico.atualizar(c)
    }

    /** Segurar 3 segundos: zera e para de contar. */
    fun zerar(c: Context, i: Int) {
        carregar(c)
        lista[i] = Trip()
        // Zerar o trip C também limpa os litros: pronto para o próximo abastecimento.
        if (i == 2) { litrosC = 0.0; cicloRegistrado = false }
        salvar(c)
        TripServico.atualizar(c)
    }

    /**
     * Nova posição do GPS. Só soma quando o carro anda de verdade: ignora o "tremido" do GPS
     * parado, posições imprecisas e saltos impossíveis.
     */
    fun novaPosicao(c: Context, l: Location) {
        // Conta se algum trip está ligado ou se a manutenção está ligada.
        if (!algumAtivo && !Manutencao.ligada) { ultimo = null; return }
        if (l.hasAccuracy() && l.accuracy > 30f) return
        val a = ultimo
        if (a == null) { ultimo = l; return }
        val dt = (l.time - a.time) / 1000.0
        if (dt <= 0) return
        val d = a.distanceTo(l).toDouble()
        if (dt > 60) { ultimo = l; return } // ficou sem sinal: recomeça daqui
        if (d / dt > 70) { ultimo = l; return } // mais de 250 km/h: salto do GPS
        // Velocidade do GPS; se ele não informa (ou diz 0), usa o caminho percorrido, com uma
        // margem maior para o tremido de quando está parado não contar.
        val gpsVel = if (l.hasSpeed()) l.speed.toDouble() else 0.0
        val pelaDistancia = d / dt
        val andando = gpsVel >= 1.4 || (gpsVel == 0.0 && pelaDistancia >= 2.0 && d >= 12.0)
        val vel = if (gpsVel > 0.0) gpsVel else pelaDistancia
        // Parado, ou andou menos que o erro do GPS: mantém o ponto de referência e espera.
        if (!andando || d < max(8.0, (if (l.hasAccuracy()) l.accuracy.toDouble() else 10.0) * 0.5)) return
        val kmh = vel * 3.6
        for (i in 0..2) {
            val t = lista[i]
            if (!t.ativo) continue
            var m = t.metros + d
            if (m >= LIMITE_M) m -= LIMITE_M
            lista[i] = t.copy(metros = m, segundos = t.segundos + dt.toLong().coerceAtLeast(1), maxKmh = max(t.maxKmh, kmh))
        }
        Manutencao.somar(d)
        ultimo = l
        if (SystemClock.elapsedRealtime() - ultimoSalvo > 5_000) { salvar(c); Manutencao.salvar(c) }
    }

    private val km1 = DecimalFormat("#,##0.0", DecimalFormatSymbols(Locale("pt", "BR")))
    private val km0 = DecimalFormat("#,##0", DecimalFormatSymbols(Locale("pt", "BR")))

    fun textoKm(t: Trip) = km1.format(t.km) + " km"

    fun textoTempo(s: Long): String {
        val h = s / 3600
        val m = (s % 3600) / 60
        return when {
            h > 0 -> "$h h ${"%02d".format(m)} min"
            m > 0 -> "$m min"
            else -> "$s s"
        }
    }

    fun textoVel(kmh: Double) = km0.format(kmh) + " km/h"

    fun textoKmInteiro(km: Double) = km0.format(km) + " km"

    fun textoLitros(l: Double) = km1.format(l) + " L"

    fun textoKmL(v: Double) = km1.format(v) + " km/L"
}
