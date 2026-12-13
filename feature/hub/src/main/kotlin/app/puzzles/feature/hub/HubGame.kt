package app.puzzles.feature.hub

import androidx.annotation.StringRes

/** One tile on the Hub. Games contribute these through Hilt (`@IntoSet`), so the Hub knows no game module. */
data class HubGame(val id: String, @StringRes val nameRes: Int, val sortOrder: Int)
