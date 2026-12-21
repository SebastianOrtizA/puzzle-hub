package app.puzzles.games.codebreaker.ui

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.puzzles.core.engine.game.History
import app.puzzles.design.PuzzlesTheme
import app.puzzles.ui.GameChrome
import app.puzzles.games.codebreaker.Difficulty
import app.puzzles.games.codebreaker.CodeBreakerAction
import app.puzzles.games.codebreaker.CodeBreakerEngine
import app.puzzles.games.codebreaker.CodeBreakerState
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
class CodeBreakerScreenshotTest {
    @Test fun light() = capture("codebreaker_light") { Screen() }

    @Test fun dark() = capture("codebreaker_dark", dark = true) { Screen() }

    @Test fun highContrast() = capture("codebreaker_high_contrast", highContrast = true) { Screen() }

    @Test fun highContrastDark() = capture("codebreaker_high_contrast_dark", dark = true, highContrast = true) { Screen() }

    @Config(sdk = [36], qualifiers = "w891dp-h411dp-xhdpi")
    @Test fun landscape() = capture("codebreaker_landscape") { Screen() }

    @Test fun largeText() = capture("codebreaker_large_text", fontScale = 2f) { Screen() }

    @Test fun lost() = capture("codebreaker_lost") { Screen(List(10) { listOf(5, 5, 5, 5) }) }

    @Test fun solved() = capture("codebreaker_solved") { Screen(listOf(listOf(0, 1, 2, 3), listOf(3, 1, 4, 0))) }

    @Test fun howToDiagram() = capture("codebreaker_how_to") { CodeBreakerHowToDiagram() }

    @Composable
    private fun Screen(guesses: List<List<Int>> = listOf(listOf(0, 1, 2, 3), listOf(0, 4, 5, 1), listOf(3, 3, 0, 4))) {
        val game = CodeBreakerState(Difficulty.MEDIUM, listOf(3, 1, 4, 0))
        var history = History.start<CodeBreakerState, CodeBreakerAction>(game)
        for (guess in guesses) history = history.apply(CodeBreakerEngine, CodeBreakerAction.Guess(guess)).first
        CodeBreakerGameScreen(history, onHistoryChange = {}, onNewGame = {}, chrome = GameChrome(daily = true, elapsed = { 271_000 }))
    }

    private fun capture(name: String, dark: Boolean = false, highContrast: Boolean = false, fontScale: Float = 1f, content: @Composable () -> Unit) {
        RuntimeEnvironment.setFontScale(fontScale)
        // A small tolerance absorbs anti-aliasing differences between the recording machine and CI.
        val options = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f))
        captureRoboImage("src/test/screenshots/$name.png", roborazziOptions = options) {
            PuzzlesTheme(dark, highContrast) { Surface { content() } }
        }
    }
}
