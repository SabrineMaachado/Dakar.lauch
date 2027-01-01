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

/** Tons de fundo. Novos vão sempre no fim: a escolha salva é a posição na lista. */
enum class Tom(val nome: String) {
    NEUTRO("Neutro"), AZUL("Azul"), GRAFITE("Grafite"),
    INDIGO("Índigo"), PETROLEO("Petróleo"), VERDE("Verde"), VINHO("Vinho"),
}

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
        Tom.INDIGO -> base.copy(
            bg = Color(0xFF0E0F24), terra = Color(0xFF15173A), via = Color(0xFF30356A), via2 = Color(0xFF212552), agua = Color(0xFF16214C),
            fundoEsq = Color(0xFF0D0E22), fundoDir = Color(0xFF23276C), brilho = Color(0xFF4C54C8),
        )
        Tom.PETROLEO -> base.copy(
            bg = Color(0xFF081A1E), terra = Color(0xFF0E262B), via = Color(0xFF25484F), via2 = Color(0xFF183338), agua = Color(0xFF0A3540),
            fundoEsq = Color(0xFF071417), fundoDir = Color(0xFF0F3B43), brilho = Color(0xFF1F7C88),
        )
        Tom.VERDE -> base.copy(
            bg = Color(0xFF0A1712), terra = Color(0xFF10231B), via = Color(0xFF274637), via2 = Color(0xFF1A3328), agua = Color(0xFF0C2E2C),
            fundoEsq = Color(0xFF08120E), fundoDir = Color(0xFF133B2B), brilho = Color(0xFF2A7C57),
        )
        Tom.VINHO -> base.copy(
            bg = Color(0xFF190A10), terra = Color(0xFF241017), via = Color(0xFF4B2532), via2 = Color(0xFF351A24), agua = Color(0xFF1E1A33),
            fundoEsq = Color(0xFF12070B), fundoDir = Color(0xFF3E1323), brilho = Color(0xFF8C2C4A),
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
        Tom.INDIGO -> base.copy(
            bg = Color(0xFFECEDF6), terra = Color(0xFFE1E2F0), agua = Color(0xFFCDD2EC),
            fundoEsq = Color(0xFFF1F1F8), fundoDir = Color(0xFFDADCF1), brilho = Color(0xFFC6C9EE),
        )
        Tom.PETROLEO -> base.copy(
            bg = Color(0xFFE8F1F2), terra = Color(0xFFDCE8EA), agua = Color(0xFFC3DCE0),
            fundoEsq = Color(0xFFEFF5F6), fundoDir = Color(0xFFD5E7EA), brilho = Color(0xFFBCDDE2),
        )
        Tom.VERDE -> base.copy(
            bg = Color(0xFFEAF2EE), terra = Color(0xFFDEEAE3), agua = Color(0xFFC7DEDA),
            fundoEsq = Color(0xFFF0F6F2), fundoDir = Color(0xFFD7EADF), brilho = Color(0xFFC0E0CD),
        )
        Tom.VINHO -> base.copy(
            bg = Color(0xFFF4ECEE), terra = Color(0xFFEDE0E4), agua = Color(0xFFD9D4E6),
            fundoEsq = Color(0xFFF7F1F2), fundoDir = Color(0xFFEDD9DF), brilho = Color(0xFFE6C5CF),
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
