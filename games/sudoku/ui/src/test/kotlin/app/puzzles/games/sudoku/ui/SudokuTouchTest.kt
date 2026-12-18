package app.puzzles.games.sudoku.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.longClick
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
                SudokuGameScreen(history, onHistoryChange = { history = it }, onNewGame = {})
            }
        }
        val board = compose.onNodeWithContentDescription("Sudoku board", substring = true)

        for ((cell, digit) in listOf(first to 1, second to 2)) {
            board.performTouchInput { click(Offset((cell % 9 + 0.5f) * width / 9, (cell / 9 + 0.5f) * width / 9)) }
            compose.waitForIdle()
            pad(digit).performClick()
            compose.waitForIdle()
        }

        assertEquals(1, history.current.values[first])
        assertEquals(2, history.current.values[second])
    }

    @Test
    fun lockedDigitFillsEveryTappedCell() {
        val game = SudokuEngine.newGame(SudokuConfig(Difficulty.EASY), 42L)
        val (first, second) = game.values.indices.filter { game.values[it] == 0 }
        var history by mutableStateOf(History.start<SudokuState, SudokuAction>(game))
        compose.setContent {
            PuzzlesTheme {
                SudokuGameScreen(history, onHistoryChange = { history = it }, onNewGame = {})
            }
        }
        val board = compose.onNodeWithContentDescription("Sudoku board", substring = true)

        pad(4).performTouchInput { longClick() }
        compose.waitForIdle()
        compose.onNode(SemanticsMatcher("locked") { it.config.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull()?.startsWith("4, locked") == true }).assertExists()
        for (cell in listOf(first, second)) {
            board.performTouchInput { click(Offset((cell % 9 + 0.5f) * width / 9, (cell / 9 + 0.5f) * width / 9)) }
            compose.waitForIdle()
        }

        assertEquals(4, history.current.values[first])
        assertEquals(4, history.current.values[second])
    }

    /** The pad button for [digit]: described as "digit, N left". */
    private fun pad(digit: Int) = compose.onNode(
        SemanticsMatcher("pad digit $digit") {
            val text = it.config.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull().orEmpty()
            Regex("$digit, (locked, )?\\d+ left").matches(text)
        },
    )
}
