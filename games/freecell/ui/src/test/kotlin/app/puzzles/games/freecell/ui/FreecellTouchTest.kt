package app.puzzles.games.freecell.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import app.puzzles.design.PuzzlesTheme
import app.puzzles.games.freecell.Cells
import app.puzzles.games.freecell.FreecellState
import app.puzzles.games.freecell.Spot
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The board's touch handling: where a tap lands and where a drag drops. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class FreecellTouchTest {
    @get:Rule val rule = createComposeRule()

    private val eightOfSpades = 7
    private val sevenOfHearts = 13 + 6
    private val state = FreecellState(
        Cells.FOUR,
        tableau = listOf(listOf(eightOfSpades), listOf(sevenOfHearts)) + List(6) { emptyList() },
        cells = List(4) { FreecellState.EMPTY },
        foundation = listOf(0, 0, 0, 0),
    )

    private val taps = mutableListOf<Pair<Int, Int>>()
    private val drops = mutableListOf<Triple<Int, Int, Int>>()

    private fun show() {
        rule.setContent {
            PuzzlesTheme(false, false) {
                Box(Modifier.width(400.dp)) {
                    FreecellBoardView(state, null, null, { spot, count -> taps += spot to count }, { from, count, to -> drops += Triple(from, count, to) })
                }
            }
        }
    }

    private fun layout(): BoardLayout {
        val size = rule.onNodeWithTag(BOARD_TAG).fetchSemanticsNode().size
        return BoardLayout(size.width.toFloat(), state)
    }

    private fun pileCentre(pile: Int): Offset {
        val layout = layout()
        return Offset(layout.x(pile) + layout.cardW / 2, layout.cardTop(state.tableau[pile].lastIndex) + layout.cardH / 2)
    }

    @Test fun aTapReportsTheTappedPile() {
        show()
        rule.onNodeWithTag(BOARD_TAG).performTouchInput { click(pileCentre(1)) }
        assertEquals(listOf(Spot.tableau(1) to 1), taps)
        assertEquals(emptyList<Triple<Int, Int, Int>>(), drops)
    }

    @Test fun draggingACardOntoAnotherPileDropsThere() {
        show()
        val from = pileCentre(1)
        val to = pileCentre(0)
        rule.onNodeWithTag(BOARD_TAG).performTouchInput { swipe(from, to, durationMillis = 300) }
        assertEquals(listOf(Triple(Spot.tableau(1), 1, Spot.tableau(0))), drops)
        assertEquals(emptyList<Pair<Int, Int>>(), taps)
    }

    @Test fun draggingToTheTopLeftDropsOnAFreeCell() {
        show()
        val from = pileCentre(1)
        val layout = layout()
        val to = Offset(layout.x(2) + layout.cardW / 2, layout.cardH / 2)
        rule.onNodeWithTag(BOARD_TAG).performTouchInput { swipe(from, to, durationMillis = 300) }
        assertEquals(listOf(Triple(Spot.tableau(1), 1, Spot.cell(2))), drops)
    }

    @Test fun draggingToTheTopRightDropsOnAFoundation() {
        show()
        val from = pileCentre(1)
        val layout = layout()
        val to = Offset(layout.x(5) + layout.cardW / 2, layout.cardH / 2)
        rule.onNodeWithTag(BOARD_TAG).performTouchInput { swipe(from, to, durationMillis = 300) }
        assertEquals(listOf(Triple(Spot.tableau(1), 1, Spot.foundation(1))), drops)
    }
}
