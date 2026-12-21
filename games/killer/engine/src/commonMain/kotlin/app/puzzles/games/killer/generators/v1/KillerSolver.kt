@file:Suppress("ReturnCount", "CyclomaticComplexMethod", "NestedBlockDepth", "LoopWithTooManyJumpStatements")

package app.puzzles.games.killer.generators.v1

/** What [KillerSolver.search] found: up to the asked number of solutions, or [aborted] when the node limit was hit first. */
class SearchResult(val solutions: List<IntArray>, val aborted: Boolean)

/**
 * FROZEN once released: never edit, add a `v2` package instead.
 *
 * Backtracking solver for a 9 x 9 grid cut into cages ([cageOf] gives each cell's cage id, [sums] each cage's total).
 * Digits do not repeat in a row, column, box or cage. Picks the cell with the fewest candidates each step.
 */
class KillerSolver(private val cageOf: IntArray, private val sums: IntArray) {
    private val rowUsed = IntArray(KillerGrid.SIDE)
    private val colUsed = IntArray(KillerGrid.SIDE)
    private val boxUsed = IntArray(KillerGrid.SIDE)
    private val cageUsed = IntArray(sums.size)
    private val cageSum = IntArray(sums.size)
    private val cageLeft = IntArray(sums.size)
    private val grid = IntArray(KillerGrid.CELLS)
    private var nodes = 0
    private var limit = 0
    private var wanted = 0
    private var aborted = false
    private val found = mutableListOf<IntArray>()

    init {
        for (g in cageOf) cageLeft[g]++
    }

    fun search(maxSolutions: Int, maxNodes: Int): SearchResult {
        wanted = maxSolutions
        limit = maxNodes
        descend(KillerGrid.CELLS)
        return SearchResult(found.toList(), aborted)
    }

    private fun candidates(cell: Int): Int {
        val g = cageOf[cell]
        val left = sums[g] - cageSum[g]
        if (left <= 0 || left > KillerGrid.MAX_SUM) return 0
        return KillerGrid.ALL_DIGITS and
            (rowUsed[cell / KillerGrid.SIDE] or colUsed[cell % KillerGrid.SIDE] or boxUsed[KillerGrid.box(cell)] or cageUsed[g]).inv() and
            KillerGrid.UNION[cageLeft[g]][left]
    }

    private fun descend(empty: Int) {
        if (aborted || found.size >= wanted) return
        if (empty == 0) {
            found += grid.copyOf()
            return
        }
        if (++nodes > limit) {
            aborted = true
            return
        }
        var best = -1
        var bestMask = 0
        var bestCount = Int.MAX_VALUE
        for (cell in 0 until KillerGrid.CELLS) {
            if (grid[cell] != 0) continue
            val mask = candidates(cell)
            val count = mask.countOneBits()
            if (count < bestCount) {
                best = cell
                bestMask = mask
                bestCount = count
                if (count <= 1) break
            }
        }
        if (bestCount == 0) return
        for (digit in KillerGrid.digits(bestMask)) {
            place(best, digit, +1)
            descend(empty - 1)
            place(best, digit, -1)
            if (aborted || found.size >= wanted) return
        }
    }

    private fun place(cell: Int, digit: Int, sign: Int) {
        val bit = KillerGrid.bit(digit)
        val g = cageOf[cell]
        rowUsed[cell / KillerGrid.SIDE] = rowUsed[cell / KillerGrid.SIDE] xor bit
        colUsed[cell % KillerGrid.SIDE] = colUsed[cell % KillerGrid.SIDE] xor bit
        boxUsed[KillerGrid.box(cell)] = boxUsed[KillerGrid.box(cell)] xor bit
        cageUsed[g] = cageUsed[g] xor bit
        cageSum[g] += sign * digit
        cageLeft[g] -= sign
        grid[cell] = if (sign > 0) digit else 0
    }
}
