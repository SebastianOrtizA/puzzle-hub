@file:Suppress("ReturnCount", "NestedBlockDepth", "LoopWithTooManyJumpStatements")

package app.puzzles.games.killer.generators.v1

import app.puzzles.core.engine.random.Pcg32
import app.puzzles.core.engine.random.SplitMix64
import kotlin.coroutines.cancellation.CancellationException

/** A Killer puzzle: [cageOf] is the cage id (0 until [sums] size) of each cell, [sums] the total of each cage. */
class KillerPuzzle(val cageOf: IntArray, val sums: IntArray)

/**
 * FROZEN once released: never edit, add a `v2` package instead.
 *
 * Fills a random solved grid, grows connected cages over it (no digit twice in a cage, sizes drawn from the level's
 * weights), then checks with [KillerSolver] that exactly one grid fits. While the layout has more than one solution,
 * a cell where two solutions differ becomes a cage of its own (a given). A layout the solver cannot settle within
 * [MAX_NODES] steps is thrown away, so every puzzle can be checked quickly.
 */
object KillerGeneratorV1 {
    private const val STREAM = 0x4B494C4CL
    private const val MAX_NODES = 10_000
    private const val MAX_FIXES = 60

    fun generate(level: Int, seed: Long, isActive: () -> Boolean = { true }): KillerPuzzle {
        require(level in Level.EASY..Level.HARD) { "unknown level $level" }
        val rng = Pcg32(SplitMix64(seed).nextLong(), STREAM)
        while (true) {
            if (!isActive()) throw CancellationException("generation cancelled")
            val solution = solvedGrid(rng)
            var cageOf = growCages(solution, level, rng)
            repeat(MAX_FIXES) { _ ->
                val puzzle = puzzleOf(cageOf, solution)
                val result = KillerSolver(puzzle.cageOf, puzzle.sums).search(2, MAX_NODES)
                if (result.aborted) return@repeat
                if (result.solutions.size == 1) return puzzle
                val (a, b) = result.solutions
                val cell = (0 until KillerGrid.CELLS).first { c -> a[c] != b[c] }
                cageOf = split(cageOf, cell)
            }
        }
    }

    private fun puzzleOf(cageOf: IntArray, solution: IntArray): KillerPuzzle {
        val sums = IntArray(cageOf.max() + 1)
        for (i in cageOf.indices) sums[cageOf[i]] += solution[i]
        return KillerPuzzle(cageOf, sums)
    }

    private fun solvedGrid(rng: Pcg32): IntArray {
        val grid = IntArray(KillerGrid.CELLS)
        check(fill(grid, 0, rng))
        return grid
    }

    private fun fill(grid: IntArray, cell: Int, rng: Pcg32): Boolean {
        if (cell == KillerGrid.CELLS) return true
        val digits = IntArray(KillerGrid.SIDE) { it + 1 }
        rng.shuffle(digits)
        val filled = digits.any { digit ->
            KillerGrid.peers[cell].none { grid[it] == digit } &&
                run {
                    grid[cell] = digit
                    fill(grid, cell + 1, rng)
                }
        }
        if (!filled) grid[cell] = 0
        return filled
    }

    private fun pickSize(level: Int, rng: Pcg32): Int {
        val weights = Level.WEIGHTS[level]
        var roll = rng.nextInt(weights.sum())
        for (i in weights.indices) {
            if (roll < weights[i]) return i + 1
            roll -= weights[i]
        }
        return 1
    }

    private fun growCages(solution: IntArray, level: Int, rng: Pcg32): IntArray {
        val cageOf = IntArray(KillerGrid.CELLS) { -1 }
        val order = IntArray(KillerGrid.CELLS) { it }
        rng.shuffle(order)
        var next = 0
        for (start in order) {
            if (cageOf[start] != -1) continue
            val cells = mutableListOf(start)
            var digits = KillerGrid.bit(solution[start])
            cageOf[start] = next
            val size = pickSize(level, rng)
            while (cells.size < size) {
                val options = cells.flatMap { KillerGrid.neighbours[it] }.distinct()
                    .filter { cageOf[it] == -1 && digits and KillerGrid.bit(solution[it]) == 0 }
                if (options.isEmpty()) break
                val cell = options[rng.nextInt(options.size)]
                cageOf[cell] = next
                cells += cell
                digits = digits or KillerGrid.bit(solution[cell])
            }
            next++
        }
        return cageOf
    }

    /** Makes [cell] a cage of its own; the rest of its old cage is cut into connected pieces. */
    private fun split(cageOf: IntArray, cell: Int): IntArray {
        val ids = cageOf.copyOf()
        ids[cell] = ids.max() + 1
        val out = IntArray(KillerGrid.CELLS) { -1 }
        var next = 0
        for (start in 0 until KillerGrid.CELLS) {
            if (out[start] != -1) continue
            val stack = mutableListOf(start)
            out[start] = next
            while (stack.isNotEmpty()) {
                val at = stack.removeAt(stack.size - 1)
                for (n in KillerGrid.neighbours[at]) {
                    if (out[n] == -1 && ids[n] == ids[start]) {
                        out[n] = next
                        stack += n
                    }
                }
            }
            next++
        }
        return out
    }
}
