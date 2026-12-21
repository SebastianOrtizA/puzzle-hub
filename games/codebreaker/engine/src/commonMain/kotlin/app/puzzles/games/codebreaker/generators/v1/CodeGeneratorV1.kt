package app.puzzles.games.codebreaker.generators.v1

import app.puzzles.core.engine.random.Pcg32
import app.puzzles.core.engine.random.SplitMix64

/** Levels of generator v1: pegs in the code, colours to pick from, whether a colour may repeat, guesses allowed. */
object Level {
    const val EASY = 0
    const val MEDIUM = 1
    const val HARD = 2

    val PEGS = intArrayOf(4, 4, 5)
    val COLOURS = intArrayOf(6, 6, 8)
    val REPEATS = booleanArrayOf(false, true, true)
    val GUESSES = intArrayOf(10, 10, 12)
}

/**
 * FROZEN once released: never edit, add a `v2` package instead.
 *
 * Draws the secret code: [Level.PEGS] colours (ids 0 until [Level.COLOURS]), all different unless the level allows repeats.
 */
object CodeGeneratorV1 {
    private const val STREAM = 0x434F44454252L

    fun generate(level: Int, seed: Long): IntArray {
        val rng = Pcg32(SplitMix64(seed).nextLong(), STREAM)
        val pegs = Level.PEGS[level]
        val colours = Level.COLOURS[level]
        if (Level.REPEATS[level]) return IntArray(pegs) { rng.nextInt(colours) }
        val pool = IntArray(colours) { it }
        rng.shuffle(pool)
        return pool.copyOf(pegs)
    }
}
