package br.dakar.launcher.dados

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClimaTest {

    // Formato da resposta do Open-Meteo (valores inventados).
    private val resposta = """
        {"latitude":-23.55,"longitude":-46.63,"timezone":"America/Sao_Paulo",
         "current":{"time":"2026-12-31T18:00","interval":900,"temperature_2m":26.6,"weather_code":3},
         "daily":{"time":["2026-12-31","2027-01-01","2027-01-02","2027-01-03","2027-01-04"],
                  "weather_code":[3,61,2,0,95],
                  "temperature_2m_max":[28.4,24.5,26.1,29.6,30.0]}}
    """.trimIndent()

    @Test
    fun leTemperaturaEQuatroDiasAPartirDeAmanha() {
        val t = Clima.ler(resposta, 123L)
        assertEquals(27, t.temperatura)
        assertEquals("cloud", t.icone)
        assertEquals(123L, t.hora)
        assertEquals(
            listOf(Dia("sex", "rain", 25), Dia("sáb", "cloud", 26), Dia("dom", "sun", 30), Dia("seg", "rain", 30)),
            t.dias,
        )
    }

    @Test
    fun enderecoUsaPosicaoAproximadaComPonto() {
        val u = Clima.url(-23.5505, -46.6333)
        assertTrue(u, u.startsWith("https://api.open-meteo.com/v1/forecast?latitude=-23.55&longitude=-46.63&"))
    }

    @Test
    fun aproximaParaDuasCasas() {
        assertEquals(-23.55, Gps.aproximar(-23.5505), 1e-9)
        assertEquals(-46.63, Gps.aproximar(-46.6333), 1e-9)
    }

    @Test
    fun icones() {
        assertEquals("sun", Clima.icone(0))
        assertEquals("cloud", Clima.icone(45))
        assertEquals("rain", Clima.icone(81))
        assertEquals("cloud", Clima.icone(73)) // neve vira nuvem
    }
}
