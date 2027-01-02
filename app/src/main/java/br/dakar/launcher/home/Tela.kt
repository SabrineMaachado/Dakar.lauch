package br.dakar.launcher.home

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import br.dakar.launcher.dados.Dados
import br.dakar.launcher.grade.Grade
import br.dakar.launcher.grade.Pos
import br.dakar.launcher.sistema.Prefs
import br.dakar.launcher.ui.Tom
import br.dakar.launcher.widgets.Widgets
import org.json.JSONArray
import org.json.JSONObject

enum class Painel { NENHUM, APPS, AJUSTES, PERMISSOES }

/** Estado da tela inicial: layout dos widgets, modo de edição, tema e avisos. Salva tudo nas preferências. */
class Tela(private val ctx: Context) {
    private val prefs = ctx.getSharedPreferences(Prefs.ARQUIVO, Context.MODE_PRIVATE)

    val grade = Grade(12, 6) { Widgets.minimo(it) }
    val dados = Dados(ctx)

    var layout by mutableStateOf(carregarLayout())
        private set
    private val historico = ArrayList<List<Pos>>()

    var editando by mutableStateOf(false)

    /** Painel dos trips aberto sobre a coluna da esquerda (botão Trip da dock). */
    var tripAberto by mutableStateOf(false)
    // Na primeira vez, mostra a tela de permissões.
    var painel by mutableStateOf(if (prefs.getBoolean(Prefs.PERMISSOES_VISTAS, false)) Painel.NENHUM else Painel.PERMISSOES)
    var escuro by mutableStateOf(prefs.getBoolean(Prefs.TEMA_ESCURO, true))
        private set
    var tom by mutableStateOf(Tom.entries.getOrElse(prefs.getInt(Prefs.TOM, Tom.AZUL.ordinal)) { Tom.AZUL })
        private set
    var navegador by mutableStateOf(prefs.getString(Prefs.NAVEGADOR, "maps") ?: "maps")
        private set
    /** Abrir Waze/Maps ao lado da tela inicial (tela dividida), quando a central deixar. */
    var dividir by mutableStateOf(prefs.getBoolean(Prefs.DIVIDIR, false))
        private set

    var aviso by mutableStateOf("")
        private set
    var avisoN by mutableIntStateOf(0)
        private set

    /** Edição bloqueada acima de 5 km/h. Sem sinal do GPS, fica liberada. */
    val bloqueado get() = (dados.gps.velocidade ?: 0) > 5

    fun permissoesVistas() {
        prefs.edit().putBoolean(Prefs.PERMISSOES_VISTAS, true).commit()
        painel = Painel.NENHUM
    }

    fun avisar(t: String) {
        aviso = t
        avisoN++
    }

    fun entrarEdicao(): Boolean {
        if (bloqueado) {
            avisar("Edição bloqueada com o carro em movimento.")
            return false
        }
        editando = true
        return true
    }

    fun sairEdicao() {
        editando = false
    }

    /** Aplica um novo layout, guardando o anterior para Desfazer, e salva na hora. */
    fun aplicar(novo: List<Pos>) {
        if (novo == layout) return
        historico.add(layout)
        if (historico.size > 30) historico.removeAt(0)
        layout = novo
        salvarLayout()
    }

    fun desfazer() {
        if (historico.isEmpty()) {
            avisar("Nada para desfazer.")
            return
        }
        layout = historico.removeAt(historico.size - 1)
        salvarLayout()
    }

    fun restaurar() = aplicar(Widgets.inicial)

    fun remover(id: String) = aplicar(layout.filter { it.id != id })

    fun acrescentar(tipo: String) {
        val def = Widgets.de(tipo) ?: return
        val r = grade.acrescentar(tipo, tipo, def.padrao, layout)
        if (r == null) avisar("Sem espaço. Remova ou diminua um widget primeiro.") else aplicar(r)
    }

    fun faltando() = Widgets.todos.filter { d -> layout.none { it.tipo == d.tipo } }

    fun mudarTema(escuro: Boolean) {
        this.escuro = escuro
        prefs.edit().putBoolean(Prefs.TEMA_ESCURO, escuro).commit()
    }

    fun mudarTom(t: Tom) {
        tom = t
        prefs.edit().putInt(Prefs.TOM, t.ordinal).commit()
    }

    /** Tocar a última música sozinho ao ligar a central. */
    var tocarAoLigar by mutableStateOf(prefs.getBoolean(Prefs.TOCAR_AO_LIGAR, true))
        private set

    fun mudarTocarAoLigar(v: Boolean) {
        tocarAoLigar = v
        prefs.edit().putBoolean(Prefs.TOCAR_AO_LIGAR, v).commit()
    }

    /** De dia (6h às 18h), ao ligar: brilho no máximo e volume 20. */
    var diaAoLigar by mutableStateOf(prefs.getBoolean(Prefs.DIA_AO_LIGAR, true))
        private set

    fun mudarDiaAoLigar(v: Boolean) {
        diaAoLigar = v
        prefs.edit().putBoolean(Prefs.DIA_AO_LIGAR, v).commit()
    }

    /** Aumenta quando o modo "ao lado" é ligado nos Ajustes: a tela inicial começa a divisão. */
    var pedidoDividir by mutableIntStateOf(0)
        private set

    fun mudarDividir(v: Boolean) {
        dividir = v
        prefs.edit().putBoolean(Prefs.DIVIDIR, v).commit()
        if (v) {
            br.dakar.launcher.sistema.Dividir.pausado = false
            painel = Painel.NENHUM
            pedidoDividir++
        }
    }

    fun mudarNavegador(n: String) {
        navegador = n
        prefs.edit().putString(Prefs.NAVEGADOR, n).commit()
    }

    // ---------------------------------------------------------------- persistência

    private fun salvarLayout() {
        val a = JSONArray()
        for (p in layout) a.put(JSONObject().put("id", p.id).put("tipo", p.tipo).put("x", p.x).put("y", p.y).put("w", p.w).put("h", p.h))
        // commit(), não apply(): o carro pode desligar logo depois.
        prefs.edit().putString(Prefs.LAYOUT, a.toString()).commit()
    }

    private fun carregarLayout(): List<Pos> {
        val s = prefs.getString(Prefs.LAYOUT, null) ?: return Widgets.inicial
        return try {
            val a = JSONArray(s)
            val l = (0 until a.length()).map {
                val o = a.getJSONObject(it)
                Pos(o.getString("id"), o.getString("tipo"), o.getInt("x"), o.getInt("y"), o.getInt("w"), o.getInt("h"))
            }
            if (valido(l)) l else Widgets.inicial
        } catch (_: Exception) {
            Widgets.inicial
        }
    }

    private fun valido(l: List<Pos>): Boolean {
        if (l.map { it.id }.toSet().size != l.size) return false
        for (p in l) {
            if (Widgets.de(p.tipo) == null || !grade.dentro(p)) return false
            val m = Widgets.minimo(p.tipo)
            if (p.w < m.w || p.h < m.h) return false
            if (l.any { it !== p && it.colide(p) }) return false
        }
        return true
    }
}
