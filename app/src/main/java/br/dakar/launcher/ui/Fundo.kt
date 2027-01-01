package br.dakar.launcher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * Fundo da tela inicial: degradê da esquerda (quase preto) para a direita (o tom escolhido),
 * um brilho suave atrás do mapa, outro atrás do relógio que desce até a música, e a base um
 * pouco mais escura para a dock. Sem animação.
 */
@Composable
fun FundoDakar(modifier: Modifier = Modifier) {
    val p = LocalPaleta.current
    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        // Esquerda: preto azulado (não chapado); meio: azul-marinho; direita: o tom escolhido.
        drawRect(Brush.horizontalGradient(0f to p.fundoEsq, 0.3f to lerp(p.fundoEsq, p.fundoDir, 0.3f), 1f to p.fundoDir))
        // Faixa diagonal suave de azul, do alto à direita para baixo à esquerda: dá profundidade.
        drawRect(
            Brush.linearGradient(
                0f to Color.Transparent, 0.45f to p.brilho.copy(alpha = 0.10f), 0.7f to Color.Transparent,
                start = Offset(w, 0f), end = Offset(0f, h),
            )
        )
        // Brilho atrás do mapa (alto, à direita).
        drawRect(
            Brush.radialGradient(
                listOf(p.brilho.copy(alpha = 0.55f), p.brilho.copy(alpha = 0.18f), Color.Transparent),
                center = Offset(w * 0.74f, h * 0.22f), radius = w * 0.62f,
            )
        )
        // Brilho atrás do relógio, descendo até a música.
        drawRect(
            Brush.radialGradient(
                listOf(p.brilho.copy(alpha = 0.48f), p.brilho.copy(alpha = 0.16f), Color.Transparent),
                center = Offset(w * 0.15f, h * 0.2f), radius = h * 0.95f,
            )
        )
        // Base mais escura (ou mais clara no tema claro), para a dock e o texto de baixo.
        drawRect(Brush.verticalGradient(0f to Color.Transparent, 0.65f to Color.Transparent, 1f to p.fundoEsq.copy(alpha = 0.6f)))
    }
}
