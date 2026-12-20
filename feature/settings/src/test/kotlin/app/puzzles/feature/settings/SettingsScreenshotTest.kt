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
class SettingsScreenshotTest {
    @Test fun light() = capture("settings_light") { Screen() }

    @Test fun dark() = capture("settings_dark", dark = true) { Screen() }

    @Test fun highContrastLight() = capture("settings_high_contrast_light", highContrast = true) { Screen() }

    @Test fun highContrastDark() = capture("settings_high_contrast_dark", dark = true, highContrast = true) { Screen() }

    @Test fun largeText() = capture("settings_large_text", fontScale = 2f) { Screen() }

    @Composable
    private fun Screen() = SettingsScreen(Settings(), onThemeChange = {}, onHighContrastChange = {}, onHapticsChange = {}, onSoundsChange = {}, onFlagWarningsChange = {}, onLargeCellsChange = {}, onShowTimerChange = {}, onShowTipsChange = {}, onZenChange = {}, onLeftHandedChange = {}, backupOutcome = null, onExport = {}, onImport = {}, onAbout = {}, onBack = {})

    private fun capture(name: String, dark: Boolean = false, highContrast: Boolean = false, fontScale: Float = 1f, content: @Composable () -> Unit) {
        RuntimeEnvironment.setFontScale(fontScale)
        // A small tolerance absorbs anti-aliasing differences between the recording machine and CI.
        val options = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f))
        captureRoboImage("src/test/screenshots/$name.png", roborazziOptions = options) {
            PuzzlesTheme(dark, highContrast) { Surface { content() } }
        }
    }
}
