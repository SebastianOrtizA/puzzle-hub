package app.puzzles.games.binary.ui

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.puzzles.core.engine.game.History
import app.puzzles.design.PuzzlesTheme
import app.puzzles.ui.GameChrome
import app.puzzles.games.binary.Difficulty
import app.puzzles.games.binary.BinaryAction
import app.puzzles.games.binary.BinaryConfig
import app.puzzles.games.binary.BinaryEngine
import app.puzzles.games.binary.BinaryState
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
class BinaryScreenshotTest {
    @Test fun light() = capture("binary_light") { Screen() }

    @Test fun dark() = capture("binary_dark", dark = true) { Screen() }

    @Test fun highContrast() = capture("binary_high_contrast", highContrast = true) { Screen() }

    @Test fun highContrastDark() = capture("binary_high_contrast_dark", dark = true, highContrast = true) { Screen() }

    @Config(sdk = [36], qualifiers = "w891dp-h411dp-xhdpi")
    @Test fun landscape() = capture("binary_landscape") { Screen() }

    @Test fun largeText() = capture("binary_large_text", fontScale = 2f) { Screen() }

    @Test fun howToDiagram() = capture("binary_how_to") { BinaryHowToDiagram() }

    @Composable
    private fun Screen() {
        val game = BinaryEngine.newGame(BinaryConfig(Difficulty.MEDIUM), 42L)
        val empty = game.values.indices.filter { game.values[it] == 0 }
        // Three entries in one row, to show a conflict, and one more elsewhere.
        val row = empty.first() / 8 * 8
        var history = History.start<BinaryState, BinaryAction>(game)
        val moves = listOf(BinaryAction.Set(row, 1), BinaryAction.Set(row + 1, 1), BinaryAction.Set(row + 2, 1), BinaryAction.Set(empty.last(), 2))
        for (move in moves) history = history.apply(BinaryEngine, move).first
        BinaryGameScreen(history, onHistoryChange = {}, onNewGame = {}, chrome = GameChrome(daily = true, elapsed = { 271_000 }))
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
