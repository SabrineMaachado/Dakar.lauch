package br.dakar.launcher.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.dakar.launcher.dados.Dados
import br.dakar.launcher.grade.Pos
import br.dakar.launcher.grade.Tam
import br.dakar.launcher.ui.Icone
import br.dakar.launcher.ui.LocalPaleta
import br.dakar.launcher.ui.ssp
import br.dakar.launcher.ui.texto
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Ações que os widgets disparam fora deles (abrir apps, rotas). */
class Acoes(
    val abrirMaps: () -> Unit,
    val abrirWaze: () -> Unit,
    val casa: () -> Unit,
    val trabalho: () -> Unit,
    val navegador: () -> String,
    val escolherNavegador: (String) -> Unit,
    val abrirSpotify: () -> Unit,
    val liberarMusica: () -> Unit,
    val irPara: (Double, Double) -> Unit,
    val editando: () -> Boolean,
)

/** Quais bordas da tela o widget toca. O mapa se estende até elas e se dissolve nas outras. */
data class Bordas(val esq: Boolean, val topo: Boolean, val dir: Boolean, val baixo: Boolean)

class Contexto(val pos: Pos, val dados: Dados, val acoes: Acoes, val bordas: Bordas)

/**
 * Um tipo de widget. Para criar outro: escreva o conteúdo e acrescente uma linha em [Widgets.todos].
 * O conteúdo recebe o tamanho real e decide o que mostrar.
 */
class WidgetDef(
    val tipo: String,
    val nome: String,
    val minimo: Tam,
    val padrao: Tam,
    val conteudo: @Composable (Contexto) -> Unit,
)

object Widgets {
    val todos = listOf(
        // Mínimos pequenos (pedido no carro): cada widget se arruma quando fica baixo ou estreito.
        WidgetDef("mapa", "Mapa", Tam(3, 2), Tam(8, 6)) { Mapa(it) },
        WidgetDef("hora", "Hora e clima", Tam(2, 1), Tam(4, 2)) { Hora(it) },
        WidgetDef("spotify", "Spotify", Tam(3, 1), Tam(4, 4)) { Spotify(it) },
        WidgetDef("vel", "Velocidade", Tam(1, 1), Tam(2, 2)) { Velocidade(it) },
        WidgetDef("dest", "Casa e trabalho", Tam(2, 1), Tam(3, 2)) { Destinos(it) },
        WidgetDef("prev", "Previsão", Tam(3, 1), Tam(4, 2)) { Previsao(it) },
    )
    private val porTipo = todos.associateBy { it.tipo }
    fun de(tipo: String) = porTipo[tipo]
    fun minimo(tipo: String) = porTipo[tipo]?.minimo ?: Tam(2, 2)

    val inicial = listOf(
        Pos("hora", "hora", 0, 0, 4, 2),
        Pos("spotify", "spotify", 0, 2, 4, 4),
        Pos("mapa", "mapa", 4, 0, 8, 6),
    )
}

// ------------------------------------------------------------------ peças comuns

/**
 * Botão com o ícone de verdade de um app instalado (o do Spotify, por exemplo), o mesmo da lista
 * de aplicativos. Se o app não estiver instalado, usa o ícone de linha [reserva].
 */
@Composable
fun BotaoApp(pacote: String, reserva: String, descricao: String, cor: Color, tamanho: Dp = 76.dp, icon: Dp = 36.dp, onClick: () -> Unit) {
    val c = androidx.compose.ui.platform.LocalContext.current
    val dens = androidx.compose.ui.platform.LocalDensity.current
    val imagem = remember(pacote) {
        try {
            val px = with(dens) { icon.roundToPx() } * 2
            c.packageManager.getApplicationIcon(pacote).toBitmap(px, px).asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }
    Box(
        Modifier.size(tamanho).clip(CircleShape).clickable(onClick = onClick).semantics { contentDescription = descricao },
        contentAlignment = Alignment.Center,
    ) {
        if (imagem != null) Image(imagem, null, Modifier.size(icon)) else Icone(reserva, cor, icon)
    }
}

/** Botão redondo de ícone, com área de toque de no mínimo 76 dp. */
@Composable
fun BotaoIcone(
    icone: String,
    descricao: String,
    cor: Color,
    tamanho: Dp = 76.dp,
    icon: Dp = 40.dp,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(tamanho)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = descricao },
        contentAlignment = Alignment.Center,
    ) { Icone(icone, cor, icon) }
}

