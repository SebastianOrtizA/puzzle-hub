package app.puzzles.core.engine.random

/**
 * PCG32 (XSH-RR, O'Neill) with Lemire bounded integers and Fisher-Yates shuffle.
 * FROZEN once a generator version ships. The full state is two longs ([state], [inc]) so games
 * can store it in their save and undo can never re-roll a spawn.
 */
class Pcg32 private constructor(state: Long, val inc: Long, @Suppress("UNUSED_PARAMETER") raw: Unit) {
    var state: Long = state
        private set

    /** Standard PCG seeding: [seed] is the initial state, [stream] selects the sequence. */
    constructor(seed: Long, stream: Long) : this(0L, (stream shl 1) or 1L, Unit) {
        nextUInt()
        state += seed
        nextUInt()
    }

    fun nextUInt(): UInt {
        val old = state
        state = old * MULT + inc
        val xorshifted = (((old ushr 18) xor old) ushr 27).toInt()
        val rot = (old ushr 59).toInt()
        return ((xorshifted ushr rot) or (xorshifted shl ((-rot) and 31))).toUInt()
    }

    /** Uniform in [0, bound) without modulo bias (Lemire's nearly-divisionless method). */
    fun nextInt(bound: Int): Int {
        require(bound > 0) { "bound must be positive" }
        val b = bound.toUInt()
        var m = nextUInt().toULong() * b.toULong()
        var low = (m and MASK32).toUInt()
        if (low < b) {
            val threshold = (0u - b) % b
            while (low < threshold) {
                m = nextUInt().toULong() * b.toULong()
                low = (m and MASK32).toUInt()
            }
        }
        return (m shr 32).toInt()
    }

    fun nextBoolean(): Boolean = nextInt(2) == 1

    /** In-place Fisher-Yates, last to first. */
    fun shuffle(a: IntArray) {
        for (i in a.size - 1 downTo 1) {
            val j = nextInt(i + 1)
            val t = a[i]
            a[i] = a[j]
            a[j] = t
        }
    }

    fun <T> shuffle(a: MutableList<T>) {
        for (i in a.size - 1 downTo 1) {
            val j = nextInt(i + 1)
            val t = a[i]
            a[i] = a[j]
            a[j] = t
        }
    }

    companion object {
        private const val MULT = 6364136223846793005L
        private const val MASK32 = 0xFFFFFFFFuL

        /** Restore from a saved [state] and [inc]. */
        fun restore(state: Long, inc: Long): Pcg32 = Pcg32(state, inc, Unit)
    }
}
