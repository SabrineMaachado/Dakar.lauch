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
import androidx.compose.foundation.layout.Spacer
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
    val c = LocalContext.current
    var aba by remember { mutableStateOf(0) } // 0 = Trips, 1 = Manutenção
    var teclado by remember { mutableStateOf(false) }
    var historico by remember { mutableStateOf(false) }
    var configurar by remember { mutableStateOf(-1) }
    remember { br.dakar.launcher.dados.Manutencao.carregar(c); 0 }
    Box(
        Modifier.width(largura).fillMaxSize().clipToBounds()
            .pointerInput(Unit) { detectTapGestures { } }, // não deixa o toque passar para os widgets
    ) {
        // O degradê da tela inteira, recortado: encaixa sem emenda com o resto do fundo.
        Box(Modifier.wrapContentSize(Alignment.TopStart, unbounded = true).requiredSize(larguraTela, alturaTela)) {
            FundoDakar()
        }
        Column(Modifier.fillMaxSize().padding(start = 40.dp, end = 24.dp, top = 24.dp, bottom = 110.dp)) {
            // Abas: Trips e Manutenção.
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Opcao("Trips", aba == 0, Modifier.width(96.dp)) { aba = 0 }
                Opcao("Manutenção", aba == 1, Modifier.width(150.dp)) { aba = 1 }
                Spacer(Modifier.weight(1f))
                // Envia trips, consumo e manutenção por e-mail (abre o Gmail já preenchido).
                Box(
                    Modifier.size(56.dp).clip(CircleShape).background(p.fill)
                        .clickable { br.dakar.launcher.dados.Relatorio.enviar(c) },
                    contentAlignment = Alignment.Center,
                ) { Icone("mail", p.ink, 26.dp) }
            }
            Column(Modifier.weight(1f).padding(top = 8.dp), verticalArrangement = Arrangement.SpaceEvenly) {
                if (aba == 0) {
                    for (i in 0..2) {
                        LinhaTrip(tela, i)
                        // Só no trip C: litros abastecidos e a média de consumo.
                        if (i == 2) Consumo({ teclado = true }, { historico = true })
                    }
                    BasicText("Toque: começa ou pausa  ·  Segure 3 s: zera", style = texto(15.ssp, p.sub))
                } else {
                    for (i in 0..2) LinhaManutencao(tela, i) { configurar = i }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BasicText("Toque: ajustar\nSegure 3 s: troquei", Modifier.weight(1f), style = texto(15.ssp, p.sub))
                        val ligada = br.dakar.launcher.dados.Manutencao.ligada
                        Box(
                            Modifier.height(56.dp).clip(RoundedCornerShape(28.dp)).background(p.fill)
                                .clickable { br.dakar.launcher.dados.Manutencao.mudarLigada(c, !ligada) }.padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) { BasicText(if (ligada) "Lembretes ligados" else "Lembretes desligados", style = texto(16.ssp, if (ligada) p.ink else p.sub)) }
                    }
                }
            }
        }
        if (teclado) {
            TecladoNumero(
                "Litros abastecidos (trip C)", "L",
                if (Trips.litrosC > 0.0) Trips.textoLitros(Trips.litrosC).removeSuffix(" L").replace(".", "") else "", 3, 1,
                fechar = { teclado = false },
            ) { l ->
                Trips.definirLitrosC(c, l)
                Trips.kmPorLitroC?.let { tela.avisar("Consumo: " + Trips.textoKmL(it)) }
            }
        }
        if (historico) HistoricoConsumo { historico = false }
        if (configurar >= 0) ConfigManutencao(configurar) { configurar = -1 }
    }
}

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

