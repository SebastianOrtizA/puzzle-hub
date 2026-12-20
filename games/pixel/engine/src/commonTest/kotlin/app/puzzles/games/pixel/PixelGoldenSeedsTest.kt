@file:OptIn(ExperimentalUnsignedTypes::class)

package app.puzzles.games.pixel

import app.puzzles.core.engine.random.fnv1a64
import app.puzzles.games.pixel.generators.v1.PixelGeneratorV1
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Golden seeds for generator v1: FNV-1a 64 of the picture (row-major, 1 = ink), seeds 0..49 per difficulty.
 * Once v1 is released these never change: a different picture for the same seed means the frozen generator
 * changed, so add `generators/v2` instead.
 */
class PixelGoldenSeedsTest {
    @Test fun generatorV1PicturesMatchGoldenHashes() {
        for (difficulty in Difficulty.entries) {
            val hashes = GOLDEN_V1.getValue(difficulty)
            assertEquals(50, hashes.size)
            for (seed in hashes.indices) {
                val picture = PixelGeneratorV1.generate(difficulty.level, seed.toLong()).joinToString("")
                assertEquals(hashes[seed], fnv1a64(picture).toULong(), "$difficulty seed $seed")
            }
        }
    }
}

private val GOLDEN_V1: Map<Difficulty, ULongArray> = mapOf(
    Difficulty.EASY to ulongArrayOf(
        0x616e88834070bdf0UL, 0x59c6541f89fd4e21UL, 0x07910e516f46a57fUL, 0xfe4c0a75504209bdUL, 0xc1be468cba525aeeUL,
        0x298fdd918a6723afUL, 0x7bab04554bf9410cUL, 0x8975f81e3d135662UL, 0x7804777dcf1b3f7dUL, 0x81a7ba519fa9e1b1UL,
        0x9e37fee842747a7aUL, 0x8215ceedeea4dbc2UL, 0x44e8ae2e84a6fa50UL, 0x8ced50a524e57b0aUL, 0x81bd539d26879c2fUL,
        0xee85135fe74b9499UL, 0x0d10ee8b3a0506fdUL, 0x2785cda144c91b71UL, 0x7ec96ebbaf512316UL, 0x4445a97de131f332UL,
        0x1d1d073b416b99d7UL, 0xae541a9ec634e0d6UL, 0xd8571fb4ae72dd62UL, 0x80f68b38d0bce6eeUL, 0x6695628c6ff85f6fUL,
        0xd82694dfc2b263a8UL, 0x64d05ccffdaf366fUL, 0xc0ca61540b38560bUL, 0xd9e07915e3eb86feUL, 0xb1c88e9424299584UL,
        0xb1c88f9424299737UL, 0x5f862e9e4ea9640fUL, 0x676254c10a1229d8UL, 0xf38c2b12c3cfb9b3UL, 0x22de183b7be21209UL,
        0xaa3d0868f1360ad3UL, 0xb4012e3831e02c3eUL, 0x66644a9222720ceeUL, 0xc1adea8de12d2d64UL, 0x8b39dabb38cfea55UL,
        0xdeede31df61945c2UL, 0xcdf321bb93ca54c0UL, 0xd98a07a1a6d9956dUL, 0x6695628c6ff85f6fUL, 0x012f31ad39f650eaUL,
        0x628b654d06861899UL, 0x01009c3f1cd94846UL, 0xec579cc60b13cfd2UL, 0x5e7212fab4bf793cUL, 0xad7f55d4f56ca0e3UL,
    ),
    Difficulty.MEDIUM to ulongArrayOf(
        0x44f50fbad51fc52eUL, 0x5b432e6cfcd95deaUL, 0xd90d024fbbda79b0UL, 0x13172b65a6a05219UL, 0x480688a15428d6c8UL,
        0x2b8ddb203add0117UL, 0xe434faf57bcd7940UL, 0x3037030ddccfc8c5UL, 0x66956b27169e184cUL, 0xbf20a197739a2737UL,
        0x68d94b3a45f977d1UL, 0x445d5b8e55658f09UL, 0x4a99471783f967beUL, 0x3352a354c44261f1UL, 0x9ea99722050af70dUL,
        0x8f5b19bd52f9d357UL, 0x82e3f38535eb8a86UL, 0x83c8acc7b99b973fUL, 0xb9919a4477e5784bUL, 0x94cbc2a92ac97983UL,
        0x06fcfae755ebf06aUL, 0xdaa1f428dd70df93UL, 0x4baa5a789c92c602UL, 0x86693d6a5bfe99acUL, 0x9a69f81dadbba48dUL,
        0x4825f1d192b2e3f7UL, 0x885ae26c8a5a0ac4UL, 0x684025373eb13765UL, 0x61e7f2e03818d90dUL, 0xecaaac2d4cc1a119UL,
        0x16c7205c479b7e83UL, 0xc8d67e7915c56cf7UL, 0xb9455f51eb5a6f30UL, 0xb336915a23ce5becUL, 0x21652130821e45f9UL,
        0x8eb319cca89519e5UL, 0x265193565f53c531UL, 0x9b532f350efd0347UL, 0x887fe41f12cdf65dUL, 0x1f167cff2702945eUL,
        0xf1f9c4394c6a70f0UL, 0x27c8ec8cae8b9a2aUL, 0xf52ee868b78b4a6fUL, 0x6a46990cabdeca42UL, 0xc5b3a19d971e6496UL,
        0x3c5c4b10a28b5d1eUL, 0x6cee207871da4477UL, 0x7d285dcff06bafd7UL, 0x34106e732ed359dbUL, 0xf1fc00166bc9e687UL,
    ),
    Difficulty.HARD to ulongArrayOf(
        0x78e3a8e9bc7128d2UL, 0x45e574791769cde4UL, 0xf1b060d71f5f3654UL, 0x804cb7235bae0c50UL, 0x473a5879f15457c8UL,
        0x87192e5be1ce62f2UL, 0xbb01d9ed259b1b18UL, 0xa88664e8cb6ae30bUL, 0xe84ddfe27bd70913UL, 0x220effd9840f8e1cUL,
        0x48b9a95e95b4ee83UL, 0x1a49b2fcf6f731edUL, 0x10fe83802d174fd2UL, 0xa40dec153ad02b69UL, 0x2bb5ee7937ab475eUL,
        0x4ad63c399d53df42UL, 0x78d1ddb6fee50b6aUL, 0xcd7457fb7ba17afdUL, 0xe9a034956f5589a4UL, 0x9f4fd1dd8ff33983UL,
        0xc3f7014ee0a1b3a2UL, 0xb76a9f154cc2406cUL, 0x6bf4b581488a719aUL, 0x3c81242a56f128b9UL, 0xbe3bd6f5616f9a5bUL,
        0xd3c4d1763412de95UL, 0xa090a340161690c5UL, 0xe93b5983b61f36ebUL, 0x9453cab7b2a79c60UL, 0x24ecf67646d09f64UL,
        0x6ebd37b2efe84c73UL, 0x628b67a93b4581e4UL, 0xa89c971314e53486UL, 0xe5d4ba3e2086a246UL, 0xb6567252d651b4b0UL,
        0xa6c23a076632cf9cUL, 0x05483dd1c2fff76fUL, 0x0ce82bb0b7c6f23eUL, 0x223ee077d6ef202fUL, 0xad52d7e3fad8dc49UL,
        0xa0e0009ed929e580UL, 0xfad006d6deac3a8bUL, 0xd8c618f3266ebeffUL, 0x31a86cb6bf93f597UL, 0xe07256538619fa09UL,
        0x546c28f5b8e6f847UL, 0x25f089b82a39f544UL, 0x6507092f4bbabf67UL, 0x72f630ddf62434e7UL, 0x3e40eb0184efe0d2UL,
    ),
)
