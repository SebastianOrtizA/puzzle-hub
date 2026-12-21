package app.puzzles.games.codebreaker

import app.puzzles.core.engine.game.GameEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CodeBreakerEngineTest {
    private fun state(secret: List<Int>, difficulty: Difficulty = Difficulty.MEDIUM, guesses: List<List<Int>> = emptyList()) =
        CodeBreakerState(difficulty, secret, guesses)

    @Test fun feedbackCountsExactAndMisplaced() {
        assertEquals(Feedback(4, 0), CodeBreakerEngine.feedback(listOf(0, 1, 2, 3), listOf(0, 1, 2, 3), 6))
        assertEquals(Feedback(0, 4), CodeBreakerEngine.feedback(listOf(0, 1, 2, 3), listOf(3, 2, 1, 0), 6))
        assertEquals(Feedback(1, 1), CodeBreakerEngine.feedback(listOf(0, 1, 2, 3), listOf(0, 3, 4, 5), 6))
        assertEquals(Feedback(0, 0), CodeBreakerEngine.feedback(listOf(0, 1, 2, 3), listOf(4, 4, 5, 5), 6))
    }

    @Test fun repeatedColoursAreCountedOnce() {
        // One 0 in the code: only one of the guessed 0s scores.
        assertEquals(Feedback(0, 1), CodeBreakerEngine.feedback(listOf(0, 1, 2, 3), listOf(4, 0, 0, 5), 6))
        assertEquals(Feedback(1, 0), CodeBreakerEngine.feedback(listOf(0, 1, 2, 3), listOf(0, 0, 0, 5), 6))
        assertEquals(Feedback(2, 1), CodeBreakerEngine.feedback(listOf(1, 1, 2, 0), listOf(1, 1, 0, 3), 6))
    }

    @Test fun correctGuessWins() {
        val (next, events) = CodeBreakerEngine.reduce(state(listOf(1, 2, 3, 4)), CodeBreakerAction.Guess(listOf(1, 2, 3, 4)))
        assertTrue(CodeBreakerEngine.isSolved(next))
        assertTrue(GameEvent.Won in events)
    }

    @Test fun lastWrongGuessLoses() {
        val tried = List(9) { listOf(0, 0, 0, 0) }
        val s = state(listOf(1, 2, 3, 4), guesses = tried)
        val (next, events) = CodeBreakerEngine.reduce(s, CodeBreakerAction.Guess(listOf(0, 0, 0, 0)))
        assertTrue(next.isLost)
        assertTrue(GameEvent.Lost in events)
        assertTrue(CodeBreakerEngine.reduce(next, CodeBreakerAction.Guess(listOf(1, 2, 3, 4))).isRejected)
    }

    @Test fun rejectsBadCodes() {
        val s = state(listOf(0, 1, 2, 3), Difficulty.EASY)
        assertTrue(CodeBreakerEngine.reduce(s, CodeBreakerAction.Guess(listOf(0, 1, 2))).isRejected)
        assertTrue(CodeBreakerEngine.reduce(s, CodeBreakerAction.Guess(listOf(0, 1, 2, 6))).isRejected)
        assertTrue(CodeBreakerEngine.reduce(s, CodeBreakerAction.Guess(listOf(0, 0, 1, 2))).isRejected)
        assertEquals(false, CodeBreakerEngine.reduce(state(listOf(0, 1, 2, 3)), CodeBreakerAction.Guess(listOf(0, 0, 1, 2))).isRejected)
    }

    @Test fun easyCodesNeverRepeatAColour() {
        for (seed in 0L until 200) {
            val code = CodeBreakerEngine.newGame(CodeBreakerConfig(Difficulty.EASY), seed).secret
            assertEquals(code.size, code.toSet().size)
        }
    }

    @Test fun hintIsConsistentAndSolvesWithinTheLimit() {
        for (difficulty in Difficulty.entries) {
            for (seed in 0L until 30) {
                var s = CodeBreakerEngine.newGame(CodeBreakerConfig(difficulty), seed)
                while (!s.isCracked && !s.isLost) {
                    val hint = assertNotNull(CodeBreakerEngine.hint(s))
                    s = CodeBreakerEngine.reduce(s, hint.action).state
                }
                assertTrue(s.isCracked, "$difficulty seed $seed lost to its own hints")
            }
        }
    }

    @Test fun noHintOnceOver() {
        assertNull(CodeBreakerEngine.hint(state(listOf(1, 2, 3, 4), guesses = listOf(listOf(1, 2, 3, 4)))))
    }
}
