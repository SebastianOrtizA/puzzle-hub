@file:OptIn(ExperimentalUnsignedTypes::class)

package app.puzzles.games.codebreaker

import app.puzzles.core.engine.random.fnv1a64
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Golden seeds for generator v1: FNV-1a 64 of the secret code (comma-separated colour ids), seeds 0..49 per
 * difficulty. Once v1 is released these never change: a different code for the same seed means the frozen
 * generator changed, so add `generators/v2` instead.
 */
class CodeBreakerGoldenSeedsTest {
    @Test fun generatorV1CodesMatchGoldenHashes() {
        assertEquals(Difficulty.entries.toSet(), GOLDEN_V1.keys)
        for ((difficulty, hashes) in GOLDEN_V1) {
            assertEquals(50, hashes.size)
            for (seed in hashes.indices) {
                val code = CodeBreakerEngine.newGame(CodeBreakerConfig(difficulty), seed.toLong()).secret.joinToString(",")
                assertEquals(hashes[seed], fnv1a64(code).toULong(), "$difficulty seed $seed")
            }
        }
    }
}

private val GOLDEN_V1: Map<Difficulty, ULongArray> = mapOf(
    Difficulty.EASY to ulongArrayOf(
        0xa683cea8082e4d7eUL, 0x99fd3340b7ba6a56UL, 0x138ac276a420679bUL, 0x1a90cbfb6c5779b9UL, 0xf8402626db4cb58dUL,
        0x809ebf3a1766eedeUL, 0xe97468ff0a761a52UL, 0x8782228142d87cb3UL, 0xf0dc7b2d5345652fUL, 0x2d36dad0c75ad357UL,
        0x4332299caa0f846dUL, 0x3de39216cbb0dc44UL, 0x45982316cfc894d9UL, 0x138ac676a4206e67UL, 0xd827ae3a28d4a613UL,
        0x7b3486a7efa688d4UL, 0x37a9a0a9049b29abUL, 0x1206fb0139e900f5UL, 0xf166981486fd7b92UL, 0x35556816c6e02ef4UL,
        0x13bab4149a57bda6UL, 0x4bff86698f6eb326UL, 0x1b0e379e713ae52cUL, 0x0917fa9e66e00de1UL, 0x1c33dc76a907c173UL,
        0x0f39259c8c9f52a5UL, 0x5482067d54fdc71eUL, 0x809ec13a1766f244UL, 0x3467489e7f67dcbdUL, 0xb48380184d69fe6bUL,
        0xe95d93977023eaf9UL, 0x65ff333a082463acUL, 0x57085ec3fb6d954cUL, 0xb5cd97a7169f4cffUL, 0xd6776f8f22dbc527UL,
        0xcd0f468f1d5175caUL, 0x1b0e389e713ae6dfUL, 0x7b3483a7efa683bbUL, 0xe86b6c1481cff8fcUL, 0x57efaa96b48ce452UL,
        0x72e7f793702550f3UL, 0xfa44272d58cee025UL, 0x1c33e076a907c83fUL, 0xe95d95977023ee5fUL, 0x80a3be40a98cc8d9UL,
        0xe95d95977023ee5fUL, 0x1c2bc12d6bcd2673UL, 0xccf05926c2c40ee4UL, 0xf1290dff0e8df4e3UL, 0x5e4ed38b216b96a1UL,
    ),
    Difficulty.MEDIUM to ulongArrayOf(
        0xefd0608f31088658UL, 0x46c5a1c3f2852c01UL, 0x4bff86698f6eb326UL, 0x2ca05d969c051729UL, 0xd80d2a1478cfe5faUL,
        0x428bb57d4aa2cdd7UL, 0xb4fbccb4c0275983UL, 0xf0c9a8769069570dUL, 0x72e7fb93702557bfUL, 0x1a90c8fb6c5774a0UL,
        0x70ea3f725f956a9dUL, 0xf1ce9eb041995060UL, 0x369f01d0cce51f4eUL, 0x773c1640a40354afUL, 0xe9c699a7340f7b61UL,
        0x8782278142d88532UL, 0xc6bcdb597dcfaca8UL, 0x3c17bb72416c6e95UL, 0x8d2adda7fa018c4dUL, 0x1d1deeb05a2122a2UL,
        0x5fb215c40055f9ebUL, 0x428bb07d4aa2c558UL, 0xe9b1043a32d2d5f9UL, 0x45f95596aa31e43fUL, 0xc6bcdd597dcfb00eUL,
        0x36fce2d40b6112cbUL, 0x0866c11a00ecb9c1UL, 0xe9fe88b03d69ee14UL, 0x36fce7d40b611b4aUL, 0xf12912ff0e8dfd62UL,
        0x0917fd9e66e012faUL, 0x15693fb056093713UL, 0x25ac12b05ef1c5c0UL, 0x089a91fb61fca787UL, 0x1a90c9fb6c577653UL,
        0x83c2aea7f47732beUL, 0x84714d937a2380d9UL, 0x318dbe9c9ffa6920UL, 0xb27ffd815b1b30feUL, 0x7b3487a7efa68a87UL,
        0x2e2a3176b362c186UL, 0x459af372470d9f27UL, 0xf90b042a1a2575d1UL, 0xd6b6652a06ca5524UL, 0x2bed3a16c155d718UL,
        0xf318b33a385c5608UL, 0x0f39239c8c9f4f3fUL, 0x1d1de9b05a211a23UL, 0x5567b56994f90cb5UL, 0x46fd4bd0d5e53fe8UL,
    ),
    Difficulty.HARD to ulongArrayOf(
        0xdde2ad9385664e66UL, 0x23bdaf85a0f996a6UL, 0xa17d499d8ae4e02dUL, 0xc312dd57fb631096UL, 0x922eb4b216c7e09fUL,
        0x133e90331ff18181UL, 0xa249061d55a31ebbUL, 0x0453fff1ac03c9f9UL, 0xfaca33acb0b23f31UL, 0xf45fbe0288db19d6UL,
        0x2933efe850d2876aUL, 0xe817b7b56045cb70UL, 0x82ed9104e6c8b85eUL, 0xbe83f1788e93e62bUL, 0xee93000b8e789dabUL,
        0x35f93e1f097994e0UL, 0x6f369ed065951db3UL, 0xb731ccddf419db28UL, 0xdaf5796fab6baa94UL, 0xaede0dcf0734f51eUL,
        0x63bed93d1222dc30UL, 0x5f6a8b995f8221a8UL, 0x23d14bca666989caUL, 0x5482916b32a9e9bfUL, 0x2f039ddfe77417dbUL,
        0x8e9eda832595e02fUL, 0x765a344777112e9cUL, 0x25403ace4fcd50c3UL, 0x8e60a0a459493d32UL, 0x80d7c0f89bbcc70eUL,
        0x893b787be1321e42UL, 0x36ee02b2393797efUL, 0x720604a238e36d50UL, 0xaaf6eb4b12285e6fUL, 0xe05dccf093715510UL,
        0xf4f01839c17db176UL, 0x5867e1090d17a24fUL, 0x1df05ee57c585856UL, 0x1a607e2824be46a2UL, 0xf92f094a6c78dfe5UL,
        0x4452f2d7fb61ba3aUL, 0x67c9250a3bc4e26dUL, 0xf5c7c1384e6b9640UL, 0x66659109489b8cb6UL, 0xad905b6347d7ea68UL,
        0x49d19066542d4e3fUL, 0x310c2d791eca06abUL, 0x271975eb0e6907e0UL, 0xa52068dde9a7f9e0UL, 0x7233c01b65b00467UL,
    ),
)
