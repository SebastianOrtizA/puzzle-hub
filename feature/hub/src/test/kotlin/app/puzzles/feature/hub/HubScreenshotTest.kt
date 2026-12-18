package app.puzzles.feature.hub

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.puzzles.data.HubEntry
import app.puzzles.data.Thumbnail
import java.time.LocalDate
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
class HubScreenshotTest {
    @Test fun light() = capture("hub_light") { Screen() }

    @Test fun dark() = capture("hub_dark", dark = true) { Screen() }

    @Test fun largeText() = capture("hub_large_text", fontScale = 2f) { Screen() }

    @Composable
    private fun Screen() {
        // The hub knows no game module, so any string resource stands in for the game names.
        val lit = Thumbnail(width = 5, cells = "..#.." + ".###." + "##.##" + ".###." + "..#..")
        val mixed = Thumbnail(width = 4, cells = "cf.." + "ox.c" + "12.." + "5431")
        val games = listOf(
            HubGame("a", R.string.hub_title, 1, lit, { it.gameSwitches }),
            HubGame("b", R.string.hub_title, 2, mixed, { it.gameMines }),
            HubGame("c", R.string.hub_title, 3, mixed, { it.gameMerge }),
        )
        val entry = HubEntry("a", "5x5", 0L, daily = true, elapsedMs = 271_000, thumbnail = lit)
        HubScreen(
            HubUiState(games, entry, games.first(), LocalDate.of(2026, 1, 15), mapOf("a" to false, "b" to true)),
            showTimer = true,
            onOpenGame = {},
            onOpenDaily = {},
            onOpenSettings = {},
        )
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
