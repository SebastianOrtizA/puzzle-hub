package app.puzzles.games.pixel.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipe
import app.puzzles.core.engine.game.History
import app.puzzles.design.PuzzlesTheme
import app.puzzles.games.pixel.Difficulty
import app.puzzles.games.pixel.PixelAction
import app.puzzles.games.pixel.PixelConfig
import app.puzzles.games.pixel.PixelEngine
import app.puzzles.games.pixel.PixelState
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Real touches on a Hard (15 x 15) board: one finger paints, two fingers zoom, and taps land on the cell under the finger when zoomed. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class PixelTouchTest {
    @get:Rule val compose = createComposeRule()

    private var history by mutableStateOf(History.start<PixelState, PixelAction>(PixelEngine.newGame(PixelConfig(Difficulty.HARD), 7L)))

    private fun show() {
        compose.setContent {
            PuzzlesTheme { PixelGameScreen(history, onHistoryChange = { history = it }, onNewGame = {}) }
        }
    }

    private fun board(): SemanticsNodeInteraction = compose.onNodeWithContentDescription("Pixel Logic board", substring = true)

    /** The centre of the cell in row [row], column [col] when the board is not zoomed (15 cells fill the width). */
    private fun centre(row: Int, col: Int, width: Int) = Offset((col + 0.5f) * width / N, (row + 0.5f) * width / N)

    private fun pinchOut() = board().performTouchInput {
        val middle = Offset(width / 2f, height / 2f)
        pinch(middle - Offset(width * 0.1f, 0f), middle - Offset(width * 0.4f, 0f), middle + Offset(width * 0.1f, 0f), middle + Offset(width * 0.4f, 0f))
    }

    @Test fun oneFingerDragPaintsSeveralCellsInOneStroke() {
        show()
        board().performTouchInput { swipe(centre(0, 0, width), centre(0, 5, width), durationMillis = 300) }
        compose.waitForIdle()
        val filled = (0 until N).filter { history.current.values[it] == PixelState.FILLED }
        assertTrue("a drag along the first row fills its cells: $filled", filled.size >= 3 && filled.all { it < N })
        assertEquals("one stroke is one undo step", 1, history.actions.size)
    }

    @Test fun twoFingersZoomSoATapHitsTheCellUnderTheFinger() {
        show()
        pinchOut()
        compose.waitForIdle()
        // Unzoomed, 0.6 of a cell to the right of the middle would be the next cell; zoomed in, it is still the middle cell.
        val middleCell = N / 2 * N + N / 2
        board().performTouchInput { click(Offset(width / 2f + 0.6f * width / N, height / 2f)) }
        compose.waitForIdle()
        assertEquals(PixelState.FILLED, history.current.values[middleCell])
        assertEquals(PixelState.EMPTY, history.current.values[middleCell + 1])
    }

    @Test fun zoomedHardBoard() {
        show()
        pinchOut()
        compose.waitForIdle()
        val options = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f))
        compose.onRoot().captureRoboImage("src/test/screenshots/pixel_hard_zoomed.png", roborazziOptions = options)
    }

    private companion object {
        const val N = 15
    }
}
