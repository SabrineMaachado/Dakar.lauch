package br.dakar.launcher.home

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import br.dakar.launcher.sistema.Launchers

/** Abre apps e rotas. Se o app não estiver instalado, avisa em vez de travar. */
class Abrir(private val c: Context, private val tela: Tela) {

    /**
     * Começa o modo "ao lado": painel do Dakar à esquerda e este app à direita. Definido pela
     * tela inicial; devolve falso se a central recusar.
     */
    var iniciarLado: ((Intent) -> Boolean)? = null

    private val emDivisao get() = (c as? Activity)?.isInMultiWindowMode == true

    /**
     * No painel da tela dividida: os apps (Spotify, telefone, todos os aplicativos) abrem do lado
     * esquerdo, no lugar do painel, e o mapa da direita fica onde está.
     */
    var abrirAEsquerda = false

    private val handler = android.os.Handler(android.os.Looper.getMainLooper())

    private fun abrirApp(i: Intent): Boolean {
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (abrirAEsquerda && emDivisao) {
            try {
                paraAEsquerda(i)
                return true
            } catch (_: Exception) {
                // Cai no jeito normal.
            }
        }
        return Launchers.open(c, i)
    }

    /**
     * Chamado depois de pedir um app do lado esquerdo, com o pedido e a forma de repetir. O painel
     * ([br.dakar.launcher.LadoActivity]) confere se foi coberto (o app apareceu à esquerda).
     */
    var aoPedirAEsquerda: ((Intent) -> Unit)? = null

    /**
     * Põe um app do lado esquerdo sem tirar o mapa da direita. Um app que ainda não está aberto
     * obedece; um que já está aberto do lado direito o Android 10 devolve para lá (só apps de
     * sistema conseguem mudar de lado). O painel confere e, se preciso, traz o mapa de volta.
     */
    private fun paraAEsquerda(i: Intent) {
        val modo = try {
            i.resolveActivityInfo(c.packageManager, 0)?.launchMode
        } catch (_: Exception) {
            null
        }
        val tarefaPropria = modo == android.content.pm.ActivityInfo.LAUNCH_SINGLE_TASK ||
            modo == android.content.pm.ActivityInfo.LAUNCH_SINGLE_INSTANCE
        if (!tarefaPropria && c is Activity) {
            // Dentro da janela do painel (lado esquerdo): uma tela nova do app, mesmo que ele já
            // esteja aberto em outro lugar. A casinha fecha tudo junto com o painel.
            val dentro = Intent(i).apply {
                flags = flags and (Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED).inv()
            }
            c.startActivity(dentro)
        } else {
            // Apps que sempre têm janela própria: pede o lado esquerdo (funciona se ainda não abriram).
            c.applicationContext.startActivity(i, br.dakar.launcher.sistema.Dividir.principal())
        }
        aoPedirAEsquerda?.invoke(i)
    }

    /** Traz o navegador de volta ao lado direito (o mapa nunca some). */
    fun mapaDeVolta() {
        val nav = navegadorSemAviso() ?: return
        try {
            c.applicationContext.startActivity(nav, br.dakar.launcher.sistema.Dividir.secundaria())
        } catch (_: Exception) {
        }
    }

    private fun navegadorSemAviso(): Intent? =
        c.packageManager.getLaunchIntentForPackage(if (tela.navegador == "waze") WAZE else MAPS)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    private fun pacote(pkg: String, nome: String) {
        val i = c.packageManager.getLaunchIntentForPackage(pkg)
        if (i == null || !abrirApp(i)) tela.avisar("$nome não está instalado.")
    }

    fun maps() = navegacao(MAPS, "Google Maps")
    fun waze() = navegacao(WAZE, "Waze")

    private fun navegacao(pkg: String, nome: String) {
        val i = c.packageManager.getLaunchIntentForPackage(pkg)
        if (i == null) tela.avisar("$nome não está instalado.") else lancar(i)
    }

    /**
     * Abre um app de navegação (ou uma rota) na janela da direita: divide a tela com o painel do
     * Dakar à esquerda. Se a central não aceitar, abre em tela cheia.
     */
    private fun lancar(i: Intent): Boolean {
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (!emDivisao) {
            val ini = iniciarLado
            if (ini != null && ini(i)) return true
        }
        // Já dividida: abre do lado direito, no lugar do navegador.
        if (emDivisao) {
            try {
                c.startActivity(i, br.dakar.launcher.sistema.Dividir.secundaria())
                return true
            } catch (_: Exception) {
            }
        }
        return Launchers.open(c, i)
    }
    fun spotify() = pacote(SPOTIFY, "Spotify")
    fun navegador(qual: String) = if (qual == "waze") waze() else maps()

    /** Intent do navegador escolhido, ou null (com aviso) se não estiver instalado. */
    fun intentNavegador(): Intent? {
        val (pkg, nome) = if (tela.navegador == "waze") WAZE to "Waze" else MAPS to "Google Maps"
        val i = c.packageManager.getLaunchIntentForPackage(pkg)
        if (i == null) tela.avisar("$nome não está instalado.")
        return i?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun telefone() {
        for (pkg in listOf("com.nwd.android.phone", "com.android.dialer", "com.google.android.dialer")) {
            val i = c.packageManager.getLaunchIntentForPackage(pkg) ?: continue
            if (abrirApp(i)) return
        }
        if (!abrirApp(Intent(Intent.ACTION_DIAL))) tela.avisar("Não achei o app de telefone.")
    }

    /** Rota no Waze para um favorito ("home" ou "work"). */
    fun favoritoWaze(qual: String, nome: String) {
        val uri = Uri.parse("https://waze.com/ul?favorite=$qual&navigate=yes")
        val comWaze = Intent(Intent.ACTION_VIEW, uri).setPackage(WAZE)
        if (c.packageManager.resolveActivity(comWaze, 0) != null && lancar(comWaze)) return
        if (!Launchers.open(c, Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) {
            tela.avisar("Instale o Waze para ir a $nome.")
        }
    }

    /** Rota até um ponto do mapa, no navegador escolhido. */
    fun irPara(lat: Double, lon: Double, qual: String) {
        val ll = String.format(java.util.Locale.US, "%.6f,%.6f", lat, lon)
        val (uri, pkg, nome) = if (qual == "waze") Triple("https://waze.com/ul?ll=$ll&navigate=yes", WAZE, "Waze")
        else Triple("google.navigation:q=$ll", MAPS, "Google Maps")
        val com = Intent(Intent.ACTION_VIEW, Uri.parse(uri)).setPackage(pkg)
        if (c.packageManager.resolveActivity(com, 0) != null && lancar(com)) return
        if (!Launchers.open(c, Intent(Intent.ACTION_VIEW, Uri.parse(uri)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) {
            tela.avisar("$nome não está instalado.")
        }
    }

    fun componente(pkg: String, cls: String) {
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setClassName(pkg, cls)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        if (!abrirApp(i)) tela.avisar("Não consegui abrir este app.")
    }

    companion object {
        const val MAPS = "com.google.android.apps.maps"
        const val WAZE = "com.waze"
        const val SPOTIFY = "com.spotify.music"
    }
}
