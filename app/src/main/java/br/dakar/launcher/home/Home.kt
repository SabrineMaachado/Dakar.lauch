package br.dakar.launcher.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import br.dakar.launcher.grade.Pos
import br.dakar.launcher.ui.Icone
import br.dakar.launcher.ui.FundoDakar
import br.dakar.launcher.ui.LocalPaleta
import br.dakar.launcher.ui.ssp
import br.dakar.launcher.ui.texto
import br.dakar.launcher.widgets.Acoes
import br.dakar.launcher.widgets.BotaoApp
import br.dakar.launcher.widgets.BotaoIcone
import br.dakar.launcher.widgets.Bordas
import br.dakar.launcher.widgets.Contexto
import br.dakar.launcher.widgets.Widgets
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt

/** Retângulo em dp. */
data class Ret(val x: Dp, val y: Dp, val w: Dp, val h: Dp)

/**
 * Geometria da grade: 12 colunas × 6 linhas acima da dock, adaptada ao tamanho da tela.
 * Em 1280 × 720 dá células de 104 × 98 dp, como no protótipo.
 */
class Geo(val largura: Dp, val altura: Dp) {
    val esq = 24.dp
    val topo = 36.dp
    val dock = 96.dp
    val col = (largura - esq - 8.dp) / 12
    val lin = (altura - topo - dock) / 6
    val vao = 16.dp

    /** Retângulo da célula na grade, sem extensão até as bordas. */
    fun grade(p: Pos) = Ret(esq + col * p.x, topo + lin * p.y, col * p.w - vao, lin * p.h - vao)

    fun ret(p: Pos): Ret {
        var (x, y, w, h) = grade(p)
        // O mapa vai até as bordas da tela que ele toca.
        if (p.tipo == "mapa") {
            if (p.x == 0) { w += x; x = 0.dp }
            if (p.y == 0) { h += y; y = 0.dp }
            if (p.x + p.w == 12) w = largura - x
            if (p.y + p.h == 6) h = altura - y
        }
        return Ret(x, y, w, h)
    }

    fun bordas(p: Pos) = Bordas(p.x == 0, p.y == 0, p.x + p.w == 12, p.y + p.h == 6)
}

private class Arraste(val id: String, val redim: Boolean, val orig: Pos) {
    var dx by mutableStateOf(0.dp)
    var dy by mutableStateOf(0.dp)
    var candidato by mutableStateOf(orig)
    var resultado by mutableStateOf<List<Pos>?>(null)
}

