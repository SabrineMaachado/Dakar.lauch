package br.dakar.launcher

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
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
import br.dakar.launcher.sistema.Dividir
import br.dakar.launcher.sistema.Launchers
import br.dakar.launcher.ui.LocalPaleta
import br.dakar.launcher.ui.paleta
import br.dakar.launcher.widgets.Acoes

/** A tela inicial. */
class MainActivity : ComponentActivity() {

    private lateinit var tela: Tela
    private lateinit var abrir: Abrir
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Launchers.rememberOriginal(this)
        Aberturas.log(this, intent)
        tela = Tela(applicationContext)
        abrir = Abrir(this, tela)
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
        abrir.iniciarLado = { depois -> iniciarLado(depois) }
        acaoPedida(intent)
        setContent {
            val p = remember(tela.escuro, tela.tom) { paleta(tela.escuro, tela.tom) }
            // Clima: confere a cada minuto se já passou meia hora (só com a tela visível).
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
            // Modo "ao lado" ligado agora nos Ajustes.
            LaunchedEffect(tela.pedidoDividir) { if (tela.pedidoDividir > 0) talvezDividir() }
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
        Notificacoes.aoConectar = { runOnUiThread { tela.dados.midia.atualizar() } }
        tela.dados.midia.atualizar()
        // Trips: volta a contar os que estavam ligados (ao ligar a central, por exemplo).
        br.dakar.launcher.dados.Trips.carregar(applicationContext)
        br.dakar.launcher.dados.Manutencao.carregar(applicationContext)
        br.dakar.launcher.dados.TripServico.atualizar(applicationContext)
        avisoManutencao()
        tela.dados.gps.iniciar()
    }

    /** Manutenção vencida: um aviso rápido, no máximo uma vez por dia. */
    private fun avisoManutencao() {
        val avisos = br.dakar.launcher.dados.Manutencao.avisos()
        if (avisos.isEmpty()) return
        val prefs = getSharedPreferences(br.dakar.launcher.sistema.Prefs.ARQUIVO, MODE_PRIVATE)
        val hoje = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(java.util.Date())
        if (prefs.getString("manut_avisado", "") == hoje) return
        prefs.edit().putString("manut_avisado", hoje).apply()
        handler.postDelayed({ tela.avisar(avisos.joinToString("  ·  ")) }, 3000)
    }

    override fun onResume() {
        super.onResume()
        Dividir.mensagem?.let { tela.avisar(it); Dividir.mensagem = null }
        talvezDividir()
    }

    /**
     * Modo "navegação ao lado": o painel do Dakar ([LadoActivity]) na metade esquerda e o Waze
     * ou o Maps na direita, no lugar do mapa. Os botões Waze/Maps sempre abrem assim; com a opção
     * dos Ajustes, também ao ligar a central e a cada toque no Início.
     */
    private fun talvezDividir() {
        if (isInMultiWindowMode) {
            // Já dividida e a tela inicial apareceu do lado direito. Põe o navegador de volta;
            // se não der, desfaz a divisão.
            Dividir.anotar("tela inicial apareceu ao lado do painel")
            val nav = if (Dividir.pausado) null else abrir.intentNavegador()
            when {
                // Acabou de abrir o painel: quem põe o navegador à direita é o iniciarLado.
                SystemClock.elapsedRealtime() - inicioLado < 5000 -> Unit
                nav == null -> fecharPainel()
                // O app acabou de ser pedido ali (pode estar abrindo, ou ter fechado sozinho): não pede
                // de novo, para não abrir sem parar. A conferência de 10 s decide se desiste.
                SystemClock.elapsedRealtime() - ultimoAoLado < 10_000 -> Unit
                else -> {
                    // Um app aberto pelo painel pode estar do lado esquerdo: traz o painel de volta.
                    try {
                        startActivity(Intent(this, LadoActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), Dividir.principal())
                    } catch (_: Exception) {
                    }
                    handler.postDelayed({ abrirAoLado(nav) }, 300)
                }
            }
            return
        }
        if (Dividir.pausado || tela.editando || tela.painel != Painel.NENHUM) return
        // Abrir sozinho ao ligar a central (e a cada Início) só com a opção dos Ajustes.
        if (!tela.dividir) return
        if (Dividir.tentouHaPouco()) {
            // Pediu há pouco e a tela não dividiu: a central não aceita. Não insiste.
            Dividir.pausado = true
            tela.avisar("A central não abriu a tela dividida.")
            return
        }
        val nav = abrir.intentNavegador()
        if (nav == null || !iniciarLado(nav)) Dividir.pausado = true
    }

