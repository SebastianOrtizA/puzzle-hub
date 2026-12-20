@file:OptIn(ExperimentalUnsignedTypes::class)

package app.puzzles.games.stars

import app.puzzles.core.engine.random.fnv1a64
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Golden seeds for generator v1: FNV-1a 64 of the region ids (comma-separated, row-major), seeds 0..49 per
 * difficulty. Once v1 is released these never change: a different puzzle for the same seed means the frozen
 * generator changed, so add `generators/v2` instead.
 */
class StarsGoldenSeedsTest {
    @Test fun generatorV1PuzzlesMatchGoldenHashes() {
        assertEquals(Difficulty.entries.toSet(), GOLDEN_V1.keys)
        for ((difficulty, hashes) in GOLDEN_V1) {
            assertEquals(50, hashes.size)
            for (seed in hashes.indices) {
                val regions = StarsEngine.newGame(StarsConfig(difficulty), seed.toLong()).regions.joinToString(",")
                assertEquals(hashes[seed], fnv1a64(regions).toULong(), "$difficulty seed $seed")
            }
        }
    }
}

private val GOLDEN_V1: Map<Difficulty, ULongArray> = mapOf(
    Difficulty.EASY to ulongArrayOf(
        0x1c91e63860c3dfa0UL, 0xbe73db28d1f96ee7UL, 0xe6b198a2e580f90fUL, 0xdbdc3d5d2dd94bceUL, 0x57c1b3e5b4a95c34UL,
        0x50d8b300dbe32344UL, 0x769265e98740c34eUL, 0x2a024183466e7108UL, 0x3d3e17042d1733b6UL, 0x63a8a1e10007b9ccUL,
        0xf84e66f76f65b9b6UL, 0x85a63a9263a15a3cUL, 0xe226af62b98114dfUL, 0xc4ac022cd56bd86fUL, 0x9326cdb101ad5ba8UL,
        0x07848b15ff75f9ccUL, 0x6e49c87b00e135f3UL, 0xca65e4b29eb35490UL, 0x5e5f566f9867969fUL, 0x23b9b66077e72c23UL,
        0x52412b747c114f84UL, 0x8bc87bc207492385UL, 0xc3ea4223a92d8605UL, 0x8eedb9af002de06aUL, 0x1ec6346684e09971UL,
        0x400bbda08521792bUL, 0x49c64c5e0ead697aUL, 0xec577eae6a77b7c5UL, 0x43807744b293924eUL, 0xdeecee114384b64aUL,
        0x4fb0c9f933bf3e09UL, 0xfa63b571928e58b7UL, 0xff3d8493016fe4ebUL, 0x4fe009dc5e48598eUL, 0x011538a0ef04a418UL,
        0xdbbf4d277366f0feUL, 0x6eca9f39877d1317UL, 0x0702f1ba85bd198bUL, 0xeee0172c8800536cUL, 0x0113e7f72cf9d6c4UL,
        0xb8100b35874349b8UL, 0x90f6ddbaf1e79be1UL, 0x9018b6f0cbaf3b6eUL, 0xac5e87e87f11d2daUL, 0x82129d48c14321b6UL,
        0xf0af2f0d7b97f566UL, 0xbdc3f68a42168412UL, 0x417b9e8b5ecc7f2aUL, 0xaae303542e08aec6UL, 0x6fccf2b13342f206UL,
    ),
    Difficulty.MEDIUM to ulongArrayOf(
        0xab373e1ca8ed78afUL, 0xe884bc0856d7520aUL, 0x23d43f578413d32dUL, 0x241016733e263d7aUL, 0x837042fb0d8742b8UL,
        0x06dfbed9c0d1c17dUL, 0x9d4c1125888cb190UL, 0xcb48b4146cf1a70dUL, 0xcac13baacabafc8aUL, 0x797e9782adc4ab61UL,
        0xc0791bdd50f36e87UL, 0x11059e8a3e4b422fUL, 0x0b0388fa32457532UL, 0x28cddd182b75cb29UL, 0xab919bf42f9ea9d4UL,
        0xf41bf83ac033e7faUL, 0x3cdd7c50c10c2797UL, 0x59e36f615acc82baUL, 0xeee89c939f747270UL, 0xab2b96a316ff9e5fUL,
        0xae5ae566908a7310UL, 0x3f8c1353c9cd6a27UL, 0xe358529b2a14226aUL, 0x9497768dc36ce74bUL, 0x1ece3d2cc3888557UL,
        0xf329a6d9dc52f255UL, 0x3dd623d159464838UL, 0x7e6fa324c4fd2d68UL, 0x5a653f72739a6295UL, 0xae10c277f7f9dc14UL,
        0xc476e9fdfce89001UL, 0x82f8831b83526fafUL, 0x14349b955e448c99UL, 0x281d44e78a77608cUL, 0x7cc94dac77123ab5UL,
        0xdc30adf6cb7b0ae6UL, 0x7a1b64e07163a1a9UL, 0x073c1917bf142481UL, 0x60c3a1a846758679UL, 0x1f852908f03b3e87UL,
        0x4eb0403aa0deaad0UL, 0xaa59a9fecc165119UL, 0xeb5261bd88850569UL, 0x25e643bcbe0fee5dUL, 0x065aa71ad2a10e75UL,
        0xb20c47d63a9ea364UL, 0x1905c8bf9f1f4367UL, 0x17277825f5cc2b30UL, 0x704e209c5161d83cUL, 0xc727e32db0a5b3ccUL,
    ),
    Difficulty.HARD to ulongArrayOf(
        0x413f1c22449ce3d5UL, 0x7044412834385bb5UL, 0xf35c60873a0a20eaUL, 0x8f41c4fa29d392b6UL, 0x41832e837f451faeUL,
        0xd3aa343157cd925dUL, 0x714f594fc68a3cf7UL, 0xaa2bfcf39bf8567bUL, 0xcd39ba89e27bf03fUL, 0x4c2c20a03d5e6219UL,
        0xa40b403f8513f896UL, 0x6a30895e6c6a6929UL, 0x088a22f32ee0da4bUL, 0xc04318e5e7d40aa1UL, 0xbfc0acb25c1f389fUL,
        0x4223c785bf8ddef5UL, 0x0ee606ffde0c40c7UL, 0xd5f2bb244624d670UL, 0x3ff957af80ff9edbUL, 0xe07e6a003a3a6096UL,
        0xebdeac55e8bcc3a3UL, 0xf54adbe17f1c6ab0UL, 0xca778a35b7b35b1bUL, 0x9cc2447df3db6efaUL, 0xcbf5f127229ba92bUL,
        0xdf64a5d88b64af71UL, 0x9308887308fc9090UL, 0xd0d41a32bfd1c3a4UL, 0x761c3fdce85b97cfUL, 0xf3770a779811dd72UL,
        0x6a2e831d4c831c23UL, 0x674f8315130c46a8UL, 0xe52e9152bb09b20dUL, 0x356bfb4fe4ff1269UL, 0xf219a890b9205a3bUL,
        0x4ce0184298c63235UL, 0x7b19e27b8a45a026UL, 0x412be2e2748c4b85UL, 0xb979550b07b287d5UL, 0x0a08e24af396138aUL,
        0x5feeeed90b732cd0UL, 0x0cd76781bb12897aUL, 0x7255ee688cea1198UL, 0x55af0a3c612c0804UL, 0x8ac33164ac4c4f84UL,
        0x30a0a8b4ce490e57UL, 0xe3e8852894061ac6UL, 0xde4f9b048c989151UL, 0x5bcd6f0c78c67eb3UL, 0x19b95e3606521e5eUL,
    ),
)
