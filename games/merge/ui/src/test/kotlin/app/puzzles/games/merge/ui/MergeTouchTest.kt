package app.puzzles.games.merge.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import app.puzzles.core.engine.game.History
import app.puzzles.design.PuzzlesTheme
import app.puzzles.games.merge.MergeAction
import app.puzzles.games.merge.MergeState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class MergeTouchTest {
    @get:Rule val compose = createComposeRule()

    /** Each swipe must act on the board as it is now, not as it was first shown. */
    @Test
    fun eachSwipeMovesTheCurrentBoard() {
        val start = MergeState(4, listOf(0, 0, 0, 1) + List(12) { 0 }, 0, 1L, 3L)
        var history by mutableStateOf(History.start<MergeState, MergeAction>(start))
        compose.setContent {
            PuzzlesTheme {
                MergeGameScreen(history, onHistoryChange = { history = it }, onNewGame = {}, onDaily = {}, daily = false)
            }
        }
        val board = compose.onNodeWithContentDescription("Board 4", substring = true)

        board.performTouchInput { swipeLeft() }
        compose.waitForIdle()
        assertEquals(1, history.cursor)
        assertEquals(1, history.current.cells[0])

        board.performTouchInput { swipeUp() }
        compose.waitForIdle()
        board.performTouchInput { swipeLeft() }
        compose.waitForIdle()
        assertEquals(history.actions.size, history.cursor)
        assert(history.cursor >= 2) { "cursor ${history.cursor}" }
    }
}