@Composable
fun Home(tela: Tela, acoes: Acoes, abrir: Abrir) {
    val p = LocalPaleta.current
    var arraste by remember { mutableStateOf<Arraste?>(null) }

    // Sai da edição se o carro começar a andar.
    LaunchedEffect(tela.bloqueado) {
        if (tela.bloqueado && tela.editando) {
            tela.sairEdicao()
            tela.avisar("Edição bloqueada com o carro em movimento.")
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(p.bg)) {
        FundoDakar()
        val geo = remember(maxWidth, maxHeight) { Geo(maxWidth, maxHeight) }
        val dens = LocalDensity.current

        // Mapa primeiro (fica atrás), depois os outros.
        val ordem = tela.layout.sortedBy { if (it.tipo == "mapa") 0 else 1 }
        for (pos in ordem) {
            val def = Widgets.de(pos.tipo) ?: continue
            key(pos.id) {
                val a = arraste?.takeIf { it.id == pos.id }
                val base = geo.ret(pos)
                val alvo = if (a == null) base else {
                    val m = def.minimo
                    if (a.redim) base.copy(
                        w = maxOf(geo.col * m.w - geo.vao, base.w + a.dx),
                        h = maxOf(geo.lin * m.h - geo.vao, base.h + a.dy),
                    ) else base.copy(x = base.x + a.dx, y = base.y + a.dy)
                }
                val spec = if (a != null) snap<Dp>() else tween(180)
                val x by animateDpAsState(alvo.x, spec, label = "x")
                val y by animateDpAsState(alvo.y, spec, label = "y")
                val w by animateDpAsState(alvo.w, spec, label = "w")
                val h by animateDpAsState(alvo.h, spec, label = "h")

                val posAtual by rememberUpdatedState(pos)
                Box(
                    Modifier
                        .offset(x, y)
                        .size(w, h)
                        .zIndex(if (a != null) 5f else if (pos.tipo == "mapa") 0f else 1f)
                        .alpha(if (a != null) 0.85f else 1f)
                        .semantics { contentDescription = def.nome }
                        .pointerInput(Unit) {
                            // Segurar meio segundo abre a edição (sem disparar o botão que estiver embaixo).
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                if (tela.editando) return@awaitEachGesture
                                val soltou = withTimeoutOrNull(500L) {
                                    var fim = false
                                    while (!fim) {
                                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                                        val c = ev.changes.firstOrNull { it.id == down.id }
                                        fim = c == null || !c.pressed ||
                                            (c.position - down.position).getDistance() > viewConfiguration.touchSlop
                                    }
                                    true
                                }
                                if (soltou == null && tela.entrarEdicao()) {
                                    while (true) {
                                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                                        ev.changes.forEach { it.consume() }
                                        if (ev.changes.none { it.pressed }) break
                                    }
                                }
                            }
                        },
                ) {
                    def.conteudo(Contexto(pos, tela.dados, acoes, geo.bordas(pos)))

                    if (tela.editando) {
                        // No mapa estendido até as bordas, o contorno e os botões seguem a célula da grade.
                        val g = geo.grade(pos)
                        Box(
                            Modifier.padding(
                                start = g.x - base.x, top = g.y - base.y,
                                end = (base.x + base.w) - (g.x + g.w), bottom = (base.y + base.h) - (g.y + g.h),
                            ).fillMaxSize()
                        ) {
                            // Contorno só no modo de edição; captura o toque para arrastar.
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .border(1.5.dp, p.sub, RoundedCornerShape(24.dp))
                                    .pointerInput(pos.id) {
                                        detectDragGestures(
                                            onDragStart = { arraste = Arraste(pos.id, false, posAtual) },
                                            onDrag = { ch, d ->
                                                ch.consume()
                                                arraste?.let { ar ->
                                                    ar.dx += with(dens) { d.x.toDp() }
                                                    ar.dy += with(dens) { d.y.toDp() }
                                                    atualizar(ar, geo, tela)
                                                }
                                            },
                                            onDragEnd = { arraste?.let { soltar(it, tela) }; arraste = null },
                                            onDragCancel = { arraste = null },
                                        )
                                    }
                            )
                            // Remover (canto superior esquerdo).
                            Box(
                                Modifier.size(76.dp).clickable { tela.remover(pos.id) }
                                    .semantics { contentDescription = "Remover ${def.nome}" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(Modifier.size(60.dp).clip(CircleShape).background(Color(0xFFD8392B)), contentAlignment = Alignment.Center) {
                                    Icone("minus", Color.White, 28.dp, traco = 2.6f)
                                }
                            }
                            // Redimensionar (canto inferior direito).
                            Box(
                                Modifier.align(Alignment.BottomEnd).size(76.dp)
                                    .semantics { contentDescription = "Mudar tamanho de ${def.nome}" }
                                    .pointerInput(pos.id) {
                                        detectDragGestures(
                                            onDragStart = { arraste = Arraste(pos.id, true, posAtual) },
                                            onDrag = { ch, d ->
                                                ch.consume()
                                                arraste?.let { ar ->
                                                    ar.dx += with(dens) { d.x.toDp() }
                                                    ar.dy += with(dens) { d.y.toDp() }
                                                    atualizar(ar, geo, tela)
                                                }
                                            },
                                            onDragEnd = { arraste?.let { soltar(it, tela) }; arraste = null },
                                            onDragCancel = { arraste = null },
                                        )
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(Modifier.size(60.dp).clip(CircleShape).background(Color(0xFF3A464E)), contentAlignment = Alignment.Center) {
                                    Icone("size", Color.White, 28.dp, traco = 2.6f)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Prévia de onde o widget vai cair (vermelha se não couber).
        arraste?.let { ar ->
            if (ar.candidato != ar.orig) {
                val r = geo.grade(ar.candidato)
                val ok = ar.resultado != null
                val cor = if (ok) p.ac else Color(0xFFFF4B3A)
                Box(
                    Modifier.offset(r.x, r.y).size(r.w, r.h).zIndex(4f)
                        .drawBehind {
                            val rad = CornerRadius(30.dp.toPx())
                            drawRoundRect(if (ok) p.fill else Color(0x44FF4B3A), cornerRadius = rad)
                            drawRoundRect(
                                cor, cornerRadius = rad,
                                style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))),
                            )
                        }
                )
            }
        }

        // Trips por cima da coluna da esquerda (o mapa continua à vista).
        if (tela.tripAberto && !tela.editando) {
            Box(Modifier.zIndex(5f)) {
                TripPainel(tela, geo.esq + geo.col * 4 - geo.vao / 2, geo.altura, geo.largura)
            }
        }

        // Dock ou barra de edição.
        Box(
            Modifier.align(Alignment.BottomCenter).padding(start = 24.dp, end = 24.dp, bottom = 10.dp)
                .fillMaxWidth().height(88.dp).zIndex(6f),
            contentAlignment = Alignment.Center,
        ) {
            if (tela.editando) BarraEdicao(tela) else Dock(tela, abrir)
        }

        Aviso(tela)

        when (tela.painel) {
            Painel.APPS -> PainelApps(tela, abrir)
            Painel.AJUSTES -> PainelAjustes(tela, abrir)
            Painel.PERMISSOES -> PainelPermissoes(tela)
            Painel.NENHUM -> Unit
        }
    }
}

private fun atualizar(ar: Arraste, geo: Geo, tela: Tela) {
    val o = ar.orig
    val m = Widgets.minimo(o.tipo)
    val dc = (ar.dx / geo.col).roundToInt()
    val dl = (ar.dy / geo.lin).roundToInt()
    val n = if (ar.redim) o.copy(
        w = (o.w + dc).coerceIn(m.w, 12 - o.x),
        h = (o.h + dl).coerceIn(m.h, 6 - o.y),
    ) else o.copy(
        x = (o.x + dc).coerceIn(0, 12 - o.w),
        y = (o.y + dl).coerceIn(0, 6 - o.h),
    )
    if (n != ar.candidato) {
        ar.candidato = n
        ar.resultado = if (n == o) null else tela.grade.encaixar(n, tela.layout)
    }
}

private fun soltar(ar: Arraste, tela: Tela) {
    val r = ar.resultado
    if (ar.candidato != ar.orig) {
        if (r != null) tela.aplicar(r) else tela.avisar("Não cabe aqui. Diminua ou remova outro widget.")
    }
}

// ------------------------------------------------------------------ dock

@Composable
private fun Dock(tela: Tela, abrir: Abrir) {
    val p = LocalPaleta.current
    Row(horizontalArrangement = Arrangement.spacedBy(44.dp), verticalAlignment = Alignment.CenterVertically) {
        BotaoApp(Abrir.SPOTIFY, "music", "Spotify", p.sub) { abrir.spotify() }
        // Trip no lugar do telefone (o telefone continua em Todos os aplicativos).
        Box(Modifier.clip(CircleShape).background(if (tela.tripAberto) p.fill else Color.Transparent)) {
            BotaoIcone("trip", "Trip", if (tela.tripAberto) p.ink else p.sub, icon = 36.dp) { tela.tripAberto = !tela.tripAberto }
            // Pontinho: alguma manutenção perto de vencer (ou vencida).
            if (br.dakar.launcher.dados.Manutencao.algumPerto) {
                Box(Modifier.align(Alignment.TopEnd).padding(top = 14.dp, end = 14.dp).size(10.dp).clip(CircleShape).background(p.ink))
            }
        }
        BotaoIcone("grid", "Todos os aplicativos", p.sub, icon = 36.dp) { tela.painel = Painel.APPS }
        BotaoIcone("edit", "Editar widgets", p.sub, icon = 36.dp) { tela.entrarEdicao() }
        BotaoIcone("gear", "Ajustes", p.sub, icon = 36.dp) { tela.painel = Painel.AJUSTES }
    }
}

@Composable
fun Pilula(texto: String, icone: String? = null, destaque: Boolean = false, onClick: () -> Unit) {
    val p = LocalPaleta.current
    Row(
        Modifier.height(76.dp).clip(RoundedCornerShape(38.dp))
            .background(if (destaque) p.ink else p.fill)
            .clickable(onClick = onClick).padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icone != null) {
            Icone(icone, if (destaque) p.bg else p.ink, 26.dp)
            Spacer(Modifier.width(8.dp))
        }
        BasicText(texto, style = texto(22.ssp, if (destaque) p.bg else p.ink), maxLines = 1, softWrap = false)
    }
}

@Composable
private fun BarraEdicao(tela: Tela) {
    val p = LocalPaleta.current
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (d in tela.faltando()) Pilula(d.nome, "plus") { tela.acrescentar(d.tipo) }
        BotaoIcone("undo", "Desfazer", p.ink, icon = 36.dp) { tela.desfazer() }
        Pilula("Restaurar layout") { tela.restaurar() }
        Pilula("Concluir", destaque = true) { tela.sairEdicao() }
    }
}

// ------------------------------------------------------------------ aviso

@Composable
fun Aviso(tela: Tela) {
    var visivel by remember { mutableStateOf(false) }
    LaunchedEffect(tela.avisoN) {
        if (tela.avisoN == 0) return@LaunchedEffect
        visivel = true
        delay(2600)
        visivel = false
    }
    BoxWithConstraints(Modifier.fillMaxSize().zIndex(9f), contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(visivel, enter = fadeIn(tween(200)), exit = fadeOut(tween(200))) {
            Box(
                Modifier.padding(top = 60.dp).clip(RoundedCornerShape(30.dp)).background(Color(0xFF13212A))
                    .padding(horizontal = 28.dp, vertical = 14.dp)
            ) {
                BasicText(tela.aviso, style = texto(24.ssp, Color.White))
            }
        }
    }
}
