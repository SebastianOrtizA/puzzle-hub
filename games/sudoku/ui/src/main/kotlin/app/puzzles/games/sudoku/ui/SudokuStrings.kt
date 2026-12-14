package app.puzzles.games.sudoku.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.puzzles.core.engine.game.A11yText
import app.puzzles.games.sudoku.Difficulty

@StringRes
internal fun hintRes(key: String): Int = when (key) {
    "sudoku_hint_wrong" -> R.string.sudoku_hint_wrong
    "sudoku_hint_hidden_single" -> R.string.sudoku_hint_hidden_single
    "sudoku_hint_naked_single" -> R.string.sudoku_hint_naked_single
    "sudoku_hint_locked_candidates" -> R.string.sudoku_hint_locked_candidates
    "sudoku_hint_naked_pair" -> R.string.sudoku_hint_naked_pair
    "sudoku_hint_hidden_pair" -> R.string.sudoku_hint_hidden_pair
    "sudoku_hint_naked_triple" -> R.string.sudoku_hint_naked_triple
    "sudoku_hint_hidden_triple" -> R.string.sudoku_hint_hidden_triple
    "sudoku_hint_x_wing" -> R.string.sudoku_hint_x_wing
    "sudoku_hint_swordfish" -> R.string.sudoku_hint_swordfish
    "sudoku_hint_xy_wing" -> R.string.sudoku_hint_xy_wing
    else -> error("unknown Sudoku hint key: $key")
}

@get:StringRes
val Difficulty.nameRes: Int
    get() = when (this) {
        Difficulty.EASY -> R.string.sudoku_easy
        Difficulty.MEDIUM -> R.string.sudoku_medium
        Difficulty.HARD -> R.string.sudoku_hard
        Difficulty.EXPERT -> R.string.sudoku_expert
    }

/** Resolves an engine-supplied accessibility key and its integer args to the localized string. */
@Composable
internal fun A11yText.resolve(): String = when (key) {
    "sudoku_a11y_summary" -> stringResource(R.string.sudoku_a11y_summary, args[0], args[1], args[2])
    "sudoku_a11y_solved" -> stringResource(R.string.sudoku_a11y_solved)
    "sudoku_a11y_cell_given" -> stringResource(R.string.sudoku_a11y_cell_given, args[0], args[1], args[2])
    "sudoku_a11y_cell_filled" -> stringResource(R.string.sudoku_a11y_cell_filled, args[0], args[1], args[2])
    "sudoku_a11y_cell_conflict" -> stringResource(R.string.sudoku_a11y_cell_conflict, args[0], args[1], args[2])
    "sudoku_a11y_cell_empty" -> stringResource(R.string.sudoku_a11y_cell_empty, args[0], args[1])
    // Args after row and column are the noted digits, however many there are.
    "sudoku_a11y_cell_notes" -> stringResource(R.string.sudoku_a11y_cell_notes, args[0], args[1], args.drop(2).joinToString(", "))
    else -> error("unknown Sudoku string key: $key")
}
