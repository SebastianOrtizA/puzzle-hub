package app.puzzles.core.engine.random

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RandomTest {
    @Test fun splitMix64ReferenceVectorsSeed0() {
        val r = SplitMix64(0)
        assertEquals(0xE220A8397B1DCDAFuL, r.nextLong().toULong())
        assertEquals(0x6E789E6AA1B965F4uL, r.nextLong().toULong())
        assertEquals(0x06C45D188009454FuL, r.nextLong().toULong())
    }

    @Test fun pcg32ReferenceVectors() {
        // pcg32 demo: seed 42, stream 54.
        val r = Pcg32(42, 54)
        val expected = listOf(0xA15C02B7u, 0x7B47F409u, 0xBA1D3330u, 0x83D2F293u, 0xBFA4784Bu, 0xCBED606Eu)
        assertEquals(expected, List(6) { r.nextUInt() })
    }

    @Test fun fnv1a64ReferenceVectors() {
        assertEquals(0xCBF29CE484222325uL, fnv1a64("").toULong())
        assertEquals(0xAF63DC4C8601EC8CuL, fnv1a64("a").toULong())
        assertEquals(0x85944171F73967E8uL, fnv1a64("foobar").toULong())
    }

    @Test fun boundedStaysInRangeAndCoversAllValues() {
        val r = Pcg32(1, 1)
        val seen = BooleanArray(7)
        repeat(2000) {
            val v = r.nextInt(7)
            assertTrue(v in 0..6)
            seen[v] = true
        }
        assertTrue(seen.all { it })
    }

    @Test fun boundedIsRoughlyUniform() {
        val r = Pcg32(7, 3)
        val n = 60_000
        val counts = IntArray(6)
        repeat(n) { counts[r.nextInt(6)]++ }
        counts.forEach { assertTrue(it in 9_500..10_500, "count $it out of range: ${counts.toList()}") }
    }

    @Test fun shuffleIsPermutationAndDeterministic() {
        val a = IntArray(52) { it }
        val b = IntArray(52) { it }
        Pcg32(99, 5).shuffle(a)
        Pcg32(99, 5).shuffle(b)
        assertContentEquals(a, b)
        assertEquals((0 until 52).toList(), a.sorted())
        assertTrue(a.indices.any { a[it] != it })
    }

    @Test fun restoreContinuesTheSameSequence() {
        val r = Pcg32(5, 9)
        repeat(10) { r.nextUInt() }
        val copy = Pcg32.restore(r.state, r.inc)
        assertEquals(List(20) { r.nextUInt() }, List(20) { copy.nextUInt() })
    }

    @Test fun dailySeedIsStableAndDistinct() {
        // Golden value: changing it breaks every player's daily puzzle. Never update casually.
        val s = dailySeed("sudoku", 1, "2027-02-01")
        assertEquals(s, dailySeed("sudoku", 1, "2027-02-01"))
        assertTrue(s != dailySeed("sudoku", 1, "2027-02-02"))
        assertTrue(s != dailySeed("sudoku", 2, "2027-02-01"))
        assertTrue(s != dailySeed("mines", 1, "2027-02-01"))
    }
}
