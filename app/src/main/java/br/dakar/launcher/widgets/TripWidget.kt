package br.dakar.launcher.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import br.dakar.launcher.dados.Trips
import br.dakar.launcher.sistema.Prefs
import br.dakar.launcher.ui.LocalPaleta
import br.dakar.launcher.ui.ssp
import br.dakar.launcher.ui.texto

/**
 * Widget do trip: mostra o trip escolhido (A, B ou C). Toque na letra: troca o trip mostrado.
 * Toque no resto: começa ou pausa a contagem. Zerar continua no painel do Trip (segurar 3 s).
 */
@Composable
internal fun TripWidget(c: Contexto) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences(Prefs.ARQUIVO, android.content.Context.MODE_PRIVATE) }
    val chave = "widget_trip_" + c.pos.id
    var i by remember(chave) { mutableIntStateOf(prefs.getInt(chave, 0).coerceIn(0, 2)) }
    remember { Trips.carregar(ctx); 0 }
    val t = Trips.lista[i]
    val trocar = {
        i = (i + 1) % 3
        prefs.edit().putInt(chave, i).apply()
    }
    val alternar = { if (!c.acoes.editando()) Trips.alternar(ctx, i) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val baixo = maxHeight < 120.dp
        val estreito = maxWidth < 240.dp
        val letra = if (estreito) 38.dp else if (baixo) 48.dp else 60.dp
        Row(
            Modifier.fillMaxSize().padding(horizontal = if (estreito) 6.dp else 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // A letra: toque troca A → B → C. Cheia quando o trip está contando.
            Box(
                Modifier.size(letra + if (estreito) 10.dp else 16.dp).clip(CircleShape).clickable { if (!c.acoes.editando()) trocar() },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(letra).clip(CircleShape)
                        .then(if (t.ativo) Modifier.background(p.ink) else Modifier.border(1.5.dp, p.sub, CircleShape)),
                    contentAlignment = Alignment.Center,
                ) { BasicText(Trips.nomes[i], style = texto(if (estreito) 19.ssp else if (baixo) 24.ssp else 30.ssp, if (t.ativo) p.bg else p.ink)) }
            }
            Spacer(Modifier.width(if (estreito) 2.dp else 12.dp))
            Column(
                Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(16.dp)).clickable { alternar() }
                    .padding(horizontal = 6.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                BasicText(Trips.textoKm(t), style = texto(if (estreito) 26.ssp else if (baixo) 32.ssp else 44.ssp, p.ink, leve = true), maxLines = 1, softWrap = false)
                val estado = when {
                    t.ativo -> "contando"
                    t.metros > 0 -> "pausado"
                    else -> if (estreito) "parado" else "toque para começar"
                }
                val detalhe = if (t.segundos > 0) "$estado  ·  ${Trips.textoTempo(t.segundos)}" else estado
                BasicText(detalhe, style = texto(if (estreito) 13.ssp else if (baixo) 14.ssp else 17.ssp, p.sub), maxLines = 1, softWrap = false)
                if (!baixo && t.mediaKmh > 0) {
                    BasicText(
                        "média ${Trips.textoVel(t.mediaKmh)}  ·  máx ${Trips.textoVel(t.maxKmh)}",
                        style = texto(17.ssp, p.sub), maxLines = 1, softWrap = false,
                    )
                }
            }
        }
    }
}
