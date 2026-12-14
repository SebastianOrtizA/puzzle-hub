package app.puzzles.games.merge.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.puzzles.core.engine.game.A11yText

/** Resolves an engine-supplied accessibility key and its integer args to the localized string. */
@Composable
internal fun A11yText.resolve(): String {
    val id = when (key) {
        "merge_a11y_summary" -> R.string.merge_a11y_summary
        "merge_a11y_over" -> R.string.merge_a11y_over
        "merge_a11y_cell_empty" -> R.string.merge_a11y_cell_empty
        "merge_a11y_cell_tile" -> R.string.merge_a11y_cell_tile
        else -> error("unknown Merge string key: $key")
    }
    return stringResource(id, *args.toTypedArray())
}