@Composable
private fun T(s: String, tamanho: Int, cor: Color, leve: Boolean = false, espaco: Float = 0f, modifier: Modifier = Modifier, linhas: Int = 1) {
    BasicText(
        s,
        modifier,
        style = texto(tamanho.ssp, cor, leve, if (espaco != 0f) espaco.ssp else androidx.compose.ui.unit.TextUnit.Unspecified),
        maxLines = linhas,
        overflow = TextOverflow.Ellipsis,
        softWrap = linhas > 1,
    )
}

// ------------------------------------------------------------------ hora e clima

@Composable
private fun agora(): Long {
    var t by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            t = System.currentTimeMillis()
            delay(60_000 - t % 60_000 + 50) // acorda na virada do minuto
        }
    }
    return t
}

private val ptBR = Locale("pt", "BR")

@Composable
private fun Hora(c: Contexto) {
    val p = LocalPaleta.current
    val t = agora()
    val hora = remember(t) { SimpleDateFormat("HH:mm", ptBR).format(Date(t)) }
    val dia = remember(t) { SimpleDateFormat("EEEE, d", ptBR).format(Date(t)).replace("-feira", "") }
    val tempo = c.dados.clima.tempo
    // Clima antigo (central sem internet): mostra de quando é.
    val antigo = tempo != null && t - tempo.hora > 45 * 60_000L
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxHeight < 120.dp) {
            // Uma linha só: hora grande e, se couber, temperatura e dia ao lado.
            val w = maxWidth
            Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                T(hora, if (w < 200.dp) 44 else 56, p.ink, leve = true, espaco = -2f)
                if (w >= 300.dp) {
                    Column(Modifier.padding(start = 16.dp)) {
                        if (tempo != null) T("${tempo.temperatura}°", 22, p.ink)
                        T(if (antigo && tempo != null) "às ${horaCurta(tempo.hora)}" else dia, 18, p.sub)
                    }
                }
            }
            return@BoxWithConstraints
        }
        val estreito = maxWidth <= 340.dp
        val baixo = maxHeight < 170.dp
        // Centralizada no espaço do widget (pedido no teste da etapa 1).
        Column(
            Modifier.fillMaxSize().padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            T(hora, if (estreito) 86 else if (baixo) 92 else 112, p.ink, leve = true, espaco = -5f)
            Row(Modifier.padding(top = 8.dp)) {
                if (tempo != null) {
                    T("${tempo.temperatura}°", 26, p.ink, modifier = Modifier.padding(end = 16.dp))
                    if (antigo) T("às ${horaCurta(tempo.hora)}", 26, p.sub, modifier = Modifier.padding(end = 16.dp))
                }
                if (!estreito && !antigo) T(dia, 26, p.sub)
            }
        }
    }
}

private fun horaCurta(ms: Long) = SimpleDateFormat("HH:mm", ptBR).format(Date(ms))

// ------------------------------------------------------------------ Spotify

/** Capa do álbum; sem capa, um quadrado neutro com uma nota musical. */
@Composable
private fun Capa(imagem: ImageBitmap?, tamanho: Dp) {
    val p = LocalPaleta.current
    val forma = RoundedCornerShape(tamanho * 0.15f)
    if (imagem != null) {
        Image(imagem, null, Modifier.size(tamanho).clip(forma), contentScale = ContentScale.Crop)
    } else {
        Box(Modifier.size(tamanho).clip(forma).background(p.fill), contentAlignment = Alignment.Center) {
            Icone("music", p.sub, tamanho * 0.45f)
        }
    }
}

