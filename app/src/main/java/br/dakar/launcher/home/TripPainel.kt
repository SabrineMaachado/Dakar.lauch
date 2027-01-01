package br.dakar.launcher.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import br.dakar.launcher.ui.Icone
import androidx.compose.ui.zIndex
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.dakar.launcher.dados.Trip
import br.dakar.launcher.dados.Trips
import br.dakar.launcher.ui.FundoDakar
import br.dakar.launcher.ui.LocalPaleta
import br.dakar.launcher.ui.ssp
import br.dakar.launcher.ui.texto
import kotlinx.coroutines.launch

/**
 * Painel dos trips A, B e C. Abre por cima da coluna da esquerda (o botão Trip da dock abre e
 * fecha); o mapa continua à vista. O fundo é o mesmo degradê da tela, no mesmo lugar.
 *
 * Um toque num trip começa a contar (ou pausa). Segurar 3 segundos zera, com uma barra que enche.
 */
@Composable
fun TripPainel(tela: Tela, largura: Dp, alturaTela: Dp, larguraTela: Dp) {
    val p = LocalPaleta.current
    var teclado by remember { mutableStateOf(false) }
    var historico by remember { mutableStateOf(false) }
    Box(
        Modifier.width(largura).fillMaxSize().clipToBounds()
            .pointerInput(Unit) { detectTapGestures { } }, // não deixa o toque passar para os widgets
    ) {
        // O degradê da tela inteira, recortado: encaixa sem emenda com o resto do fundo.
        Box(Modifier.wrapContentSize(Alignment.TopStart, unbounded = true).requiredSize(larguraTela, alturaTela)) {
            FundoDakar()
        }
        Column(
            Modifier.fillMaxSize().padding(start = 40.dp, end = 24.dp, top = 30.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            for (i in 0..2) {
                LinhaTrip(tela, i)
                // Só no trip C: litros abastecidos e a média de consumo.
                if (i == 2) Consumo({ teclado = true }, { historico = true })
            }
            BasicText("Toque: começa ou pausa  ·  Segure 3 s: zera", style = texto(15.ssp, p.sub))
        }
        if (teclado) TecladoLitros(tela) { teclado = false }
        if (historico) HistoricoConsumo { historico = false }
    }
}

/** Caixinha do trip C: litros informados e km/L; um toque abre o teclado. */
@Composable
private fun Consumo(abrir: () -> Unit, abrirHistorico: () -> Unit) {
    val p = LocalPaleta.current
    val litros = Trips.litrosC
    val kml = Trips.kmPorLitroC
    Row(Modifier.padding(start = 78.dp), verticalAlignment = Alignment.CenterVertically) {
    Row(
        Modifier.height(64.dp).clip(RoundedCornerShape(32.dp)).background(p.fill)
            .clickable(onClick = abrir).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icone("fuel", p.sub, 26.dp)
        if (litros <= 0.0 || kml == null) {
            BasicText("Informar litros", Modifier.padding(start = 12.dp), style = texto(19.ssp, p.sub))
        } else {
            BasicText(Trips.textoLitros(litros), Modifier.padding(start = 12.dp), style = texto(19.ssp, p.sub))
            BasicText("  ·  ", style = texto(19.ssp, p.sub))
            BasicText(Trips.textoKmL(kml), style = texto(24.ssp, p.ink))
        }
    }
    // Histórico de consumo (abre no mesmo painel).
    Box(Modifier.padding(start = 8.dp).clip(RoundedCornerShape(32.dp))) {
        br.dakar.launcher.widgets.BotaoIcone("list", "Histórico de consumo", p.sub, tamanho = 64.dp, icon = 28.dp) { abrirHistorico() }
    }
    }
}

/** Histórico de consumo do trip C: média geral e os últimos abastecimentos. */
@Composable
private fun HistoricoConsumo(fechar: () -> Unit) {
    val p = LocalPaleta.current
    val data = remember { java.text.SimpleDateFormat("dd/MM", java.util.Locale("pt", "BR")) }
    Box(
        Modifier.fillMaxSize().zIndex(8f).background(p.bg)
            .pointerInput(Unit) { detectTapGestures { } },
    ) {
        Column(Modifier.fillMaxSize().padding(start = 40.dp, end = 24.dp, top = 30.dp, bottom = 110.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText("Consumo", Modifier.weight(1f), style = texto(30.ssp, p.ink, leve = true))
                br.dakar.launcher.widgets.BotaoIcone("close", "Fechar", p.ink, icon = 32.dp) { fechar() }
            }
            val media = Trips.mediaGeral
            BasicText(
                if (media == null) "Ainda sem abastecimentos. Informe os litros no trip C." else "Média geral: " + Trips.textoKmL(media),
                Modifier.padding(top = 6.dp, bottom = 14.dp), style = texto(if (media == null) 18.ssp else 24.ssp, if (media == null) p.sub else p.ink),
            )
            androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f)) {
                items(Trips.historico.size) { k ->
                    val h = Trips.historico[k]
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        BasicText(data.format(java.util.Date(h.quando)), Modifier.width(64.dp), style = texto(18.ssp, p.sub))
                        BasicText(Trips.textoKm(Trip(metros = h.km * 1000)) + "  ·  " + Trips.textoLitros(h.litros), Modifier.weight(1f), style = texto(18.ssp, p.sub), maxLines = 1)
                        BasicText(Trips.textoKmL(h.kmPorLitro), style = texto(22.ssp, p.ink))
                    }
                }
            }
        }
    }
}

