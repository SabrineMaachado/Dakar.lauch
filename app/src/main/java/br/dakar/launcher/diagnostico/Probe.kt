package br.dakar.launcher.diagnostico

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.WindowManager
import java.io.ByteArrayInputStream
import java.security.MessageDigest
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.util.Locale
import br.dakar.launcher.sistema.Nwd

/** Lê as informações da central. Só leitura: não muda nada no sistema. */
class Probe(private val ctx: Context) {

    class Section(val title: String, val rows: List<Pair<String, String>>)

    private val pm: PackageManager = ctx.packageManager

    fun sections(): List<Section> = listOf(system(), screen(), memory(), launcher(), extras())

    // ---------------------------------------------------------------- Sistema

    private fun system(): Section {
        val sdk = Build.VERSION.SDK_INT
        val rows = mutableListOf(
            "Android real (pelo nível de API)" to "${androidName(sdk)} — API $sdk",
            "Versão mostrada nas configurações" to Build.VERSION.RELEASE,
            "Fabricante e modelo" to "${Build.MANUFACTURER} ${Build.MODEL}",
            "Plataforma" to listOf(Nwd.prop("ro.board.platform"), Build.BOARD, Build.HARDWARE)
                .filter { it.isNotBlank() }.distinct().joinToString(" · "),
            "Processador" to abis(),
            "Compilação" to Build.DISPLAY,
        )
        val major = { s: String -> s.trim().takeWhile { it.isDigit() } }
        if (sdk in 17..36 && major(androidName(sdk).substringAfter("Android ")) != major(Build.VERSION.RELEASE)) {
            rows.add("Atenção" to "a versão das configurações não bate com a real; vale a real")
        }
        return Section("Sistema", rows)
    }

    @Suppress("DEPRECATION")
    private fun abis(): String =
        if (Build.VERSION.SDK_INT >= 21) Build.SUPPORTED_ABIS.joinToString(", ") else Build.CPU_ABI

    // ---------------------------------------------------------------- Tela

    @Suppress("DEPRECATION")
    private fun screen(): Section {
        val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val d = wm.defaultDisplay
        val real = DisplayMetrics()
        d.getRealMetrics(real)
        val app = ctx.resources.displayMetrics
        val conf = ctx.resources.configuration
        return Section(
            "Tela", listOf(
                "Resolução" to "${real.widthPixels} × ${real.heightPixels} px",
                "Área livre para o app" to "${app.widthPixels} × ${app.heightPixels} px",
                "Densidade" to "${real.densityDpi} dpi (${bucket(real.densityDpi)}), escala ${fmt(real.density)}",
                "Tamanho em dp" to "${conf.screenWidthDp} × ${conf.screenHeightDp} dp, menor lado ${conf.smallestScreenWidthDp} dp",
                "Taxa de atualização" to "${Math.round(d.refreshRate)} Hz",
                "Tamanho da fonte do sistema" to "${fmt(conf.fontScale)}×",
            )
        )
    }

    private fun bucket(dpi: Int) = when {
        dpi <= 120 -> "ldpi"; dpi <= 160 -> "mdpi"; dpi <= 213 -> "tvdpi/hdpi"; dpi <= 240 -> "hdpi"
        dpi <= 320 -> "xhdpi"; dpi <= 480 -> "xxhdpi"; else -> "xxxhdpi"
    }

    // ---------------------------------------------------------------- Memória

    private fun memory(): Section {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val rows = mutableListOf(
            "Memória RAM" to "${gb(mi.totalMem)} no total, ${gb(mi.availMem)} livre agora",
            "Memória por app" to "${am.memoryClass} MB (máximo ${am.largeMemoryClass} MB)",
            "Pouca memória agora?" to if (mi.lowMemory) "sim" else "não",
        )
        if (Build.VERSION.SDK_INT >= 18) {
            val st = StatFs(Environment.getDataDirectory().path)
            rows.add("Armazenamento interno" to "${gb(st.totalBytes)} no total, ${gb(st.availableBytes)} livre")
        }
        return Section("Memória", rows)
    }

    // ---------------------------------------------------------------- Launcher

    fun homeApps(): List<Pair<String, String>> {
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        return pm.queryIntentActivities(i, 0)
            // Prioridade negativa = tela provisória do sistema (ex.: FallbackHome, mostrada na partida).
            .filter { it.priority >= 0 }
            .map { r ->
                val pkg = r.activityInfo.packageName
                r.loadLabel(pm).toString().ifBlank { label(pkg) } to pkg
            }
            .distinctBy { it.second }
            .sortedBy { it.first.lowercase(Locale.ROOT) }
    }

    /** Pacote da tela inicial padrão do Android, ou "" se nenhuma foi escolhida. */
    fun androidDefaultHome(): String {
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val r = pm.resolveActivity(i, PackageManager.MATCH_DEFAULT_ONLY) ?: return ""
        val p = r.activityInfo?.packageName ?: return ""
        return if (p == "android") "" else p // "android" = ainda pergunta qual usar
    }

