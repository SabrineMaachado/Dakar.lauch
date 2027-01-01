package br.dakar.launcher.ui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import br.dakar.launcher.R

/** Cores da tela. A cor de destaque ([ac]) aparece só na rota e na seta de navegação. */
@Immutable
data class Paleta(
    val escuro: Boolean,
    val bg: Color,
    val ink: Color,
    val sub: Color,
    val ac: Color,
    val fill: Color,
    val linha: Color,
    val terra: Color,
    val via: Color,
    val via2: Color,
    val agua: Color,
    /** Fundo em degradê: esquerda, direita e o brilho suave atrás do mapa e do relógio. */
    val fundoEsq: Color = bg,
    val fundoDir: Color = bg,
    val brilho: Color = bg,
)

enum class Tom(val nome: String) { NEUTRO("Neutro"), AZUL("Azul"), GRAFITE("Grafite") }

fun paleta(escuro: Boolean, tom: Tom): Paleta = if (escuro) {
    val base = Paleta(
        escuro = true,
        bg = Color(0xFF0A0D10), ink = Color(0xFFF2F5F6), sub = Color(0xFF98A5AD), ac = Color(0xFF62C4F5),
        fill = Color(0x24FFFFFF), linha = Color(0x22FFFFFF),
        terra = Color(0xFF11171B), via = Color(0xFF2C373E), via2 = Color(0xFF1C252A), agua = Color(0xFF0F222B),
    )
    when (tom) {
        // Neutro também é azulado (pedido no teste): preto-azulado à esquerda, azul-marinho à direita.
        Tom.NEUTRO -> base.copy(fundoEsq = Color(0xFF0C121C), fundoDir = Color(0xFF13294A), brilho = Color(0xFF24528C))
        Tom.AZUL -> base.copy(
            bg = Color(0xFF0A1220), terra = Color(0xFF101B2C), via = Color(0xFF2A3A52), via2 = Color(0xFF1A283C), agua = Color(0xFF0C2740),
            fundoEsq = Color(0xFF0D1830), fundoDir = Color(0xFF173E78), brilho = Color(0xFF3274C8),
        )
        Tom.GRAFITE -> base.copy(
            bg = Color(0xFF17191B), terra = Color(0xFF1F2224), via = Color(0xFF3B4043), via2 = Color(0xFF292D30), agua = Color(0xFF1B2C33),
            fundoEsq = Color(0xFF111315), fundoDir = Color(0xFF1F2427), brilho = Color(0xFF34404A),
        )
    }
} else {
    val base = Paleta(
        escuro = false,
        bg = Color(0xFFEEF1F2), ink = Color(0xFF12181C), sub = Color(0xFF56636B), ac = Color(0xFF0A78BD),
        fill = Color(0x1F12181C), linha = Color(0x22000000),
        terra = Color(0xFFE4E9EA), via = Color(0xFFFFFFFF), via2 = Color(0xFFF4F6F7), agua = Color(0xFFCFDFE5),
    )
    when (tom) {
        Tom.NEUTRO -> base.copy(fundoEsq = Color(0xFFF4F6F7), fundoDir = Color(0xFFE1E8EC), brilho = Color(0xFFCFE0EA))
        Tom.AZUL -> base.copy(
            bg = Color(0xFFE8EEF4), terra = Color(0xFFDDE5ED), agua = Color(0xFFC5D9E8),
            fundoEsq = Color(0xFFF1F4F8), fundoDir = Color(0xFFD9E5F1), brilho = Color(0xFFC3D9EE),
        )
        Tom.GRAFITE -> base.copy(
            bg = Color(0xFFE6E6E4), terra = Color(0xFFDCDCD9), agua = Color(0xFFC8D3D6),
            fundoEsq = Color(0xFFEFEFED), fundoDir = Color(0xFFDDDEDC), brilho = Color(0xFFD0D5D8),
        )
    }
}

val LocalPaleta = staticCompositionLocalOf { paleta(true, Tom.NEUTRO) }

/** Inter incluída no app: números grandes em peso 200, o resto em 400. */
val Inter = FontFamily(
    Font(R.font.inter_extralight, FontWeight.ExtraLight),
    Font(R.font.inter_regular, FontWeight.Normal),
)

fun texto(tamanho: TextUnit, cor: Color, leve: Boolean = false, espaco: TextUnit = TextUnit.Unspecified) = TextStyle(
    fontFamily = Inter,
    fontWeight = if (leve) FontWeight.ExtraLight else FontWeight.Normal,
    fontSize = tamanho,
    color = cor,
    letterSpacing = espaco,
    // Números grandes com entrelinha justa, para não sobrar espaço em cima e embaixo.
    lineHeight = tamanho * (if (leve) 1.05f else 1.25f),
    lineHeightStyle = if (leve) LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both) else null,
)

val Number.ssp get() = this.toFloat().sp
