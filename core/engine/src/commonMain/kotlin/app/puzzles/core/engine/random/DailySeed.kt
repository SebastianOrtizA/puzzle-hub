package app.puzzles.core.engine.random

/**
 * Daily seed = splitMix64(fnv1a64("daily|$gameId|v$generatorVersion|$localDate")).
 * [localDate] is ISO yyyy-MM-dd in the player's local time. FROZEN.
 */
fun dailySeed(gameId: String, generatorVersion: Int, localDate: String): Long =
    SplitMix64.mix(fnv1a64("daily|$gameId|v$generatorVersion|$localDate"))
