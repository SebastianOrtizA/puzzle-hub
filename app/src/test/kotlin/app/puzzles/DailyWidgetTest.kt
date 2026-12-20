package app.puzzles

import app.puzzles.data.DailyMark
import app.puzzles.data.HubSnapshot
import app.puzzles.data.Thumbnail
import app.puzzles.feature.hub.HubGame
import org.junit.Assert.assertEquals
import org.junit.Test

class DailyWidgetTest {
    private fun game(id: String, order: Int, timed: Boolean = true) =
        HubGame(id, 0, order, Thumbnail(1, "."), { error("unused") }, timed)

    private val games = listOf(game("mines", 2), game("sudoku", 1), game("merge", 3, timed = false), game("switches", 4), game("extra", 5))

    @Test
    fun rowsFollowHubOrderAndShowTodaysState() {
        val snapshot = HubSnapshot(
            dailies = listOf(DailyMark("sudoku", 100, done = true, elapsedMs = 61_000), DailyMark("mines", 100, done = false)),
        )
        val rows = widgetRows(snapshot, games, today = 100, max = 4)
        assertEquals(listOf("sudoku", "mines", "merge", "switches"), rows.map { it.gameId })
        assertEquals(listOf<Boolean?>(true, false, null, null), rows.map { it.done })
        assertEquals(61_000L, rows[0].timeMs)
    }

    @Test
    fun yesterdaysMarksReadAsNotPlayedAndScoreGamesShowNoTime() {
        val snapshot = HubSnapshot(
            dailies = listOf(DailyMark("sudoku", 99, done = true, elapsedMs = 5_000), DailyMark("merge", 100, done = true, elapsedMs = 9_000)),
        )
        val rows = widgetRows(snapshot, games, today = 100, max = 4)
        assertEquals(null, rows.first { it.gameId == "sudoku" }.done)
        assertEquals(true, rows.first { it.gameId == "merge" }.done)
        assertEquals(null, rows.first { it.gameId == "merge" }.timeMs)
    }
}
