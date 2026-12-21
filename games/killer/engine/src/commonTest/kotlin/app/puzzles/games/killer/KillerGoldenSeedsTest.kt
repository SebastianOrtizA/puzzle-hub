@file:OptIn(ExperimentalUnsignedTypes::class)

package app.puzzles.games.killer

import app.puzzles.core.engine.random.fnv1a64
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Golden seeds for generator v1: FNV-1a 64 of the cage ids and sums (comma-separated, joined by a bar), seeds 0..49 per
 * difficulty. Once v1 is released these never change: a different puzzle for the same seed means the frozen
 * generator changed, so add `generators/v2` instead.
 */
class KillerGoldenSeedsTest {
    @Test fun generatorV1PuzzlesMatchGoldenHashes() {
        assertEquals(Difficulty.entries.toSet(), GOLDEN_V1.keys)
        for ((difficulty, hashes) in GOLDEN_V1) {
            assertEquals(50, hashes.size)
            for (seed in hashes.indices) {
                val game = KillerEngine.newGame(KillerConfig(difficulty), seed.toLong())
                val text = game.cages.joinToString(",") + "|" + game.sums.joinToString(",")
                assertEquals(hashes[seed], fnv1a64(text).toULong(), "$difficulty seed $seed")
            }
        }
    }
}

