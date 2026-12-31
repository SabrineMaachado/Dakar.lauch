package br.dakar.launcher

import android.app.Activity
import android.app.AlertDialog
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Etapa 0 — teste de viabilidade.
 * Mostra versão real do Android, tela, densidade e memória, e se oferece como tela inicial.
 */
class MainActivity : Activity() {

    private val bg = Color.parseColor("#0A0D10")
    private val ink = Color.parseColor("#F2F5F6")
    private val sub = Color.parseColor("#98A5AD")
    private val fill = Color.parseColor("#1C2329")

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var probe: Probe
    private lateinit var status: TextView
    private lateinit var info: LinearLayout
    private val prefs by lazy { getSharedPreferences("teste", Context.MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        probe = Probe(this)
        rememberOriginalLauncher()
        logOpening(intent)
        build()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        logOpening(intent)
        refresh()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    /** É uma tela inicial: o botão Voltar não fecha nada. */
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
    }

    // ---------------------------------------------------------------- tela

    private fun dp(v: Int) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()

    private fun text(s: String, sp: Float, color: Int, light: Boolean = false) = TextView(this).apply {
        text = s
        setTextColor(color)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
        if (light) typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        setLineSpacing(0f, 1.15f)
    }

    private fun button(label: String, primary: Boolean = false, onClick: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
        setTextColor(if (primary) bg else ink)
        background = GradientDrawable().apply {
            cornerRadius = dp(38).toFloat()
            setColor(if (primary) ink else fill)
        }
        minHeight = dp(76)
        minimumHeight = dp(76)
        setPadding(dp(24), 0, dp(24), 0)
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(76)).apply {
            bottomMargin = dp(12)
        }
        setOnClickListener { onClick() }
    }

    private fun build() {
        val wide = resources.configuration.screenWidthDp >= 700
        val root = LinearLayout(this).apply {
            orientation = if (wide) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(dp(32), dp(24), dp(32), dp(16))
        }

        info = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val left = ScrollView(this).apply {
            addView(info)
            isVerticalScrollBarEnabled = true
        }

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(if (wide) dp(32) else 0, 0, 0, 0)
        }
        status = text(prefs.getString("status", "")!!, 22f, ink).apply { setPadding(0, 0, 0, dp(16)) }
        actions.addView(text("Ações", 28f, ink, light = true).apply { setPadding(0, 0, 0, dp(12)) })
        actions.addView(status)
        actions.addView(button("Usar este como tela inicial", primary = true) { makeDefault() })
        actions.addView(button("Voltar ao launcher original") { backToOriginal() })
        actions.addView(button("Escolher tela inicial no Android") { openAndroidHomeChooser() })
        actions.addView(button("Todos os aplicativos") { showAllApps() })
        actions.addView(button("Configurações do Android") { open(Intent(Settings.ACTION_SETTINGS)) })
        actions.addView(button("Salvar relatório em arquivo") { saveReport() })
        actions.addView(button("Atualizar dados") { refresh(); say("Dados atualizados.") })
        val right = ScrollView(this).apply { addView(actions) }

