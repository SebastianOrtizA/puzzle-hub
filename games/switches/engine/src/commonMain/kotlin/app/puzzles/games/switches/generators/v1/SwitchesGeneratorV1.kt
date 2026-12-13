package app.puzzles.games.switches.generators.v1

import app.puzzles.core.engine.random.Pcg32
import app.puzzles.core.engine.random.SplitMix64
import app.puzzles.games.switches.SwitchesEngine
import app.puzzles.games.switches.SwitchesState

/**
 * FROZEN once released: never edit, add a `v2` package instead. Starts from the solved (all off)
 * board and applies `size * 2` random taps, so every board is solvable. Re-draws if the result is
 * already solved.
 */
object SwitchesGeneratorV1 {
    private const val STREAM = 1L
    private const val MAX_SIZE = 9

    fun generate(size: Int, seed: Long): SwitchesState {
        require(size in 2..MAX_SIZE) { "size must be 2..9" }
        val rng = Pcg32(SplitMix64(seed).nextLong(), STREAM)
        val cells = size * size
        while (true) {
            var lit = List(cells) { false }
            repeat(size * 2) { lit = SwitchesEngine.toggle(lit, size, rng.nextInt(cells)) }
            if (lit.any { it }) return SwitchesState(size, lit)
        }
    }
}
