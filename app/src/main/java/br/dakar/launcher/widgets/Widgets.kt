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
        WidgetDef("mapa", "Mapa", Tam(4, 3), Tam(8, 6)) { Mapa(it) },
        WidgetDef("hora", "Hora e clima", Tam(3, 2), Tam(4, 2)) { Hora(it) },
        WidgetDef("spotify", "Spotify", Tam(4, 2), Tam(4, 4)) { Spotify(it) },
        WidgetDef("vel", "Velocidade", Tam(2, 2), Tam(2, 2)) { Velocidade(it) },
        WidgetDef("dest", "Casa e trabalho", Tam(2, 2), Tam(3, 2)) { Destinos(it) },
        WidgetDef("prev", "Previsão", Tam(4, 2), Tam(4, 2)) { Previsao(it) },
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
private fun T(s: String, tamanho: Int, cor: Color, leve: Boolean = false, espaco: Float = 0f, modifier: Modifier = Modifier) {
    BasicText(
        s,
        modifier,
        style = texto(tamanho.ssp, cor, leve, if (espaco != 0f) espaco.ssp else androidx.compose.ui.unit.TextUnit.Unspecified),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        softWrap = false,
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
        val estreito = maxWidth <= 340.dp
        val baixo = maxHeight < 170.dp
        // Centralizada no espaço do widget (pedido no teste da etapa 1).
        Column(
            Modifier.fillMaxSize().padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            T(hora, if (estreito) 86 else if (baixo) 100 else 112, p.ink, leve = true, espaco = -5f)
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

@Composable
private fun Spotify(c: Contexto) {
    val p = LocalPaleta.current
    val m = c.dados.midia
    // Sem barra de volume: a central já tem botões de volume próprios.
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compacto = maxHeight <= 200.dp
        val largura = maxWidth - 16.dp
        val (titulo, subtitulo) = when {
            !m.liberado -> "Spotify" to "Falta liberar o acesso"
            !m.temSessao -> "Spotify" to "Nada tocando"
            else -> m.titulo.ifEmpty { "Sem título" } to m.artista
        }
        val capa: @Composable () -> Unit = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Capa(if (m.temSessao) m.capa else null, if (compacto) 64.dp else 92.dp)
                Column(Modifier.padding(start = 22.dp)) {
                    T(titulo, if (compacto) 25 else 28, p.ink)
                    if (subtitulo.isNotEmpty()) T(subtitulo, if (compacto) 22 else 24, p.sub)
                }
            }
        }
        val controles: @Composable () -> Unit = {
            if (m.temSessao) {
                Row(
                    // Os botões passam 20 dp além da margem de cada lado, como no protótipo.
                    Modifier.requiredWidth(largura),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BotaoIcone("prev", "Anterior", p.ink) { m.anterior() }
                    BotaoIcone(
                        if (m.tocando) "pause" else "play", if (m.tocando) "Pausar" else "Tocar", p.ink,
                        tamanho = if (compacto) 80.dp else 96.dp, icon = if (compacto) 52.dp else 64.dp,
                    ) { m.tocarPausar() }
                    BotaoIcone("next", "Próxima", p.ink) { m.proxima() }
                }
            } else {
                // Mesma altura dos controles, para o widget não pular quando a música começa.
                Box(Modifier.height(if (compacto) 80.dp else 96.dp), contentAlignment = Alignment.CenterStart) {
                    if (m.liberado) Pilula("Abrir Spotify", c.acoes.abrirSpotify)
                    else Pilula("Liberar acesso", c.acoes.liberarMusica)
                }
            }
        }
        if (compacto) {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) { capa(); controles() }
        } else {
            // Centralizado entre a linha da temperatura (em cima) e os ícones da dock (embaixo).
            // No layout padrão da central (1280 × 720) isso dá ~86 dp acima e ~74 dp abaixo: 7 : 6.
            Column(Modifier.fillMaxSize().padding(horizontal = 28.dp)) {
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
    Column(Modifier.fillMaxSize().padding(horizontal = 28.dp), verticalArrangement = Arrangement.Center) {
        T(v?.toString() ?: "–", 92, if (v != null) p.ink else p.sub, leve = true, espaco = -4f)
        T(if (c.dados.gps.permitido) "km/h" else "sem GPS", 24, p.sub, modifier = Modifier.padding(top = 4.dp))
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
        if (maxWidth >= 380.dp) {
            Row(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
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
        Column(Modifier.fillMaxSize().padding(horizontal = 28.dp), verticalArrangement = Arrangement.Center) {
            T("Sem previsão ainda", 24, p.ink)
            T("Precisa de internet e GPS", 20, p.sub, modifier = Modifier.padding(top = 6.dp))
        }
        return
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 28.dp), verticalArrangement = Arrangement.Center) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            for (d in tempo.dias) {
                Column {
                    T(d.nome, 24, p.sub)
                    Icone(d.icone, p.sub, 36.dp, Modifier.padding(vertical = 8.dp))
                    T("${d.max}°", 28, p.ink)
                }
            }
        }
        T("Atualizado às ${horaCurta(tempo.hora)}", 16, p.sub, modifier = Modifier.padding(top = 8.dp))
    }
}

// ------------------------------------------------------------------ mapa (exemplo)

private object Desenho {
    private fun p(d: String) = PathParser().parsePathString(d).toPath()
    val agua = p("M-20 210C160 110 260 300 460 215S720 90 900 160")
    val ruas2 = p("M150 330v400M290 320v400M-10 420h460M-10 620h900M590 290l60 440M730 250l60 480M450 370h420")
    val ruas = p("M-20 310C190 220 290 400 480 310S740 190 900 245M430-20v760M-20 520h460")
    val rota = p("M430 500V382q0-40 60-58c90-28 240-120 410-79")
    val seta = p("M430 470l24 54-24-12-24 12z")
}

/**
 * Mapa de exemplo, desenhado. Na etapa 3 este conteúdo é trocado pelo mapa real
 * (ou pelo Maps/Waze, se a central permitir) sem mudar o resto do app.
 */
@Composable
private fun Mapa(c: Contexto) {
    val p = LocalPaleta.current
    val b = c.bordas
    val nav = c.acoes.navegador()
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()) {
        // Mapa estreito: os botões Maps/Waze descem para não encostar na instrução.
        val estreito = maxWidth < 640.dp
        val fadeEsq = if (estreito) 96.dp else 150.dp
        Canvas(Modifier.fillMaxSize()) {
            // Viewport 860 × 720 cobrindo a área toda (como "slice"), centralizado.
            val k = maxOf(size.width / 860f, size.height / 720f)
            translate((size.width - 860f * k) / 2f, (size.height - 720f * k) / 2f) {
                scale(k, k, pivot = Offset.Zero) {
                    drawRect(p.terra, Offset(-2000f, -2000f), androidx.compose.ui.geometry.Size(5000f, 5000f))
                    drawPath(Desenho.agua, p.agua, style = Stroke(64f))
                    drawPath(Desenho.ruas2, p.via2, style = Stroke(7f))
                    drawPath(Desenho.ruas, p.via, style = Stroke(12f))
                    drawPath(Desenho.rota, p.ac, style = Stroke(9f))
                    drawPath(Desenho.seta, p.ink)
                }
            }
        }
        // Dissolve no fundo: degradê por cima do mapa em cada lado que não encosta na borda da tela.
        // Embaixo ele sempre dissolve (atrás da dock, quando chega lá).
        val transp = p.bg.copy(alpha = 0f)
        if (!b.esq) Box(Modifier.align(Alignment.CenterStart).fillMaxHeight().width(fadeEsq).background(Brush.horizontalGradient(listOf(p.bg, transp))))
        if (!b.dir) Box(Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(110.dp).background(Brush.horizontalGradient(listOf(transp, p.bg))))
        if (!b.topo) Box(Modifier.align(Alignment.TopStart).fillMaxWidth().height(110.dp).background(Brush.verticalGradient(listOf(p.bg, transp))))
        Box(
            Modifier.align(Alignment.BottomStart).fillMaxWidth().height(if (b.baixo) 190.dp else 110.dp)
                .background(Brush.verticalGradient(listOf(transp, p.bg)))
        )
        val esq = if (!b.esq) fadeEsq - 40.dp else 28.dp
        val topo = if (b.topo) 30.dp else 10.dp
        val dir = if (b.dir) 24.dp else 8.dp
        val baixo = if (b.baixo) 116.dp else 30.dp
        Row(Modifier.padding(start = esq, top = topo).height(76.dp), verticalAlignment = Alignment.CenterVertically) {
            Icone("turn", p.ac, 48.dp)
            Spacer(Modifier.width(16.dp))
            T(c.dados.instrucao, 38, p.ink)
        }
        val lugarBotoes = if (estreito) Modifier.align(Alignment.BottomEnd).padding(end = dir, bottom = baixo + 20.dp)
        else Modifier.align(Alignment.TopEnd).padding(end = dir, top = topo)
        Row(lugarBotoes) {
            for ((id, nome) in listOf("maps" to "Maps", "waze" to "Waze")) {
                Box(
                    Modifier.height(76.dp).clip(RoundedCornerShape(38.dp))
                        .clickable { c.acoes.escolherNavegador(id) }.padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center,
                ) { T(nome, 24, if (nav == id) p.ink else p.sub) }
            }
        }
        T("Mapa de exemplo", 13, p.sub, modifier = Modifier.align(Alignment.BottomEnd).padding(end = dir + 20.dp, bottom = baixo))
    }
}
