package br.dakar.launcher.diagnostico

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.util.TypedValue
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import br.dakar.launcher.sistema.Aberturas
import br.dakar.launcher.sistema.Launchers
import java.io.File

/**
 * Informações da central (a tela do teste da etapa 0), aberta pelos Ajustes.
 * Mostra versão real do Android, tela, memória e launchers, e permite trocar a tela inicial.
 */
class DiagnosticoActivity : Activity() {

    private val bg = Color.parseColor("#0A0D10")
    private val ink = Color.parseColor("#F2F5F6")
    private val sub = Color.parseColor("#98A5AD")
    private val fill = Color.parseColor("#1C2329")

    private lateinit var probe: Probe
    private lateinit var status: TextView
    private lateinit var info: LinearLayout
    private var internet: List<Pair<String, String>>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        probe = Probe(this)
        build()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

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
        setPadding(dp(24), 0, dp(24), 0)
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(76)).apply {
            bottomMargin = dp(12)
        }
        setOnClickListener { onClick() }
    }

    private fun build() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(bg)
            setPadding(dp(32), dp(24), dp(32), dp(16))
        }
        info = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val left = ScrollView(this).apply { addView(info) }

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(32), 0, 0, 0)
        }
        status = text("", 22f, ink).apply { setPadding(0, 0, 0, dp(16)) }
        actions.addView(button("Fechar", primary = true) { finish() })
        actions.addView(status)
        actions.addView(button("Testar a internet") { testarInternet() })
        actions.addView(button("Configurações do Dakar") { detalhes(packageName) })
        actions.addView(button("Configurações do Waze") { detalhes("com.waze") })
        actions.addView(button("Configurações do Maps") { detalhes("com.google.android.apps.maps") })
        actions.addView(button("Usar este como tela inicial") {
            say("Pedindo à central…")
            Launchers.makeDefault(this) { say(it); refresh() }
        })
        actions.addView(button("Voltar ao launcher original") { say(Launchers.backToOriginal(this)) })
        actions.addView(button("Escolher tela inicial no Android") { Launchers.openAndroidHomeChooser(this) })
        actions.addView(button("Configurações do Android") { Launchers.open(this, Intent(Settings.ACTION_SETTINGS)) })
        actions.addView(button("Salvar relatório em arquivo") { saveReport() })
        val right = ScrollView(this).apply { addView(actions) }

        root.addView(left, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.7f))
        root.addView(right, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
        setContentView(root)
    }

    private fun sections(): List<Probe.Section> =
        probe.sections().toMutableList().apply {
            add(2, Probe.Section("Aberturas da tela inicial", Aberturas.rows(this@DiagnosticoActivity)))
            internet?.let { add(0, Probe.Section("Teste de internet", it)) }
        }

    /** Testa a internet deste app (mapa, clima) e mostra o resultado no topo da lista. */
    private fun testarInternet() {
        say("Testando a internet… (até 30 segundos)")
        Thread {
            val r = Rede.testar(applicationContext)
            runOnUiThread {
                internet = r
                say("Teste pronto: veja no topo da lista. Tire uma foto e me mande.")
                refresh()
                (info.parent as? ScrollView)?.scrollTo(0, 0)
            }
        }.start()
    }

    private fun refresh() {
        if (!::info.isInitialized) return
        info.removeAllViews()
        info.addView(text("Informações da central", 34f, ink, light = true))
        for (s in sections()) {
            info.addView(text(s.title, 28f, ink, light = true).apply { setPadding(0, dp(24), 0, dp(4)) })
            for ((k, v) in s.rows) {
                info.addView(text(k, 18f, sub).apply { setPadding(0, dp(10), 0, 0) })
                info.addView(text(v, 24f, ink))
            }
        }
    }

    /** Tela do Android com as permissões e o uso de dados de um app. */
    private fun detalhes(pkg: String) {
        val i = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:$pkg"))
        if (!Launchers.open(this, i)) say("Não consegui abrir as configurações deste app.")
    }

    private fun say(msg: String) {
        status.text = msg
    }

    private fun report(): String {
        val sb = StringBuilder("Informações da central\n")
        for (s in sections()) {
            sb.append("\n== ").append(s.title).append(" ==\n")
            for ((k, v) in s.rows) sb.append(k).append(": ").append(v.replace("\n", "\n    ")).append('\n')
        }
        return sb.toString()
    }

    private fun saveReport() {
        val i = Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType("text/plain").putExtra(Intent.EXTRA_TITLE, "relatorio-central.txt")
        try {
            startActivityForResult(i, REQ_SAVE)
        } catch (_: Throwable) {
            saveToAppFolder()
        }
    }

    private fun saveToAppFolder() {
        try {
            val f = File(getExternalFilesDir(null) ?: filesDir, "relatorio-central.txt")
            f.writeText(report())
            say("Relatório salvo em ${f.absolutePath}")
        } catch (e: Throwable) {
            say("Não consegui salvar o relatório. Tire uma foto da tela.")
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQ_SAVE) return
        val uri = data?.data
        if (resultCode != RESULT_OK || uri == null) return
        try {
            contentResolver.openOutputStream(uri)!!.use { it.write(report().toByteArray()) }
            say("Relatório salvo.")
        } catch (_: Throwable) {
            saveToAppFolder()
        }
    }

    companion object {
        private const val REQ_SAVE = 1
    }
}
