package app.puzzles.games.sudoku.ui

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.semantics.getOrNull
import app.puzzles.design.PuzzlesTheme
import app.puzzles.games.sudoku.Difficulty
import app.puzzles.games.sudoku.SudokuConfig
import app.puzzles.games.sudoku.SudokuEngine
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** A screen-reader user must be able to tell which highlighted cell the hint is about. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class SudokuHintLabelTest {
    @get:Rule val compose = createComposeRule()

    private fun hasState(text: String) = SemanticsMatcher("state is $text") {
        it.config.getOrNull(SemanticsProperties.StateDescription) == text
    }

    @Test
    fun exactlyOneHighlightedCellIsTheTarget() {
        val state = SudokuEngine.newGame(SudokuConfig(Difficulty.EASY), 42L)
        val hint = SudokuEngine.hint(state)!!
        val cells = hint.cells.map { it.row * 9 + it.col }.toSet()
        compose.setContent {
            PuzzlesTheme { SudokuBoardView(state, selected = null, hint = cells, onTap = {}, hintTarget = cells.last()) }
        }
        assertEquals(1, compose.onAllNodes(hasState("Hint: this is the target cell")).fetchSemanticsNodes().size)
        assertEquals(cells.size - 1, compose.onAllNodes(hasState("Highlighted by the hint")).fetchSemanticsNodes().size)
    }
}
