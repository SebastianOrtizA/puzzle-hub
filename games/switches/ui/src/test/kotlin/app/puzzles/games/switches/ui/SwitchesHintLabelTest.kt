package app.puzzles.games.switches.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import app.puzzles.design.PuzzlesTheme
import app.puzzles.games.switches.SwitchesConfig
import app.puzzles.games.switches.SwitchesEngine
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** A screen-reader user must be told which switch the hint points at. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class SwitchesHintLabelTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun theHintedCellSaysSo() {
        val state = SwitchesEngine.newGame(SwitchesConfig(5), 42L)
        val hint = state.lit.indexOf(true)
        compose.setContent { PuzzlesTheme { SwitchesBoardView(state, hintCell = hint, onTap = {}) } }
        val label = "Row ${hint / 5 + 1}, column ${hint % 5 + 1}, lit. Suggested move: tap this switch."
        compose.onNodeWithContentDescription(label).assertExists()
        compose.onNodeWithContentDescription("Suggested move", substring = true).assertExists()
    }

    @Test
    fun otherCellsAreUnchanged() {
        val state = SwitchesEngine.newGame(SwitchesConfig(5), 42L)
        compose.setContent { PuzzlesTheme { SwitchesBoardView(state, hintCell = null, onTap = {}) } }
        compose.onNodeWithContentDescription("Suggested move", substring = true).assertDoesNotExist()
    }
}
