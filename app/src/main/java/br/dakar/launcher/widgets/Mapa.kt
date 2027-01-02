package br.dakar.launcher.widgets

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import br.dakar.launcher.diagnostico.Rede
import br.dakar.launcher.ui.Icone
import br.dakar.launcher.ui.LocalPaleta
import br.dakar.launcher.ui.Paleta
import br.dakar.launcher.ui.ssp
import br.dakar.launcher.ui.texto
import kotlinx.coroutines.delay
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.offline.OfflineManager
import org.maplibre.android.style.layers.BackgroundLayer
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.HillshadeLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.RasterLayer
import org.maplibre.android.style.layers.SymbolLayer
import kotlin.math.roundToInt

/** De onde vem o mapa. Para trocar de serviço, mude só estas linhas. */
object FonteMapa {
    const val ESTILO = "https://tiles.openfreemap.org/styles/liberty"
    const val CREDITO = "OpenFreeMap © OpenMapTiles © OpenStreetMap"
}

private val seta = PathParser().parsePathString("M0 -26l24 54-24-12-24 12z").toPath()

/**
 * Mapa de verdade (MapLibre + OpenFreeMap), com as cores do Dakar: o estilo é baixado e
 * repintado aqui, escondendo o que não ajuda a dirigir (prédios, parques, ícones de lojas).
 * Segue a posição do GPS; arrastar solta o mapa e aparece o botão de centralizar.
 * Tocar num ponto oferece ir até lá com o navegador escolhido (Waze ou Maps).
 */
