package app.puzzles.games.mines.generators.v1

private const val NODE_BUDGET = 200_000

/** What the solutions of one independent part of the frontier allow, per number of mines used in it. */
private class Component(val cells: IntArray) {
    val possible = BooleanArray(cells.size + 1)
    val canBeMine = Array(cells.size + 1) { BooleanArray(cells.size) }
    val canBeSafe = Array(cells.size + 1) { BooleanArray(cells.size) }

    /** Gave up searching: assume anything is possible, which can only hide deductions. */
    fun assumeAnything() {
        possible.fill(true)
        for (k in possible.indices) {
            canBeMine[k].fill(true)
            canBeSafe[k].fill(true)
        }
    }
}

/**
 * Enumerates every mine arrangement of each connected part of the frontier, then keeps the
 * per-part mine counts that add up with [minesLeft] and the hidden cells no number touches.
 */
internal class Frontier(private val constraints: List<Constraint>, unknown: List<Int>, private val minesLeft: Int) {
    private val byCell = HashMap<Int, MutableList<Int>>().also { map ->
        constraints.forEachIndexed { i, c -> for (cell in c.cells) map.getOrPut(cell) { mutableListOf() }.add(i) }
    }
    private val offFrontier = unknown.filter { it !in byCell }

    fun deduce(): Deduction {
        val components = components()
        for (component in components) search(component)

        // before[i] / after[i]: which mine totals the parts left / right of part i can reach.
        val before = Array(components.size + 1) { BooleanArray(minesLeft + 1) }
        val after = Array(components.size + 1) { BooleanArray(minesLeft + 1) }
        before[0][0] = true
        after[components.size][0] = true
        for (i in components.indices) add(before[i], components[i], before[i + 1])
        for (i in components.indices.reversed()) add(after[i + 1], components[i], after[i])

        val safe = mutableListOf<Int>()
        val mines = mutableListOf<Int>()
        components.forEachIndexed { i, component -> resolve(component, before[i], after[i + 1], safe, mines) }
        resolveOffFrontier(before[components.size], safe, mines)
        return Deduction(safe, mines)
    }

    private fun add(totals: BooleanArray, component: Component, into: BooleanArray) {
        for (total in totals.indices) {
            if (!totals[total]) continue
            for (k in component.possible.indices) {
                if (component.possible[k] && total + k <= minesLeft) into[total + k] = true
            }
        }
    }

    /** Whether [total] mines on the frontier leaves a legal number for the other hidden cells. */
    private fun fits(total: Int) = minesLeft - total in 0..offFrontier.size

    private fun resolve(component: Component, before: BooleanArray, after: BooleanArray, safe: MutableList<Int>, mines: MutableList<Int>) {
        val left = before.indices.filter { before[it] }
        val right = after.indices.filter { after[it] }
        val valid = component.possible.indices.filter { k ->
            component.possible[k] && left.any { a -> right.any { b -> fits(a + k + b) } }
        }
        for (i in component.cells.indices) {
            if (valid.none { component.canBeMine[it][i] }) safe.add(component.cells[i])
            if (valid.none { component.canBeSafe[it][i] }) mines.add(component.cells[i])
        }
    }

    private fun resolveOffFrontier(totals: BooleanArray, safe: MutableList<Int>, mines: MutableList<Int>) {
        if (offFrontier.isEmpty()) return
        val left = totals.indices.filter { totals[it] && fits(it) }.map { minesLeft - it }
        if (left.all { it == 0 }) safe.addAll(offFrontier)
        if (left.all { it == offFrontier.size }) mines.addAll(offFrontier)
    }

    /** Cells that share a constraint, directly or in a chain, in breadth-first order. */
    private fun components(): List<Component> {
        val seen = HashSet<Int>()
        val result = mutableListOf<Component>()
        for (constraint in constraints) {
            val start = constraint.cells.first()
            if (!seen.add(start)) continue
            val cells = mutableListOf(start)
            var next = 0
            while (next < cells.size) {
                for (i in byCell.getValue(cells[next++])) {
                    for (cell in constraints[i].cells) if (seen.add(cell)) cells.add(cell)
                }
            }
            result.add(Component(cells.toIntArray()))
        }
        return result
    }

    private fun search(component: Component) {
        if (!Search(component).visit(0, 0)) component.assumeAnything()
    }

    /** Depth-first over the cells of [component], pruning as soon as a number cannot be met. */
    private inner class Search(private val component: Component) {
        private val need = IntArray(constraints.size) { constraints[it].mines }
        private val open = IntArray(constraints.size) { constraints[it].cells.size }
        private val touching = Array(component.cells.size) { byCell.getValue(component.cells[it]).toIntArray() }
        private val mine = BooleanArray(component.cells.size)
        private var nodes = 0

        /** False if the node budget ran out. */
        fun visit(index: Int, used: Int): Boolean = when {
            ++nodes > NODE_BUDGET -> false
            index == component.cells.size -> {
                record(used)
                true
            }
            else -> (0..1).all { value -> !canPlace(index, value, used) || place(index, value, used) }
        }

        private fun canPlace(index: Int, value: Int, used: Int) =
            used + value <= minesLeft && touching[index].all { need[it] - value in 0 until open[it] }

        private fun place(index: Int, value: Int, used: Int): Boolean {
            for (i in touching[index]) {
                need[i] -= value
                open[i]--
            }
            mine[index] = value == 1
            val complete = visit(index + 1, used + value)
            for (i in touching[index]) {
                need[i] += value
                open[i]++
            }
            return complete
        }

        private fun record(used: Int) {
            component.possible[used] = true
            for (i in mine.indices) {
                if (mine[i]) component.canBeMine[used][i] = true else component.canBeSafe[used][i] = true
            }
        }
    }
}
