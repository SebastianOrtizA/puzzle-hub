@file:Suppress("ReturnCount", "CyclomaticComplexMethod", "NestedBlockDepth", "LoopWithTooManyJumpStatements")

package app.puzzles.games.binary.generators.v1

import app.puzzles.core.engine.random.Pcg32
import app.puzzles.core.engine.random.SplitMix64

/** Levels of generator v1: the grid side, the share of cells kept at least (per mille) and whether logic alone must solve it. */
object Level {
    const val EASY = 0
    const val MEDIUM = 1
    const val HARD = 2

    val SIZES = intArrayOf(6, 8, 10)
    internal val KEEP_PER_MILLE = intArrayOf(500, 380, 0)
    internal val LOGIC_ONLY = booleanArrayOf(true, true, false)
}

/**
 * FROZEN once released: never edit, add a `v2` package instead. Fills a random valid grid cell by cell, then
 * takes cells out in random order for as long as the solution stays unique (and, on the lower levels, solvable
 * by the plain rules). Returns the givens, 0 = empty.
 */
object BinaryGeneratorV1 {
    private const val STREAM = 3L
    private const val PER_MILLE = 1000

    fun generate(level: Int, seed: Long): IntArray {
        val n = Level.SIZES[level]
        val logic = Logic(n)
        val rng = Pcg32(SplitMix64(seed).nextLong(), STREAM)
        val givens = fill(n, rng)
        val order = MutableList(n * n) { it }
        rng.shuffle(order)
        val floor = (n * n * Level.KEEP_PER_MILLE[level] + PER_MILLE - 1) / PER_MILLE
        var kept = n * n
        for (cell in order) {
            if (kept <= floor) break
            val symbol = givens[cell]
            givens[cell] = 0
            val fine = logic.countSolutions(givens, 2) == 1 && (!Level.LOGIC_ONLY[level] || logic.solvesByLogic(givens))
            if (fine) kept-- else givens[cell] = symbol
        }
        return givens
    }

    /** A random complete grid that obeys every rule, by backtracking. */
    private fun fill(n: Int, rng: Pcg32): IntArray {
        val v = IntArray(n * n)
        fun fits(i: Int): Boolean {
            val r = i / n
            val c = i % n
            val s = v[i]
            if (c >= 2 && v[i - 1] == s && v[i - 2] == s) return false
            if (r >= 2 && v[i - n] == s && v[i - 2 * n] == s) return false
            if ((0 until c + 1).count { v[r * n + it] == s } > n / 2) return false
            if ((0..r).count { v[it * n + c] == s } > n / 2) return false
            if (c == n - 1 && (0 until r).any { o -> (0 until n).all { v[o * n + it] == v[r * n + it] } }) return false
            if (r == n - 1 && (0 until c).any { o -> (0 until n).all { v[it * n + o] == v[it * n + c] } }) return false
            return true
        }

        fun place(i: Int): Boolean {
            if (i == n * n) return true
            val first = 1 + rng.nextInt(2)
            for (s in intArrayOf(first, Logic.other(first))) {
                v[i] = s
                if (fits(i) && place(i + 1)) return true
            }
            v[i] = 0
            return false
        }
        check(place(0)) { "no grid of side $n" }
        return v
    }
}
