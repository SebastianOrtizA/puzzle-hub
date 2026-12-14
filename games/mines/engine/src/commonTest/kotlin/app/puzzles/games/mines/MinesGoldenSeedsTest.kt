package app.puzzles.games.mines

import app.puzzles.core.engine.random.fnv1a64
import kotlin.test.Test
import kotlin.test.assertEquals

/** The first tap a golden seed is generated with: a different cell for each seed. */
internal fun goldenTap(difficulty: Difficulty, seed: Int) = seed * 37 % (difficulty.width * difficulty.height)

/**
 * Golden seeds for generator v1: FNV-1a 64 of the comma-joined mine cells, 200 seeds in total.
 * Once v1 is released these never change: a different board for the same seed and tap means the frozen
 * generator changed, so add `generators/v2` instead.
 */
class MinesGoldenSeedsTest {
    @Test
    fun generatorV1BoardsMatchGoldenHashes() {
        assertEquals(Difficulty.entries.toSet(), GOLDEN_V1.keys)
        assertEquals(200, GOLDEN_V1.values.sumOf { it.size })
        for ((difficulty, hashes) in GOLDEN_V1) {
            for (seed in hashes.indices) {
                val state = MinesEngine.newGame(MinesConfig(difficulty), seed.toLong())
                val mines = MinesEngine.start(state, goldenTap(difficulty, seed)).state.mines
                assertEquals(hashes[seed], fnv1a64(mines.joinToString(",")).toULong(), "$difficulty seed $seed")
            }
        }
    }
}