@Composable
internal fun Mapa(c: Contexto) {
    val p = LocalPaleta.current
    val b = c.bordas
    val ctx = LocalContext.current
    val dens = LocalDensity.current
    val gps = c.dados.gps
    val local = gps.local
    val rumo = gps.rumo

    val mapView = remember { criarMapa(ctx) }
    var mapa by remember { mutableStateOf<MapLibreMap?>(null) }
    var estilo by remember { mutableStateOf<Style?>(null) }
    var semInternet by remember { mutableStateOf(false) }
    var erroMapa by remember { mutableStateOf<String?>(null) }
    var seguir by remember { mutableStateOf(true) }
    var toque by remember { mutableLongStateOf(0L) }
    var destino by remember { mutableStateOf<LatLng?>(null) }
    var pontoPos by remember { mutableStateOf<Offset?>(null) }
    var pontoDest by remember { mutableStateOf<Offset?>(null) }
    var giro by remember { mutableStateOf(0f) }

    fun atualizarPontos() {
        val m = mapa ?: return
        // Seguindo o carro: a seta fica no centro da câmera e o mapa desliza por baixo (sem pular
        // para a posição nova do GPS a cada segundo). Solto (mapa arrastado): a seta vai no GPS.
        val seguindo = seguir && gps.local != null
        val alvo = if (seguindo) m.cameraPosition.target else gps.local?.let { LatLng(it.latitude, it.longitude) }
        pontoPos = alvo?.let { m.projection.toScreenLocation(it).let { pt -> Offset(pt.x, pt.y) } }
        pontoDest = destino?.let { m.projection.toScreenLocation(it).let { pt -> Offset(pt.x, pt.y) } }
        // Seguindo com rumo, o mapa gira para a frente do carro ficar para cima: a seta aponta para cima.
        giro = if (seguindo && gps.rumo != null) 0f else ((gps.rumo ?: 0f) - m.cameraPosition.bearing.toFloat())
    }

    // Ciclo de vida do mapa junto com o da tela.
    val dono = LocalLifecycleOwner.current
    DisposableEffect(dono) {
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        dono.lifecycle.addObserver(obs)
        onDispose {
            dono.lifecycle.removeObserver(obs)
            val st = dono.lifecycle.currentState
            if (st.isAtLeast(Lifecycle.State.RESUMED)) mapView.onPause()
            if (st.isAtLeast(Lifecycle.State.STARTED)) mapView.onStop()
            mapView.onDestroy()
        }
    }

    DisposableEffect(mapView) {
        mapView.getMapAsync { m ->
            m.uiSettings.apply {
                isAttributionEnabled = false
                isLogoEnabled = false
                isCompassEnabled = false
                isTiltGesturesEnabled = false
            }
            val inicio = gps.local?.let { LatLng(it.latitude, it.longitude) }
                ?: gps.posicao()?.let { LatLng(it.first, it.second) }
            m.cameraPosition = CameraPosition.Builder()
                .target(inicio ?: LatLng(-15.8, -47.9)).zoom(if (inicio != null) 15.0 else 3.5).build()
            m.addOnCameraMoveStartedListener { motivo ->
                if (motivo == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) {
                    seguir = false
                    toque = System.currentTimeMillis()
                }
            }
            m.addOnCameraMoveListener { atualizarPontos() }
            m.addOnCameraIdleListener { atualizarPontos() }
            m.addOnMapClickListener { ll ->
                if (!c.acoes.editando()) {
                    destino = ll
                    seguir = false
                    atualizarPontos()
                }
                true
            }
            mapView.addOnDidFailLoadingMapListener { msg ->
                erroMapa = Rede.motivoTexto(msg ?: "")
                Rede.erroMapa = erroMapa
                // Sem internet (e sem o estilo guardado): fundo liso na cor do tema; tenta de novo depois.
                semInternet = true
                estilo = null
            }
            carregar(m) { estilo = it; semInternet = false; erroMapa = null; Rede.erroMapa = null }
            mapa = m
        }
        onDispose { }
    }

    // Sem internet: tenta baixar o mapa de novo a cada 30 s.
    LaunchedEffect(semInternet, mapa, p) {
        val m = mapa ?: return@LaunchedEffect
        if (semInternet) m.setStyle(Style.Builder().fromJson(estiloVazio(p))) { }
        while (semInternet) {
            delay(30_000)
            carregar(m) { estilo = it; semInternet = false }
        }
    }

    // Cores do tema (e de novo quando o tema muda).
    LaunchedEffect(estilo, p) { estilo?.let { repintar(it, p) } }

    // Volta a seguir sozinho 20 s depois do último toque (se não houver destino escolhido).
    LaunchedEffect(seguir, toque, destino) {
        if (!seguir && destino == null) {
            delay(20_000)
            seguir = true
        }
    }

    // Segue a posição do GPS.
    // O mapa gira para a frente do carro ficar para cima (parado, mantém o último rumo).
    // Zoom pela velocidade: até 30 km/h, mais perto (para ver as ruas); acima, como antes.
    // Troca só ao passar de 35 ou descer de 25, para não ficar indo e voltando perto dos 30.
    var perto by remember { mutableStateOf(true) }
    LaunchedEffect(mapa, local, rumo, seguir) {
        val m = mapa ?: return@LaunchedEffect
        val kmh = gps.velocidade ?: 0
        if (perto && kmh > 35) perto = false else if (!perto && kmh < 25) perto = true
        val zoomAlvo = if (perto) ZOOM_PERTO else ZOOM_LONGE
        atualizarPontos()
        if (!seguir || local == null) return@LaunchedEffect
        // Só mexe a câmera se o carro andou ou virou (mais de 3°). Parado, o mapa
        // fica quieto e não redesenha à toa (economiza processador; o GPS manda posição todo segundo).
        val alvo = m.cameraPosition.target
        // Andando (4 km/h ou mais): segue a cada 1,5 m. Parado, só se o ponto fugir mais de 20 m
        // (o tremido do GPS não move o mapa).
        val dist = if (alvo == null) Double.MAX_VALUE else alvo.distanceTo(LatLng(local.latitude, local.longitude))
        val andou = dist > (if ((gps.velocidade ?: 0) >= 4) 1.5 else 20.0)
        val virou = rumo != null && kotlin.math.abs(((rumo - m.cameraPosition.bearing.toFloat() + 540f) % 360f) - 180f) > 3f
        val zoomMudou = kotlin.math.abs(m.cameraPosition.zoom - zoomAlvo) > 0.2
        if (!andou && !virou && !zoomMudou) return@LaunchedEffect
        val cam = CameraPosition.Builder()
            .target(LatLng(local.latitude, local.longitude))
            .zoom(zoomAlvo)
            .bearing(rumo?.toDouble() ?: m.cameraPosition.bearing)
            .build()
        // Velocidade constante e um pouco mais longa que o intervalo do GPS (1 s): cada trecho emenda
        // no próximo, sem acelerar e frear a cada segundo.
        m.easeCamera(CameraUpdateFactory.newCameraPosition(cam), 1100, false)
    }

    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()) {
        // Mapa estreito: os botões Maps/Waze descem para não encostar no aviso.
        val estreito = maxWidth < 640.dp
        val fadeEsq = if (estreito) 96.dp else 150.dp
        val esq = if (!b.esq) fadeEsq - 40.dp else 28.dp
        val topo = if (b.topo) 30.dp else 10.dp
        val dir = if (b.dir) 24.dp else 8.dp
        val baixo = if (b.baixo) 116.dp else 30.dp

        // A posição fica no meio da parte visível, um pouco abaixo do centro (como num navegador).
        LaunchedEffect(mapa, maxWidth, maxHeight, b) {
            val m = mapa ?: return@LaunchedEffect
            with(dens) {
                m.setPadding(
                    (if (!b.esq) fadeEsq else 0.dp).roundToPx(), (maxHeight * 0.4f).roundToPx(),
                    0, baixo.roundToPx(),
                )
            }
        }

        // O mapa não tem cor de fundo própria: as ruas ficam sobre o degradê da tela e se
        // dissolvem nele em cada lado que não encosta na borda (e sempre embaixo, atrás da dock).
        val fadeBaixo = if (b.baixo) 190.dp else 110.dp
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    val preto = Color.Black
                    val nada = Color.Transparent
                    if (!b.esq) drawRect(Brush.horizontalGradient(listOf(nada, preto), endX = fadeEsq.toPx()), blendMode = BlendMode.DstIn)
                    if (!b.dir) drawRect(Brush.horizontalGradient(listOf(preto, nada), startX = size.width - 110.dp.toPx(), endX = size.width), blendMode = BlendMode.DstIn)
                    if (!b.topo) drawRect(Brush.verticalGradient(listOf(nada, preto), endY = 110.dp.toPx()), blendMode = BlendMode.DstIn)
                    drawRect(Brush.verticalGradient(listOf(preto, nada), startY = size.height - fadeBaixo.toPx(), endY = size.height), blendMode = BlendMode.DstIn)
                },
        )

        // Posição do carro: seta na cor do texto, apontando para onde o carro vai.
        pontoPos?.let { pt ->
            Canvas(Modifier.fillMaxSize()) {
                translate(pt.x, pt.y) {
                    rotate(giro, Offset.Zero) {
                        // Seta do carro pequena (pedido no carro): ~30 dp de altura.
                        scale(density * 0.55f, density * 0.55f, Offset.Zero) {
                            drawPath(seta, p.bg, style = Stroke(10f))
                            drawPath(seta, p.ink)
                        }
                    }
                }
            }
        }
        // Destino escolhido: um anel.
        pontoDest?.let { pt ->
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(p.bg, 16.dp.toPx(), pt)
                drawCircle(p.ink, 13.dp.toPx(), pt, style = Stroke(4.dp.toPx()))
                drawCircle(p.ink, 4.dp.toPx(), pt)
            }
        }

        if (semInternet) {
            Column(Modifier.padding(start = esq, top = topo + 20.dp, end = 220.dp)) {
                BasicText("Mapa sem internet", style = texto(24.ssp, p.sub))
                erroMapa?.let {
                    BasicText("Motivo: $it", Modifier.padding(top = 6.dp), style = texto(18.ssp, p.sub), maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        val nav = c.acoes.navegador()
        val lugarBotoes = if (estreito) Modifier.align(Alignment.BottomEnd).padding(end = dir, bottom = baixo + 20.dp)
        else Modifier.align(Alignment.TopEnd).padding(end = dir, top = topo)
        Row(lugarBotoes) {
            for ((id, nome) in listOf("maps" to "Maps", "waze" to "Waze")) {
                Box(
                    Modifier.height(76.dp).clip(RoundedCornerShape(38.dp))
                        .clickable { c.acoes.escolherNavegador(id) }.padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center,
                ) { BasicText(nome, style = texto(24.ssp, if (nav == id) p.ink else p.sub)) }
            }
        }

        // Destino: ir até lá, ou descartar.
        val d = destino
        if (d != null) {
            Row(
                Modifier.align(Alignment.BottomStart).padding(start = esq, bottom = baixo + 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.height(76.dp).clip(RoundedCornerShape(38.dp)).background(p.ink)
                        .clickable { c.acoes.irPara(d.latitude, d.longitude); destino = null; seguir = true }
                        .padding(horizontal = 28.dp),
                    contentAlignment = Alignment.Center,
                ) { BasicText("Ir com " + if (nav == "waze") "Waze" else "Maps", style = texto(24.ssp, p.bg)) }
                Spacer(Modifier.width(8.dp))
                Box(Modifier.clip(RoundedCornerShape(38.dp)).background(p.bg.copy(alpha = 0.75f))) {
                    BotaoIcone("close", "Descartar destino", p.ink, icon = 32.dp) { destino = null; seguir = true }
                }
            }
        } else if (!seguir && local != null) {
            Box(
                Modifier.align(Alignment.BottomStart).padding(start = esq - 20.dp, bottom = baixo + 10.dp)
                    .clip(RoundedCornerShape(38.dp)).background(p.bg.copy(alpha = 0.75f)),
            ) {
                BotaoIcone("locate", "Centralizar no carro", p.ink, icon = 36.dp) { seguir = true }
            }
        }

        BasicText(
            FonteMapa.CREDITO, Modifier.align(Alignment.BottomEnd).padding(end = dir + 20.dp, bottom = baixo),
            style = texto(13.ssp, p.sub), maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun carregar(m: MapLibreMap, pronto: (Style) -> Unit) {
    m.setStyle(Style.Builder().fromUri(FonteMapa.ESTILO)) { pronto(it) }
}

/** Sem internet: mapa vazio e transparente (aparece só o degradê da tela). */
@Suppress("UNUSED_PARAMETER")
private fun estiloVazio(p: Paleta) =
    """{"version":8,"sources":{},"layers":[{"id":"fundo","type":"background","paint":{"background-opacity":0}}]}"""

private var cacheAjustado = false

private fun criarMapa(ctx: Context): MapView {
    MapLibre.getInstance(ctx)
    // Não depende da detecção de rede do MapLibre (em algumas centrais ela diz "sem conexão"
    // mesmo com internet, e aí o mapa nem tenta baixar): tenta sempre.
    MapLibre.setConnected(true)
    if (!cacheAjustado) {
        cacheAjustado = true
        // Guarda até 200 MB do mapa já visto: as ruas de sempre aparecem mesmo sem internet.
        OfflineManager.getInstance(ctx).setMaximumAmbientCacheSize(
            200L * 1024 * 1024,
            object : OfflineManager.FileSourceCallback {
                override fun onSuccess() = Unit
                override fun onError(message: String) = Unit
            },
        )
    }
    // TextureView: o mapa se move e muda de tamanho junto com o resto da tela no modo de edição.
    // Escala 1,3: nomes de ruas e linhas maiores, para ler de relance na tela de 160 dpi da central.
    val escala = ctx.resources.displayMetrics.density * 1.3f
    // Superfície transparente: onde não há rua nem água aparece o degradê da tela inicial.
    val opcoes = MapLibreMapOptions.createFromAttributes(ctx).textureMode(true).translucentTextureSurface(true)
        .foregroundLoadColor(android.graphics.Color.TRANSPARENT).pixelRatio(escala)
    return MapView(ctx, opcoes).apply { onCreate(null) }
}

private val principais = Regex("motorway|trunk|primary|secondary")
private val escondidas = Regex("rail|path|pedestrian|track|ferry|aerialway|cable|shield|oneway")

/**
 * Repinta o estilo baixado com as cores do Dakar e esconde o que não ajuda a dirigir.
 * Funciona por tipo de camada e pela camada de dados (OpenMapTiles), sem depender do nome exato
 * de cada camada do estilo; se o estilo mudar, o pior caso é alguma camada ficar na cor original.
 */
private const val ZOOM_PERTO = 17.0
private const val ZOOM_LONGE = 16.0

/** Camadas de nome de rua já reduzidas em cada estilo (o repintar roda de novo ao trocar o tema). */
private val reduzidas = java.util.WeakHashMap<Style, MutableSet<String>>()

private fun repintar(s: Style, p: Paleta) {
    val terra = p.terra.toArgb()
    val agua = p.agua.toArgb()
    val via = p.via.toArgb()
    val via2 = p.via2.toArgb()
    val oculto = PropertyFactory.visibility(Property.NONE)
    for (l in s.layers) {
        try {
            when (l) {
                is BackgroundLayer -> l.setProperties(PropertyFactory.backgroundColor(terra), PropertyFactory.backgroundOpacity(0f))
                is FillLayer -> when (l.sourceLayer) {
                    "water" -> l.setProperties(PropertyFactory.fillColor(agua), PropertyFactory.fillOutlineColor(agua))
                    else -> l.setProperties(oculto)
                }
                is LineLayer -> when {
                    l.sourceLayer == "waterway" -> l.setProperties(oculto)
                    l.sourceLayer != "transportation" -> l.setProperties(oculto)
                    escondidas.containsMatchIn(l.id) || l.id.contains("casing") -> l.setProperties(oculto)
                    else -> l.setProperties(PropertyFactory.lineColor(if (principais.containsMatchIn(l.id)) via else via2))
                }
                is SymbolLayer -> when {
                    l.sourceLayer in setOf("poi", "aerodrome_label", "mountain_peak", "housenumber", "water_name", "waterway") -> l.setProperties(oculto)
                    escondidas.containsMatchIn(l.id) -> l.setProperties(oculto)
                    else -> {
                        // Nomes de rua 20% menores (não cobrem tanto o traço da rua).
                        val feitas = reduzidas.getOrPut(s) { mutableSetOf() }
                        if (l.sourceLayer == "transportation_name" && feitas.add(l.id)) {
                            val t = l.textSize
                            val e = t.expression
                            if (e != null) l.setProperties(PropertyFactory.textSize(org.maplibre.android.style.expressions.Expression.product(org.maplibre.android.style.expressions.Expression.literal(0.8f), e)))
                            else t.value?.let { l.setProperties(PropertyFactory.textSize(it * 0.8f)) }
                        }
                        l.setProperties(
                        PropertyFactory.textColor(p.sub.toArgb()),
                        PropertyFactory.textHaloColor(p.bg.toArgb()),
                        PropertyFactory.textHaloWidth(1.5f),
                        PropertyFactory.iconOpacity(0f),
                    )
                    }
                }
                is FillExtrusionLayer, is HillshadeLayer, is RasterLayer -> l.setProperties(oculto)
                else -> Unit
            }
        } catch (_: Exception) {
            // Camada com propriedade diferente do esperado: fica como veio.
        }
    }
}
