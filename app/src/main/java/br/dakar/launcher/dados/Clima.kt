package br.dakar.launcher.dados

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import br.dakar.launcher.diagnostico.Rede
import br.dakar.launcher.sistema.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

data class Dia(val nome: String, val icone: String, val max: Int)

/** Clima de agora e dos próximos 4 dias. [hora] é quando foi baixado (System.currentTimeMillis). */
data class Tempo(val temperatura: Int, val icone: String, val dias: List<Dia>, val hora: Long)

/**
 * Previsão do tempo pelo Open-Meteo (gratuito, sem chave). Atualiza a cada 30 minutos e guarda
 * o último resultado, que continua na tela (com a hora) quando a central está sem internet.
 * Só a posição aproximada vai na consulta.
 */
class Clima(ctx: Context) {
    private val prefs = ctx.getSharedPreferences(Prefs.ARQUIVO, Context.MODE_PRIVATE)

    var tempo by mutableStateOf(prefs.getString(Prefs.CLIMA, null)?.let { s ->
        try { ler(JSONObject(s).getString("json"), JSONObject(s).getLong("hora")) } catch (_: Exception) { null }
    })
        private set

    /** Por que a última consulta falhou (null se deu certo). Aparece no widget de previsão. */
    var erro by mutableStateOf<String?>(null)

    private var ultimaTentativa = 0L

    /** Baixa de novo se o último resultado tiver mais de 30 minutos (tentando no máximo a cada 2). */
    suspend fun talvezAtualizar(lat: Double, lon: Double) {
        val agora = System.currentTimeMillis()
        val idade = agora - (tempo?.hora ?: 0L)
        if (idade in 0 until INTERVALO_MS) return
        if (agora - ultimaTentativa < NOVA_TENTATIVA_MS) return
        ultimaTentativa = agora
        val json = withContext(Dispatchers.IO) { baixar(url(lat, lon)) } ?: return
        val t = try { ler(json, agora) } catch (e: Exception) { anotar("resposta do clima ilegível (${e.javaClass.simpleName})"); return }
        tempo = t
        prefs.edit().putString(Prefs.CLIMA, JSONObject().put("json", json).put("hora", agora).toString()).apply()
    }

    private fun baixar(endereco: String): String? {
        val motivo: String = try {
            val c = URL(endereco).openConnection() as HttpURLConnection
            c.connectTimeout = 10_000
            c.readTimeout = 10_000
            c.setRequestProperty("User-Agent", "DakarLauncher")
            try {
                val code = c.responseCode
                if (code == 200) {
                    val texto = c.inputStream.bufferedReader().use { it.readText() }
                    anotar(null)
                    return texto
                }
                "o serviço do clima respondeu $code"
            } finally {
                c.disconnect()
            }
        } catch (e: Exception) {
            Rede.motivo(e)
        }
        anotar(motivo)
        return null
    }

    private fun anotar(motivo: String?) {
        Rede.erroClima = motivo
        erro = motivo
    }

    companion object {
        const val INTERVALO_MS = 30 * 60_000L
        const val NOVA_TENTATIVA_MS = 2 * 60_000L

        /** Endereço do Open-Meteo. Fácil de trocar se o serviço mudar. */
        fun url(lat: Double, lon: Double) = String.format(
            Locale.US,
            "https://api.open-meteo.com/v1/forecast?latitude=%.2f&longitude=%.2f" +
                "&current=temperature_2m,weather_code&daily=weather_code,temperature_2m_max" +
                "&timezone=auto&forecast_days=5",
            lat, lon,
        )

        private val nomes = arrayOf("dom", "seg", "ter", "qua", "qui", "sex", "sáb")

        /** Lê a resposta do Open-Meteo. Os 4 dias da previsão começam amanhã. */
        fun ler(json: String, hora: Long): Tempo {
            val o = JSONObject(json)
            val cur = o.getJSONObject("current")
            val d = o.getJSONObject("daily")
            val datas = d.getJSONArray("time")
            val codigos = d.getJSONArray("weather_code")
            val maximas = d.getJSONArray("temperature_2m_max")
            val dias = (1 until minOf(5, datas.length())).map { i ->
                val (a, m, dd) = datas.getString(i).split("-").map { it.toInt() }
                val cal = Calendar.getInstance().apply { clear(); set(a, m - 1, dd) }
                Dia(nomes[cal.get(Calendar.DAY_OF_WEEK) - 1], icone(codigos.getInt(i)), maximas.getDouble(i).roundToInt())
            }
            return Tempo(cur.getDouble("temperature_2m").roundToInt(), icone(cur.getInt("weather_code")), dias, hora)
        }

        /** Código de tempo da OMM → ícone (sol, nuvem, chuva). */
        fun icone(codigo: Int) = when (codigo) {
            0, 1 -> "sun"
            in 51..67, in 80..82, in 95..99 -> "rain"
            else -> "cloud"
        }
    }
}
