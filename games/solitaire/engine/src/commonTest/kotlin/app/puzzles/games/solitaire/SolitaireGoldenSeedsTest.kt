@file:OptIn(ExperimentalUnsignedTypes::class)

package app.puzzles.games.solitaire

import app.puzzles.core.engine.random.fnv1a64
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Golden seeds for generator v1: FNV-1a 64 of the deal (the seven piles bottom to top, then the stock), seeds 0..49
 * per draw mode. Once v1 is released these never change: a different deal for the same seed means the frozen
 * generator changed, so add `generators/v2` instead.
 */
class SolitaireGoldenSeedsTest {
    private fun fingerprint(s: SolitaireState) = (s.tableau.flatten() + s.stock).joinToString(",")

    @Test fun generatorV1DealsMatchGoldenHashes() {
        for (draw in Draw.entries) {
            val hashes = GOLDEN_V1.getValue(draw)
            assertEquals(50, hashes.size)
            for (seed in hashes.indices) {
                val deal = SolitaireEngine.newGame(SolitaireConfig(draw), seed.toLong())
                assertEquals(hashes[seed], fnv1a64(fingerprint(deal)).toULong(), "$draw seed $seed")
            }
        }
    }
}

private val GOLDEN_V1: Map<Draw, ULongArray> = mapOf(
    Draw.ONE to ulongArrayOf(
        0x714fff814c70fc7fUL, 0x6d72c006c78352dbUL, 0xfb009f22f9a9aa61UL, 0x858b30a8abbe052fUL,
        0x8983231bf76cc597UL, 0xe6444a280ddd06cbUL, 0x1ee4fdbb4d6ceaa9UL, 0x2cece0a080ff1301UL,
        0x12fd30970dc08273UL, 0xb16140e2ecc19c2bUL, 0x21b4a5d4157dd6f3UL, 0xc7716cde837fbbffUL,
        0x5cc8b308ca6a45f1UL, 0x4627e69489723ec1UL, 0xd180b36ce18d6ebdUL, 0xf65dedfc94a4978fUL,
        0x8de4227b1533549fUL, 0x73924711eedc53afUL, 0xc573f367f51f2cbbUL, 0x783008365384b84fUL,
        0x6919a44d3e26bdafUL, 0x0f35a330a0d479b5UL, 0x8177b77989b385ffUL, 0x3f8747ebe97d3ae1UL,
        0x7f331077e702ee2dUL, 0xf2e60b7f1b0fd28dUL, 0xe2eefdc3826a41a7UL, 0x8f83adb8a2ea12f1UL,
        0x9d578421f845797fUL, 0xc184199ea838b6f3UL, 0x19ae33efe1458d35UL, 0xaeb309d1d912faf1UL,
        0xf98c1f630f6174cfUL, 0x4cad6ef383ca2601UL, 0xeb5ad2c16faa9b2fUL, 0x5581c1b0bf4b9443UL,
        0x87c82a0f670996e5UL, 0x03dd0d360273442dUL, 0x7456ca2b37a7f5afUL, 0xce8c1731706d5d47UL,
        0xbafa980a4607360dUL, 0x9350087fe7953595UL, 0xaaa858373b7a037bUL, 0x25e773e0aa5dd325UL,
        0x3d8d5ba31cb54489UL, 0x8f7f77b3064a1a51UL, 0xbd23c091ec84ca0dUL, 0x87fdda89346bd475UL,
        0x678c942e5fb176a7UL, 0xeb729ebd92e05827UL,
    ),
    Draw.THREE to ulongArrayOf(
        0x714fff814c70fc7fUL, 0x6d72c006c78352dbUL, 0xe0a2c6f4b948731dUL, 0x858b30a8abbe052fUL,
        0xd87adcbc62b61fc3UL, 0x7601085625773295UL, 0x526eab194efa9901UL, 0x2cece0a080ff1301UL,
        0x12fd30970dc08273UL, 0xa0142285b8663b51UL, 0x3eedbc867d9db26dUL, 0xc7716cde837fbbffUL,
        0x4605fac974a8081fUL, 0xeb4e2c87fad3c20fUL, 0xd180b36ce18d6ebdUL, 0xf65dedfc94a4978fUL,
        0x58d422bd94b2aaffUL, 0xc14a5400b080276dUL, 0x804cbedd55acc641UL, 0x783008365384b84fUL,
        0x95e536ef31b1c81fUL, 0xd2678331c6743fe3UL, 0x8177b77989b385ffUL, 0xf6c94e944f6e5ca3UL,
        0xa868a5d8fd5e3a31UL, 0x62a4b29cfd6c20edUL, 0x885fa28f3f20d185UL, 0x8f83adb8a2ea12f1UL,
        0x9d578421f845797fUL, 0xc184199ea838b6f3UL, 0x6a8096d77534b63bUL, 0x614615ffbb54e7a3UL,
        0xbd4f5e5dcea37189UL, 0x5d00214c3e0f2127UL, 0xeb5ad2c16faa9b2fUL, 0x5581c1b0bf4b9443UL,
        0xaa17310795bf65d5UL, 0xb85794bd19676a49UL, 0x2cffb0e64803ed47UL, 0xce8c1731706d5d47UL,
        0xf9a4c74895b71f81UL, 0x256abe82833e5cedUL, 0x0a8b6d1fca953d9bUL, 0x25e773e0aa5dd325UL,
        0x3d8d5ba31cb54489UL, 0x8f7f77b3064a1a51UL, 0x58f7197fe4f55769UL, 0x87fdda89346bd475UL,
        0x678c942e5fb176a7UL, 0x2060f4fcfc636dc5UL,
    ),
)
