package app.puzzles.games.switches.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.puzzles.core.engine.game.A11yText

@StringRes
private fun keyToRes(key: String): Int = when (key) {
    "switches_a11y_summary" -> R.string.switches_a11y_summary
    "switches_a11y_solved" -> R.string.switches_a11y_solved
    "switches_a11y_cell_on" -> R.string.switches_a11y_cell_on
    "switches_a11y_cell_off" -> R.string.switches_a11y_cell_off
    "switches_hint_tap" -> R.string.switches_hint_tap
    else -> error("unknown Switches string key: $key")
}

/** Resolves an engine-supplied key (and its integer args) to the localized string. */
@Composable
fun A11yText.resolve(): String = stringResource(keyToRes(key), *args.toTypedArray())

/** Same as [resolve] for a bare key without arguments (hint reasons). */
@Composable
fun resolveKey(key: String): String = A11yText(key).resolve()
