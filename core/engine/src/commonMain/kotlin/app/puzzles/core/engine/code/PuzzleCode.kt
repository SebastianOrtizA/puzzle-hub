package app.puzzles.core.engine.code

import app.puzzles.core.engine.random.fnv1a64

/**
 * A puzzle that can be told to someone: `SUD-1-MEDIUM-7KQ2-9XPA-3ZZ1-0C`.
 *
 * [game] is a three-letter tag, [generatorVersion] picks the frozen generator (so a code stays valid
 * forever), [params] is the game's difficulty or size id, [seed] the 64-bit seed. The seed is written in
 * Crockford base32 and the last character is a check, so a mistyped code is caught instead of opening
 * another puzzle. Codes are read ignoring case, spaces and the look-alikes I, L and O.
 */
data class PuzzleCode(val game: String, val generatorVersion: Int, val params: String, val seed: Long) {
    init {
        require(game.length == GAME_LENGTH && game.all { it in 'A'..'Z' }) { "game tag must be three capital letters" }
        require(generatorVersion in 1..MAX_VERSION) { "generator version out of range" }
        require(params.isNotEmpty() && params.length <= MAX_PARAMS && params.all { it in 'A'..'Z' || it in '0'..'9' }) {
            "params must be 1 to $MAX_PARAMS capital letters or digits"
        }
    }

    fun encode(): String {
        val body = seedText(seed)
        val check = checkChar(game, generatorVersion, params, body)
        val groups = (body + check).chunked(GROUP)
        return (listOf(game, generatorVersion.toString(), params) + groups).joinToString("-")
    }

    companion object {
        private const val GAME_LENGTH = 3
        private const val MAX_VERSION = 99
        private const val MAX_PARAMS = 8
        private const val GROUP = 4
        private const val SEED_CHARS = 13
        private const val BITS = 5
        private const val ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"

        /** Null if [text] is not a code made by [encode] (wrong shape, a mistyped character, a bad check). */
        fun decode(text: String): PuzzleCode? {
            val parts = text.trim().uppercase().split('-', ' ').filter { it.isNotEmpty() }
            val version = parts.getOrNull(1)?.takeIf { v -> v.all(Char::isDigit) }?.toIntOrNull()
            val chars = parts.drop(HEAD).joinToString("").map(::normalised)
            if (version == null || chars.size != SEED_CHARS + 1 || null in chars) return null
            return fromParts(parts[0], version, parts[2], chars.filterNotNull().joinToString(""))
        }

        private fun fromParts(game: String, version: Int, params: String, chars: String): PuzzleCode? {
            val body = chars.take(SEED_CHARS)
            val seed = seedOf(body)?.takeIf { chars.last() == checkChar(game, version, params, body) }
            return seed?.let { runCatching { PuzzleCode(game, version, params, it) }.getOrNull() }
        }

        private const val HEAD = 3

        private fun normalised(c: Char): Char? = when (c) {
            'I', 'L' -> '1'
            'O' -> '0'
            else -> c.takeIf { it in ALPHABET }
        }

        private fun seedText(seed: Long): String {
            var rest = seed.toULong()
            val out = CharArray(SEED_CHARS)
            for (i in SEED_CHARS - 1 downTo 0) {
                out[i] = ALPHABET[(rest and MASK).toInt()]
                rest = rest shr BITS
            }
            return out.concatToString()
        }

        private const val MASK = 31uL

        /** The first character holds only 4 bits of the seed: a larger one is not something [encode] makes. */
        private fun seedOf(body: String): Long? {
            if (ALPHABET.indexOf(body[0]) > MAX_TOP) return null
            var value = 0uL
            for (c in body) value = (value shl BITS) or ALPHABET.indexOf(c).toULong()
            return value.toLong()
        }

        private const val MAX_TOP = 15

        /**
         * Weighted sum of the seed digits (odd weights, so any single wrong digit changes it) plus a hash of the
         * head, taken mod 32: a single mistyped seed character is always caught, other mistakes 31 times in 32.
         */
        private fun checkChar(game: String, version: Int, params: String, body: String): Char {
            val head = (fnv1a64("code|$game|$version|$params").toULong() % ALPHABET.length.toULong()).toInt()
            val sum = body.withIndex().sumOf { (i, c) -> ALPHABET.indexOf(c) * (2 * i + 1) }
            return ALPHABET[(head + sum) % ALPHABET.length]
        }
    }
}
