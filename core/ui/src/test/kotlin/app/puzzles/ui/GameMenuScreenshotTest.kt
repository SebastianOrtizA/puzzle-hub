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
class GameMenuScreenshotTest {
    @Test fun light() = capture("menu_light") { Menu() }

    @Test fun dark() = capture("menu_dark", dark = true) { Menu() }

    @Test fun largeText() = capture("menu_large_text", fontScale = 2f) { Menu() }

    @Test fun french() = capture("menu_fr", locale = "fr") { Menu() }

    @Composable
    private fun Menu() {
        val options = listOf("Easy", "Medium", "Hard", "Expert").map { NewGameOption(it) {} }
        GameMenu(
            GameChrome(dailyStatus = DailyStatus(done = false, elapsedMs = 271_000)),
            options,
            level = "Medium",
            onHowTo = {},
            onDone = {},
        )
    }

    private fun capture(name: String, dark: Boolean = false, fontScale: Float = 1f, locale: String? = null, content: @Composable () -> Unit) {
        RuntimeEnvironment.setFontScale(fontScale)
        if (locale != null) RuntimeEnvironment.setQualifiers("+$locale")
        // A small tolerance absorbs anti-aliasing differences between the recording machine and CI.
        val options = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f))
        captureRoboImage("src/test/screenshots/$name.png", roborazziOptions = options) {
            PuzzlesTheme(dark) { Surface { content() } }
        }
    }
}
