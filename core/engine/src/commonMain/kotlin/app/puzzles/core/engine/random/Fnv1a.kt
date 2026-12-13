package app.puzzles.core.engine.random

/** 64-bit FNV-1a over the UTF-8 bytes of [s]. FROZEN (feeds the daily seed). */
fun fnv1a64(s: String): Long {
    var h = -0x340d631b7bdddcdbL // 0xCBF29CE484222325
    for (b in s.encodeToByteArray()) {
        h = (h xor (b.toLong() and 0xFF)) * 0x100000001b3L
    }
    return h
}
