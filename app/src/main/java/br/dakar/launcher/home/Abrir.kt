package br.dakar.launcher.home

import android.content.Context
import android.content.Intent
import android.net.Uri
import br.dakar.launcher.sistema.Launchers

/** Abre apps e rotas. Se o app não estiver instalado, avisa em vez de travar. */
class Abrir(private val c: Context, private val tela: Tela) {

    private fun pacote(pkg: String, nome: String) {
        val i = c.packageManager.getLaunchIntentForPackage(pkg)
        if (i == null || !Launchers.open(c, i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) tela.avisar("$nome não está instalado.")
    }

    fun maps() = pacote(MAPS, "Google Maps")
    fun waze() = pacote(WAZE, "Waze")
    fun spotify() = pacote(SPOTIFY, "Spotify")
    fun navegador(qual: String) = if (qual == "waze") waze() else maps()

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
        val comWaze = Intent(Intent.ACTION_VIEW, uri).setPackage(WAZE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Launchers.open(c, comWaze)) return
        if (!Launchers.open(c, Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) {
            tela.avisar("Instale o Waze para ir a $nome.")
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
