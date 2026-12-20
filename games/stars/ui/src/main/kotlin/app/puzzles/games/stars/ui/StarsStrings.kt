package app.puzzles.games.stars.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.puzzles.core.engine.game.A11yText
import app.puzzles.games.stars.Difficulty

@StringRes
internal fun hintRes(key: String): Int = when (key) {
    "stars_hint_wrong" -> R.string.stars_hint_wrong
    "stars_hint_place" -> R.string.stars_hint_place
    else -> error("unknown Stars hint key: $key")
}

@get:StringRes
val Difficulty.nameRes: Int
    get() = when (this) {
        Difficulty.EASY -> R.string.stars_easy
        Difficulty.MEDIUM -> R.string.stars_medium
        Difficulty.HARD -> R.string.stars_hard
    }

/** Resolves an engine-supplied accessibility key and its integer args to the localized string. */
@Composable
internal fun A11yText.resolve(): String = when (key) {
    "stars_a11y_summary" -> stringResource(R.string.stars_a11y_summary, args[0], args[1], args[2], args[3])
    "stars_a11y_solved" -> stringResource(R.string.stars_a11y_solved, args[0], args[1])
    "stars_a11y_cell_star" -> stringResource(R.string.stars_a11y_cell_star, args[0], args[1], args[2])
    "stars_a11y_cell_star_conflict" -> stringResource(R.string.stars_a11y_cell_star_conflict, args[0], args[1], args[2])
    "stars_a11y_cell_cross" -> stringResource(R.string.stars_a11y_cell_cross, args[0], args[1], args[2])
    "stars_a11y_cell_empty" -> stringResource(R.string.stars_a11y_cell_empty, args[0], args[1], args[2])
    else -> error("unknown Stars string key: $key")
}
