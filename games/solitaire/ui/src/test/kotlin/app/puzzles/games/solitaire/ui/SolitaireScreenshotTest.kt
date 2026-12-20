package app.puzzles.games.solitaire.ui

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.puzzles.core.engine.game.History
import app.puzzles.design.PuzzlesTheme
import app.puzzles.games.solitaire.Draw
import app.puzzles.games.solitaire.SolitaireAction
import app.puzzles.games.solitaire.SolitaireConfig
import app.puzzles.games.solitaire.SolitaireEngine
import app.puzzles.games.solitaire.SolitaireRules
import app.puzzles.games.solitaire.SolitaireState
import app.puzzles.ui.GameChrome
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
class SolitaireScreenshotTest {
    @Test fun light() = capture("solitaire_light") { Screen() }

    @Test fun dark() = capture("solitaire_dark", dark = true) { Screen() }

    @Test fun highContrast() = capture("solitaire_high_contrast", highContrast = true) { Screen() }

    @Test fun highContrastDark() = capture("solitaire_high_contrast_dark", dark = true, highContrast = true) { Screen() }

    @Config(sdk = [36], qualifiers = "w891dp-h411dp-xhdpi")
    @Test fun landscape() = capture("solitaire_landscape") { Screen() }

    @Test fun largeText() = capture("solitaire_large_text", fontScale = 2f) { Screen() }

    @Test fun howToDiagram() = capture("solitaire_how_to") { SolitaireHowToDiagram() }

    /** A few moves in: some foundation cards, a drawn waste card (draw 3 fans it out). */
    @Composable
    private fun Screen() {
        var history = History.start<SolitaireState, SolitaireAction>(SolitaireEngine.newGame(SolitaireConfig(Draw.THREE), 7L))
        repeat(PLAYED) {
            val move = SolitaireRules.toFoundation(history.current) ?: SolitaireAction.DrawCards
            history = history.apply(SolitaireEngine, move).first
        }
        SolitaireGameScreen(history, onHistoryChange = {}, onNewGame = {}, chrome = GameChrome(daily = true, elapsed = { 271_000 }))
    }

    private fun capture(name: String, dark: Boolean = false, highContrast: Boolean = false, fontScale: Float = 1f, content: @Composable () -> Unit) {
        RuntimeEnvironment.setFontScale(fontScale)
        // A small tolerance absorbs anti-aliasing differences between the recording machine and CI.
        val options = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f))
        captureRoboImage("src/test/screenshots/$name.png", roborazziOptions = options) {
            PuzzlesTheme(dark, highContrast) { Surface { content() } }
        }
    }

    private companion object {
        const val PLAYED = 6
    }
}