        if (wide) {
            root.addView(left, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.7f))
            root.addView(right, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
        } else {
            root.addView(right, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            root.addView(left, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        }
        setContentView(root)
    }

    private fun refresh() {
        if (!::info.isInitialized) return
        info.removeAllViews()
        info.addView(text("Teste da central — etapa 0", 34f, ink, light = true))
        info.addView(text("Tire uma foto desta tela ou salve o relatório e me envie.", 20f, sub).apply {
            setPadding(0, dp(4), 0, dp(8))
        })
        val all = probe.sections().toMutableList()
        all.add(2, Probe.Section("Aberturas deste app", openings()))
        for (s in all) {
            info.addView(text(s.title, 28f, ink, light = true).apply { setPadding(0, dp(24), 0, dp(4)) })
            for ((k, v) in s.rows) {
                info.addView(text(k, 18f, sub).apply { setPadding(0, dp(10), 0, 0) })
                info.addView(text(v, 24f, ink).apply { setTextIsSelectable(false) })
            }
        }
    }

    private fun say(msg: String) {
        status.text = msg
        prefs.edit().putString("status", msg).apply()
    }

    // ---------------------------------------------------------------- aberturas (abre sozinho ao ligar?)

    private fun logOpening(i: Intent?) {
        val home = i?.hasCategory(Intent.CATEGORY_HOME) == true
        val entry = "${System.currentTimeMillis()}|${SystemClock.elapsedRealtime() / 1000}|${App.processStartUptime / 1000}|$home"
        val old = prefs.getString("aberturas", "")!!.split(";").filter { it.isNotBlank() }
        prefs.edit().putString("aberturas", (listOf(entry) + old).take(8).joinToString(";")).apply()
    }

    /**
     * Últimas aberturas, da mais nova para a mais antiga. Quando o tempo desde que o sistema
     * iniciou diminui em relação à abertura anterior, a central reiniciou no meio: essa é a
     * primeira abertura depois de ligar, e mostramos quanto tempo o app levou para abrir.
     */
    private fun openings(): List<Pair<String, String>> {
        val fmt = SimpleDateFormat("dd/MM HH:mm:ss", Locale("pt", "BR"))
        val list = prefs.getString("aberturas", "")!!.split(";").map { it.split("|") }.filter { it.size >= 4 }
        val rows = list.mapIndexed { i, p ->
            val up = p[1].toLongOrNull() ?: 0
            val older = list.getOrNull(i + 1)?.get(1)?.toLongOrNull()
            val firstOfBoot = older == null || up < older
            val how = if (p[3] == "true") "pelo botão Início ou na partida" else "pelo ícone"
            val extra = if (firstOfBoot) " · o app iniciou ${p[2]} s depois de o sistema iniciar" else ""
            fmt.format(Date(p[0].toLong())) to "$how$extra"
        }
        return if (rows.isEmpty()) listOf("Nenhuma" to "") else rows
    }

    // ---------------------------------------------------------------- launcher padrão

    /** Na primeira vez, guarda qual era o launcher antes de mexermos, para poder voltar a ele. */
    private fun rememberOriginalLauncher() {
        if (prefs.contains("original")) return
        val me = packageName
        val nwd = Nwd.prop(Nwd.PROP_LAUNCHER)
        val def = probe.androidDefaultHome()
        val other = probe.homeApps().map { it.second }.firstOrNull { it != me }
        val original = listOf(nwd, def, other ?: "").firstOrNull { it.isNotEmpty() && it != me } ?: ""
        prefs.edit().putString("original", original).apply()
    }

    private fun makeDefault() {
        val me = packageName
        val before = Nwd.prop(Nwd.PROP_LAUNCHER)
        if (before.isEmpty()) {
            say("Não achei o ajuste da central NWD. Abrindo a escolha do Android.")
            openAndroidHomeChooser()
            return
        }
        if (before == me) {
            say("Já é a tela inicial da central. Desligue e ligue o carro para conferir se abre sozinho.")
            return
        }
        val notes = Nwd.requestSet(this, Nwd.PROP_LAUNCHER, me)
        say("Pedindo à central… ($notes)")
        handler.postDelayed({
            val now = Nwd.prop(Nwd.PROP_LAUNCHER)
            if (now == me) {
                say("Pronto: a central agora abre este app. Toque em Início ou desligue e ligue o carro para conferir.")
            } else {
                say(
                    "A central não aceitou pelo app (continua: ${now.ifEmpty { "vazio" }}). " +
                        "Tente em Configurações do carro > Padrão > Tema padrão, ou toque em " +
                        "\"Escolher tela inicial no Android\"."
                )
            }
            refresh()
        }, 1500)
    }

    private fun backToOriginal() {
        val original = prefs.getString("original", "")!!
        if (original.isEmpty()) {
            say("Não sei qual era o launcher original. Use \"Escolher tela inicial no Android\".")
            openAndroidHomeChooser()
            return
        }
        val nwd = Nwd.prop(Nwd.PROP_LAUNCHER)
        if (nwd.isNotEmpty() && nwd != original) {
            Nwd.requestSet(this, Nwd.PROP_LAUNCHER, original)
        }
        say("Voltando para ${probe.label(original)} ($original)…")
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setPackage(original)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (!open(home)) {
            packageManager.getLaunchIntentForPackage(original)?.let { open(it) }
        }
        handler.postDelayed({ refresh() }, 1500)
    }

    private fun openAndroidHomeChooser() {
        if (Build.VERSION.SDK_INT >= 29) {
            try {
                val rm = getSystemService(RoleManager::class.java)
                if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME)) {
                    startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_HOME), REQ_ROLE)
                    return
                }
            } catch (_: Throwable) {
            }
        }
        if (Build.VERSION.SDK_INT >= 21 && open(Intent(Settings.ACTION_HOME_SETTINGS))) return
        if (!open(Intent(Settings.ACTION_SETTINGS))) say("A central não tem a tela de escolha do Android.")
    }

    // ---------------------------------------------------------------- apps

    private fun showAllApps() {
        val pm = packageManager
        val apps = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .filter { it.activityInfo.packageName != packageName }
            .map { it.loadLabel(pm).toString() to it }
            .sortedBy { it.first.lowercase(Locale.ROOT) }
        AlertDialog.Builder(this, AlertDialog.THEME_DEVICE_DEFAULT_DARK)
            .setTitle("Todos os aplicativos")
            .setItems(apps.map { it.first }.toTypedArray()) { _, which ->
                val a = apps[which].second.activityInfo
                open(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                    .setClassName(a.packageName, a.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            .setNegativeButton("Fechar", null)
            .show()
    }

    private fun open(i: Intent): Boolean = try {
        startActivity(i)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }

    // ---------------------------------------------------------------- relatório

    private fun report(): String {
        val sb = StringBuilder("Teste da central — etapa 0\n")
        val all = probe.sections().toMutableList()
        all.add(2, Probe.Section("Aberturas deste app", openings()))
        for (s in all) {
            sb.append("\n== ").append(s.title).append(" ==\n")
            for ((k, v) in s.rows) sb.append(k).append(": ").append(v.replace("\n", "\n    ")).append('\n')
        }
        return sb.toString()
    }

    private fun saveReport() {
        // Primeiro tenta a janela do Android para escolher onde salvar (o pendrive, por exemplo).
        if (Build.VERSION.SDK_INT >= 19) {
            val i = Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType("text/plain").putExtra(Intent.EXTRA_TITLE, "relatorio-central.txt")
            try {
                startActivityForResult(i, REQ_SAVE)
                return
            } catch (_: Throwable) {
            }
        }
        saveToAppFolder()
    }

    private fun saveToAppFolder() {
        try {
            val dir = getExternalFilesDir(null) ?: filesDir
            val f = File(dir, "relatorio-central.txt")
            f.writeText(report())
            say("Relatório salvo em ${f.absolutePath}")
        } catch (e: Throwable) {
            say("Não consegui salvar o relatório (${e.javaClass.simpleName}). Tire uma foto da tela.")
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        when (requestCode) {
            REQ_SAVE -> {
                val uri: Uri? = data?.data
                if (resultCode != RESULT_OK || uri == null) {
                    saveToAppFolder()
                    return
                }
                try {
                    contentResolver.openOutputStream(uri)!!.use { it.write(report().toByteArray()) }
                    say("Relatório salvo.")
                } catch (e: Throwable) {
                    saveToAppFolder()
                }
            }
            REQ_ROLE -> {
                say(if (resultCode == RESULT_OK) "O Android agora usa este app como tela inicial." else "A escolha do Android não mudou.")
                refresh()
            }
        }
    }

    companion object {
        private const val REQ_SAVE = 1
        private const val REQ_ROLE = 2
    }
}
