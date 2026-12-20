package app.puzzles.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The band above the board is filled only with what fits; the board stays at the bottom and nothing is ever pushed off the screen. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class BoardWithBandTest {
    @get:Rule val compose = createComposeRule()

    private fun host(viewport: Dp, message: Boolean = false) {
        compose.setContent {
            Box(Modifier.height(viewport)) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    BoardWithBand(
                        viewportHeight = viewport,
                        spacing = 12.dp,
                        message = { if (message) Block("message", 30.dp) },
                        records = { Block("records", 40.dp) },
                        tip = { Block("tip", 100.dp) },
                        controls = {},
                        board = { Block("board", 300.dp) },
                    )
                }
            }
        }
    }

    @Composable
    private fun Block(tag: String, height: Dp) {
        Box(Modifier.fillMaxWidth().height(height).testTag(tag))
    }

    private fun top(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.top

    @Test fun roomForEverythingFillsTheBand() {
        host(600.dp)
        for (tag in listOf("records", "tip", "board")) compose.onNodeWithTag(tag).assertIsDisplayed()
        // The records hang from the top, the tip sits right above the board, and the board ends at the bottom of the viewport.
        assertEquals(0f, top("records"), 0.5f)
        assertTrue(top("tip") < top("board"))
        val density = compose.density.density
        assertEquals(600 * density, compose.onNodeWithTag("board").fetchSemanticsNode().boundsInRoot.bottom, 1f)
    }

    @Test fun theTipIsLeftOutBeforeTheRecords() {
        // 120 dp over the board: the records (40 + 12) fit, the tip (100 + 12) then does not.
        host(420.dp)
        compose.onNodeWithTag("records").assertIsDisplayed()
        compose.onNodeWithTag("tip").assertIsNotDisplayed()
    }

    @Test fun noRoomLeavesOnlyTheBoard() {
        host(310.dp)
        compose.onNodeWithTag("board").assertIsDisplayed()
        compose.onNodeWithTag("records").assertIsNotDisplayed()
        compose.onNodeWithTag("tip").assertIsNotDisplayed()
    }

    @Test fun theMessageGoesAboveTheBoardWhenThereIsRoom() {
        host(600.dp, message = true)
        assertTrue(top("message") < top("board"))
    }

    @Test fun theMessageFallsBackUnderTheBoardWhenThereIsNoRoom() {
        host(330.dp, message = true)
        assertTrue(top("message") > top("board"))
    }
}
