package app.puzzles.ui

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.puzzles.design.PuzzlesTheme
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
class HowToPlayScreenshotTest {
    @Test fun light() = capture("howto_light") { Sheet() }

    @Test fun dark() = capture("howto_dark", dark = true) { Sheet() }

    @Test fun largeText() = capture("howto_large_text", fontScale = 2f) { Sheet() }

    @Composable
    private fun Sheet() {
        val steps = listOf(
            "Tap a cell to reveal it. Reveal a mine and the game is over, but you can undo.",
            "A number tells how many mines touch that cell, counting diagonals.",
            "Mark a mine with a flag: press and hold a cell, or switch to Flag.",
        )
        HowToPlayContent("Mines", HowToPlay(steps), onDone = {})
    }

    private fun capture(name: String, dark: Boolean = false, fontScale: Float = 1f, content: @Composable () -> Unit) {
        RuntimeEnvironment.setFontScale(fontScale)
        val options = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f))
        captureRoboImage("src/test/screenshots/$name.png", roborazziOptions = options) {
            PuzzlesTheme(dark) { Surface { content() } }
        }
    }
}
