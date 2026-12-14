package app.puzzles.games.mines.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.puzzles.core.engine.game.A11yText
import app.puzzles.games.mines.Difficulty

@StringRes
internal fun hintRes(key: String): Int = when (key) {
    "mines_hint_safe" -> R.string.mines_hint_safe
    "mines_hint_mine" -> R.string.mines_hint_mine
    "mines_hint_wrong_flag" -> R.string.mines_hint_wrong_flag
    else -> error("unknown Mines hint key: $key")
}

@get:StringRes
val Difficulty.nameRes: Int
    get() = when (this) {
        Difficulty.EASY -> R.string.mines_easy
        Difficulty.MEDIUM -> R.string.mines_medium
        Difficulty.EXPERT -> R.string.mines_expert
    }

/** Resolves an engine-supplied accessibility key and its integer args to the localized string. */
@Composable
internal fun A11yText.resolve(): String {
    val id = when (key) {
        "mines_a11y_summary" -> R.string.mines_a11y_summary
        "mines_a11y_won" -> R.string.mines_a11y_won
        "mines_a11y_lost" -> R.string.mines_a11y_lost
        "mines_a11y_cell_hidden" -> R.string.mines_a11y_cell_hidden
        "mines_a11y_cell_empty" -> R.string.mines_a11y_cell_empty
        "mines_a11y_cell_number" -> R.string.mines_a11y_cell_number
        "mines_a11y_cell_flagged" -> R.string.mines_a11y_cell_flagged
        "mines_a11y_cell_mine" -> R.string.mines_a11y_cell_mine
        "mines_a11y_cell_exploded" -> R.string.mines_a11y_cell_exploded
        "mines_a11y_cell_wrong_flag" -> R.string.mines_a11y_cell_wrong_flag
        else -> error("unknown Mines string key: $key")
    }
    return stringResource(id, *args.toTypedArray())
}
