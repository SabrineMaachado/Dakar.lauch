package br.dakar.launcher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Ícones de linha fina, todos da mesma família, desenhados numa grade de 24 × 24.
 * Sem círculo nem fundo. Os traços vêm do protótipo do launcher.
 */
object Icones {
    val caminhos = mapOf(
        "prev" to "M18 5v14L8 12zM6 5v14",
        "next" to "M6 5v14l10-7zM18 5v14",
        "play" to "M8 5v14l11-7z",
        "pause" to "M9 5v14M15 5v14",
        "minus" to "M5 12h14",
        "plus" to "M5 12h14M12 5v14",
        "size" to "M9 19h10V9M19 19 6 6",
        "sun" to "M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8M12 2v2M12 20v2M2 12h2M20 12h2M5 5l1.4 1.4M17.6 17.6 19 19M5 19l1.4-1.4M17.6 6.4 19 5",
        "cloud" to "M7 18a4 4 0 0 1 0-8 6 6 0 0 1 11.3 1.5A3.3 3.3 0 0 1 18 18z",
        "rain" to "M7 15a4 4 0 0 1 0-8 6 6 0 0 1 11.3 1.5A3.3 3.3 0 0 1 18 15zM8 18l-1 3M13 18l-1 3M18 18l-1 3",
        "home" to "M4 11l8-7 8 7v9h-5v-6H9v6H4z",
        "work" to "M4 8h16v12H4zM9 8V4h6v4M4 13h16",
        "map" to "M12 21s7-6.5 7-12a7 7 0 1 0-14 0c0 5.5 7 12 7 12M12 7a2 2 0 1 0 0 4 2 2 0 0 0 0-4",
        "music" to "M9 18V5l11-2v13M9 18a3 3 0 1 1-6 0 3 3 0 0 1 6 0M20 16a3 3 0 1 1-6 0 3 3 0 0 1 6 0",
        "phone" to "M5 3h4l2 5-3 2a12 12 0 0 0 6 6l2-3 5 2v4a2 2 0 0 1-2 2A17 17 0 0 1 3 5a2 2 0 0 1 2-2",
        "grid" to "M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h6v6h-6z",
        "edit" to "M4 20l1-5L16 4l4 4L9 19z",
        "turn" to "M7 21V11a4 4 0 0 1 4-4h8M15 3l4 4-4 4",
        "back" to "M15 5l-8 7 8 7",
        "undo" to "M9 14 4 9l5-5M4 9h10a6 6 0 0 1 0 12h-3",
        "speed" to "M4 18a9 9 0 1 1 16 0M12 15l4-6",
        "close" to "M6 6l12 12M18 6 6 18",
        "locate" to "M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8M12 3v3M12 18v3M3 12h3M18 12h3",
        "trip" to "M5 20 9 4M19 20 15 4M12 6v2M12 11v2M12 16v2",
        "fuel" to "M4 20V5a1 1 0 0 1 1-1h8a1 1 0 0 1 1 1v15M3 20h12M6 8h6M14 9h2a2 2 0 0 1 2 2v5a1.5 1.5 0 0 0 3 0V8l-3-3",
        // Símbolo do Spotify em traço: círculo com as três ondas.
        "spotify" to "M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18M7 9.3c3.4-1 7.1-.7 10.2 1.1M7.6 12.4c2.9-.8 5.9-.5 8.4.9M8.2 15.4c2.3-.6 4.6-.4 6.6.7",
        "mail" to "M3 6h18v12H3zM3 7l9 6 9-6",
        "list" to "M8 6h12M8 12h12M8 18h12M4 6h.01M4 12h.01M4 18h.01",
        "gear" to "M12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6M12 2v3M12 19v3M4.9 4.9l2.1 2.1M17 17l2.1 2.1M2 12h3M19 12h3M4.9 19.1 7 17M17 7l2.1-2.1",
    )

    private val cache = HashMap<String, ImageVector>()

    fun vetor(nome: String, cheio: Boolean = false, traco: Float = 1.5f): ImageVector =
        cache.getOrPut("$nome|$cheio|$traco") {
            val b = ImageVector.Builder(nome, 24.dp, 24.dp, 24f, 24f)
            b.addPath(
                pathData = PathParser().parsePathString(caminhos.getValue(nome)).toNodes(),
                fill = if (cheio) SolidColor(Color.Black) else null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = traco,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
            b.build()
        }
}

@Composable
fun Icone(nome: String, cor: Color, tamanho: Dp = 36.dp, modifier: Modifier = Modifier, traco: Float = 1.5f) {
    Image(
        imageVector = Icones.vetor(nome, cheio = nome == "play", traco = traco),
        contentDescription = null,
        colorFilter = ColorFilter.tint(cor),
        modifier = modifier.size(tamanho),
    )
}