private val GOLDEN_V1: Map<Difficulty, ULongArray> = mapOf(
    Difficulty.EASY to ulongArrayOf(
        0x56bc76ac673693d1UL, 0x3153527a9489b600UL, 0x7e00ad5ccec3622aUL, 0xa4c3cede90a60047UL, 0x186d480aa15f582eUL,
        0x27645b06ae3bfc3cUL, 0x5e1609ec5af255deUL, 0x840b3df4ab505d60UL, 0x67571add5d87fafdUL, 0x219ab59e84f5733cUL,
        0x68c4bc1ac2557d77UL, 0x54b3435d7b770e68UL, 0x05767ac869e7beb5UL, 0x7965bc5f0321d6e7UL, 0xf29978c93575997bUL,
        0x16793414bc22df16UL, 0x2cf7147f0528a08dUL, 0xa4e2880db28a83ccUL, 0xc994a0fc4b6b8c57UL, 0x951683b3fb290228UL,
        0x4276a210dc123881UL, 0x5a27c2854aec2460UL, 0xffc07712572c5067UL, 0x26d7cb0a98d75c27UL, 0x146b7b301274ea1eUL,
        0x0787fb8f6b09586fUL, 0x9a20f58b770d4715UL, 0xe39bbef59c11c595UL, 0x6a5efc36b7e2b038UL, 0x4219b812121dde63UL,
        0xefaf5640fcde3817UL, 0x84283fe5ebe12442UL, 0xba3225a09e0aff03UL, 0xf7d59c8ed8e7fbaaUL, 0xc7ae04b2df9a1fe3UL,
        0xdb8bdd8c9dc33b03UL, 0x3488c04096c64121UL, 0x86ea5e9189be95c1UL, 0xff7144939018f8c2UL, 0xb40b473dadf9dbeaUL,
        0x6d43778fa97329f0UL, 0x0e616520610f209fUL, 0x181996fa462e8d9fUL, 0x1d8e86f9fff4712eUL, 0xc3a7c8bc9d3657b3UL,
        0x844e40b8c1daf235UL, 0x36001b5e433a3c9aUL, 0xe7f1700681211bbcUL, 0x5f84ddaa26eb7b95UL, 0xec4db0798f309a86UL,
    ),
    Difficulty.MEDIUM to ulongArrayOf(
        0x727222e7a8cb4d2aUL, 0x956c1c99a0c65a88UL, 0x8104e3140b0b2652UL, 0xe8777bab95f1dbc6UL, 0x792d2bbebc5320e0UL,
        0x21134c39455cb5ecUL, 0x78acf8a74bf1abf2UL, 0xbb557877860535b1UL, 0xb5ff22873e5cffddUL, 0x736ef3a50ff6b631UL,
        0x8d5efbc89e605fc1UL, 0x39c9494bbd5d96a0UL, 0x693cb3f1c1539f13UL, 0xed1712bf9d10b597UL, 0xaf0ad64af1639574UL,
        0x341bc191f20f2ff8UL, 0x79a09a2b96226eb3UL, 0x72e3562100032baaUL, 0xae990d11b40cdbddUL, 0x0182dccd19151c8cUL,
        0xbc5376c82869029dUL, 0xfdc83bce8c7c578dUL, 0xeac384314f7bdc4aUL, 0x4a5cf4e948a6e381UL, 0x9662e6b25cc1146aUL,
        0x995c8767d97a3a10UL, 0xf6e0285b72452486UL, 0x0abd296bbfcdb0a8UL, 0xf4b6e9ef6979bdf4UL, 0x5f58bb4ffc785786UL,
        0xd4e83f0704a7994cUL, 0x1fffbca7d4e3671fUL, 0xf33b9f2b2c1d3b64UL, 0xce38cc8f6746dc75UL, 0x505eee28d6184ad6UL,
        0x7adddc729e8892b6UL, 0xf94c65a035a3f629UL, 0x8e892eb145c28054UL, 0x314cb5b662d2769eUL, 0xab7ea53d73ff296fUL,
        0x99f3f2a4f96e6197UL, 0xecef663c3d30272eUL, 0x88f6d362aa73aa19UL, 0xf05dac2b835c78e2UL, 0xca86137fb5d0c0c1UL,
        0xc3cb40f945580b39UL, 0xb05c8a77005ad6a0UL, 0x0716f1a85a962f97UL, 0x0e7e0a737343962cUL, 0x02b8e2ccfb823268UL,
    ),
    Difficulty.HARD to ulongArrayOf(
        0x09cd8f7fa0ce8d04UL, 0x07a057cb1afa268cUL, 0xbbdc786e23e31c59UL, 0xa9bdfa9e8758a96aUL, 0xf39e803d68757ea8UL,
        0xe403760022d9636eUL, 0xb3ce95e2046d2b68UL, 0x68085fd55e09701bUL, 0xd088998badd4a87aUL, 0x0ec0039059859e21UL,
        0xf145c9d781e8055aUL, 0xafcb4436ea441a29UL, 0xb86fa1866932ec7fUL, 0x983580e166716f47UL, 0xbd003035a2ea59daUL,
        0x313ad1536e70c741UL, 0xe3ec47c81ab3d0cdUL, 0xfa77d12d43b61ccfUL, 0x2be27432c2e1e46dUL, 0x5c8997acf7a079a5UL,
        0xcafb4551f5fe9762UL, 0xb8bca532fe82a3f4UL, 0x91d1fef14badd997UL, 0x8a684b2ab9fb7289UL, 0xdc4135d23e5dec5dUL,
        0xc43986a3fe52277bUL, 0x81c64a21b949574eUL, 0x8184dc27e20c48b0UL, 0x7ea7ca318e2fc999UL, 0x469135126c0edfbbUL,
        0x4e22fc55b1ccb177UL, 0xe22b091a1a74ae79UL, 0x6dd0d7b134597e29UL, 0x762e579233955095UL, 0x15a257c4a1e1c7e9UL,
        0x46693378a4faab1eUL, 0xd3ee488545a9ae87UL, 0x9eb17eca1e653f1cUL, 0xce07918f2adc9c40UL, 0x2407f6e55d77c359UL,
        0x4e8de10f83013a13UL, 0x02865d74fe25bdf8UL, 0x741e6cc60555c847UL, 0xa36bedd677130b9bUL, 0x3af7a30363e09400UL,
        0x74163e8d80fe196bUL, 0xe7c8210dff598576UL, 0x26cff7ab1bea1ca9UL, 0x9c7be07cee9d3634UL, 0x5bfff46e8d903fafUL,
    ),
)
