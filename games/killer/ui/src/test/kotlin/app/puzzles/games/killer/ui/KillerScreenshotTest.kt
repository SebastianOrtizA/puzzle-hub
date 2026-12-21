package app.puzzles.games.killer.ui

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.puzzles.core.engine.game.History
import app.puzzles.design.PuzzlesTheme
import app.puzzles.ui.GameChrome
import app.puzzles.games.killer.Difficulty
import app.puzzles.games.killer.KillerAction
import app.puzzles.games.killer.KillerConfig
import app.puzzles.games.killer.KillerEngine
import app.puzzles.games.killer.KillerState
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
class KillerScreenshotTest {
    @Test fun light() = capture("killer_light") { Screen() }

    @Test fun dark() = capture("killer_dark", dark = true) { Screen() }

    @Test fun highContrast() = capture("killer_high_contrast", highContrast = true) { Screen() }

    @Test fun highContrastDark() = capture("killer_high_contrast_dark", dark = true, highContrast = true) { Screen() }

    @Config(sdk = [36], qualifiers = "w891dp-h411dp-xhdpi")
    @Test fun landscape() = capture("killer_landscape") { Screen() }

    @Test fun largeText() = capture("killer_large_text", fontScale = 2f) { Screen() }


    @Test fun howToDiagram() = capture("killer_how_to") { KillerHowToDiagram() }

    @Composable
    private fun Screen() {
        var history = History.start<KillerState, KillerAction>(KillerEngine.newGame(KillerConfig(Difficulty.MEDIUM), 7L))
        // Twelve digits the hint would play, a note or two, and one wrong digit (a conflict).
        repeat(12) { history = history.apply(KillerEngine, KillerEngine.hint(history.current)!!.action).first }
        val empty = history.current.values.indices.filter { history.current.values[it] == 0 }
        history = history.apply(KillerEngine, KillerAction.ToggleNote(empty[0], 3)).first
        history = history.apply(KillerEngine, KillerAction.ToggleNote(empty[0], 5)).first
        history = history.apply(KillerEngine, KillerAction.ToggleNote(empty[1], 2)).first
        history = history.apply(KillerEngine, KillerAction.Set(empty[2], 9)).first
        KillerGameScreen(history, onHistoryChange = {}, onNewGame = {}, chrome = GameChrome(daily = true, elapsed = { 271_000 }))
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
