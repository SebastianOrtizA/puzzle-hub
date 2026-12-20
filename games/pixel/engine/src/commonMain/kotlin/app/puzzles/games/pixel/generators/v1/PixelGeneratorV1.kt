@file:Suppress("ReturnCount")

package app.puzzles.games.pixel.generators.v1

import app.puzzles.core.engine.random.Pcg32
import app.puzzles.core.engine.random.SplitMix64

/** Levels of generator v1: the grid side and how much of the picture is ink (per mille). */
object Level {
    const val EASY = 0
    const val MEDIUM = 1
    const val HARD = 2

    val SIZES = intArrayOf(5, 10, 15)
    internal val INK_PER_MILLE = intArrayOf(600, 550, 550)
}

/**
 * FROZEN once released: never edit, add a `v2` package instead. Draws a blobby random picture, and keeps it only if
 * plain line logic solves it from the clues alone (which also makes the solution unique); when it does not, flips
 * one undecided cell and tries again. Returns the picture, 1 = ink and 0 = blank, row-major.
 */
object PixelGeneratorV1 {
    private const val STREAM = 4L
    private const val PER_MILLE = 1000
    private const val ATTEMPTS = 400
    private const val FLIPS = 40

    fun generate(level: Int, seed: Long): IntArray {
        val n = Level.SIZES[level]
        val rng = Pcg32(SplitMix64(seed).nextLong(), STREAM)
        repeat(ATTEMPTS) { _ ->
            val image = draw(n, Level.INK_PER_MILLE[level], rng)
            repeat(FLIPS) { _ ->
                val grid = IntArray(n * n)
                val (rows, cols) = clues(n, image)
                check(Lines.solveGrid(n, rows, cols, grid)) { "a picture contradicts its own clues" }
                val unknown = grid.indices.filter { grid[it] == Cell.UNKNOWN }
                if (unknown.isEmpty()) return image
                val cell = unknown[rng.nextInt(unknown.size)]
                image[cell] = 1 - image[cell]
            }
        }
        error("no picture of side $n for seed $seed")
    }

    fun clues(n: Int, image: IntArray): Pair<List<List<Int>>, List<List<Int>>> {
        val rows = List(n) { r -> Lines.clue(IntArray(n) { if (image[r * n + it] == 1) Cell.FILLED else Cell.EMPTY }) }
        val cols = List(n) { c -> Lines.clue(IntArray(n) { if (image[it * n + c] == 1) Cell.FILLED else Cell.EMPTY }) }
        return rows to cols
    }

    /** Random ink, then one smoothing pass (each cell takes the majority of its 3x3 block) so that blobs appear. */
    private fun draw(n: Int, ink: Int, rng: Pcg32): IntArray {
        val raw = IntArray(n * n) { if (rng.nextInt(PER_MILLE) < ink) 1 else 0 }
        return IntArray(n * n) { i ->
            var sum = 0
            var count = 0
            for (dr in -1..1) {
                for (dc in -1..1) {
                    val r = i / n + dr
                    val c = i % n + dc
                    if (r in 0 until n && c in 0 until n) {
                        sum += raw[r * n + c]
                        count++
                    }
                }
            }
            when {
                sum * 2 > count -> 1
                sum * 2 < count -> 0
                else -> raw[i]
            }
        }
    }
}
