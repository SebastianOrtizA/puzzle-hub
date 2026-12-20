package app.puzzles.games.stars.ui

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.puzzles.core.engine.game.History
import app.puzzles.design.PuzzlesTheme
import app.puzzles.ui.GameChrome
import app.puzzles.games.stars.Difficulty
import app.puzzles.games.stars.StarsAction
import app.puzzles.games.stars.StarsConfig
import app.puzzles.games.stars.StarsEngine
import app.puzzles.games.stars.StarsState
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
class StarsScreenshotTest {
    @Test fun light() = capture("stars_light") { Screen() }

    @Test fun dark() = capture("stars_dark", dark = true) { Screen() }

    @Test fun highContrast() = capture("stars_high_contrast", highContrast = true) { Screen() }

    @Test fun highContrastDark() = capture("stars_high_contrast_dark", dark = true, highContrast = true) { Screen() }

    @Config(sdk = [36], qualifiers = "w891dp-h411dp-xhdpi")
    @Test fun landscape() = capture("stars_landscape") { Screen() }

    @Test fun largeText() = capture("stars_large_text", fontScale = 2f) { Screen() }

    @Test fun howToDiagram() = capture("stars_how_to") { StarsHowToDiagram() }

    @Composable
    private fun Screen() {
        val game = StarsEngine.newGame(StarsConfig(Difficulty.MEDIUM), 42L)
        // Two touching stars (a conflict), a lone star and two crosses.
        var history = History.start<StarsState, StarsAction>(game)
        val moves = listOf(StarsAction.Set(9, 2), StarsAction.Set(18, 2), StarsAction.Set(45, 2), StarsAction.Set(20, 1), StarsAction.Set(21, 1))
        for (move in moves) history = history.apply(StarsEngine, move).first
        StarsGameScreen(history, onHistoryChange = {}, onNewGame = {}, chrome = GameChrome(daily = true, elapsed = { 271_000 }))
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
