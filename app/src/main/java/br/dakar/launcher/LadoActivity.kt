package br.dakar.launcher

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import br.dakar.launcher.home.Pilula
import br.dakar.launcher.home.TripPainel
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import br.dakar.launcher.dados.Notificacoes
import br.dakar.launcher.grade.Pos
import br.dakar.launcher.home.Abrir
import br.dakar.launcher.home.Aviso
import br.dakar.launcher.home.Painel
import br.dakar.launcher.home.PainelApps
import br.dakar.launcher.home.Tela
import br.dakar.launcher.sistema.Dividir
import br.dakar.launcher.ui.FundoDakar
import br.dakar.launcher.ui.LocalPaleta
import br.dakar.launcher.ui.paleta
import br.dakar.launcher.widgets.Acoes
import br.dakar.launcher.widgets.BotaoIcone
import br.dakar.launcher.widgets.Bordas
import br.dakar.launcher.widgets.Contexto
import br.dakar.launcher.widgets.Widgets
import kotlinx.coroutines.delay

/**
 * Painel do modo "navegação ao lado": fica à esquerda com a hora, o clima e a música, enquanto o
 * Waze ou o Maps ocupa a direita (no lugar do mapa). É uma tela comum, não a tela inicial: assim o
 * Android não encolhe o navegador (ver [Dividir]). O botão Início do carro volta para cá.
 */
class LadoActivity : ComponentActivity() {

