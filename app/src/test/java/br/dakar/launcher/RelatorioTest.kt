package br.dakar.launcher

import br.dakar.launcher.dados.Abastecimento
import br.dakar.launcher.dados.ItemManutencao
import br.dakar.launcher.dados.Manutencao
import br.dakar.launcher.dados.Relatorio
import br.dakar.launcher.dados.Trip
import br.dakar.launcher.dados.Trips
import org.junit.Assert.assertTrue
import org.junit.Test

class RelatorioTest {
    @Test
    fun textoEPlanilha() {
        Trips.lista[0] = Trip(metros = 12_345.0, segundos = 1_800, maxKmh = 82.0)
        Trips.historico.clear()
        Trips.historico.add(Abastecimento(1_767_225_600_000, 450.0, 40.0))
        Manutencao.itens[0] = ItemManutencao(10_000, metros = 10_120_000.0, meses = 6)
        val t = Relatorio.texto()
        println(t)
        assertTrue(t.contains("Trip A: 12,3 km"))
        assertTrue(t.contains("450,0 km  ·  40,0 L  ·  11,2 km/L"))
        assertTrue(t.contains("PASSOU 120 km"))
        val p = Relatorio.planilha()
        println(p)
        assertTrue(p.contains("Data;Km;Litros;Km por litro"))
        assertTrue(p.contains(";450,0;40,0;11,2"))
    }
}
