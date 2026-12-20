package app.puzzles.games.switches.ui

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.puzzles.core.engine.game.History
import app.puzzles.design.PuzzlesTheme
import app.puzzles.ui.GameChrome
import app.puzzles.games.switches.SwitchesAction
import app.puzzles.games.switches.SwitchesConfig
import app.puzzles.games.switches.SwitchesEngine
import app.puzzles.games.switches.SwitchesState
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
class SwitchesScreenshotTest {
    @Test fun light() = capture("switches_light") { Screen() }

    @Test fun dark() = capture("switches_dark", dark = true) { Screen() }

    @Config(sdk = [36], qualifiers = "w891dp-h411dp-xhdpi")
    @Test fun landscape() = capture("switches_landscape") { Screen() }

    @Test fun largeText() = capture("switches_large_text", fontScale = 2f) { Screen() }

    /** The hinted cell is lit, the hardest ground for the ring. */
    @Test fun hintLight() = capture("switches_hint_light") { HintedBoard() }

    @Test fun hintDark() = capture("switches_hint_dark", dark = true) { HintedBoard() }

    @Test fun howToDiagramLight() = capture("switches_howto_light") { SwitchesHowToDiagram() }

    @Test fun howToDiagramDark() = capture("switches_howto_dark", dark = true) { SwitchesHowToDiagram() }

    @Composable
    private fun HintedBoard() {
        val state = SwitchesEngine.newGame(SwitchesConfig(5), 42L)
        SwitchesBoardView(state, hintCell = state.lit.indexOf(true), onTap = {})
    }

    @Composable
    private fun Screen() {
        val state = SwitchesEngine.newGame(SwitchesConfig(5), 42L)
        val history = History.start<SwitchesState, SwitchesAction>(state)
        SwitchesGameScreen(history, onHistoryChange = {}, onNewGame = {}, chrome = GameChrome(daily = true, elapsed = { 271_000 }))
    }

    private fun capture(name: String, dark: Boolean = false, fontScale: Float = 1f, content: @Composable () -> Unit) {
        RuntimeEnvironment.setFontScale(fontScale)
        // A small tolerance absorbs anti-aliasing differences between the recording machine and CI.
        val options = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f))
        captureRoboImage("src/test/screenshots/$name.png", roborazziOptions = options) {
            PuzzlesTheme(dark) { Surface { content() } }
        }
    }
}