private val GOLDEN_V1: Map<Difficulty, ULongArray> = mapOf(
    Difficulty.EASY to ulongArrayOf(
        0x4dee7103abf62c0cUL, 0x222089db6ec9937eUL, 0xc14dbace359c04aaUL, 0xfc5257e4f2f09fbbUL, 0x55fb48d5073bf39eUL,
        0x0ee05446cdeb8be4UL, 0x1893d3e47834ee27UL, 0x809da53b123ed058UL, 0x9199deda956b96cdUL, 0x9973172a58d197b3UL,
        0xc7a5f2dc3b09b8e4UL, 0x85e412a6f552bb6cUL, 0x324ab48b358d58a7UL, 0x6c46ea0eecf55405UL, 0xda608a695f976577UL,
        0xfd95faa81123a50eUL, 0x93fc18144fc4cc21UL, 0x62c8f322b2820714UL, 0xd43e125d6ec9e87eUL, 0x8309a22fc989c87cUL,
        0x262338457e73fee0UL, 0x1c924fced0388810UL, 0x5c50e47617dbc963UL, 0x8d179bf4fcbe1b08UL, 0x69b8bdbeab10fc59UL,
        0x675c8020d0a25a98UL, 0x7970b24650b5fd6dUL, 0xde3511d5ab8d74b1UL, 0x1c575c7b8bfe6d52UL, 0x9ddb412713573af9UL,
        0x2cc9d6be0b14b424UL, 0xaeb8987e3b8c39f9UL, 0x3903bb97ccebe725UL, 0x4958f140c582a68dUL, 0x7a847631d1c71948UL,
        0xc4218a47a84b5ac5UL, 0x91718a82e66680ddUL, 0x3a30ccff239d636bUL, 0x5a26c5f0936c4cbbUL, 0xbff4360020abf28eUL,
        0x62f8c5f824be23c5UL, 0xba0aa28bf68b73baUL, 0xd6d74b6b028f0e02UL, 0x66e4f2501da6aaddUL, 0x745d338b9377baa9UL,
        0xdd1af27037aca867UL, 0xfc71fd1f435ec9faUL, 0xa0853b2ea28c0cfdUL, 0x76c6f2ea52eb5b88UL, 0x52f82880bdab0d0eUL,
    ),
    Difficulty.MEDIUM to ulongArrayOf(
        0xde8af5f405ed07cfUL, 0x09b92265d202e1beUL, 0xef01fd50b6e8c79dUL, 0x7614afb46176b323UL, 0x05200a6883a0c41aUL,
        0x08d29c9d32aed563UL, 0x4c88930fad7ac4bdUL, 0x3062e6c0b4f2e972UL, 0x511ab089e1d43279UL, 0x6b5ac033756eb938UL,
        0x0a31b9b7b6a8bc3dUL, 0x4481c1b69b68446aUL, 0x1f017a796c624d44UL, 0x19c01fe25738a95bUL, 0x5213c7a0e9cf9a0eUL,
        0x9e385690bceaf04dUL, 0xee44b98749567146UL, 0x5a7eabf6b0cd81aeUL, 0xf97594ecbd1a6796UL, 0x08368dbf18a72b8aUL,
        0xcf9ab57e721487bcUL, 0x68c173a717256585UL, 0x5141bd873599c90bUL, 0xf0e2203d22a4ce5bUL, 0x5ba55bc3b616a903UL,
        0x82d445caa6967009UL, 0x40e567d0386e0cc7UL, 0x3dfb6b5f9e8765e0UL, 0x5b04de9de9c33f66UL, 0xaf4690579c45820eUL,
        0x9661589543a624ffUL, 0xe031802250aa3f30UL, 0x043ab64d7206ee8cUL, 0xc7db357f16b6d682UL, 0xe094f2965d9ce52fUL,
        0x5156fa5bd4d96462UL, 0x1f256b2b7f35beb3UL, 0x477d3b8525ac9f79UL, 0xd3df9f5dab424ed1UL, 0x04a5867abfa198baUL,
        0x757aa1b86c4470fdUL, 0x4bca41d17d4b26d0UL, 0x5b49daf915174507UL, 0xf471eb9f316673bdUL, 0x8a5ddc04a65fa407UL,
        0xb33c9a30aff2b9f9UL, 0xb0565b1573fcad1aUL, 0xbfe63b1c6aa86cf4UL, 0xbb53b4a943058165UL, 0xe03be8abd8ea14b8UL,
    ),
    Difficulty.EXPERT to ulongArrayOf(
        0xab2912ed1af96628UL, 0xe32f356d5f292a6aUL, 0x4bfdb549f2885454UL, 0xefea962b0d4acfedUL, 0xbeb6817630688020UL,
        0xcc6b57dbd0f88ce7UL, 0x8c85f31ce692c3c0UL, 0x478df1bf629b0ea3UL, 0xfc835634c8da6ff6UL, 0xe03533828f1c1ef6UL,
        0x5d607ea0b22c98feUL, 0x38ca0b5dee4e282cUL, 0xe72f0ae83bbabe61UL, 0x773f953ebb580e6bUL, 0x5903672d131f2df9UL,
        0x05d122dbdcd98eafUL, 0x6adef5fabf821cd5UL, 0xd0a13172362819e8UL, 0xd9c3bfff21ac6e02UL, 0x5712a2db311293f5UL,
        0xa8829eea52ba917cUL, 0x6557027354ad1de8UL, 0xb46973932776fe43UL, 0x84b2d424982458d6UL, 0xd8d5b5b662ebf68aUL,
        0x035a2c635812064fUL, 0x6d4b18480d58ab36UL, 0x60d243a5ccfe9bb8UL, 0x9b7ce730fd6f0744UL, 0x22d96da72dd8bd81UL,
        0xcd3c66f6811f89fbUL, 0xa42f602280d69a72UL, 0x9914003b6ae3e8e9UL, 0xa5513ba48d7f8b44UL, 0x4795d6233f089813UL,
        0x032aef9a07210df3UL, 0x8c27f936b90f8e99UL, 0x915b1b1176a773ddUL, 0x87e34d8a303b9e1dUL, 0xe2717caa2d324f84UL,
        0xf71e4a67040a0aaaUL, 0xaab42bc0fa3397a6UL, 0x16218ec4d4cbbc1eUL, 0x9e16ff4854ce8ae9UL, 0x3a9e4d8fe8f93485UL,
        0x86fd0d5b666807f9UL, 0xff242f72e39cc437UL, 0xaffc4efbbba0c347UL, 0x6567334f454c47fdUL, 0x79b505fa6d926620UL,
        0x32821377434fca26UL, 0xb2d815ae61e192a1UL, 0x748bccde7ef0b5abUL, 0x3325ef1b74767038UL, 0x1d36b9fa194d3113UL,
        0xecf12814f92ae51fUL, 0xb4cf501dcea72d85UL, 0xcb52e0179d319a4dUL, 0x8bf9c9cd170eb017UL, 0x3379c63929133a85UL,
        0x291c3feecfff4b08UL, 0x1f1af4d881257e8dUL, 0xb8ae9447c2373c46UL, 0x9b452271fae5ea49UL, 0xf6ffd102ed458e62UL,
        0x341d0ae1f5a1cba6UL, 0x8a778a52708d7e51UL, 0xda9ab7b780c0548fUL, 0x23aa9bd04a5b6d3fUL, 0x9f6410cf0aa60fadUL,
        0xfd6b24c28fa12ec0UL, 0x7f9870fc797e375eUL, 0xa2b70a134c9de642UL, 0x0c815c37c251443bUL, 0x24e9edf209595e07UL,
        0x2ad47ccf309b94bbUL, 0x82a6cc1dd83f44b6UL, 0x0725014a2e897ef1UL, 0xdf6a80f731446920UL, 0x0896dca728069f03UL,
        0x4be1b6d7e54cd26eUL, 0x6ef39067540e8098UL, 0x9e3e2bfe9771f75eUL, 0x7668c3d929ea25c6UL, 0xd386fa2ba317d349UL,
        0xe023448d7d2b09e0UL, 0xcf2be911ea82b72eUL, 0x9e1ff5f25c19925bUL, 0x73986efc03c2bd2bUL, 0x872c9c381cc7eb63UL,
        0xb916812b18852bd4UL, 0xb4891f4d00078096UL, 0x4a1ca2ed1d8df79dUL, 0x4140014120a8e538UL, 0xd3de9885810a4b59UL,
        0x0325814f3ea3f380UL, 0x8a91c6bdbc6ecef6UL, 0x940ba059fb6377c2UL, 0xbfd09ff7b2e36d2dUL, 0x16227f4b25ab5e31UL,
    ),
)