/** Um item de manutenção: quanto falta, barra e detalhes. Toque: ajustar. Segurar 3 s: troquei. */
@Composable
private fun LinhaManutencao(tela: Tela, i: Int, ajustar: () -> Unit) {
    val p = LocalPaleta.current
    val c = LocalContext.current
    val m = br.dakar.launcher.dados.Manutencao
    val t = m.itens[i]
    val progresso = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val data = remember { java.text.SimpleDateFormat("MM/yyyy", java.util.Locale("pt", "BR")) }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .pointerInput(i) {
                awaitEachGesture {
                    awaitFirstDown()
                    val inicio = System.currentTimeMillis()
                    val trocando = scope.launch {
                        progresso.snapTo(0f)
                        progresso.animateTo(1f, tween(3000, easing = LinearEasing))
                        m.troquei(c, i)
                        tela.avisar("${m.nomes[i]}: contagem zerada.")
                        progresso.snapTo(0f)
                    }
                    val solto = waitForUpOrCancellation()
                    if (trocando.isActive) {
                        trocando.cancel()
                        scope.launch { progresso.snapTo(0f) }
                        if (solto != null && System.currentTimeMillis() - inicio < 600) ajustar()
                    }
                }
            }
            .padding(vertical = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(m.nomes[i], Modifier.weight(1f), style = texto(19.ssp, p.sub), maxLines = 1)
            if (t.perto) BasicText(if (t.vencido) "trocar" else "perto", style = texto(17.ssp, p.ink))
        }
        BasicText(
            if (t.faltamKm > 0) "faltam " + Trips.textoKmInteiro(t.faltamKm) else "passou " + Trips.textoKmInteiro(-t.faltamKm),
            style = texto(30.ssp, p.ink, leve = true),
        )
        // Barra: quanto do intervalo já rodou (e, segurando, quanto falta para zerar).
        Box(Modifier.padding(top = 4.dp).fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(p.fill)) {
            val f = if (progresso.value > 0f) progresso.value else t.fracao.toFloat()
            if (f > 0f) Box(Modifier.fillMaxWidth(f).height(4.dp).background(p.ink))
        }
        BasicText(
            "a cada " + Trips.textoKmInteiro(t.intervaloKm.toDouble()) + "  ·  rodou " + Trips.textoKmInteiro(t.kmRodados) +
                (t.venceEm?.let { "  ·  até " + data.format(java.util.Date(it)) } ?: ""),
            Modifier.padding(top = 4.dp), style = texto(15.ssp, p.sub), maxLines = 1,
        )
    }
}

/** Ajustes de um item: intervalo, km já rodados desde a troca e (no óleo) prazo em meses. */
@Composable
private fun ConfigManutencao(i: Int, fechar: () -> Unit) {
    val p = LocalPaleta.current
    val c = LocalContext.current
    val m = br.dakar.launcher.dados.Manutencao
    val t = m.itens[i]
    var teclado by remember { mutableStateOf(0) } // 1 = outro intervalo, 2 = km rodados
    Box(
        Modifier.fillMaxSize().zIndex(8f).background(p.bg).pointerInput(Unit) { detectTapGestures { } },
    ) {
        Column(Modifier.fillMaxSize().padding(start = 40.dp, end = 24.dp, top = 24.dp, bottom = 110.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(m.nomes[i], Modifier.weight(1f), style = texto(26.ssp, p.ink, leve = true))
                br.dakar.launcher.widgets.BotaoIcone("close", "Fechar", p.ink, icon = 32.dp) { fechar() }
            }
            BasicText("Trocar a cada (km)", Modifier.padding(top = 4.dp, bottom = 6.dp), style = texto(17.ssp, p.sub))
            val outro = t.intervaloKm !in m.opcoesKm
            for (linha in (m.opcoesKm.map { it as Int? } + listOf(null)).chunked(4)) {
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (km in linha) {
                        if (km == null) {
                            Opcao(if (outro) Trips.textoKmInteiro(t.intervaloKm.toDouble()).removeSuffix(" km") else "Outro", outro, Modifier.weight(2f)) { teclado = 1 }
                        } else {
                            Opcao(Trips.textoKmInteiro(km.toDouble()).removeSuffix(" km"), t.intervaloKm == km, Modifier.weight(1f)) { m.mudarIntervalo(c, i, km) }
                        }
                    }
                }
            }
            BasicText("Já rodou desde a última troca", Modifier.padding(top = 10.dp, bottom = 6.dp), style = texto(17.ssp, p.sub))
            Row(Modifier.fillMaxWidth()) {
                Opcao(Trips.textoKmInteiro(t.kmRodados) + "  ·  alterar", false, Modifier.weight(1f)) { teclado = 2 }
            }
            if (i == 0) {
                BasicText("Prazo (o óleo também vence pelo tempo)", Modifier.padding(top = 10.dp, bottom = 6.dp), style = texto(17.ssp, p.sub))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Opcao("Sem prazo", t.meses == 0, Modifier.weight(1f)) { m.mudarMeses(c, i, 0) }
                    Opcao("6 meses", t.meses == 6, Modifier.weight(1f)) { m.mudarMeses(c, i, 6) }
                    Opcao("12 meses", t.meses == 12, Modifier.weight(1f)) { m.mudarMeses(c, i, 12) }
                }
            }
        }
        if (teclado == 1) {
            TecladoNumero("Trocar a cada", "km", "", 6, 0, fechar = { teclado = 0 }) { v -> m.mudarIntervalo(c, i, v.toInt()) }
        } else if (teclado == 2) {
            TecladoNumero("Já rodou desde a última troca", "km", "", 6, 0, fechar = { teclado = 0 }) { v -> m.mudarRodados(c, i, v) }
        }
    }
}

