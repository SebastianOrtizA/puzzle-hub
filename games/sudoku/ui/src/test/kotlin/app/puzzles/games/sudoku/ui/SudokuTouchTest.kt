package app.puzzles.games.sudoku.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import app.puzzles.core.engine.game.History
import app.puzzles.design.PuzzlesTheme
import app.puzzles.games.sudoku.Difficulty
import app.puzzles.games.sudoku.SudokuAction
import app.puzzles.games.sudoku.SudokuConfig
import app.puzzles.games.sudoku.SudokuEngine
import app.puzzles.games.sudoku.SudokuState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Real touches: each digit must act on the board as it is now, keeping the digits entered before. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class SudokuTouchTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun secondDigitKeepsTheFirst() {
        val game = SudokuEngine.newGame(SudokuConfig(Difficulty.EASY), 42L)
        val (first, second) = game.values.indices.filter { game.values[it] == 0 }
        var history by mutableStateOf(History.start<SudokuState, SudokuAction>(game))
        compose.setContent {
            PuzzlesTheme {
                SudokuGameScreen(history, onHistoryChange = { history = it }, onNewGame = {}, onDaily = {}, daily = false)
            }
        }
        val board = compose.onNodeWithContentDescription("Sudoku board", substring = true)

        for ((cell, digit) in listOf(first to 1, second to 2)) {
            board.performTouchInput { click(Offset((cell % 9 + 0.5f) * width / 9, (cell / 9 + 0.5f) * width / 9)) }
            compose.waitForIdle()
            compose.onNodeWithText(digit.toString()).performClick()
            compose.waitForIdle()
        }

        assertEquals(1, history.current.values[first])
        assertEquals(2, history.current.values[second])
    }
}
