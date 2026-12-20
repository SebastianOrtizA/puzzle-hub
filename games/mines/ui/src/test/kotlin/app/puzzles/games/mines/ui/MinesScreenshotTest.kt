package app.puzzles.games.mines.ui

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.puzzles.core.engine.game.History
import app.puzzles.design.PuzzlesTheme
import app.puzzles.ui.GameChrome
import app.puzzles.games.mines.Difficulty
import app.puzzles.games.mines.MinesAction
import app.puzzles.games.mines.MinesConfig
import app.puzzles.games.mines.MinesEngine
import app.puzzles.games.mines.MinesState
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.RoborazziOptions
import org.junit.runner.RunWith
import org.junit.Test
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import kotlin.math.abs

/** Golden images in src/test/screenshots. Re-record on purpose with `recordRoborazziDebug`, check with `verifyRoborazziDebug`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class MinesScreenshotTest {
    @Test fun light() = capture("mines_light") { Screen(Difficulty.EASY) }

    @Test fun dark() = capture("mines_dark", dark = true) { Screen(Difficulty.EASY) }

    @Config(sdk = [36], qualifiers = "w891dp-h411dp-xhdpi")
    @Test fun landscape() = capture("mines_landscape") { Screen(Difficulty.EASY) }

    @Test fun largeText() = capture("mines_large_text", fontScale = 2f) { Screen(Difficulty.EASY) }

    @Test fun expert() = capture("mines_expert") { Screen(Difficulty.EXPERT) }

    /** Expert with large cells opens zoomed in to 48 dp cells. */
    @Test fun expertLargeCells() = capture("mines_expert_large") { Screen(Difficulty.EXPERT, largeCells = true) }
    @Test fun leftHanded() = capture("mines_left_handed") { Screen(Difficulty.MEDIUM, leftHanded = true) }

    @Test fun lost() = capture("mines_lost") { Screen(Difficulty.EASY, lose = true) }

    /** Two flags beside a 1. */
    @Test fun warned() = capture("mines_warned") {
        val opened = MinesEngine.start(MinesEngine.newGame(MinesConfig(Difficulty.EASY), 42L), 10).state
        val one = opened.revealed.first { cell -> opened.number(cell) == 1 && hiddenAround(opened, cell).size >= 2 }
        var history = History.start<MinesState, MinesAction>(opened)
        for (cell in hiddenAround(opened, one).take(2)) history = history.apply(MinesEngine, MinesAction.Flag(cell)).first
        MinesGameScreen(history, onHistoryChange = {}, onFirstTap = {}, onNewGame = {}, warnFlags = true)
    }

    private fun hiddenAround(state: MinesState, cell: Int) = (0 until state.cellCount).filter {
        it !in state.revealed && abs(it / state.width - cell / state.width) <= 1 && abs(it % state.width - cell % state.width) <= 1
    }

    /** An opened board with one right and one wrong flag; [lose] then reveals a mine. */
    @Composable
    private fun Screen(difficulty: Difficulty, lose: Boolean = false, largeCells: Boolean = false, leftHanded: Boolean = false) {
        val opened = MinesEngine.start(MinesEngine.newGame(MinesConfig(difficulty), 42L), difficulty.width + 1).state
        val hidden = (0 until opened.cellCount).filter { it !in opened.revealed }
        val (first, second) = hidden.filter { it in opened.mines }
        var history = History.start<MinesState, MinesAction>(opened)
        val moves = listOfNotNull(
            MinesAction.Flag(first),
            MinesAction.Flag(hidden.last { it !in opened.mines }),
            MinesAction.Reveal(second).takeIf { lose },
        )
        for (move in moves) history = history.apply(MinesEngine, move).first
        MinesGameScreen(history, onHistoryChange = {}, onFirstTap = {}, onNewGame = {}, chrome = GameChrome(daily = true, elapsed = { 271_000 }), largeCells = largeCells, leftHanded = leftHanded)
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
