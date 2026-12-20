package app.puzzles

import app.puzzles.data.DailyMark
import app.puzzles.data.HubEntry
import app.puzzles.data.HubSnapshot
import app.puzzles.data.Thumbnail
import app.puzzles.feature.hub.HubGame
import org.junit.Assert.assertEquals
import org.junit.Test

class ShortcutSpecsTest {
    private val thumb = Thumbnail(1, ".")
    private val games = listOf("sudoku", "mines", "merge", "switches").mapIndexed { i, id ->
        HubGame(id, 0, i, thumb, { androidx.compose.ui.graphics.Color.Unspecified })
    }

    @Test fun continueComesFirstThenDailiesNotDone() {
        val snapshot = HubSnapshot(
            entries = listOf(HubEntry("mines", "easy", 5)),
            dailies = listOf(DailyMark("sudoku", 10, done = true), DailyMark("merge", 10, done = false)),
        )
        val ids = shortcutSpecs(snapshot, games, today = 10, max = 4).map { it.id }
        assertEquals(listOf("continue", "daily-mines", "daily-merge", "daily-switches"), ids)
    }

    @Test fun yesterdaysDoneMarksDoNotCount() {
        val snapshot = HubSnapshot(dailies = listOf(DailyMark("sudoku", 9, done = true)))
        assertEquals("daily-sudoku", shortcutSpecs(snapshot, games, today = 10, max = 4).first().id)
    }

    @Test fun neverMoreThanTheLauncherShows() {
        assertEquals(2, shortcutSpecs(HubSnapshot(), games, today = 10, max = 2).size)
    }

    @Test fun anUnknownGameInContinueIsLeftOut() {
        val snapshot = HubSnapshot(entries = listOf(HubEntry("gone", "easy", 5)))
        assertEquals(false, shortcutSpecs(snapshot, games, today = 10, max = 4).any { it.id == "continue" })
    }
}