/** Botão de escolha compacto, do mesmo tamanho dos vizinhos na linha. */
@Composable
private fun Opcao(texto: String, marcado: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = LocalPaleta.current
    Box(
        modifier.height(56.dp).clip(RoundedCornerShape(28.dp))
            .background(if (marcado) p.ink else p.fill).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { BasicText(texto, style = texto(18.ssp, if (marcado) p.bg else p.ink), maxLines = 1, softWrap = false) }
}

/**
 * Teclado numérico grande (sem o teclado do Android, mais fácil no carro). [inteiros] e [decimais]
 * limitam quantos dígitos cabem antes e depois da vírgula.
 */
@Composable
private fun TecladoNumero(
    titulo: String, unidade: String, inicial: String, inteiros: Int, decimais: Int,
    fechar: () -> Unit, ok: (Double) -> Unit,
) {
    val p = LocalPaleta.current
    var texto by remember { mutableStateOf(inicial) }
    fun tecla(k: String) {
        texto = when (k) {
            "⌫" -> texto.dropLast(1)
            "," -> if (decimais == 0 || texto.contains(",")) texto else (texto.ifEmpty { "0" } + ",")
            else -> {
                val depois = texto.substringAfter(",", "")
                if (texto.contains(",") && depois.length >= decimais) texto
                else if (!texto.contains(",") && texto.length >= inteiros) texto
                else texto + k
            }
        }
    }
    Box(
        Modifier.fillMaxSize().zIndex(9f).background(p.bg)
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center,
    ) {
        Column(Modifier.padding(horizontal = 24.dp).width(360.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText(titulo, style = texto(18.ssp, p.sub))
            BasicText((texto.ifEmpty { "0" }) + " " + unidade, Modifier.padding(vertical = 10.dp), style = texto(44.ssp, p.ink, leve = true))
            for (linha in listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf(if (decimais > 0) "," else "", "0", "⌫"))) {
                Row(Modifier.padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (k in linha) {
                        Box(
                            Modifier.width(112.dp).height(70.dp).clip(RoundedCornerShape(20.dp))
                                .then(if (k.isEmpty()) Modifier else Modifier.background(p.fill).clickable { tecla(k) }),
                            contentAlignment = Alignment.Center,
                        ) { BasicText(k, style = texto(30.ssp, p.ink)) }
                    }
                }
            }
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Pilula("Cancelar") { fechar() }
                Pilula("OK", destaque = true) {
                    ok(texto.replace(",", ".").toDoubleOrNull() ?: 0.0)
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
