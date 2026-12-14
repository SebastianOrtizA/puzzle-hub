package app.puzzles.games.mines.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.click
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import app.puzzles.core.engine.game.History
import app.puzzles.design.PuzzlesTheme
import app.puzzles.games.mines.Difficulty
import app.puzzles.games.mines.MinesAction
import app.puzzles.games.mines.MinesConfig
import app.puzzles.games.mines.MinesEngine
import app.puzzles.games.mines.MinesState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Real touches on the board: they must act on the board as it is now, not as it was first shown. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class MinesTouchTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun touchesAfterTheFirstTapActOnTheOpenedBoard() {
        val unstarted = MinesEngine.newGame(MinesConfig(Difficulty.EASY), 42L)
        var history by mutableStateOf(History.start<MinesState, MinesAction>(unstarted))
        compose.setContent {
            PuzzlesTheme {
                MinesGameScreen(
                    history = history,
                    onHistoryChange = { history = it },
                    onFirstTap = { history = History.start(MinesEngine.start(history.current, it).state) },
                    onNewGame = {},
                    onDaily = {},
                    daily = false,
                )
            }
        }
        val board = compose.onNodeWithContentDescription("Minefield", substring = true)

        // Screen position of the middle of a cell: the 9 columns fill the width.
        fun centre(cell: Int, width: Int) = Offset((cell % 9 + 0.5f) * width / 9, (cell / 9 + 0.5f) * width / 9)

        board.performTouchInput { click(centre(40, width)) }
        compose.waitForIdle()
        val opened = history.current
        val hidden = (0 until opened.cellCount).filter { it !in opened.revealed }

        board.performTouchInput { longClick(centre(hidden.first(), width)) }
        compose.waitForIdle()
        assertEquals(setOf(hidden.first()), history.current.flags)

        val mine = hidden.last { it in opened.mines }
        board.performTouchInput { click(centre(mine, width)) }
        compose.waitForIdle()
        assertEquals(mine, history.current.exploded)
    }
}
