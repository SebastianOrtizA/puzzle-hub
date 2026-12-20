@file:OptIn(ExperimentalUnsignedTypes::class)

package app.puzzles.games.binary

import app.puzzles.core.engine.random.fnv1a64
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Golden seeds for generator v1: FNV-1a 64 of the givens (row-major, 0 = empty), seeds 0..49 per difficulty.
 * Once v1 is released these never change: a different puzzle for the same seed means the frozen generator
 * changed, so add `generators/v2` instead.
 */
class BinaryGoldenSeedsTest {
    @Test fun generatorV1PuzzlesMatchGoldenHashes() {
        assertEquals(Difficulty.entries.toSet(), GOLDEN_V1.keys)
        for ((difficulty, hashes) in GOLDEN_V1) {
            assertEquals(50, hashes.size)
            for (seed in hashes.indices) {
                val givens = BinaryEngine.newGame(BinaryConfig(difficulty), seed.toLong()).givens.joinToString("")
                assertEquals(hashes[seed], fnv1a64(givens).toULong(), "$difficulty seed $seed")
            }
        }
    }
}

private val GOLDEN_V1: Map<Difficulty, ULongArray> = mapOf(
    Difficulty.EASY to ulongArrayOf(
        0x162b75972157ffb3UL, 0x1598a594c99fec11UL, 0x1121a80c1e06d54dUL, 0x9c72e8458fc910f4UL, 0xfd5bcd1020b31faaUL,
        0xc14cd1b3b5d42349UL, 0x005cd04d93767f84UL, 0xbde984d804be27e6UL, 0x3d4a6754f382f32eUL, 0x977999917f98ad56UL,
        0x08fd55e4f7b3dc9aUL, 0x0d2bf997553a665fUL, 0x3536d0a800c4f501UL, 0xc61b72614ec4d4d5UL, 0x6de0e1a87d4332b7UL,
        0xa6f42dbe51a365efUL, 0x337bde98e681f5f5UL, 0xf485de1528c0ab14UL, 0x344cf4ac882f62a9UL, 0xa86abdf62c9e0047UL,
        0x736c9f0bb15d2170UL, 0xf7adfab1a63c1a83UL, 0x69a13509224bc383UL, 0xc5479bbff269260dUL, 0xb28ec0349267276eUL,
        0xcabbe65351a40493UL, 0xbef5039597f6cb90UL, 0xcc4ca8a93ba49215UL, 0x735765cd08446ba9UL, 0x7f60cd12d2d72e0fUL,
        0xa54206bb9710faa0UL, 0x3274ae58a663badcUL, 0x24da4629e55fdcc5UL, 0xb571fc57ccbe1ce1UL, 0xc4a8e3e0761fca14UL,
        0xf4924c2fde5df833UL, 0x06f2b8191714b612UL, 0x1e82546e0ac5bd61UL, 0x90a2e3e75c108d92UL, 0x8d1b83894a22991dUL,
        0xb8fe226d4295e2ccUL, 0x1ee0601908587853UL, 0x478b800c564d591bUL, 0xf88f815817ca26c9UL, 0x491b28742b434f4fUL,
        0x28b4126920b38829UL, 0x89bec2e7fd98f825UL, 0xde955e6fff939c52UL, 0x40e2f05d780b6c76UL, 0x75e40a9882fe54dfUL,
    ),
    Difficulty.MEDIUM to ulongArrayOf(
        0xc51ecdc16bcbada6UL, 0x76ae0b7767553317UL, 0xdc30ebbe8cdcde68UL, 0x2b89d81bda8faf60UL, 0x43421dde44c13ce9UL,
        0x7d58e23748f892d7UL, 0x769e68bf76c4a4bbUL, 0x07ec71eab6683926UL, 0x3b2070fd2c35acfbUL, 0xcdaba6515ddaa0c6UL,
        0x85967c1b211804ebUL, 0x5214663afabd7eb1UL, 0x245c2e47c3bb3210UL, 0x0830c37d19b365eaUL, 0x7d360c5c7fa9a60bUL,
        0x4ef4624051306a50UL, 0x13e2d292b722c6fbUL, 0x3601dd84f41f5bbeUL, 0xfa44ed9b697a522bUL, 0x4ecd20062e4cbb81UL,
        0x8ee3062238595b9fUL, 0x67c2567bc1ddcdfaUL, 0x650a55cf15d4abb1UL, 0xa91dd532d1e2453dUL, 0xa08c381a2243283bUL,
        0x4a2192e6e47420c6UL, 0xddc1154539591293UL, 0x162e7e885dadcedbUL, 0xa7a16af8f76d0f28UL, 0x86ab667db8b7e1a0UL,
        0x97dfc24aeb18ea51UL, 0x0c6e5fca782c291fUL, 0xf9e4532e2fcb3c5eUL, 0x8c6fdd9e6d59cd4eUL, 0x9ecac3d2c6db6d97UL,
        0xac101ea8d12c6803UL, 0x72e3c9bc5f2b6967UL, 0xec63776d4858c321UL, 0x3d220a3eed5555c0UL, 0xf47cb9e3738b585dUL,
        0xc9c539c6c926344cUL, 0x17823082339481aaUL, 0x6288320458c4731aUL, 0x3958364e811b5f1cUL, 0xb4ed1b19a2e365d0UL,
        0x7da82984677e7ca1UL, 0x9c1d89bcbb2d299bUL, 0xf6e76f64b950f956UL, 0x42cd282afdc3ee14UL, 0x448062b0553e6022UL,
    ),
    Difficulty.HARD to ulongArrayOf(
        0x5b9912bfa36588f8UL, 0x75333e30f3818cdaUL, 0x72d6542b41c392eeUL, 0xca0e19573a70b4d4UL, 0xaa8d68062d699702UL,
        0x6c1a096a6f1b3196UL, 0xbd65803922a11e87UL, 0xd908f706e4fad095UL, 0x64ff6393fbfa2f30UL, 0x9915eb98012024a5UL,
        0x4aa19847c494d7b6UL, 0xe43c7943d0698281UL, 0x83628902986214b4UL, 0x29231aaceb407f91UL, 0x89c8b1fe05085290UL,
        0xc4b66c11c0a68dc2UL, 0xe820b1723bf88719UL, 0x84c56699eb3597feUL, 0x3e915bb90109b007UL, 0x850973cf0b243e5eUL,
        0x5aafa234380c78cdUL, 0x7a8a85e0d72babf9UL, 0x5f4bd67f11c41841UL, 0x36fae2e2e0ab4a0aUL, 0xda50b13d72cdf85dUL,
        0xd911913ca7428dcdUL, 0x714ee41a7193ea89UL, 0x6c109a1bc1f40d1fUL, 0xc7efe5bbdb30b298UL, 0x7ef4cc84838668c9UL,
        0x20544cde9ba29682UL, 0x88e9f9637b08c176UL, 0x0df08d2c43be57ceUL, 0xc9b79c2f3692ef2fUL, 0x45dc84d8b8752da0UL,
        0x3cb264a044836702UL, 0x1b2ba7e43834fd69UL, 0xa1c8480021176de3UL, 0x95deeb8d3e58c292UL, 0x6ba7c6a772150772UL,
        0x4fd0e592216457d4UL, 0x1d8e1554b28f901bUL, 0xb9b0b61d07933dabUL, 0xe06b469a5a2e6bc7UL, 0x5c66c3641f0e2898UL,
        0x618dcf6a4f2aaeb0UL, 0xf4b787316ed79289UL, 0xa3b1e8bbb896059cUL, 0x3487b452e058913eUL, 0x77d73d9ab1dbd743UL,
    ),
)
