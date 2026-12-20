package app.puzzles.ui

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.puzzles.design.PuzzlesTheme
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import java.time.Duration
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
class ResultSheetScreenshotTest {
    private val facts = ResultFacts(timeMs = 252_000, bestMs = 252_000, streak = 3)

    @Test fun light() = capture("result_light") { Sheet(won = true) }

    @Test fun dark() = capture("result_dark", dark = true) { Sheet(won = true) }

    @Test fun largeText() = capture("result_large_text", fontScale = 2f) { Sheet(won = true) }

    @Test fun lostWithUndo() = capture("result_lost_undo") { Sheet(won = false, undo = {}) }

    @Test fun daily() = capture("result_daily") { Sheet(won = true, daily = true) }

    @Composable
    private fun Sheet(won: Boolean, undo: (() -> Unit)? = null, daily: Boolean = false) {
        val shown = if (daily) facts.copy(dailyEpochDay = 20_800) else facts
        ResultContent(
            won,
            shown,
            ShareContext("Sudoku", "Hard"),
            ResultActions(onNext = {}, onBack = {}, onUndo = undo),
            nextDailyIn = if (daily) Duration.ofMinutes(5 * 60 + 12) else null,
            onDone = {},
        )
    }

    private fun capture(name: String, dark: Boolean = false, fontScale: Float = 1f, content: @Composable () -> Unit) {
        RuntimeEnvironment.setFontScale(fontScale)
        val options = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f))
        captureRoboImage("src/test/screenshots/$name.png", roborazziOptions = options) {
            PuzzlesTheme(dark) { Surface { content() } }
        }
    }
}
