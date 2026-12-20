@file:Suppress("ReturnCount", "CyclomaticComplexMethod", "NestedBlockDepth", "LoopWithTooManyJumpStatements")

package app.puzzles.games.binary.generators.v1

/** What the rules force in one cell. [cells] are the ones to highlight; the last is [cell] itself. */
class Deduction(val cell: Int, val value: Int, val reason: String, val cells: List<Int>)

/**
 * FROZEN once released: never edit, add a `v2` package instead.
 *
 * Rules of an [n] x [n] grid, row-major, 0 = empty, 1 and 2 the two symbols: no three equal in a row or a
 * column, each line holds `n / 2` of each symbol, and no two complete rows (or columns) are equal.
 */
class Logic(val n: Int) {
    private val half = n / 2

    /** Rows first, then columns; each is the cell indices of one line. */
    val lines: List<IntArray> =
        List(n) { r -> IntArray(n) { c -> r * n + c } } + List(n) { c -> IntArray(n) { r -> r * n + c } }

    /** Filled cells that break a rule. */
    fun conflicts(v: IntArray): Set<Int> {
        val out = mutableSetOf<Int>()
        for (line in lines) {
            for (i in 0..n - TRIPLE) {
                val x = v[line[i]]
                if (x != 0 && x == v[line[i + 1]] && x == v[line[i + 2]]) {
                    out += line[i]
                    out += line[i + 1]
                    out += line[i + 2]
                }
            }
            for (symbol in 1..2) {
                val cells = line.filter { v[it] == symbol }
                if (cells.size > half) out += cells
            }
        }
        for (kind in 0..1) {
            for (a in 0 until n) {
                for (b in a + 1 until n) {
                    val la = lines[kind * n + a]
                    val lb = lines[kind * n + b]
                    if (la.all { v[it] != 0 } && la.indices.all { v[la[it]] == v[lb[it]] }) {
                        la.forEach { out += it }
                        lb.forEach { out += it }
                    }
                }
            }
        }
        return out
    }

    /** The first cell the rules force, scanning rows then columns; null if plain rules force nothing. */
    fun forced(v: IntArray): Deduction? {
        for ((index, line) in lines.withIndex()) {
            triple(v, line)?.let { return it }
            count(v, line)?.let { return it }
            unique(v, line, index)?.let { return it }
        }
        return null
    }

    private fun triple(v: IntArray, line: IntArray): Deduction? {
        for (i in 0..n - TRIPLE) {
            val a = line[i]
            val b = line[i + 1]
            val c = line[i + 2]
            when {
                v[a] != 0 && v[a] == v[b] && v[c] == 0 -> return Deduction(c, other(v[a]), PAIR, listOf(a, b, c))
                v[b] != 0 && v[b] == v[c] && v[a] == 0 -> return Deduction(a, other(v[b]), PAIR, listOf(b, c, a))
                v[a] != 0 && v[a] == v[c] && v[b] == 0 -> return Deduction(b, other(v[a]), SANDWICH, listOf(a, c, b))
            }
        }
        return null
    }

    private fun count(v: IntArray, line: IntArray): Deduction? {
        for (symbol in 1..2) {
            val own = line.filter { v[it] == symbol }
            if (own.size != half) continue
            val target = line.firstOrNull { v[it] == 0 } ?: continue
            return Deduction(target, other(symbol), COUNT, own + target)
        }
        return null
    }

    /** A line with one gap that would copy a complete line of the same kind must take the other symbol. */
    private fun unique(v: IntArray, line: IntArray, index: Int): Deduction? {
        val empties = line.filter { v[it] == 0 }
        if (empties.size != 1) return null
        val target = empties.first()
        val at = line.indexOf(target)
        val kind = index / n
        for (b in 0 until n) {
            val rival = lines[kind * n + b]
            if (rival === line || rival.any { v[it] == 0 }) continue
            if (line.indices.all { it == at || v[line[it]] == v[rival[it]] }) {
                return Deduction(target, other(v[rival[at]]), UNIQUE, rival.toList() + target)
            }
        }
        return null
    }

    /** True if the rules above alone fill the whole grid. */
    fun solvesByLogic(start: IntArray): Boolean {
        val v = start.copyOf()
        propagate(v)
        return v.none { it == 0 } && conflicts(v).isEmpty()
    }

    /** The number of solutions, counting no more than [limit]. */
    fun countSolutions(start: IntArray, limit: Int): Int = search(start.copyOf(), limit, null)

    /** The solution of a grid that has exactly one, or null. */
    fun solution(start: IntArray): IntArray? {
        val found = arrayOfNulls<IntArray>(1)
        return if (search(start.copyOf(), 2, found) == 1) found[0] else null
    }

    private fun propagate(v: IntArray): List<Int> {
        val changed = mutableListOf<Int>()
        while (true) {
            val step = forced(v) ?: return changed
            v[step.cell] = step.value
            changed += step.cell
            // A contradiction can only make the forced cells worse; stop and let the caller see the conflicts.
            if (conflicts(v).isNotEmpty()) return changed
        }
    }

    private fun search(v: IntArray, limit: Int, found: Array<IntArray?>?): Int {
        val changed = propagate(v)
        var total = 0
        if (conflicts(v).isEmpty()) {
            val empty = v.indexOf(0)
            if (empty < 0) {
                total = 1
                if (found != null && found[0] == null) found[0] = v.copyOf()
            } else {
                for (symbol in 1..2) {
                    v[empty] = symbol
                    total += search(v, limit - total, found)
                    v[empty] = 0
                    if (total >= limit) break
                }
            }
        }
        for (cell in changed) v[cell] = 0
        return total
    }

    companion object {
        const val PAIR = "binary_hint_pair"
        const val SANDWICH = "binary_hint_sandwich"
        const val COUNT = "binary_hint_count"
        const val UNIQUE = "binary_hint_unique"
        private const val TRIPLE = 3
        private const val SYMBOL_SUM = 3

        fun other(symbol: Int) = SYMBOL_SUM - symbol
    }
}
