package app.puzzles.games.sudoku.generators.v1

import app.puzzles.core.engine.random.Pcg32
import app.puzzles.core.engine.random.SplitMix64
import kotlin.coroutines.cancellation.CancellationException

/**
 * Fills a random solved grid, then removes clues in 180-degree symmetric pairs for as long as
 * [LogicSolver] can still finish the puzzle at the requested level. Retries until the puzzle needs
 * exactly that level. Everything in this package shapes the output: once released, never edit it.
 */
object SudokuGeneratorV1 {
    private const val STREAM = 1L
    private const val EASY_MIN_CLUES = 38

    /** [level] is a [Level]. Returns 81 givens, 0 = empty. */
    fun generate(level: Int, seed: Long, isActive: () -> Boolean = { true }): List<Int> {
        require(level in Level.EASY..Level.EXPERT) { "unknown level $level" }
        val rng = Pcg32(SplitMix64(seed).nextLong(), STREAM)
        while (true) {
            if (!isActive()) throw CancellationException("generation cancelled")
            val puzzle = dig(solvedGrid(rng), level, rng)
            if (LogicSolver.solve(Candidates(puzzle), level) == level) return puzzle
        }
    }

    private fun solvedGrid(rng: Pcg32): List<Int> {
        val grid = IntArray(Grid.CELLS)
        check(fill(grid, 0, rng))
        return grid.toList()
    }

    private fun fill(grid: IntArray, cell: Int, rng: Pcg32): Boolean {
        if (cell == Grid.CELLS) return true
        val digits = IntArray(Grid.SIDE) { it + 1 }
        rng.shuffle(digits)
        val filled = digits.any { digit ->
            Grid.peers[cell].none { grid[it] == digit } &&
                run {
                    grid[cell] = digit
                    fill(grid, cell + 1, rng)
                }
        }
        if (!filled) grid[cell] = 0
        return filled
    }

    private fun dig(solution: List<Int>, level: Int, rng: Pcg32): List<Int> {
        val puzzle = solution.toMutableList()
        // One index per symmetric pair; the centre cell pairs with itself.
        val order = IntArray(Grid.CELLS / 2 + 1) { it }
        rng.shuffle(order)
        val minClues = if (level == Level.EASY) EASY_MIN_CLUES else 0
        var clues = Grid.CELLS
        for (cell in order) {
            val pair = setOf(cell, Grid.CELLS - 1 - cell)
            if (clues - pair.size < minClues) continue
            for (i in pair) puzzle[i] = 0
            if (LogicSolver.solve(Candidates(puzzle), level) == null) {
                for (i in pair) puzzle[i] = solution[i]
            } else {
                clues -= pair.size
            }
        }
        return puzzle
    }
}
