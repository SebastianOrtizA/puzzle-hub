package app.puzzles.feature.hub

import androidx.annotation.StringRes

/** One tile on the Hub. Games contribute these through Hilt (`@IntoSet`), so the Hub knows no game module. */
data class HubGame(
    val id: String,
    @StringRes val nameRes: Int,
    val sortOrder: Int,
    /** Localized names for the difficulty ids this game writes to `hub.json`; other ids are shown as they are. */
    val difficultyNames: Map<String, Int> = emptyMap(),
)
