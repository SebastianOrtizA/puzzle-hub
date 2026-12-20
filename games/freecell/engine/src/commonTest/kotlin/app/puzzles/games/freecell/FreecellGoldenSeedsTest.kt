@file:OptIn(ExperimentalUnsignedTypes::class)

package app.puzzles.games.freecell

import app.puzzles.core.engine.random.fnv1a64
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Golden seeds for generator v1: FNV-1a 64 of the piles (cards comma-separated, piles separated by `|`), seeds
 * 0..49 per cell count. Once v1 is released these never change: a different deal for the same seed means the
 * frozen generator changed, so add `generators/v2` instead.
 */
class FreecellGoldenSeedsTest {
    @Test fun generatorV1DealsMatchGoldenHashes() {
        assertEquals(Cells.entries.toSet(), GOLDEN_V1.keys)
        for ((cells, hashes) in GOLDEN_V1) {
            assertEquals(50, hashes.size)
            for (seed in hashes.indices) {
                val deal = FreecellEngine.newGame(FreecellConfig(cells), seed.toLong()).tableau.joinToString("|") { it.joinToString(",") }
                assertEquals(hashes[seed], fnv1a64(deal).toULong(), "$cells seed $seed")
            }
        }
    }
}

private val GOLDEN_V1: Map<Cells, ULongArray> = mapOf(
    Cells.FOUR to ulongArrayOf(
        0x0e6dd1aad3ba0017UL, 0x14e5de9a53567b75UL, 0x234e4297375ac13dUL, 0x10ac3172c6a07555UL, 0x5420ea7ac7620225UL,
        0xdbf44f8054a3bee3UL, 0x82e8133572ae44bbUL, 0xaf77faceb5c50b5bUL, 0x445a47ecc1ac603bUL, 0xb691ef0c87f60a37UL,
        0x4a02160494f6d63fUL, 0x9c7ceeeb1873f4d5UL, 0x1aa328fec71982dfUL, 0x1b59294daf219cd7UL, 0x2e271e8b300a5f85UL,
        0xf5d7e45216fa34d5UL, 0x61507b2ce2b42777UL, 0x734c6bc1abe3f117UL, 0x9d771dd138854f19UL, 0xa9616db9eeb24c8fUL,
        0x148a98971beeef5dUL, 0xe5bf9ca3827b6913UL, 0x6590b919db7d8105UL, 0x3c85a2575c01e2a9UL, 0x91566415e79bd677UL,
        0xfb4aebb9133ddb21UL, 0xd4b72a3499c8113fUL, 0x36a9e03d25769f3bUL, 0xf18bb812b8f998efUL, 0xf6c0b0c09e729d1bUL,
        0xec8c049450f336bfUL, 0xe22008e10d645b6dUL, 0x9b2ace00f8c1f5d7UL, 0x82ab8fc7c4e3305dUL, 0x4dfb04e2cc2ff14dUL,
        0x7ae94469900df6dbUL, 0xb0f5fc3ea2fac01bUL, 0x9aa6940f39d19b15UL, 0x9969be5961fc894fUL, 0xd0750f70e2130dc7UL,
        0xa012f66428370ed3UL, 0xa318bcf18a40e85bUL, 0x8d094dc62c6ce17fUL, 0xe18b2832a84e5e05UL, 0x98b13899fa5eae81UL,
        0x19861cf13a4526dfUL, 0x3e58752061c47385UL, 0x6501ae16f18ec5dbUL, 0x69fb36e73bad4231UL, 0x62788d6919d0ff23UL,
    ),
    Cells.THREE to ulongArrayOf(
        0x0e6dd1aad3ba0017UL, 0x14e5de9a53567b75UL, 0x234e4297375ac13dUL, 0x10ac3172c6a07555UL, 0x6644b89d1b98ff59UL,
        0xdbf44f8054a3bee3UL, 0x82e8133572ae44bbUL, 0xaf77faceb5c50b5bUL, 0x445a47ecc1ac603bUL, 0xb691ef0c87f60a37UL,
        0x4a02160494f6d63fUL, 0x9c7ceeeb1873f4d5UL, 0x1aa328fec71982dfUL, 0x1b59294daf219cd7UL, 0x06c59d5481362389UL,
        0xf5d7e45216fa34d5UL, 0x61507b2ce2b42777UL, 0x734c6bc1abe3f117UL, 0x9d771dd138854f19UL, 0xa9616db9eeb24c8fUL,
        0x148a98971beeef5dUL, 0xe5bf9ca3827b6913UL, 0x6590b919db7d8105UL, 0x3c85a2575c01e2a9UL, 0x91566415e79bd677UL,
        0xfb4aebb9133ddb21UL, 0xd4b72a3499c8113fUL, 0x36a9e03d25769f3bUL, 0xf18bb812b8f998efUL, 0xf6c0b0c09e729d1bUL,
        0xec8c049450f336bfUL, 0xe22008e10d645b6dUL, 0x9b2ace00f8c1f5d7UL, 0x82ab8fc7c4e3305dUL, 0x4dfb04e2cc2ff14dUL,
        0x7ae94469900df6dbUL, 0xb0f5fc3ea2fac01bUL, 0x9aa6940f39d19b15UL, 0x37c8c59ec99d9a77UL, 0xd0750f70e2130dc7UL,
        0xe818be13b78389bbUL, 0xa318bcf18a40e85bUL, 0x8d094dc62c6ce17fUL, 0xe18b2832a84e5e05UL, 0x98b13899fa5eae81UL,
        0x19861cf13a4526dfUL, 0x3e58752061c47385UL, 0x6501ae16f18ec5dbUL, 0x69fb36e73bad4231UL, 0x62788d6919d0ff23UL,
    ),
)
