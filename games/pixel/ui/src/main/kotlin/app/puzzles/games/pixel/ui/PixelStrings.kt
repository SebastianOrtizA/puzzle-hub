package app.puzzles.games.pixel.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.puzzles.core.engine.game.A11yText
import app.puzzles.games.pixel.Difficulty

@StringRes
internal fun hintRes(key: String): Int = when (key) {
    "pixel_hint_wrong" -> R.string.pixel_hint_wrong
    "pixel_hint_row" -> R.string.pixel_hint_row
    "pixel_hint_col" -> R.string.pixel_hint_col
    "pixel_hint_deduce" -> R.string.pixel_hint_deduce
    else -> error("unknown Pixel Logic hint key: $key")
}

@get:StringRes
val Difficulty.nameRes: Int
    get() = when (this) {
        Difficulty.EASY -> R.string.pixel_easy
        Difficulty.MEDIUM -> R.string.pixel_medium
        Difficulty.HARD -> R.string.pixel_hard
    }

/** Resolves an engine-supplied accessibility key and its integer args to the localized string. */
@Composable
internal fun A11yText.resolve(): String = when (key) {
    "pixel_a11y_summary" -> stringResource(R.string.pixel_a11y_summary, args[0], args[1], args[2])
    "pixel_a11y_solved" -> stringResource(R.string.pixel_a11y_solved, args[0], args[1])
    "pixel_a11y_cell_filled" -> stringResource(R.string.pixel_a11y_cell_filled, args[0], args[1])
    "pixel_a11y_cell_crossed" -> stringResource(R.string.pixel_a11y_cell_crossed, args[0], args[1])
    "pixel_a11y_cell_empty" -> stringResource(R.string.pixel_a11y_cell_empty, args[0], args[1])
    else -> error("unknown Pixel Logic string key: $key")
}
