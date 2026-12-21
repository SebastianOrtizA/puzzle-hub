package app.puzzles.games.killer.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.puzzles.core.engine.game.A11yText
import app.puzzles.games.killer.Difficulty

@StringRes
internal fun hintRes(key: String): Int = when (key) {
    "killer_hint_wrong" -> R.string.killer_hint_wrong
    "killer_hint_single" -> R.string.killer_hint_single
    "killer_hint_next" -> R.string.killer_hint_next
    else -> error("unknown Killer hint key: $key")
}

@get:StringRes
val Difficulty.nameRes: Int
    get() = when (this) {
        Difficulty.EASY -> R.string.killer_easy
        Difficulty.MEDIUM -> R.string.killer_medium
        Difficulty.HARD -> R.string.killer_hard
    }

/** Resolves an engine-supplied accessibility key and its integer args to the localized string. */
@Composable
internal fun A11yText.resolve(): String = when (key) {
    "killer_a11y_summary" -> stringResource(R.string.killer_a11y_summary, args[0], args[1], args[2])
    "killer_a11y_solved" -> stringResource(R.string.killer_a11y_solved)
    "killer_a11y_cell_given" -> stringResource(R.string.killer_a11y_cell_given, args[0], args[1], args[2])
    "killer_a11y_cell_filled" -> stringResource(R.string.killer_a11y_cell_filled, args[0], args[1], args[2], args[3])
    "killer_a11y_cell_conflict" -> stringResource(R.string.killer_a11y_cell_conflict, args[0], args[1], args[2], args[3])
    "killer_a11y_cell_empty" -> stringResource(R.string.killer_a11y_cell_empty, args[0], args[1], args[2])
    // Args after row, column and cage sum are the noted digits, however many there are.
    "killer_a11y_cell_notes" -> stringResource(R.string.killer_a11y_cell_notes, args[0], args[1], args[2], args.drop(3).joinToString(", "))
    else -> error("unknown Killer string key: $key")
}
