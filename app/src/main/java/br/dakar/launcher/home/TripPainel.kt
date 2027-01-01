package br.dakar.launcher.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
            for (i in 0..2) LinhaTrip(tela, i)
            BasicText("Toque: começa ou pausa  ·  Segure 3 s: zera", style = texto(15.ssp, p.sub))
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