/** Teclado numérico grande para os litros (sem o teclado do Android, mais fácil no carro). */
@Composable
private fun TecladoLitros(tela: Tela, fechar: () -> Unit) {
    val p = LocalPaleta.current
    val c = LocalContext.current
    var texto by remember {
        mutableStateOf(if (Trips.litrosC > 0.0) Trips.textoLitros(Trips.litrosC).removeSuffix(" L").replace(".", "") else "")
    }
    fun tecla(k: String) {
        texto = when (k) {
            "⌫" -> texto.dropLast(1)
            "," -> if (texto.contains(",")) texto else (texto.ifEmpty { "0" } + ",")
            else -> {
                val decimais = texto.substringAfter(",", "")
                if (texto.contains(",") && decimais.length >= 1) texto
                else if (!texto.contains(",") && texto.length >= 3) texto
                else texto + k
            }
        }
    }
    Box(
        Modifier.fillMaxSize().zIndex(8f).background(p.bg)
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center,
    ) {
        Column(Modifier.padding(horizontal = 24.dp).width(360.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText("Litros abastecidos (trip C)", style = texto(18.ssp, p.sub))
            BasicText((texto.ifEmpty { "0" }) + " L", Modifier.padding(vertical = 10.dp), style = texto(44.ssp, p.ink, leve = true))
            for (linha in listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf(",", "0", "⌫"))) {
                Row(Modifier.padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (k in linha) {
                        Box(
                            Modifier.width(112.dp).height(70.dp).clip(RoundedCornerShape(20.dp)).background(p.fill)
                                .clickable { tecla(k) },
                            contentAlignment = Alignment.Center,
                        ) { BasicText(k, style = texto(30.ssp, p.ink)) }
                    }
                }
            }
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Pilula("Cancelar") { fechar() }
                Pilula("OK", destaque = true) {
                    val l = texto.replace(",", ".").toDoubleOrNull() ?: 0.0
                    Trips.definirLitrosC(c, l)
                    Trips.kmPorLitroC?.let { tela.avisar("Consumo: " + Trips.textoKmL(it)) }
                    fechar()
                }
            }
        }
    }
}

@Composable
private fun LinhaTrip(tela: Tela, i: Int) {
    val p = LocalPaleta.current
    val c = LocalContext.current
    val t = Trips.lista[i]
    val progresso = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .pointerInput(i) {
                awaitEachGesture {
                    awaitFirstDown()
                    val inicio = System.currentTimeMillis()
                    val zerando = scope.launch {
                        progresso.snapTo(0f)
                        progresso.animateTo(1f, tween(3000, easing = LinearEasing))
                        Trips.zerar(c, i)
                        tela.avisar("Trip ${Trips.nomes[i]} zerado.")
                        progresso.snapTo(0f)
                    }
                    val solto = waitForUpOrCancellation()
                    if (zerando.isActive) {
                        zerando.cancel()
                        scope.launch { progresso.snapTo(0f) }
                        // Toque curto: liga ou pausa.
                        if (solto != null && System.currentTimeMillis() - inicio < 600) Trips.alternar(c, i)
                    }
                }
            }
            .padding(vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Letra: cheia quando está contando, só o contorno quando parado.
            Box(
                Modifier.size(58.dp).clip(CircleShape)
                    .then(if (t.ativo) Modifier.background(p.ink) else Modifier.border(2.dp, p.sub, CircleShape)),
                contentAlignment = Alignment.Center,
            ) { BasicText(Trips.nomes[i], style = texto(26.ssp, if (t.ativo) p.bg else p.ink)) }
            Column(Modifier.padding(start = 20.dp)) {
                BasicText(Trips.textoKm(t), style = texto(38.ssp, p.ink, leve = true))
                if (t.metros == 0.0 && !t.ativo) {
                    BasicText("Toque para começar", style = texto(17.ssp, p.sub))
                } else {
                    BasicText((if (t.ativo) "contando" else "pausado") + "  ·  " + Trips.textoTempo(t.segundos), style = texto(17.ssp, p.sub), maxLines = 1)
                    BasicText("média " + Trips.textoVel(t.mediaKmh) + "  ·  máx " + Trips.textoVel(t.maxKmh), style = texto(17.ssp, p.sub), maxLines = 1)
                }
            }
        }
        // Barra de "segure para zerar".
        Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(3.dp)) {
            if (progresso.value > 0f) {
                Box(Modifier.fillMaxWidth(progresso.value).height(3.dp).clip(RoundedCornerShape(2.dp)).background(p.ink))
            }
        }
    }
}
