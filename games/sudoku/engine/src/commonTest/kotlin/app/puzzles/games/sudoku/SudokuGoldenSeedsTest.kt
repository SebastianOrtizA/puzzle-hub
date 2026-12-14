package app.puzzles.games.sudoku

import app.puzzles.core.engine.random.fnv1a64
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Golden seeds for generator v1: FNV-1a 64 of the 81 givens (row-major, 0 = empty), seeds 0..49 per difficulty.
 * Once v1 is released these never change: a different puzzle for the same seed means the frozen generator
 * changed, so add `generators/v2` instead.
 */
class SudokuGoldenSeedsTest {
    @Test fun generatorV1PuzzlesMatchGoldenHashes() {
        assertEquals(Difficulty.entries.toSet(), GOLDEN_V1.keys)
        for ((difficulty, hashes) in GOLDEN_V1) {
            assertEquals(50, hashes.size)
            for (seed in hashes.indices) {
                val givens = SudokuEngine.newGame(SudokuConfig(difficulty), seed.toLong()).givens.joinToString("")
                assertEquals(hashes[seed], fnv1a64(givens).toULong(), "$difficulty seed $seed")
            }
        }
    }
}

private val GOLDEN_V1: Map<Difficulty, ULongArray> = mapOf(
    Difficulty.EASY to ulongArrayOf(
        0x5424321ea0e6103eUL, 0xce23c7c347c7b517UL, 0x50044d010f953879UL, 0x15589c1776b0db80UL, 0x5d86b46ebc181f04UL,
        0x8b6e1d06d024ed50UL, 0xaad3c154be93e9fcUL, 0x26c69ba5902ebb9aUL, 0xafb4307906da3499UL, 0x5214833268fe812eUL,
        0x3922a638617364caUL, 0xf3a516d04c798d37UL, 0x78ebff193ac265b2UL, 0x1b7c6df6dcac04c0UL, 0x647336e72cb0a40aUL,
        0x3cf8b71c788c217bUL, 0x46afcbd6c38d237fUL, 0x4043e38763fca130UL, 0x9850c76b2b1b1389UL, 0x9e9315718ba83e5aUL,
        0x5825b43361c4a036UL, 0x12770e6326f24c0eUL, 0xd3ca8492830c98b2UL, 0x7fa25bd49a614802UL, 0xc7429881aced0f2eUL,
        0xe1fc2084a4f6942fUL, 0x2a5e7dcf8543ad0dUL, 0x9ac3006fa2e35be4UL, 0x13c5f52dd49554e8UL, 0x0cdd860935e284ddUL,
        0x96f079af312c88fbUL, 0x31e70e71d2f59fe5UL, 0x31a6d16231b06591UL, 0xda83584bf6c9f71dUL, 0xf235f4f2293464f0UL,
        0x852214f830210d62UL, 0x16fe292efbc995efUL, 0xc93bae9e95927f66UL, 0x2d267d5407b247dbUL, 0xce197e3a60831b8fUL,
        0xc36b53d67066c01aUL, 0x4a7aad0b2c328353UL, 0x042a0fd58aa0ea3aUL, 0xe5a46e9c6830e131UL, 0x37c74c5bf96d09e7UL,
        0xec3007f169b92cfeUL, 0xb30464ca72bc41c7UL, 0x91cc03452322f816UL, 0x0c92104bdb3c7c70UL, 0x69ac669ba8a161deUL,
    ),
    Difficulty.MEDIUM to ulongArrayOf(
        0xbf8d2a1c6d947b2dUL, 0x97d8333d79078899UL, 0x10b48ceaac82b37bUL, 0xa8d0cbcbcd18dea7UL, 0x6f3e576cdc99911aUL,
        0x32de14665ac15d36UL, 0x372f142385cf8733UL, 0xba03275747dabab9UL, 0x19b84d14dbbf6170UL, 0x5c7dd50bd414da24UL,
        0xac85e2ab4c40b50fUL, 0x22c7e3a3a818e4ebUL, 0xf7973e7084c031c8UL, 0xcba3cf32cc91b3cdUL, 0xad0103a1f428e6acUL,
        0x7a91326691fe69f4UL, 0xaeee877fe8b78695UL, 0x0c884caacf7ad3b3UL, 0x8d60595209f2e0afUL, 0x31c86392d2f04180UL,
        0x33c21fb1819332a6UL, 0x2e954b33431b9c20UL, 0xb4df8d0fd6d959dcUL, 0x7f0dee85043cc740UL, 0x6447ee41d2d6c9e7UL,
        0xa82f19495c1a718aUL, 0xffec1a2acb4683bbUL, 0x04324c6141034e04UL, 0xc1581ba3a699faddUL, 0x6a21876654d8d289UL,
        0x9cc42025fbe38b6cUL, 0x04e6f2bcb60f9a8eUL, 0x52415468630cc2c0UL, 0xdb3f3eb3be2ead81UL, 0x7612d9dad1295ab2UL,
        0xfc32c7e7b785f176UL, 0x10145443c08f82a9UL, 0x000b8d309935c6c2UL, 0xc4a9a4e80fe0bbccUL, 0xbabb030fe885ab87UL,
        0x0cda74cb9ac9eb65UL, 0xf664078a5c3b361eUL, 0x33ea38c94c207e74UL, 0x50063c7908840f53UL, 0x5b5019ad997d1852UL,
        0xfe12b50b70e44810UL, 0x06db18dc9d567700UL, 0x7d12e2d2a2757604UL, 0x3655ca64793f9fb5UL, 0xd31e23cd823fda3cUL,
    ),
    Difficulty.HARD to ulongArrayOf(
        0x6629cb212023b27eUL, 0xaded37451be5649fUL, 0x1ffb28ea7e6689b6UL, 0xcb03832827a998b5UL, 0xa9c6a6dfb185ad49UL,
        0x5bc2ce1cc19eab04UL, 0x6176b13326e009adUL, 0xe0c0994c86cebb38UL, 0xb531e6c80839c49eUL, 0x5f232dbd13f77744UL,
        0x675fd6e12639f632UL, 0xf31ab58ede0be49cUL, 0x6af91a805cb044acUL, 0x0f1b3eb9bfef1502UL, 0x1ff5fba615535b52UL,
        0x378936acd6ba7560UL, 0x806a79dec26e327aUL, 0x7a14ea3b9db495f2UL, 0x7d8a33c7c138c447UL, 0xdaacf89d24964c63UL,
        0x1d233c65756d3d42UL, 0x990907fafd3fb836UL, 0x2b750c512c5201c7UL, 0x013b2fc56c57def6UL, 0xf1b700c046899b6aUL,
        0xab0e7928fedc71e1UL, 0x830ffc0210fae448UL, 0x29aff3233bf9b6eaUL, 0x85b0ed6038a859cfUL, 0xb5fcb687bbcb87efUL,
        0x8243fc4b6abf968cUL, 0x9446889b58297df7UL, 0xc9c7008103b7428bUL, 0x97e956f54f777976UL, 0x32e0c70a83250e04UL,
        0x233f84a02123fac1UL, 0x5b3c240416917279UL, 0xee47821b18fca2aaUL, 0xb6b9b70747703688UL, 0x682ace5197d9be61UL,
        0xab7deff4a2af3a3dUL, 0x49090fcd51ec2910UL, 0x6f0a37be660fff76UL, 0xa7b782f530abe248UL, 0xe87fe9352c1b5e65UL,
        0xcbe2d1ba6333b650UL, 0xec7211226a294297UL, 0x827fafaa5e73e7edUL, 0x64187ea0b8779711UL, 0x80c42713550f3b65UL,
    ),
    Difficulty.EXPERT to ulongArrayOf(
        0x85504e631b14240dUL, 0x9bf217622295e44dUL, 0x19a5ea30cd93514cUL, 0x16f9a976fab3dcf7UL, 0xf361b7dd79425747UL,
        0x3b73a9892b97b573UL, 0x06d8ab176fd3753bUL, 0x61e32176d02639abUL, 0x35acf04350cdb143UL, 0xc8ee12bb1e9177a1UL,
        0x64a43ad4219a70e8UL, 0x4e96a5fd04328c3bUL, 0x560258ec762ca863UL, 0x50a413098921f96cUL, 0x6364ed71db1ded11UL,
        0x1e59261308fe2751UL, 0x44c51fe1c1144002UL, 0x4e83fe88fd72fb09UL, 0x22abd7bc0c604cf1UL, 0xfc085368da714fdfUL,
        0x45d589202f364e01UL, 0xa3b97e9fd76496cbUL, 0xb66bc70fff2a2fb1UL, 0x0e7ae2c62d683632UL, 0x04e1cabe861c9cf1UL,
        0xa5a4d725ea6a8d83UL, 0xb4a8b5722ed99fbaUL, 0xab00a7bef4dbe15aUL, 0x0a81d1f97a797c05UL, 0xc607ae2b95c9437aUL,
        0xbfcf37c861e57e0aUL, 0x8d01a2fb56c47833UL, 0x18e380d571103b48UL, 0x7b6e4ff9f1b1b1f3UL, 0x1c12d71fcb4665c5UL,
        0xae37d70faa80a0cdUL, 0x3ce8a5581d4a1820UL, 0xbc17c3e7711ce2d9UL, 0x401daf2592db8ad8UL, 0xee1a4ee29f9351e6UL,
        0xf50f2bd34537f6e6UL, 0x2c01f0a604caad6aUL, 0xc08ff5bc971e3a1aUL, 0x4797d37190ea6700UL, 0xac8b875cb29720edUL,
        0x3cdec44562bbdc91UL, 0xf5440b3a174012fbUL, 0x4ee15c4e01c6cab9UL, 0xd0f021e12daf18cbUL, 0xbad79febb1ace2b5UL,
    ),
)
