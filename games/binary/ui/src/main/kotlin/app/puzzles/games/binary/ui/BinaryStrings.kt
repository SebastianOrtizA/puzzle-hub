package app.puzzles.games.binary.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.puzzles.core.engine.game.A11yText
import app.puzzles.games.binary.Difficulty

@StringRes
internal fun hintRes(key: String): Int = when (key) {
    "binary_hint_wrong" -> R.string.binary_hint_wrong
    "binary_hint_pair" -> R.string.binary_hint_pair
    "binary_hint_sandwich" -> R.string.binary_hint_sandwich
    "binary_hint_count" -> R.string.binary_hint_count
    "binary_hint_unique" -> R.string.binary_hint_unique
    "binary_hint_deduce" -> R.string.binary_hint_deduce
    else -> error("unknown Binary hint key: $key")
}

@get:StringRes
val Difficulty.nameRes: Int
    get() = when (this) {
        Difficulty.EASY -> R.string.binary_easy
        Difficulty.MEDIUM -> R.string.binary_medium
        Difficulty.HARD -> R.string.binary_hard
    }

/** Resolves an engine-supplied accessibility key and its integer args to the localized string. */
@Composable
internal fun A11yText.resolve(): String = when (key) {
    "binary_a11y_summary" -> stringResource(R.string.binary_a11y_summary, args[0], args[1], args[2], args[3])
    "binary_a11y_solved" -> stringResource(R.string.binary_a11y_solved, args[0], args[1])
    "binary_a11y_cell_given" -> stringResource(R.string.binary_a11y_cell_given, args[0], args[1], args[2])
    "binary_a11y_cell_filled" -> stringResource(R.string.binary_a11y_cell_filled, args[0], args[1], args[2])
    "binary_a11y_cell_conflict" -> stringResource(R.string.binary_a11y_cell_conflict, args[0], args[1], args[2])
    "binary_a11y_cell_empty" -> stringResource(R.string.binary_a11y_cell_empty, args[0], args[1])
    else -> error("unknown Binary string key: $key")
}
