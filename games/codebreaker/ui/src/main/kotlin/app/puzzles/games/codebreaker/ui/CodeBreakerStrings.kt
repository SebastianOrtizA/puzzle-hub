package app.puzzles.games.codebreaker.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.puzzles.core.engine.game.A11yText
import app.puzzles.games.codebreaker.Difficulty

private val COLOUR_NAMES = listOf(
    R.string.codebreaker_colour_0,
    R.string.codebreaker_colour_1,
    R.string.codebreaker_colour_2,
    R.string.codebreaker_colour_3,
    R.string.codebreaker_colour_4,
    R.string.codebreaker_colour_5,
    R.string.codebreaker_colour_6,
    R.string.codebreaker_colour_7,
)

/** The spoken name of colour [id]: colours also differ by symbol, so the name is never the only cue. */
@StringRes
internal fun colourNameRes(id: Int): Int = COLOUR_NAMES[id]

@StringRes
internal fun hintRes(key: String): Int = when (key) {
    "codebreaker_hint_try" -> R.string.codebreaker_hint_try
    else -> error("unknown Code Breaker hint key: $key")
}

@get:StringRes
val Difficulty.nameRes: Int
    get() = when (this) {
        Difficulty.EASY -> R.string.codebreaker_easy
        Difficulty.MEDIUM -> R.string.codebreaker_medium
        Difficulty.HARD -> R.string.codebreaker_hard
    }

/** Resolves an engine-supplied accessibility key and its integer args to the localized string. */
@Composable
internal fun A11yText.resolve(): String = when (key) {
    "codebreaker_a11y_summary" -> stringResource(R.string.codebreaker_a11y_summary, args[0], args[1], args[2], args[3])
    "codebreaker_a11y_cracked" -> stringResource(R.string.codebreaker_a11y_cracked, args[0])
    "codebreaker_a11y_lost" -> stringResource(R.string.codebreaker_a11y_lost, args[0])
    "codebreaker_a11y_peg" -> stringResource(R.string.codebreaker_a11y_peg, args[1], stringResource(colourNameRes(args[2] - 1)))
    else -> error("unknown Code Breaker string key: $key")
}
