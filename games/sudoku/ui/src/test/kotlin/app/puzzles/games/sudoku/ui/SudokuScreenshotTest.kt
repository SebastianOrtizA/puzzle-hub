package app.puzzles.games.sudoku.ui

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.puzzles.core.engine.game.History
import app.puzzles.design.PuzzlesTheme
import app.puzzles.ui.GameChrome
import app.puzzles.games.sudoku.Difficulty
import app.puzzles.games.sudoku.SudokuAction
import app.puzzles.games.sudoku.SudokuConfig
import app.puzzles.games.sudoku.SudokuEngine
import app.puzzles.games.sudoku.SudokuState
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.RoborazziOptions
import org.junit.runner.RunWith
import org.junit.Test
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** Golden images in src/test/screenshots. Re-record on purpose with `recordRoborazziDebug`, check with `verifyRoborazziDebug`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class SudokuScreenshotTest {
    @Test fun light() = capture("sudoku_light") { Screen() }

    @Test fun dark() = capture("sudoku_dark", dark = true) { Screen() }

    @Test fun highContrast() = capture("sudoku_high_contrast", highContrast = true) { Screen() }

    @Test fun highContrastDark() = capture("sudoku_high_contrast_dark", dark = true, highContrast = true) { Screen() }

    @Config(sdk = [36], qualifiers = "w891dp-h411dp-xhdpi")
    @Test fun landscape() = capture("sudoku_landscape") { Screen() }

    @Test fun largeText() = capture("sudoku_large_text", fontScale = 2f) { Screen() }

    @Composable
    private fun Screen() {
        val game = SudokuEngine.newGame(SudokuConfig(Difficulty.EASY), 42L)
        val (first, second, third) = game.values.indices.filter { game.values[it] == 0 }
        // A conflicting digit, a correct-looking one and some notes, with the first selected.
        val rowDigit = game.values.subList(first / 9 * 9, first / 9 * 9 + 9).first { it != 0 }
        var history = History.start<SudokuState, SudokuAction>(game)
        val moves = listOf(SudokuAction.Set(first, rowDigit), SudokuAction.Set(second, 5)) +
            listOf(1, 5, 9).map { SudokuAction.ToggleNote(third, it) }
        for (move in moves) history = history.apply(SudokuEngine, move).first
        SudokuGameScreen(history, onHistoryChange = {}, onNewGame = {}, chrome = GameChrome(daily = true, elapsed = { 271_000 }), initialSelection = first)
    }

    private fun capture(name: String, dark: Boolean = false, highContrast: Boolean = false, fontScale: Float = 1f, content: @Composable () -> Unit) {
        RuntimeEnvironment.setFontScale(fontScale)
        // A small tolerance absorbs anti-aliasing differences between the recording machine and CI.
        val options = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f))
        captureRoboImage("src/test/screenshots/$name.png", roborazziOptions = options) {
            PuzzlesTheme(dark, highContrast) { Surface { content() } }
        }
    }
}
