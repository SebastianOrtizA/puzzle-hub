package app.puzzles.ui

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.test.espresso.Espresso
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.puzzles.design.PuzzlesTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Back closes the menu sheet first; only a second back leaves the screen. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class MenuBackTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun backClosesTheMenuBeforeLeavingTheScreen() {
        var left by mutableIntStateOf(0)
        compose.setContent {
            PuzzlesTheme {
                BackHandler { left++ }
                GameScaffold(
                    title = "Game",
                    level = "",
                    chrome = GameChrome(),
                    newGame = listOf(NewGameOption("") {}),
                    actions = emptyList(),
                    board = {},
                )
            }
        }
        compose.onNodeWithContentDescription("More options").performClick()
        compose.onNodeWithText("Settings").assertExists()

        Espresso.pressBack()
        compose.waitForIdle()
        assertEquals(0, left)
        compose.waitUntil(timeoutMillis = 3_000) { compose.onAllNodesWithText("Settings").fetchSemanticsNodes().isEmpty() }
    }
}
