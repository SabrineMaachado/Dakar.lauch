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

    private fun pacote(pkg: String, nome: String) {
        val i = c.packageManager.getLaunchIntentForPackage(pkg)
        if (i == null || !Launchers.open(c, i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) tela.avisar("$nome não está instalado.")
    }

    fun maps() = navegacao(MAPS, "Google Maps")
    fun waze() = navegacao(WAZE, "Waze")

    private fun navegacao(pkg: String, nome: String) {
        val i = c.packageManager.getLaunchIntentForPackage(pkg)
        if (i == null) tela.avisar("$nome não está instalado.") else lancar(i)
    }

    /**
     * Abre um app de navegação. Com "ao lado" ligado nos Ajustes, divide a tela: painel do
     * Dakar à esquerda e o navegador à direita. Se a central não aceitar, abre em tela cheia.
     */
    private fun lancar(i: Intent): Boolean {
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (tela.dividir && !emDivisao) {
            val ini = iniciarLado
            if (ini != null && ini(i)) return true
        }
        // Já dividida: abre do lado direito, no lugar do navegador.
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
            if (Launchers.open(c, i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) return
        }
        if (!Launchers.open(c, Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) tela.avisar("Não achei o app de telefone.")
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
        if (!Launchers.open(c, i)) tela.avisar("Não consegui abrir este app.")
    }

    companion object {
        const val MAPS = "com.google.android.apps.maps"
        const val WAZE = "com.waze"
        const val SPOTIFY = "com.spotify.music"
    }
}
