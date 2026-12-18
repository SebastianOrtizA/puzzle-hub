package app.puzzles.feature.stats

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.puzzles.data.Thumbnail
import app.puzzles.data.stats.DifficultySummary
import app.puzzles.data.stats.StatsSummary
import app.puzzles.data.stats.Streaks
import app.puzzles.design.PuzzlesTheme
import app.puzzles.feature.hub.HubGame
import app.puzzles.games.merge.ui.R as MergeR
import app.puzzles.games.mines.ui.R as MinesR
import app.puzzles.games.sudoku.Difficulty
import app.puzzles.games.sudoku.ui.R as SudokuR
import app.puzzles.games.sudoku.ui.nameRes
import app.puzzles.games.switches.ui.R as SwitchesR
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/** Golden images in src/test/screenshots. Re-record on purpose with `recordRoborazziDebug`, check with `verifyRoborazziDebug`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class StatsScreenshotTest {
    @Test fun light() = capture("stats_light") { Screen() }

    @Test fun dark() = capture("stats_dark", dark = true) { Screen() }

    @Test fun largeText() = capture("stats_large_text", fontScale = 2f) { Screen() }

    @Test fun french() = capture("stats_fr", locale = "fr") { Screen() }

    @Composable
    private fun Screen() {
        val none = Thumbnail(width = 1, cells = ".")
        val games = listOf(
            HubGame("sudoku", SudokuR.string.sudoku_name, 10, none, { it.gameSudoku }, difficultyNames = Difficulty.entries.associate { it.name.lowercase() to it.nameRes }),
            HubGame("mines", MinesR.string.mines_name, 20, none, { it.gameMines }),
            HubGame("merge", MergeR.string.merge_name, 30, none, { it.gameMerge }, timed = false),
            HubGame("switches", SwitchesR.string.switches_name, 40, none, { it.gameSwitches }),
        )
        val today = LocalDate.of(2026, 1, 15)
        val wins = listOf(2, 3, 4, 8, 9, 12, 13, 14).map { today.withDayOfMonth(it).toEpochDay() }.toSet()
        val data = GameStats(
            levels = listOf(
                DifficultySummary("easy", StatsSummary(played = 14, won = 12, bestMs = 95_000, averageMs = 182_000)),
                DifficultySummary("medium", StatsSummary(played = 9, won = 5, bestMs = 331_000, averageMs = 412_000)),
            ),
            dailyWins = wins,
            streaks = Streaks(current = 3, best = 3),
        )
        StatsScreen(games, selected = "sudoku", data = data, today = today, onSelect = {}, onBack = {})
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