/** Spotify em uma linha (widget baixo): capa, nome e, se couber, os três botões. */
@Composable
private fun SpotifyLinha(c: Contexto, largo: Boolean) {
    val p = LocalPaleta.current
    val m = c.dados.midia
    val ultima = m.liberado && !m.temSessao && m.temUltima
    val (titulo, subtitulo) = when {
        !m.liberado -> "Spotify" to "Falta liberar o acesso"
        ultima -> m.ultimaTitulo to m.ultimaArtista
        !m.temSessao -> "Spotify" to "Nada tocando"
        else -> m.titulo.ifEmpty { "Sem título" } to m.artista
    }
    Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                .clickable { if (m.liberado) c.acoes.abrirSpotify() else c.acoes.liberarMusica() },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Capa(if (m.temSessao) m.capa else if (ultima) m.ultimaCapa else null, 48.dp)
            Column(Modifier.padding(start = 12.dp)) {
                T(titulo, 20, p.ink)
                if (subtitulo.isNotEmpty()) T(subtitulo, 16, p.sub)
            }
        }
        if (m.temSessao || ultima) {
            if (largo) BotaoIcone("prev", "Anterior", p.ink, tamanho = 64.dp, icon = 30.dp) { m.anterior() }
            BotaoIcone(if (m.tocando) "pause" else "play", if (m.tocando) "Pausar" else "Tocar", p.ink, tamanho = 64.dp, icon = 38.dp) { m.tocarPausar() }
            if (largo) BotaoIcone("next", "Próxima", p.ink, tamanho = 64.dp, icon = 30.dp) { m.proxima() }
        }
    }
}

@Composable
private fun Spotify(c: Contexto) {
    val p = LocalPaleta.current
    val m = c.dados.midia
    // Sem barra de volume: a central já tem botões de volume próprios.
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxHeight < 120.dp) {
            SpotifyLinha(c, maxWidth >= 420.dp)
            return@BoxWithConstraints
        }
        val compacto = maxHeight <= 200.dp
        val largura = maxWidth - 16.dp
        // Sem sessão mas com a última música guardada (central acabou de ligar): mostra ela com o play.
        val ultima = m.liberado && !m.temSessao && m.temUltima
        val comControles = m.temSessao || ultima
        val (titulo, subtitulo) = when {
            !m.liberado -> "Spotify" to "Falta liberar o acesso"
            ultima -> m.ultimaTitulo to m.ultimaArtista
            !m.temSessao -> "Spotify" to "Nada tocando"
            else -> m.titulo.ifEmpty { "Sem título" } to m.artista
        }
        val capa: @Composable () -> Unit = {
            // Tocar na capa ou no nome abre o Spotify (para escolher outra playlist).
            Row(
                Modifier.clip(RoundedCornerShape(16.dp)).clickable(enabled = m.liberado) { c.acoes.abrirSpotify() },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Capa(if (m.temSessao) m.capa else if (ultima) m.ultimaCapa else null, if (compacto) 56.dp else 92.dp)
                Column(Modifier.padding(start = 22.dp)) {
                    T(titulo, if (compacto) 25 else 28, p.ink)
                    if (subtitulo.isNotEmpty()) T(subtitulo, if (compacto) 22 else 24, p.sub)
                }
            }
        }
        val controles: @Composable () -> Unit = {
            if (comControles) {
                Row(
                    // Os três juntos e centralizados (pedido no teste no carro).
                    Modifier.requiredWidth(largura),
                    horizontalArrangement = Arrangement.spacedBy(if (compacto) 20.dp else 32.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BotaoIcone("prev", "Anterior", p.ink) { m.anterior() }
                    BotaoIcone(
                        if (m.tocando) "pause" else "play", if (m.tocando) "Pausar" else "Tocar", p.ink,
                        tamanho = if (compacto) 76.dp else 96.dp, icon = if (compacto) 48.dp else 64.dp,
                    ) { m.tocarPausar() }
                    BotaoIcone("next", "Próxima", p.ink) { m.proxima() }
                }
            } else {
                // Mesma altura dos controles, para o widget não pular quando a música começa.
                Box(Modifier.height(if (compacto) 76.dp else 96.dp), contentAlignment = Alignment.Center) {
                    if (m.liberado) Pilula("Abrir Spotify", c.acoes.abrirSpotify)
                    else Pilula("Liberar acesso", c.acoes.liberarMusica)
                }
            }
        }
        if (compacto) {
            // Capa e controles juntos no meio da célula: o espaço sobra igual em cima e embaixo,
            // e a distância até o relógio e até a previsão fica parecida (pedido no carro).
            Column(
                Modifier.fillMaxSize().padding(horizontal = 28.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) { capa(); controles() }
        } else {
            // Centralizado entre a linha da temperatura (em cima) e os ícones da dock (embaixo).
            // No layout padrão da central (1280 × 720) isso dá ~86 dp acima e ~74 dp abaixo: 7 : 6.
            Column(Modifier.fillMaxSize().padding(horizontal = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.weight(7f))
                capa()
                Spacer(Modifier.height(28.dp))
                controles()
                Spacer(Modifier.weight(6f))
            }
        }
    }
}