    private fun launcher(): Section {
        val me = ctx.packageName
        val nwd = Nwd.prop(Nwd.PROP_LAUNCHER)
        val def = androidDefaultHome()
        val rows = mutableListOf(
            "Padrão da central (NWD)" to when {
                nwd.isEmpty() -> "não encontrado (a central pode não ser NWD)"
                nwd == me -> "ESTE APP ($nwd)"
                else -> "${label(nwd)} ($nwd)"
            },
            "Padrão do Android" to when {
                def.isEmpty() -> "nenhum escolhido"
                def == me -> "ESTE APP"
                else -> "${label(def)} ($def)"
            },
            "Telas iniciais instaladas" to homeApps().joinToString("\n") { "${it.first} (${it.second})" },
            "Permissão de mudar configurações" to if (canWriteSettings()) "sim" else "não",
        )
        return Section("Launcher", rows)
    }

    fun canWriteSettings(): Boolean =
        if (Build.VERSION.SDK_INT >= 23) Settings.System.canWrite(ctx) else true

    // ---------------------------------------------------------------- Extras (próximas etapas)

    private fun extras(): Section {
        val rows = mutableListOf(
            "Widgets de outros apps" to yes(pm.hasSystemFeature("android.software.app_widgets")),
            "Tela dividida" to yes(multiWindow()),
            "Janelas livres" to yes(pm.hasSystemFeature("android.software.freeform_window_management")),
            "GPS" to yes(pm.hasSystemFeature("android.hardware.location.gps")),
            "Tela de acesso a notificações" to yes(
                pm.resolveActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"), 0) != null
            ),
            "Spotify" to version("com.spotify.music"),
            "Waze" to version("com.waze"),
            "Google Maps" to version("com.google.android.apps.maps"),
        )
        rows.addAll(systemKey())
        return Section("Para as próximas etapas", rows)
    }

    private fun multiWindow(): Boolean? = try {
        val id = Resources.getSystem().getIdentifier("config_supportsMultiWindow", "bool", "android")
        if (id == 0) null else Resources.getSystem().getBoolean(id)
    } catch (_: Throwable) {
        null
    }

    /** Certificado que assinou o sistema. Se for a chave pública de teste do AOSP, abre caminhos no mapa (etapa 3). */
    @Suppress("DEPRECATION")
    private fun systemKey(): List<Pair<String, String>> = try {
        val sig = pm.getPackageInfo("android", PackageManager.GET_SIGNATURES).signatures!![0]
        val cert = CertificateFactory.getInstance("X.509")
            .generateCertificate(ByteArrayInputStream(sig.toByteArray())) as X509Certificate
        val sha = MessageDigest.getInstance("SHA-256").digest(sig.toByteArray())
            .joinToString(":") { "%02X".format(it) }
        val aosp = sha == AOSP_PLATFORM_TEST_KEY
        listOf(
            "Chave do sistema" to if (aosp) "chave pública de teste do AOSP" else "chave própria do fabricante",
            "Impressão da chave (SHA-256)" to sha,
            "Dono da chave" to cert.subjectDN.toString(),
        )
    } catch (e: Throwable) {
        listOf("Chave do sistema" to "não foi possível ler (${e.javaClass.simpleName})")
    }

    // ---------------------------------------------------------------- ajudantes

    fun label(pkg: String): String = try {
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    } catch (_: Throwable) {
        "não instalado"
    }

    private fun version(pkg: String): String = try {
        "instalado, versão " + pm.getPackageInfo(pkg, 0).versionName
    } catch (_: Throwable) {
        "não instalado"
    }

    private fun yes(b: Boolean?) = when (b) { true -> "sim"; false -> "não"; null -> "não informado" }
    private fun gb(b: Long) = if (b >= 1L shl 30) "%.1f GB".format(b / 1073741824.0) else "${b shr 20} MB"
    private fun fmt(f: Float) = "%.2f".format(f).trimEnd('0').trimEnd(',', '.')

    companion object {
        /** SHA-256 de build/target/product/security/platform.x509.pem do AOSP (chave pública de teste). */
        const val AOSP_PLATFORM_TEST_KEY =
            "C8:A2:E9:BC:CF:59:7C:2F:B6:DC:66:BE:E2:93:FC:13:F2:FC:47:EC:77:BC:6B:2B:0D:52:C1:1F:51:19:2A:B8"

        fun androidName(sdk: Int): String = when (sdk) {
            17 -> "Android 4.2"; 18 -> "Android 4.3"; 19 -> "Android 4.4"; 21 -> "Android 5.0"; 22 -> "Android 5.1"
            23 -> "Android 6"; 24 -> "Android 7.0"; 25 -> "Android 7.1"; 26 -> "Android 8.0"; 27 -> "Android 8.1"
            28 -> "Android 9"; 29 -> "Android 10"; 30 -> "Android 11"; 31 -> "Android 12"; 32 -> "Android 12L"
            33 -> "Android 13"; 34 -> "Android 14"; 35 -> "Android 15"; 36 -> "Android 16"
            else -> "Android (API $sdk)"
        }
    }
}