    private lateinit var tela: Tela

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        barrasEscuras()
        tela = Tela(applicationContext)
        tela.painel = Painel.NENHUM
        val abrir = Abrir(this, tela).apply { abrirAEsquerda = true }
        abrir.aoPedirAEsquerda = { pedido -> conferirEsquerda(abrir, pedido) }
        val acoes = Acoes(
            abrirMaps = abrir::maps,
            abrirWaze = abrir::waze,
            casa = { abrir.favoritoWaze("home", "casa") },
            trabalho = { abrir.favoritoWaze("work", "o trabalho") },
            navegador = { tela.navegador },
            escolherNavegador = { tela.mudarNavegador(it); abrir.navegador(it) },
            abrirSpotify = abrir::spotify,
            liberarMusica = { telaInicial() },
            irPara = { lat, lon -> abrir.irPara(lat, lon, tela.navegador) },
            editando = { false },
        )
        setContent {
            val p = remember(tela.escuro, tela.tom) { paleta(tela.escuro, tela.tom) }
            LaunchedEffect(Unit) {
                while (true) {
                    val pos = tela.dados.gps.posicao()
                    if (pos == null) {
                        if (tela.dados.clima.tempo == null) tela.dados.clima.erro = "esperando a primeira posição do GPS"
                    } else if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                        tela.dados.clima.talvezAtualizar(pos.first, pos.second)
                    }
                    delay(60_000)
                }
            }
            CompositionLocalProvider(LocalPaleta provides p) {
                // Voltar não sai daqui: atrás está a tela inicial, que traria o painel de volta.
                BackHandler { if (tela.painel != Painel.NENHUM) tela.painel = Painel.NENHUM }
                Conteudo(acoes, abrir)
                if (tela.painel == Painel.APPS) PainelApps(tela, abrir)
                Aviso(tela)
            }
        }
    }

    /** O app pedido foi para a direita, por cima do mapa (o Spotify aberto antes, por exemplo). */
    private var appADireita by mutableStateOf(false)

    @Composable
    private fun Conteudo(acoes: Acoes, abrir: Abrir) {
        val p = LocalPaleta.current
        FundoDakar()
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val largura = maxWidth
            val altura = maxHeight
            // Os mesmos widgets da coluna da esquerda da tela inicial, nas mesmas linhas da grade.
            val esquerda = tela.layout.filter { it.tipo != "mapa" && it.x + it.w <= 4 }
                .ifEmpty { listOf(Pos("hora", "hora", 0, 0, 4, 2), Pos("spotify", "spotify", 0, 2, 4, 4)) }
            val topo = 36.dp
            val dock = 96.dp
            val lin = (altura - topo - dock) / 6
            val col = minOf((largura - 32.dp) / 4, 150.dp)
            val inicioX = (largura - col * 4) / 2
            val bordas = Bordas(esq = true, topo = true, dir = false, baixo = true)
            for (pos in esquerda) {
                val def = Widgets.de(pos.tipo) ?: continue
                Box(
                    Modifier.offset(inicioX + col * pos.x, topo + lin * pos.y)
                        .size(col * pos.w - 16.dp, lin * pos.h - 16.dp),
                ) { def.conteudo(Contexto(pos, tela.dados, acoes, bordas)) }
            }

            if (tela.tripAberto) {
                Box(Modifier.zIndex(5f)) { TripPainel(tela, largura, altura, largura) }
            }

            // Todos os botões (um pouco menores para caber na metade da tela).
            Row(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(dock).zIndex(6f),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BotaoIcone("home", "Tela inicial", p.sub, tamanho = 68.dp, icon = 32.dp) { telaInicial() }
                br.dakar.launcher.widgets.BotaoApp(Abrir.SPOTIFY, "music", "Spotify", p.sub, tamanho = 68.dp, icon = 32.dp) { abrir.spotify() }
                Box(Modifier.clip(CircleShape).background(if (tela.tripAberto) p.fill else Color.Transparent)) {
                    BotaoIcone("trip", "Trip", if (tela.tripAberto) p.ink else p.sub, tamanho = 68.dp, icon = 32.dp) { tela.tripAberto = !tela.tripAberto }
                    if (br.dakar.launcher.dados.Manutencao.algumPerto) {
                        Box(Modifier.align(Alignment.TopEnd).padding(top = 12.dp, end = 12.dp).size(10.dp).clip(CircleShape).background(p.ink))
                    }
                }
                BotaoIcone("grid", "Todos os aplicativos", p.sub, tamanho = 68.dp, icon = 32.dp) { tela.painel = Painel.APPS }
                // Editar e Ajustes precisam da tela inteira: voltam à tela inicial já abrindo cada um.
                BotaoIcone("edit", "Editar widgets", p.sub, tamanho = 68.dp, icon = 32.dp) { telaInicial(MainActivity.ACAO_EDITAR) }
                BotaoIcone("gear", "Ajustes", p.sub, tamanho = 68.dp, icon = 32.dp) { telaInicial(MainActivity.ACAO_AJUSTES) }
            }

            // O app foi para a direita: o mapa volta com este botão (ou com o Início).
            if (appADireita) {
                Box(Modifier.align(Alignment.TopCenter).padding(top = 30.dp).zIndex(7f)) {
                    Pilula("Voltar ao mapa", "map", destaque = true) { abrir.mapaDeVolta(); appADireita = false }
                }
            }
        }
    }

    private val espera = android.os.Handler(android.os.Looper.getMainLooper())

    /**
     * Confere se o app pedido cobriu o painel (apareceu à esquerda). Se em 4 s o painel ainda está
     * à vista, o app foi para a direita, por cima do mapa: mostra o botão "Voltar ao mapa".
     */
    private fun conferirEsquerda(abrir: Abrir, @Suppress("UNUSED_PARAMETER") pedido: Intent) {
        espera.removeCallbacksAndMessages(null)
        espera.postDelayed({
            if (!lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return@postDelayed
            // Não traz o mapa de volta sozinho: dá tempo de usar o app (escolher a playlist).
            // O mapa volta pelo botão "Voltar ao mapa" (pedido no carro) ou com o Início.
            Dividir.anotar("app abriu à direita: botão Voltar ao mapa")
            appADireita = true
        }, 4000)
    }

    /**
     * Na tela dividida a central mostra os botões do sistema (voltar, início, recentes) em cima
     * do painel. Pede ao Android para desenhá-los todos escuros.
     */
    @Suppress("DEPRECATION")
    private fun barrasEscuras() {
        try {
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
            window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS or android.view.WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION)
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            window.decorView.systemUiVisibility = window.decorView.systemUiVisibility or
                android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        } catch (_: Throwable) {
        }
    }

    /** Sai da tela dividida e mostra a tela inicial completa (até o próximo início do app). */
    private fun telaInicial(acao: String? = null) {
        Dividir.pausado = true
        // Desfaz a divisão por completo (mesmo com apps de outros do lado esquerdo) e abre a tela
        // inicial; depois fecha a tarefa do painel (com os apps que abriram dentro dela).
        br.dakar.launcher.sistema.SairDaDivisao.abrir(applicationContext, acao)
        finishAndRemoveTask()
    }

    override fun onStart() {
        super.onStart()
        Notificacoes.aoConectar = { runOnUiThread { tela.dados.midia.atualizar() } }
        tela.dados.midia.atualizar()
        tela.dados.gps.iniciar()
    }

    override fun onResume() {
        super.onResume()
        // A central não dividiu a tela (abriu este painel em tela cheia): desiste e volta à tela inicial.
        if (!isInMultiWindowMode) {
            Dividir.anotar("painel abriu fora da divisão: volta à tela inicial")
            Dividir.mensagem = "A central não abriu a tela dividida."
            telaInicial()
        }
    }

    override fun onStop() {
        super.onStop()
        appADireita = false
        tela.dados.gps.parar()
        tela.dados.midia.parar()
    }
}
