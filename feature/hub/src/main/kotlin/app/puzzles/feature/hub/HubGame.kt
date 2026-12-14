package app.puzzles.feature.hub

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import app.puzzles.data.Thumbnail
import app.puzzles.design.PuzzleColors

/** One tile on the Hub. Games contribute these through Hilt (`@IntoSet`), so the Hub knows no game module. */
data class HubGame(
    val id: String,
    @StringRes val nameRes: Int,
    val sortOrder: Int,
    /** The game's picture on its tile: a sample board, not the player's. */
    val thumbnail: Thumbnail,
    val accent: (PuzzleColors) -> Color,
    /** False for games ranked by score, whose time is not shown. */
    val timed: Boolean = true,
    /** Localized names for the difficulty ids this game writes to `hub.json`; other ids are shown as they are. */
    val difficultyNames: Map<String, Int> = emptyMap(),
)
