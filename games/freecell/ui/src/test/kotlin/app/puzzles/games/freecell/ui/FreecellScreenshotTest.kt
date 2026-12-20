package app.puzzles.games.freecell.ui

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.puzzles.core.engine.game.History
import app.puzzles.design.PuzzlesTheme
import app.puzzles.games.freecell.Cells
import app.puzzles.games.freecell.FreecellAction
import app.puzzles.games.freecell.FreecellConfig
import app.puzzles.games.freecell.FreecellEngine
import app.puzzles.games.freecell.FreecellState
import app.puzzles.ui.GameChrome
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Golden images in src/test/screenshots. Re-record on purpose with `recordRoborazziDebug`, check with `verifyRoborazziDebug`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class FreecellScreenshotTest {
    @Test fun light() = capture("freecell_light") { Screen() }

    @Test fun dark() = capture("freecell_dark", dark = true) { Screen() }

    @Test fun highContrast() = capture("freecell_high_contrast", highContrast = true) { Screen() }

    @Test fun highContrastDark() = capture("freecell_high_contrast_dark", dark = true, highContrast = true) { Screen() }

    @Config(sdk = [36], qualifiers = "w891dp-h411dp-xhdpi")
    @Test fun landscape() = capture("freecell_landscape") { Screen() }

    @Test fun largeText() = capture("freecell_large_text", fontScale = 2f) { Screen() }

    @Test fun howToDiagram() = capture("freecell_how_to") { FreecellHowToDiagram() }

    /** A few moves in, following the hints: some cards in cells and on the foundations. */
    @Composable
    private fun Screen() {
        var history = History.start<FreecellState, FreecellAction>(FreecellEngine.newGame(FreecellConfig(Cells.FOUR), 7L))
        repeat(PLAYED) {
            val move = FreecellEngine.hint(history.current)?.action ?: return@repeat
            history = history.apply(FreecellEngine, move).first
        }
        FreecellGameScreen(history, onHistoryChange = {}, onNewGame = {}, chrome = GameChrome(daily = true, elapsed = { 271_000 }))
    }

    private fun capture(name: String, dark: Boolean = false, highContrast: Boolean = false, fontScale: Float = 1f, content: @Composable () -> Unit) {
        RuntimeEnvironment.setFontScale(fontScale)
        // A small tolerance absorbs anti-aliasing differences between the recording machine and CI.
        val options = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f))
        captureRoboImage("src/test/screenshots/$name.png", roborazziOptions = options) {
            PuzzlesTheme(dark, highContrast) { Surface { content() } }
        }
    }

    private companion object {
        const val PLAYED = 14
    }
}
