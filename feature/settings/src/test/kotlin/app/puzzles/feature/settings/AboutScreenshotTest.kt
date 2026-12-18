package app.puzzles.feature.settings

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.puzzles.data.Settings
import app.puzzles.design.PuzzlesTheme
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
class AboutScreenshotTest {
    @Test fun light() = capture("about_light") { Screen() }

    @Test fun dark() = capture("about_dark", dark = true) { Screen() }

    @Test fun largeText() = capture("about_large_text", fontScale = 2f) { Screen() }

    @Test fun french() = capture("about_fr", locale = "fr") { Screen() }

    @Composable
    private fun Screen() = AboutScreen("0.1.0", onOpenSource = {}, onBack = {})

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
