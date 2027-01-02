package br.dakar.launcher.home

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import br.dakar.launcher.ui.paleta
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.graphics.drawable.toBitmap
import br.dakar.launcher.diagnostico.DiagnosticoActivity
import br.dakar.launcher.sistema.Launchers
import br.dakar.launcher.ui.LocalPaleta
import br.dakar.launcher.ui.Tom
import br.dakar.launcher.ui.ssp
import br.dakar.launcher.ui.texto
import br.dakar.launcher.widgets.BotaoIcone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/** Fundo dos painéis: cobre a tela e não deixa o toque passar para os widgets. */
@Composable
private fun Fundo(conteudo: @Composable () -> Unit) {
    val p = LocalPaleta.current
    Box(
        Modifier.fillMaxSize().zIndex(10f).background(p.bg)
            .pointerInput(Unit) { detectTapGestures { } }
            .padding(start = 40.dp, end = 24.dp, top = 24.dp, bottom = 16.dp)
    ) { conteudo() }
}

@Composable
private fun Cabecalho(titulo: String, fechar: () -> Unit) {
    val p = LocalPaleta.current
    Row(Modifier.fillMaxWidth().height(76.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicText(titulo, Modifier.weight(1f), style = texto(34.ssp, p.ink, leve = true))
        BotaoIcone("close", "Fechar", p.ink, icon = 36.dp, onClick = fechar)
    }
}

// ------------------------------------------------------------------ todos os aplicativos

private class App(val nome: String, val pkg: String, val cls: String, val icone: ImageBitmap?)

private suspend fun carregarApps(c: Context): List<App> = withContext(Dispatchers.IO) {
    val pm = c.packageManager
    val px = (64 * c.resources.displayMetrics.density).toInt()
    pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        .filter { it.activityInfo.packageName != c.packageName }
        .map {
            val ic = try { it.loadIcon(pm).toBitmap(px, px).asImageBitmap() } catch (_: Throwable) { null }
            App(it.loadLabel(pm).toString(), it.activityInfo.packageName, it.activityInfo.name, ic)
        }
        .sortedBy { it.nome.lowercase(Locale.ROOT) }
}

@Composable
fun PainelApps(tela: Tela, abrir: Abrir) {
    val p = LocalPaleta.current
    val c = LocalContext.current
    var apps by remember { mutableStateOf<List<App>?>(null) }
    LaunchedEffect(Unit) { apps = carregarApps(c) }
    Fundo {
        Column {
            Cabecalho("Aplicativos") { tela.painel = Painel.NENHUM }
            val lista = apps
            if (lista == null) {
                BasicText("Carregando…", style = texto(24.ssp, p.sub))
            } else {
                LazyVerticalGrid(GridCells.Adaptive(150.dp), Modifier.fillMaxSize().padding(top = 8.dp)) {
                    items(lista, key = { it.pkg + "/" + it.cls }) { a ->
                        Column(
                            Modifier.padding(6.dp).clip(RoundedCornerShape(16.dp)).clickable {
                                tela.painel = Painel.NENHUM
                                abrir.componente(a.pkg, a.cls)
                            }.padding(vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            if (a.icone != null) Image(a.icone, null, Modifier.size(64.dp)) else Spacer(Modifier.size(64.dp))
                            BasicText(
                                a.nome, Modifier.padding(top = 10.dp, start = 4.dp, end = 4.dp),
                                style = texto(20.ssp, p.ink).copy(textAlign = TextAlign.Center),
                                maxLines = 2, overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ ajustes

@Composable
fun PainelAjustes(tela: Tela, abrir: Abrir) {
    val p = LocalPaleta.current
    val c = LocalContext.current
    var status by remember { mutableStateOf("") }
    Fundo {
        Column {
            Cabecalho("Ajustes") { tela.painel = Painel.NENHUM }
            if (status.isNotEmpty()) BasicText(status, Modifier.padding(vertical = 8.dp), style = texto(24.ssp, p.ink))
            Row(Modifier.fillMaxSize().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(48.dp)) {
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                    Rotulo("Tema e cor de fundo")
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Pilula("Escuro", destaque = tela.escuro) { tela.mudarTema(true) }
                        Pilula("Claro", destaque = !tela.escuro) { tela.mudarTema(false) }
                    }
                    // Uma amostra de cada tom (o degradê de verdade), com o nome embaixo.
                    Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (t in Tom.entries) Amostra(t, tela.escuro, tela.tom == t) { tela.mudarTom(t) }
                    }
                    Rotulo("Ao ligar a central")
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Pilula("Só o Dakar", destaque = !tela.dividir) { tela.mudarDividir(false) }
                        Pilula("Com navegador", destaque = tela.dividir) { tela.mudarDividir(true) }
                        // Liga e desliga: tocar a última música sozinho ao ligar a central.
                        Pilula("Música", "music", destaque = tela.tocarAoLigar) { tela.mudarTocarAoLigar(!tela.tocarAoLigar) }
                    }
                    // De dia (6h às 18h): brilho no máximo e volume 20 ao ligar.
                    Row(Modifier.padding(top = 12.dp)) {
                        Pilula("De dia: brilho máximo e volume 20", destaque = tela.diaAoLigar) { tela.mudarDiaAoLigar(!tela.diaAoLigar) }
                    }
                    Rotulo("Widgets")
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Pilula("Editar widgets") { tela.painel = Painel.NENHUM; tela.entrarEdicao() }
                        Pilula("Restaurar layout") { tela.restaurar(); status = "Layout restaurado." }
                    }
                }
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                    Rotulo("Tela inicial")
                    Linha("Voltar ao launcher original") { status = Launchers.backToOriginal(c) }
                    if (!Launchers.isNwdDefault(c)) {
                        Linha("Usar o Dakar como tela inicial") {
                            status = "Pedindo à central…"
                            Launchers.makeDefault(c) { status = it }
                        }
                    }
                    Rotulo("Sistema")
                    Linha("Permissões") { tela.painel = Painel.PERMISSOES }
                    Linha("Informações da central") {
                        Launchers.open(c, Intent(c, DiagnosticoActivity::class.java))
                    }
                    Linha("Configurações do Android") {
                        Launchers.open(c, Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
            }
        }
    }
}

@Composable
private fun Amostra(t: Tom, escuro: Boolean, escolhido: Boolean, onClick: () -> Unit) {
    val p = LocalPaleta.current
    val cor = paleta(escuro, t)
    Column(
        Modifier.width(76.dp).clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(58.dp).clip(CircleShape)
                .background(Brush.linearGradient(listOf(cor.fundoEsq, cor.fundoDir, cor.brilho)))
                .then(if (escolhido) Modifier.border(3.dp, p.ink, CircleShape) else Modifier.border(1.dp, p.linha, CircleShape)),
        )
        BasicText(t.nome, Modifier.padding(top = 6.dp), style = texto(15.ssp, if (escolhido) p.ink else p.sub), maxLines = 1)
    }
}

@Composable
private fun Rotulo(t: String) {
    val p = LocalPaleta.current
    BasicText(t, Modifier.padding(top = 24.dp, bottom = 10.dp), style = texto(20.ssp, p.sub))
}

@Composable
private fun Linha(t: String, onClick: () -> Unit) {
    val p = LocalPaleta.current
    Box(
        Modifier.fillMaxWidth().height(76.dp).clip(RoundedCornerShape(38.dp)).background(p.fill)
            .clickable(onClick = onClick).padding(horizontal = 28.dp),
        contentAlignment = Alignment.CenterStart,
    ) { BasicText(t, style = texto(24.ssp, p.ink)) }
    Spacer(Modifier.height(12.dp).width(1.dp))
}

// ------------------------------------------------------------------ permissões

/**
 * Explica as duas permissões e abre a configuração certa. O app funciona sem elas;
 * só a música, a velocidade e o clima ficam vazios.
 */
@Composable
fun PainelPermissoes(tela: Tela) {
    val p = LocalPaleta.current
    val c = LocalContext.current
    val midia = tela.dados.midia
    val gps = tela.dados.gps
    Fundo {
        Column {
            Cabecalho("Permissões") { tela.permissoesVistas() }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                BasicText(
                    "O Dakar funciona sem elas, mas a música, a velocidade e o clima ficam vazios.",
                    Modifier.padding(top = 8.dp, bottom = 8.dp), style = texto(22.ssp, p.sub),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(48.dp)) {
                    Column(Modifier.weight(1f)) {
                        Rotulo("Acesso às notificações: " + if (midia.liberado) "liberado" else "não liberado")
                        BasicText(
                            "Para mostrar e controlar a música do Spotify. O Dakar não lê nem guarda o " +
                                "conteúdo das notificações.",
                            style = texto(22.ssp, p.ink),
                        )
                        Spacer(Modifier.height(16.dp))
                        if (!midia.liberado) {
                            Linha("Liberar acesso") {
                                val i = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                if (!Launchers.open(c, i)) Launchers.open(c, Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                            BasicText(
                                "Na lista, ative o Dakar e confirme. Se aparecer \"configuração restrita\" " +
                                    "(Android 13 ou mais novo): Configurações > Apps > Dakar > menu ⋮ > " +
                                    "Permitir configurações restritas, e tente de novo.",
                                style = texto(18.ssp, p.sub),
                            )
                            BasicText(
                                "Pelo computador, com ADB:\nadb shell cmd notification allow_listener " +
                                    "br.dakar.launcher/br.dakar.launcher.dados.Notificacoes",
                                Modifier.padding(top = 10.dp), style = texto(16.ssp, p.sub),
                            )
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Rotulo("Localização: " + if (gps.permitido) "liberada" else "não liberada")
                        BasicText(
                            "Para a velocidade e a previsão do tempo. Só a posição aproximada (cerca de 1 km) " +
                                "vai para o serviço de clima Open-Meteo. Nada mais sai da central.",
                            style = texto(22.ssp, p.ink),
                        )
                        Spacer(Modifier.height(16.dp))
                        if (!gps.permitido) {
                            Linha("Abrir permissões do app") {
                                Launchers.open(
                                    c,
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + c.packageName))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                )
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
                Pilula("Concluir", destaque = true) { tela.permissoesVistas() }
            }
        }
    }
}
