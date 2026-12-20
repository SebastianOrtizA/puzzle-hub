package app.puzzles.games.pixel.ui

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.puzzles.core.engine.game.History
import app.puzzles.design.PuzzlesTheme
import app.puzzles.games.pixel.Difficulty
import app.puzzles.games.pixel.PixelAction
import app.puzzles.games.pixel.PixelConfig
import app.puzzles.games.pixel.PixelEngine
import app.puzzles.games.pixel.PixelState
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
class PixelScreenshotTest {
    @Test fun light() = capture("pixel_light") { Screen() }

    @Test fun dark() = capture("pixel_dark", dark = true) { Screen() }

    @Test fun highContrast() = capture("pixel_high_contrast", highContrast = true) { Screen() }

    @Test fun highContrastDark() = capture("pixel_high_contrast_dark", dark = true, highContrast = true) { Screen() }

    @Config(sdk = [36], qualifiers = "w891dp-h411dp-xhdpi")
    @Test fun landscape() = capture("pixel_landscape") { Screen() }

    @Test fun howToDiagram() = capture("pixel_how_to") { PixelHowToDiagram() }

    @Test fun largeText() = capture("pixel_large_text", fontScale = 2f) { Screen() }

    /** The biggest picture: its clues are the widest, so this is where the cells are smallest. */
    @Test fun hard() = capture("pixel_hard") {
        PixelGameScreen(
            History.start(PixelEngine.newGame(PixelConfig(Difficulty.HARD), 7L)),
            onHistoryChange = {},
            onNewGame = {},
            chrome = GameChrome(elapsed = { 95_000 }),
        )
    }

    @Composable
    private fun Screen() {
        val game = PixelEngine.newGame(PixelConfig(Difficulty.MEDIUM), 42L)
        var history = History.start<PixelState, PixelAction>(game)
        // A few fills and crosses along the first rows, so that both marks and a finished clue show.
        for (cell in listOf(0, 1, 12, 13, 24)) history = history.apply(PixelEngine, PixelAction.Set(cell, PixelState.FILLED)).first
        for (cell in listOf(5, 17, 29)) history = history.apply(PixelEngine, PixelAction.Set(cell, PixelState.CROSSED)).first
        PixelGameScreen(history, onHistoryChange = {}, onNewGame = {}, chrome = GameChrome(daily = true, elapsed = { 271_000 }))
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
