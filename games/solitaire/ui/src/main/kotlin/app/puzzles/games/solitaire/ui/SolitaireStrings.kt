package app.puzzles.games.solitaire.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import app.puzzles.core.engine.game.A11yText
import app.puzzles.games.solitaire.Draw
import app.puzzles.games.solitaire.SolitaireEngine

@StringRes
internal fun hintRes(key: String): Int = when (key) {
    SolitaireEngine.HINT_FOUNDATION -> R.string.solitaire_hint_foundation
    SolitaireEngine.HINT_MOVE -> R.string.solitaire_hint_move
    SolitaireEngine.HINT_DRAW -> R.string.solitaire_hint_draw
    else -> error("unknown Solitaire hint key: $key")
}

@get:StringRes
val Draw.nameRes: Int
    get() = when (this) {
        Draw.ONE -> R.string.solitaire_draw_one
        Draw.THREE -> R.string.solitaire_draw_three
    }

/** Resolves an engine-supplied accessibility key and its integer args to the localized string. Card args are rank 1..13, then suit 0..3. */
@Composable
internal fun A11yText.resolve(): String {
    val res = LocalContext.current.resources
    val ranks = res.getStringArray(R.array.solitaire_rank_names)
    val suits = res.getStringArray(R.array.solitaire_suits)
    fun card(rank: Int, suit: Int) = res.getString(R.string.solitaire_card_name, ranks[rank - 1], suits[suit])
    return when (key) {
        "solitaire_a11y_summary" -> res.getString(R.string.solitaire_a11y_summary, args[0], args[1], args[2])
        "solitaire_a11y_solved" -> res.getString(R.string.solitaire_a11y_solved)
        "solitaire_a11y_stock" -> res.getString(R.string.solitaire_a11y_stock, args[0])
        "solitaire_a11y_stock_recycle" -> res.getString(R.string.solitaire_a11y_stock_recycle, args[0])
        "solitaire_a11y_stock_empty" -> res.getString(R.string.solitaire_a11y_stock_empty)
        "solitaire_a11y_waste" -> res.getString(R.string.solitaire_a11y_waste, card(args[0], args[1]))
        "solitaire_a11y_waste_empty" -> res.getString(R.string.solitaire_a11y_waste_empty)
        "solitaire_a11y_foundation" -> res.getString(R.string.solitaire_a11y_foundation, suits[args[1]], ranks[args[0] - 1])
        "solitaire_a11y_foundation_empty" -> res.getString(R.string.solitaire_a11y_foundation_empty, suits[args[0]])
        "solitaire_a11y_pile_empty" -> res.getString(R.string.solitaire_a11y_pile_empty, args[0])
        "solitaire_a11y_card_down" -> res.getString(R.string.solitaire_a11y_card_down, args[0])
        "solitaire_a11y_card" -> res.getString(R.string.solitaire_a11y_card, args[2], card(args[0], args[1]))
        "solitaire_a11y_card_run" -> res.getString(R.string.solitaire_a11y_card_run, args[2], card(args[0], args[1]), args[3])
        else -> error("unknown Solitaire string key: $key")
    }
}
