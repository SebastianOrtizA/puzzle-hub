package app.puzzles.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The text a player sends tells the game, the day and the result, and nothing about the board. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "en")
class ShareTextTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun text(won: Boolean, facts: ResultFacts, share: ShareContext): String {
        var out = ""
        compose.setContent { out = shareText(won, facts, share) }
        compose.waitForIdle()
        return out
    }

    @Test fun freeGameNamesTheLevel() {
        val facts = ResultFacts(timeMs = 252_000, streak = 3)
        assertEquals("Tinta · Sudoku (Hard)\n⏱ 4:12 · 🔥 3", text(true, facts, ShareContext("Sudoku", "Hard")))
    }

    @Test fun dailyNamesTheDay() {
        val facts = ResultFacts(timeMs = 65_000, dailyEpochDay = 20_800)
        assertEquals("Tinta · Mines · Daily 13 Dec\n⏱ 1:05", text(true, facts, ShareContext("Mines", "")))
    }

    @Test fun scoreGameSharesTheScoreOnly() {
        val facts = ResultFacts(score = 2048, timeMs = 90_000)
        assertEquals("Tinta · Merge\nScore 2048", text(false, facts, ShareContext("Merge", "")))
    }
}
