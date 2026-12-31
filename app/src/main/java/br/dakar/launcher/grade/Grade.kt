package br.dakar.launcher.grade

import kotlin.math.abs

/** Tamanho em células da grade. */
data class Tam(val w: Int, val h: Int)

/**
 * Posição de um widget na grade, em células. [id] é único na tela; [tipo] diz qual widget é
 * (hoje são iguais; widgets de outros apps terão um id por instância).
 */
data class Pos(val id: String, val tipo: String, val x: Int, val y: Int, val w: Int, val h: Int) {
    val area get() = w * h
    fun colide(o: Pos) = x < o.x + o.w && o.x < x + w && y < o.y + o.h && o.y < y + h
}

/**
 * Grade de [cols] × [rows] células acima da dock. Regras do encaixe:
 * - tudo fica dentro da grade;
 * - se um widget invadir outro, o vizinho encolhe ou muda de lugar, nunca abaixo do mínimo;
 * - se não couber, devolve null e quem chamou mantém o layout anterior.
 */
class Grade(val cols: Int = 12, val rows: Int = 6, private val minimo: (String) -> Tam) {

    fun dentro(p: Pos) = p.x >= 0 && p.y >= 0 && p.x + p.w <= cols && p.y + p.h <= rows

    /** Encaixa [n] no layout [lista]. Devolve o novo layout ou null se não couber. */
    fun encaixar(n: Pos, lista: List<Pos>): List<Pos>? {
        val m = minimo(n.tipo)
        if (!dentro(n) || n.w < m.w || n.h < m.h) return null
        val resto = lista.filter { it.id != n.id }
        val feito = mutableListOf(n).apply { addAll(resto.filter { !it.colide(n) }) }
        // Os maiores primeiro: têm menos lugares onde caber.
        for (o in resto.filter { it.colide(n) }.sortedByDescending { it.area }) {
            val (mw, mh) = minimo(o.tipo)
            var melhor: Pos? = null
            var nota = Int.MIN_VALUE
            for (w in mw..maxOf(mw, o.w)) for (h in mh..maxOf(mh, o.h)) {
                for (x in 0..cols - w) for (y in 0..rows - h) {
                    val r = o.copy(x = x, y = y, w = w, h = h)
                    if (feito.any { it.colide(r) }) continue
                    // Prefere manter o tamanho e ficar perto de onde estava (em meias células).
                    val s = w * h * 20 - abs(2 * x + w - 2 * o.x - o.w) - abs(2 * y + h - 2 * o.y - o.h)
                    if (s > nota) { nota = s; melhor = r }
                }
            }
            feito.add(melhor ?: return null)
        }
        val porId = feito.associateBy { it.id }
        val novo = lista.map { porId.getValue(it.id) }
        return if (lista.any { it.id == n.id }) novo else novo + n
    }

    /**
     * Acrescenta um widget novo: primeiro num espaço livre (tamanho padrão, depois mínimo);
     * senão, empurrando os outros, escolhendo o arranjo que mantém mais área ocupada.
     */
    fun acrescentar(id: String, tipo: String, padrao: Tam, lista: List<Pos>): List<Pos>? {
        for (t in listOf(padrao, minimo(tipo)).distinct()) {
            for (y in 0..rows - t.h) for (x in 0..cols - t.w) {
                val p = Pos(id, tipo, x, y, t.w, t.h)
                if (lista.none { it.colide(p) }) return lista + p
            }
        }
        val m = minimo(tipo)
        var melhor: List<Pos>? = null
        var area = -1
        for (y in rows - m.h downTo 0) for (x in 0..cols - m.w) {
            val r = encaixar(Pos(id, tipo, x, y, m.w, m.h), lista) ?: continue
            val a = r.sumOf { it.area }
            if (a > area) { area = a; melhor = r }
        }
        return melhor
    }
}
