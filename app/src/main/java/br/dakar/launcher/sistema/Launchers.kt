package br.dakar.launcher.sistema

import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import java.util.Locale

/**
 * Tela inicial padrão: virar o padrão da central, voltar ao launcher original e listar as telas iniciais.
 *
 * Na central NWD quem decide a tela inicial é a propriedade persist.nwd.launcher.default
 * (ver [Nwd]). A escolha do Android é um caminho reserva.
 */
object Launchers {

    private fun prefs(c: Context): SharedPreferences = c.getSharedPreferences(Prefs.ARQUIVO, Context.MODE_PRIVATE)

    fun homeApps(c: Context): List<Pair<String, String>> {
        val pm = c.packageManager
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        return pm.queryIntentActivities(i, 0)
            // Prioridade negativa = tela provisória do sistema (ex.: FallbackHome, mostrada na partida).
            .filter { it.priority >= 0 }
            .map { r ->
                val pkg = r.activityInfo.packageName
                r.loadLabel(pm).toString().ifBlank { label(c, pkg) } to pkg
            }
            .distinctBy { it.second }
            .sortedBy { it.first.lowercase(Locale.ROOT) }
    }

    /** Pacote da tela inicial padrão do Android, ou "" se nenhuma foi escolhida. */
    fun androidDefaultHome(c: Context): String {
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val r = c.packageManager.resolveActivity(i, PackageManager.MATCH_DEFAULT_ONLY) ?: return ""
        val p = r.activityInfo?.packageName ?: return ""
        return if (p == "android") "" else p
    }

    fun label(c: Context, pkg: String): String = try {
        val pm = c.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    } catch (_: Throwable) {
        pkg
    }

    /** Na primeira vez, guarda qual era o launcher antes de mexermos, para poder voltar a ele. */
    fun rememberOriginal(c: Context) {
        val p = prefs(c)
        if (p.contains(Prefs.ORIGINAL)) return
        // Etapa 0 guardou em outro arquivo: aproveita.
        val antigo = c.getSharedPreferences("teste", Context.MODE_PRIVATE).getString("original", null)
        val me = c.packageName
        val original = antigo ?: listOf(
            Nwd.prop(Nwd.PROP_LAUNCHER),
            androidDefaultHome(c),
            homeApps(c).map { it.second }.firstOrNull { it != me } ?: "",
        ).firstOrNull { it.isNotEmpty() && it != me } ?: ""
        p.edit().putString(Prefs.ORIGINAL, original).commit()
    }

    fun original(c: Context): String = prefs(c).getString(Prefs.ORIGINAL, "") ?: ""

    fun isNwdDefault(c: Context) = Nwd.prop(Nwd.PROP_LAUNCHER) == c.packageName

    /**
     * Pede à central para usar este app. Responde depois de 1,5 s com o texto do resultado.
     * Sem a propriedade da NWD, abre a escolha do Android.
     */
    fun makeDefault(c: Context, done: (String) -> Unit) {
        val me = c.packageName
        val before = Nwd.prop(Nwd.PROP_LAUNCHER)
        if (before.isEmpty()) {
            openAndroidHomeChooser(c)
            done("Não achei o ajuste da central. Escolha \"Dakar\" na lista do Android.")
            return
        }
        if (before == me) {
            done("Já é a tela inicial da central.")
            return
        }
        Nwd.requestSet(c, Nwd.PROP_LAUNCHER, me)
        Handler(Looper.getMainLooper()).postDelayed({
            done(
                if (Nwd.prop(Nwd.PROP_LAUNCHER) == me) "Pronto: a central agora abre este app."
                else "A central não aceitou. Tente em Configurações do carro > Padrão > Tema padrão."
            )
        }, 1500)
    }

    /** Pede à central para voltar ao launcher original e abre ele. */
    fun backToOriginal(c: Context): String {
        val original = original(c)
        if (original.isEmpty()) {
            openAndroidHomeChooser(c)
            return "Não sei qual era o launcher original. Escolha na lista do Android."
        }
        val nwd = Nwd.prop(Nwd.PROP_LAUNCHER)
        if (nwd.isNotEmpty() && nwd != original) Nwd.requestSet(c, Nwd.PROP_LAUNCHER, original)
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setPackage(original)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (!open(c, home)) c.packageManager.getLaunchIntentForPackage(original)?.let { open(c, it) }
        return "Voltando para ${label(c, original)}…"
    }

    fun openAndroidHomeChooser(c: Context) {
        try {
            val rm = c.getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME)) {
                if (open(c, rm.createRequestRoleIntent(RoleManager.ROLE_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) return
            }
        } catch (_: Throwable) {
        }
        if (open(c, Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) return
        open(c, Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun open(c: Context, i: Intent): Boolean = try {
        c.startActivity(i)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}
