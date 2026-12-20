package app.puzzles.games.freecell.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import app.puzzles.core.engine.game.A11yText
import app.puzzles.games.freecell.Cells
import app.puzzles.games.freecell.FreecellEngine
import app.puzzles.games.solitaire.ui.R as CardR

@StringRes
internal fun hintRes(key: String): Int = when (key) {
    FreecellEngine.HINT_FOUNDATION -> R.string.freecell_hint_foundation
    FreecellEngine.HINT_CELL -> R.string.freecell_hint_cell
    FreecellEngine.HINT_MOVE -> R.string.freecell_hint_move
    else -> error("unknown FreeCell hint key: $key")
}

@get:StringRes
val Cells.nameRes: Int
    get() = when (this) {
        Cells.FOUR -> R.string.freecell_cells_four
        Cells.THREE -> R.string.freecell_cells_three
    }

/** Resolves an engine-supplied accessibility key and its integer args to the localized string. Card args are rank 1..13, then suit 0..3. */
@Composable
internal fun A11yText.resolve(): String {
    val res = LocalContext.current.resources
    val ranks = res.getStringArray(CardR.array.solitaire_rank_names)
    val suits = res.getStringArray(CardR.array.solitaire_suits)
    fun card(rank: Int, suit: Int) = res.getString(CardR.string.solitaire_card_name, ranks[rank - 1], suits[suit])
    return when (key) {
        "freecell_a11y_summary" -> res.getString(R.string.freecell_a11y_summary, args[0], args[1])
        "freecell_a11y_solved" -> res.getString(R.string.freecell_a11y_solved)
        "freecell_a11y_cell_empty" -> res.getString(R.string.freecell_a11y_cell_empty, args[0])
        "freecell_a11y_cell" -> res.getString(R.string.freecell_a11y_cell, args[2], card(args[0], args[1]))
        "freecell_a11y_foundation" -> res.getString(R.string.freecell_a11y_foundation, suits[args[1]], ranks[args[0] - 1])
        "freecell_a11y_foundation_empty" -> res.getString(R.string.freecell_a11y_foundation_empty, suits[args[0]])
        "freecell_a11y_pile_empty" -> res.getString(R.string.freecell_a11y_pile_empty, args[0])
        "freecell_a11y_card" -> res.getString(R.string.freecell_a11y_card, args[2], card(args[0], args[1]))
        "freecell_a11y_card_run" -> res.getString(R.string.freecell_a11y_card_run, args[2], card(args[0], args[1]), args[3])
        else -> error("unknown FreeCell string key: $key")
    }
}
