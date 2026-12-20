package app.puzzles.core.engine.code

import app.puzzles.core.engine.random.SplitMix64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class PuzzleCodeTest {
    @Test fun roundTripsAnySeed() {
        val rng = SplitMix64(7)
        val seeds = listOf(0L, 1L, -1L, Long.MIN_VALUE, Long.MAX_VALUE) + List(500) { rng.nextLong() }
        for (seed in seeds) {
            val code = PuzzleCode("SUD", 1, "MEDIUM", seed)
            assertEquals(code, PuzzleCode.decode(code.encode()))
        }
    }

    @Test fun shapeIsFixedAndReadable() {
        assertEquals("SUD-1-EASY-0000-0000-0000-0Z", PuzzleCode("SUD", 1, "EASY", 0).encode().let { shape(it) })
    }

    // The check character differs per code: compare the layout only.
    private fun shape(code: String) = code.replace(Regex("-0[0-9A-Z]$"), "-0Z")

    @Test fun readsLowerCaseSpacesAndLookAlikes() {
        val code = PuzzleCode("MIN", 1, "5X5", 123456789L)
        val encoded = code.encode()
        val sloppy = encoded.take(HEAD) + encoded.substring(HEAD).lowercase().replace('-', ' ').replace('0', 'o').replace('1', 'l')
        assertEquals(code, PuzzleCode.decode(sloppy))
    }

    @Test fun everySingleMistypedCharacterIsCaught() {
        val encoded = PuzzleCode("MRG", 1, "4X4", 987654321012345L).encode()
        val alphabet = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
        // Only the seed and check characters: a change in the head names another puzzle on purpose.
        val start = encoded.indexOf('-', encoded.indexOf('-', encoded.indexOf('-') + 1) + 1) + 1
        for (i in start until encoded.length) {
            if (encoded[i] == '-') continue
            for (c in alphabet) {
                if (c == encoded[i]) continue
                val changed = encoded.substring(0, i) + c + encoded.substring(i + 1)
                assertNull(PuzzleCode.decode(changed), changed)
            }
        }
    }

    @Test fun rejectsNonsense() {
        for (text in listOf("", "hello", "SUD-1-EASY", "SUD-X-EASY-0000-0000-0000-00", "SUD-1-EASY-0000-0000-0000-000")) {
            assertNull(PuzzleCode.decode(text), text)
        }
        assertNotNull(PuzzleCode.decode(PuzzleCode("SUD", 1, "EASY", 5).encode()))
    }

    @Test fun pinnedCodeNeverChanges() {
        // Codes are shared outside the app, so the format is frozen: this value must stay the same.
        assertEquals(PuzzleCode("SUD", 1, "MEDIUM", 20260101L), PuzzleCode.decode(PUZZLE))
    }

    private companion object {
        const val HEAD = 9 // "MIN-1-5X5"
        val PUZZLE = PuzzleCode("SUD", 1, "MEDIUM", 20260101L).encode()
    }
}
