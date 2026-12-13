package app.puzzles.core.engine.random

/**
 * SplitMix64 (Vigna). Used for seeding and for turning a value into a well-mixed seed.
 * FROZEN: changing any constant or step changes every generated puzzle and breaks daily puzzles.
 */
class SplitMix64(seed: Long) {
    private var state: Long = seed

    fun nextLong(): Long {
        state += GAMMA
        return mix(state)
    }

    companion object {
        private const val GAMMA = -0x61c8864680b583ebL // 0x9E3779B97F4A7C15

        /** The SplitMix64 finaliser: a bijective mix of one 64-bit value. */
        fun mix(z0: Long): Long {
            var z = z0
            z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L // 0xBF58476D1CE4E5B9
            z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L // 0x94D049BB133111EB
            return z xor (z ushr 31)
        }
    }
}
