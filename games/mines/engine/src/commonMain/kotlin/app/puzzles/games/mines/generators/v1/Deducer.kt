package app.puzzles.games.mines.generators.v1

/** Cells proven to be safe or mines. */
class Deduction(val safe: List<Int>, val mines: List<Int>) {
    val isEmpty: Boolean get() = safe.isEmpty() && mines.isEmpty()
}

/** "[mines] of these hidden [cells] are mines". */
internal class Constraint(val cells: List<Int>, val mines: Int)

/**
 * Logic-only solver over what the player can see: single-cell rules, then subset rules, then
 * enumeration of the frontier combined with the total mine count. Sound: it never guesses.
 */
class Deducer(private val grid: Grid, private val totalMines: Int) {
    /** [numbers] holds each revealed cell's count or [HIDDEN]; [knownMines] marks hidden cells already proven. */
    fun deduce(numbers: IntArray, knownMines: BooleanArray): Deduction {
        val constraints = constraints(numbers, knownMines)
        return singles(constraints).takeUnless { it.isEmpty }
            ?: subsets(constraints).takeUnless { it.isEmpty }
            ?: enumerate(constraints, numbers, knownMines)
    }

    private fun enumerate(constraints: List<Constraint>, numbers: IntArray, knownMines: BooleanArray): Deduction {
        val unknown = (0 until grid.cells).filter { numbers[it] == HIDDEN && !knownMines[it] }
        return Frontier(constraints, unknown, totalMines - knownMines.count { it }).deduce()
    }

    private fun constraints(numbers: IntArray, knownMines: BooleanArray): List<Constraint> = buildList {
        for (cell in 0 until grid.cells) {
            if (numbers[cell] == HIDDEN) continue
            var mines = numbers[cell]
            val hidden = ArrayList<Int>(8)
            for (next in grid.neighbours[cell]) {
                if (knownMines[next]) {
                    mines--
                } else if (numbers[next] == HIDDEN) {
                    hidden.add(next)
                }
            }
            if (hidden.isNotEmpty()) add(Constraint(hidden, mines))
        }
    }

    private fun singles(constraints: List<Constraint>): Deduction {
        val safe = LinkedHashSet<Int>()
        val mines = LinkedHashSet<Int>()
        for (c in constraints) {
            if (c.mines == 0) safe.addAll(c.cells)
            if (c.mines == c.cells.size) mines.addAll(c.cells)
        }
        return Deduction(safe.toList(), mines.toList())
    }

    /** When one constraint's cells are inside another's, the difference is a constraint of its own. */
    private fun subsets(constraints: List<Constraint>): Deduction {
        val safe = LinkedHashSet<Int>()
        val mines = LinkedHashSet<Int>()
        val byCell = HashMap<Int, MutableList<Constraint>>()
        for (c in constraints) for (cell in c.cells) byCell.getOrPut(cell) { mutableListOf() }.add(c)
        for (small in constraints) {
            for (large in byCell.getValue(small.cells.first())) {
                if (large.cells.size <= small.cells.size || !large.cells.containsAll(small.cells)) continue
                val rest = large.cells.filter { it !in small.cells }
                val count = large.mines - small.mines
                if (count == 0) safe.addAll(rest)
                if (count == rest.size) mines.addAll(rest)
            }
        }
        return Deduction(safe.toList(), mines.toList())
    }

    companion object {
        const val HIDDEN = -1
    }
}
