package br.dakar.launcher.grade

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GradeTest {

    private val minimos = mapOf(
        "mapa" to Tam(4, 3), "hora" to Tam(3, 2), "spotify" to Tam(4, 2),
        "vel" to Tam(2, 2), "dest" to Tam(2, 2), "prev" to Tam(4, 2),
    )
    private val g = Grade(12, 6) { minimos.getValue(it) }

    private fun p(id: String, x: Int, y: Int, w: Int, h: Int) = Pos(id, id, x, y, w, h)

    private val inicial = listOf(p("hora", 0, 0, 4, 2), p("spotify", 0, 2, 4, 4), p("mapa", 4, 0, 8, 6))

    private fun valido(l: List<Pos>) {
        for (a in l) {
            assertTrue("$a fora da grade", g.dentro(a))
            val m = minimos.getValue(a.tipo)
            assertTrue("$a abaixo do mínimo", a.w >= m.w && a.h >= m.h)
            for (b in l) if (a !== b) assertFalse("$a colide com $b", a.colide(b))
        }
    }

    @Test
    fun moverSemColisaoMantemOsOutros() {
        val semHora = listOf(p("spotify", 0, 2, 4, 4), p("mapa", 4, 0, 8, 6), p("hora", 0, 0, 4, 2))
        val r = g.encaixar(p("hora", 0, 0, 4, 2), semHora)!!
        assertEquals(semHora, r)
    }

    @Test
    fun aumentarHoraEncolheSpotify() {
        val r = g.encaixar(p("hora", 0, 0, 4, 3), inicial)!!
        valido(r)
        val sp = r.first { it.id == "spotify" }
        assertEquals(4, sp.w)
        assertEquals(3, sp.h) // encolheu de 4 para 3 linhas
    }

    @Test
    fun aumentarMapaParaATelaInteiraNaoCabe() {
        assertNull(g.encaixar(p("mapa", 0, 0, 12, 6), inicial))
    }

    @Test
    fun foraDaGradeOuAbaixoDoMinimoERecusado() {
        assertNull(g.encaixar(p("hora", 10, 0, 4, 2), inicial))
        assertNull(g.encaixar(p("mapa", 4, 0, 3, 6), inicial))
    }

    @Test
    fun mapaParaAEsquerdaEmpurraOsOutros() {
        val r = g.encaixar(p("mapa", 0, 0, 8, 6), inicial)
        assertNotNull(r)
        valido(r!!)
    }

    @Test
    fun acrescentarSemEspacoLivreEncolheOutros() {
        val r = g.acrescentar("vel", "vel", Tam(2, 2), inicial)!!
        valido(r)
        assertEquals(4, r.size)
    }

    @Test
    fun acrescentarNumEspacoLivre() {
        val l = listOf(p("mapa", 4, 0, 8, 6))
        val r = g.acrescentar("prev", "prev", Tam(4, 2), l)!!
        assertEquals(p("prev", 0, 0, 4, 2), r.last())
    }

    @Test
    fun acrescentarQuandoNadaCabeDevolveNull() {
        val cheio = listOf(p("mapa", 0, 0, 4, 3), p("x1", 4, 0, 4, 3), p("x2", 8, 0, 4, 3),
            p("x3", 0, 3, 4, 3), p("x4", 4, 3, 4, 3), p("x5", 8, 3, 4, 3)).map { it.copy(tipo = "mapa") }
        assertNull(g.acrescentar("hora", "hora", Tam(4, 2), cheio))
    }
}
