package app.puzzles.games.merge.ui

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.puzzles.core.engine.game.History
import app.puzzles.design.PuzzlesTheme
import app.puzzles.ui.GameChrome
import app.puzzles.games.merge.MergeAction
import app.puzzles.games.merge.MergeState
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
class MergeScreenshotTest {
    @Test fun light() = capture("merge_light") { Screen(4) }

    @Test fun dark() = capture("merge_dark", dark = true) { Screen(4) }

    @Config(sdk = [36], qualifiers = "w891dp-h411dp-xhdpi")
    @Test fun landscape() = capture("merge_landscape") { Screen(4) }

    @Test fun largeText() = capture("merge_large_text", fontScale = 2f) { Screen(4) }

    @Test fun big() = capture("merge_6x6") { Screen(6) }

    /** Tiles of every value up to past the goal. */
    @Composable
    private fun Screen(size: Int) {
        val cells = List(size * size) { if (it < 14) it else 0 }
        val history = History.start<MergeState, MergeAction>(MergeState(size, cells, 12_345, 1L, 3L))
        MergeGameScreen(history, onHistoryChange = {}, onNewGame = {}, chrome = GameChrome(daily = true))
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