/** Botão em forma de pílula, com 76 dp de altura. */
@Composable
private fun Pilula(texto: String, onClick: () -> Unit) {
    val p = LocalPaleta.current
    Box(
        Modifier.height(76.dp).clip(RoundedCornerShape(38.dp)).background(p.fill)
            .clickable(onClick = onClick).padding(horizontal = 28.dp),
        contentAlignment = Alignment.Center,
    ) { T(texto, 24, p.ink) }
}

// ------------------------------------------------------------------ velocidade

@Composable
private fun Velocidade(c: Contexto) {
    val p = LocalPaleta.current
    val v = c.dados.gps.velocidade
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val pequeno = maxHeight < 120.dp || maxWidth < 150.dp
        Column(
            Modifier.fillMaxSize().padding(horizontal = if (pequeno) 8.dp else 28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = if (pequeno) Alignment.CenterHorizontally else Alignment.Start,
        ) {
            T(v?.toString() ?: "–", if (pequeno) 40 else 92, if (v != null) p.ink else p.sub, leve = true, espaco = if (pequeno) -1f else -4f)
            T(if (c.dados.gps.permitido) "km/h" else "sem GPS", if (pequeno) 15 else 24, p.sub)
        }
    }
}

// ------------------------------------------------------------------ casa e trabalho

@Composable
private fun Destinos(c: Contexto) {
    val p = LocalPaleta.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val item: @Composable (Modifier, String, String, () -> Unit) -> Unit = { mod, ic, nome, acao ->
            Row(
                mod.clip(RoundedCornerShape(16.dp)).clickable(onClick = acao).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icone(ic, p.sub, 32.dp)
                Spacer(Modifier.width(16.dp))
                T(nome, 26, p.ink)
            }
        }
        if (maxWidth >= 380.dp || maxHeight < 120.dp) {
            Row(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
                item(Modifier.weight(1f).fillMaxHeight(), "home", "Casa", c.acoes.casa)
                item(Modifier.weight(1f).fillMaxHeight(), "work", "Trabalho", c.acoes.trabalho)
            }
        } else {
            Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                item(Modifier.weight(1f).fillMaxWidth(), "home", "Casa", c.acoes.casa)
                item(Modifier.weight(1f).fillMaxWidth(), "work", "Trabalho", c.acoes.trabalho)
            }
        }
    }
}

// ------------------------------------------------------------------ previsão

@Composable
private fun Previsao(c: Contexto) {
    val p = LocalPaleta.current
    val tempo = c.dados.clima.tempo
    if (tempo == null || tempo.dias.isEmpty()) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 28.dp),
            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            T("Sem previsão ainda", 24, p.ink)
            val erro = c.dados.clima.erro
            BasicText(
                if (erro == null) "Precisa de internet e GPS" else "Motivo: $erro", Modifier.padding(top = 6.dp),
                style = texto(20.ssp, p.sub).copy(textAlign = TextAlign.Center), maxLines = 3, overflow = TextOverflow.Ellipsis,
            )
        }
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxHeight < 120.dp) {
            // Baixa: dia, ícone e máxima em uma linha para cada dia, lado a lado.
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                for (d in tempo.dias) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        T(d.nome, 15, p.sub)
                        Icone(d.icone, p.sub, 20.dp, Modifier.padding(vertical = 2.dp))
                        T("${d.max}°", 20, p.ink)
                    }
                }
            }
            return@BoxWithConstraints
        }
        PrevisaoCompleta(c, tempo)
    }
}

@Composable
private fun PrevisaoCompleta(c: Contexto, tempo: br.dakar.launcher.dados.Tempo) {
    val p = LocalPaleta.current
    // Centralizada, como o relógio e a música (opção A aprovada no carro).
    Column(
        Modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(30.dp)) {
            for (d in tempo.dias) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    T(d.nome, 24, p.sub)
                    Icone(d.icone, p.sub, 30.dp, Modifier.padding(vertical = 5.dp))
                    T("${d.max}°", 28, p.ink)
                }
            }
        }
        T("Atualizado às ${horaCurta(tempo.hora)}", 16, p.sub, modifier = Modifier.padding(top = 8.dp))
    }
}
