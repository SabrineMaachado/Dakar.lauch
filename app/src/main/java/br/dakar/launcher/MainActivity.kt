package br.dakar.launcher

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import br.dakar.launcher.dados.Notificacoes
import kotlinx.coroutines.delay
import androidx.compose.runtime.remember
import br.dakar.launcher.home.Abrir
import br.dakar.launcher.home.Home
import br.dakar.launcher.home.Painel
import br.dakar.launcher.home.Tela
import br.dakar.launcher.sistema.Aberturas
import br.dakar.launcher.sistema.Launchers
import br.dakar.launcher.ui.LocalPaleta
import br.dakar.launcher.ui.paleta
import br.dakar.launcher.widgets.Acoes

/** A tela inicial. */
class MainActivity : ComponentActivity() {

    private lateinit var tela: Tela

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Launchers.rememberOriginal(this)
        Aberturas.log(this, intent)
        tela = Tela(applicationContext)
        val abrir = Abrir(this, tela)
        val acoes = Acoes(
            abrirMaps = abrir::maps,
            abrirWaze = abrir::waze,
            casa = { abrir.favoritoWaze("home", "casa") },
            trabalho = { abrir.favoritoWaze("work", "o trabalho") },
            navegador = { tela.navegador },
            escolherNavegador = { tela.mudarNavegador(it); abrir.navegador(it) },
            abrirSpotify = abrir::spotify,
            liberarMusica = { tela.painel = Painel.PERMISSOES },
            irPara = { lat, lon -> abrir.irPara(lat, lon, tela.navegador) },
            editando = { tela.editando },
        )
        Notificacoes.aoConectar = { runOnUiThread { tela.dados.midia.atualizar() } }
        setContent {
            val p = remember(tela.escuro, tela.tom) { paleta(tela.escuro, tela.tom) }
            // Clima: confere a cada minuto se já passou meia hora (só com a tela visível).
            LaunchedEffect(Unit) {
                while (true) {
                    val pos = tela.dados.gps.posicao()
                    if (pos != null && lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                        tela.dados.clima.talvezAtualizar(pos.first, pos.second)
                    }
                    delay(60_000)
                }
            }
            CompositionLocalProvider(LocalPaleta provides p) {
                // Voltar fecha o painel ou a edição; na tela inicial não faz nada.
                BackHandler {
                    when {
                        tela.painel != Painel.NENHUM -> tela.painel = Painel.NENHUM
                        tela.editando -> tela.sairEdicao()
                    }
                }
                Home(tela, acoes, abrir)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        tela.dados.midia.atualizar()
        tela.dados.gps.iniciar()
    }

    override fun onStop() {
        super.onStop()
        tela.dados.gps.parar()
        tela.dados.midia.parar()
    }

    override fun onDestroy() {
        super.onDestroy()
        Notificacoes.aoConectar = null
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        Aberturas.log(this, intent)
        // Botão Início: volta à tela limpa.
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            tela.painel = Painel.NENHUM
            tela.sairEdicao()
        }
    }
}
