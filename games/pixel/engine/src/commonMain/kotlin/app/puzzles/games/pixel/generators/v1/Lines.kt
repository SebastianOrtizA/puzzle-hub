@file:Suppress("ReturnCount", "CyclomaticComplexMethod", "NestedBlockDepth")

package app.puzzles.games.pixel.generators.v1

/** Cell codes shared by the solver and the game: unknown, filled, empty (crossed). */
object Cell {
    const val UNKNOWN = 0
    const val FILLED = 1
    const val EMPTY = 2
}

/** Line logic for clues: what every arrangement of the blocks agrees on. Pure and tiny (lines hold at most 15 cells). */
object Lines {
    /** The block lengths of a line of 0/non-0 cells (non-0 = filled). */
    fun clue(cells: IntArray): List<Int> {
        val out = ArrayList<Int>()
        var run = 0
        for (c in cells) {
            if (c == Cell.FILLED) {
                run++
            } else if (run > 0) {
                out += run
                run = 0
            }
        }
        if (run > 0) out += run
        return out
    }

    /**
     * Fixes every cell of [line] that all arrangements of [clue] that fit what is already known agree on.
     * Returns false when no arrangement fits (the marks contradict the clue).
     */
    fun solve(line: IntArray, clue: List<Int>): Boolean {
        val n = line.size
        val b = clue.size
        // ok[i][k]: cells i.. can be completed having placed k blocks, with cell i free to start a block.
        val ok = Array(n + 2) { BooleanArray(b + 1) }
        ok[n][b] = true
        ok[n + 1][b] = true
        for (i in n - 1 downTo 0) {
            for (k in b downTo 0) {
                var good = line[i] != Cell.FILLED && ok[i + 1][k]
                if (!good && k < b && fits(line, i, clue[k])) good = ok[next(n, i, clue[k])][k + 1]
                ok[i][k] = good
            }
        }
        if (!ok[0][0]) return false
        val canFill = BooleanArray(n)
        val canEmpty = BooleanArray(n)
        val reach = Array(n + 2) { BooleanArray(b + 1) }
        reach[0][0] = true
        for (i in 0 until n) {
            for (k in 0..b) {
                if (!reach[i][k]) continue
                if (line[i] != Cell.FILLED && ok[i + 1][k]) {
                    canEmpty[i] = true
                    reach[i + 1][k] = true
                }
                if (k < b && fits(line, i, clue[k])) {
                    val to = next(n, i, clue[k])
                    if (ok[to][k + 1]) {
                        for (j in i until i + clue[k]) canFill[j] = true
                        if (i + clue[k] < n) canEmpty[i + clue[k]] = true
                        reach[to][k + 1] = true
                    }
                }
            }
        }
        for (i in 0 until n) {
            if (line[i] != Cell.UNKNOWN) continue
            if (canFill[i] && !canEmpty[i]) line[i] = Cell.FILLED
            if (canEmpty[i] && !canFill[i]) line[i] = Cell.EMPTY
        }
        return true
    }

    /** A block of [len] fits at [i]: no known-empty cell inside, and the cell after it is not known-filled. */
    private fun fits(line: IntArray, i: Int, len: Int): Boolean {
        if (i + len > line.size) return false
        for (j in i until i + len) if (line[j] == Cell.EMPTY) return false
        return i + len == line.size || line[i + len] != Cell.FILLED
    }

    /** Where the search goes on after a block of [len] at [i]: past the one cell that must separate it from the next. */
    private fun next(n: Int, i: Int, len: Int) = if (i + len >= n) n + 1 else i + len + 1

    /**
     * Repeats [solve] on every row and column of the [n] by [n] [grid] (row-major, updated in place) until nothing
     * changes. Returns false on a contradiction.
     */
    fun solveGrid(n: Int, rows: List<List<Int>>, cols: List<List<Int>>, grid: IntArray): Boolean {
        var changed = true
        val line = IntArray(n)
        while (changed) {
            changed = false
            for (axis in 0..1) {
                for (index in 0 until n) {
                    for (j in 0 until n) line[j] = grid[at(n, axis, index, j)]
                    val before = line.copyOf()
                    if (!solve(line, if (axis == 0) rows[index] else cols[index])) return false
                    for (j in 0 until n) {
                        if (line[j] != before[j]) {
                            grid[at(n, axis, index, j)] = line[j]
                            changed = true
                        }
                    }
                }
            }
        }
        return true
    }

    /** The picture the clues allow, or null when line logic does not settle it. */
    fun solution(n: Int, rows: List<List<Int>>, cols: List<List<Int>>): IntArray? {
        val grid = IntArray(n * n)
        return if (solveGrid(n, rows, cols, grid) && grid.none { it == Cell.UNKNOWN }) grid else null
    }

    /** A cell one line settles from the [marks]: its index, its new code, and whether the line is a row. */
    class Step(val cell: Int, val code: Int, val inRow: Boolean)

    /** The first cell that a single row or column forces given the [marks] (row-major, not changed), or null. */
    fun firstStep(n: Int, rows: List<List<Int>>, cols: List<List<Int>>, marks: IntArray): Step? {
        val line = IntArray(n)
        for (axis in 0..1) {
            for (index in 0 until n) {
                for (j in 0 until n) line[j] = marks[at(n, axis, index, j)]
                solve(line, if (axis == 0) rows[index] else cols[index])
                for (j in 0 until n) {
                    val cell = at(n, axis, index, j)
                    if (marks[cell] == Cell.UNKNOWN && line[j] != Cell.UNKNOWN) return Step(cell, line[j], axis == 0)
                }
            }
        }
        return null
    }

    /** Index in the grid of cell [j] of row (axis 0) or column (axis 1) [index]. */
    fun at(n: Int, axis: Int, index: Int, j: Int) = if (axis == 0) index * n + j else j * n + index
}
