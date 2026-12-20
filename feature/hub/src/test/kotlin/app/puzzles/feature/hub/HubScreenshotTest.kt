package app.puzzles.feature.hub

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.puzzles.data.HubEntry
import app.puzzles.data.Thumbnail
import java.time.LocalDate
import app.puzzles.games.mines.ui.R as MinesR
import app.puzzles.games.merge.ui.R as MergeR
import app.puzzles.games.sudoku.Difficulty
import app.puzzles.games.sudoku.ui.R as SudokuR
import app.puzzles.games.sudoku.ui.nameRes
import app.puzzles.games.switches.ui.R as SwitchesR
import app.puzzles.design.PuzzlesTheme
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.RoborazziOptions
import org.junit.runner.RunWith
import org.junit.Test
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

private const val SUDOKU_SAMPLE =
    "o..x....." + "...o..o.." + ".o.....x." + "o...x...o" + "..x.o.x.." + "x...o...o" + ".x.....o." + "..o..x..." + ".....o..x"

/** Golden images in src/test/screenshots. Re-record on purpose with `recordRoborazziDebug`, check with `verifyRoborazziDebug`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class HubScreenshotTest {
    @Test fun light() = capture("hub_light") { Screen() }

    @Test fun dark() = capture("hub_dark", dark = true) { Screen() }

    @Test fun largeText() = capture("hub_large_text", fontScale = 2f) { Screen() }

    @Test fun french() = capture("hub_fr", locale = "fr") { Screen() }

    @Composable
    private fun Screen() {
        val sudoku = Thumbnail(width = 9, cells = SUDOKU_SAMPLE, block = 3)
        val mines = Thumbnail(width = 6, cells = "cccccc" + "cfxxcc" + "cx..xc" + "xx..xf" + "....xc" + "..xxcc")
        val merge = Thumbnail(width = 4, cells = "...." + ".1.." + "21.." + "5431")
        val switches = Thumbnail(width = 5, cells = "..#.." + ".###." + "##.##" + ".###." + "..#..")
        val games = listOf(
            HubGame("sudoku", SudokuR.string.sudoku_name, 10, sudoku, { it.gameSudoku }, difficultyNames = Difficulty.entries.associate { it.name.lowercase() to it.nameRes }),
            HubGame("mines", MinesR.string.mines_name, 20, mines, { it.gameMines }),
            HubGame("merge", MergeR.string.merge_name, 30, merge, { it.gameMerge }, timed = false),
            HubGame("switches", SwitchesR.string.switches_name, 40, switches, { it.gameSwitches }),
        )
        val entry = HubEntry("sudoku", "medium", 0L, daily = true, elapsedMs = 271_000, thumbnail = sudoku)
        HubScreen(
            HubUiState(games, entry, games.first(), LocalDate.of(2026, 1, 15), mapOf("sudoku" to false, "mines" to true), mapOf("mines" to 312_000L)),
            showTimer = true,
            onOpenGame = {},
            onOpenDaily = {},
            onOpenStats = {},
            onOpenSettings = {},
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