    private fun isResumed() = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)

    private var verificacao: Runnable? = null
    private var ultimoAoLado = 0L
    private var inicioLado = 0L

    /**
     * Põe [i] (o navegador ou uma rota) explicitamente do lado direito da divisão. Alguns apps,
     * como o Maps, às vezes não aparecem ali; se em 10 segundos a tela inicial ainda estiver à
     * vista ao lado do painel, desfaz a divisão e abre o app em tela cheia.
     */
    private fun abrirAoLado(i: Intent) {
        val nome = nomeDe(i)
        ultimoAoLado = SystemClock.elapsedRealtime()
        val ok = try {
            startActivity(i, Dividir.secundaria())
            true
        } catch (_: Exception) {
            Launchers.open(this, i)
        }
        Dividir.anotar(if (ok) "pediu $nome à direita" else "não conseguiu abrir $nome")
        verificacao?.let { handler.removeCallbacks(it) }
        val r = Runnable {
            if (isResumed() && isInMultiWindowMode) desistirDoLado(i) else Dividir.anotar("$nome está à direita")
        }
        verificacao = r
        handler.postDelayed(r, 10_000)
    }

    /** O app não ficou do lado direito: desfaz a divisão e abre em tela cheia, uma vez só. */
    private fun desistirDoLado(i: Intent) {
        verificacao?.let { handler.removeCallbacks(it) }
        verificacao = null
        Dividir.anotar("${nomeDe(i)} não ficou à direita: tela cheia")
        Dividir.pausado = true
        fecharPainel()
        tela.avisar("Este app não abriu ao lado; abrindo em tela cheia.")
        // Desfaz a divisão por completo e abre o app em tela cheia.
        br.dakar.launcher.sistema.SairDaDivisao.abrir(this, depois = Intent(i))
    }

    private fun nomeDe(i: Intent) = i.component?.packageName ?: i.`package` ?: "app"

    /** Desfaz a tela dividida: fecha a tarefa do painel ([LadoActivity]); a tela inicial ocupa tudo. */
    private fun fecharPainel() {
        Dividir.anotar("painel fechado (divisão desfeita)")
        try {
            val am = getSystemService(android.app.ActivityManager::class.java)
            for (t in am.appTasks) {
                if (t.taskInfo.baseIntent.component?.className == LadoActivity::class.java.name) t.finishAndRemoveTask()
            }
        } catch (_: Exception) {
            // Sem acesso às tarefas: fica como está.
        }
    }

    /** Abre o painel na metade esquerda e, logo depois, [depois] na direita. */
    private fun iniciarLado(depois: Intent): Boolean {
        val opcoes = Dividir.opcoes(direita = false) ?: return false
        Dividir.pausado = false
        Dividir.tentouAgora()
        return try {
            startActivity(Intent(this, LadoActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), opcoes)
            inicioLado = SystemClock.elapsedRealtime()
            Dividir.anotar("painel aberto à esquerda")
            handler.postDelayed({ abrirAoLado(depois) }, 700)
            true
        } catch (_: Exception) {
            false
        }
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
            tela.tripAberto = false
        }
        acaoPedida(intent)
    }

    /** Lápis e Ajustes do painel da tela dividida chegam aqui. */
    private fun acaoPedida(intent: Intent?) {
        when (intent?.getStringExtra(EXTRA_ACAO)) {
            ACAO_EDITAR -> tela.entrarEdicao()
            ACAO_AJUSTES -> tela.painel = Painel.AJUSTES
        }
        intent?.removeExtra(EXTRA_ACAO)
    }

    companion object {
        const val EXTRA_ACAO = br.dakar.launcher.sistema.SairDaDivisao.EXTRA_ACAO
        const val ACAO_EDITAR = "editar"
        const val ACAO_AJUSTES = "ajustes"
    }
}
