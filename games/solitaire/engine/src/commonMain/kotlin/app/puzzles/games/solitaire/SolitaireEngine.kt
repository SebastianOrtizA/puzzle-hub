@file:Suppress("ReturnCount")

package app.puzzles.games.solitaire

import app.puzzles.core.engine.game.A11yModel
import app.puzzles.core.engine.game.A11yText
import app.puzzles.core.engine.game.CellRef
import app.puzzles.core.engine.game.GameEngine
import app.puzzles.core.engine.game.GameEvent
import app.puzzles.core.engine.game.GameId
import app.puzzles.core.engine.game.Hint
import app.puzzles.core.engine.game.Reduction
import app.puzzles.games.solitaire.generators.v1.SolitaireGeneratorV1
import app.puzzles.games.solitaire.generators.v1.Solver
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.JsonElement

/** Klondike with winnable deals only. Won when every card is on a foundation. */
object SolitaireEngine : GameEngine<SolitaireState, SolitaireAction, SolitaireConfig> {
    const val HINT_FOUNDATION = "solitaire_hint_foundation"
    const val HINT_MOVE = "solitaire_hint_move"
    const val HINT_DRAW = "solitaire_hint_draw"
    private const val HINT_BUDGET = 60_000

    override val id = GameId("solitaire")
    override val generatorVersion = 1
    override val saveVersion = 1
    override val stateSerializer: KSerializer<SolitaireState> = SolitaireState.serializer()
    override val actionSerializer: KSerializer<SolitaireAction> = SolitaireAction.serializer()

    override fun newGame(config: SolitaireConfig, seed: Long, isActive: () -> Boolean): SolitaireState =
        SolitaireGeneratorV1.generate(config.draw, seed)

    override fun reduce(state: SolitaireState, action: SolitaireAction): Reduction<SolitaireState> {
        val next = SolitaireRules.apply(state, action)
        if (next == null) {
            val reason = if (action is SolitaireAction.Move) "solitaire_error_move" else "solitaire_error_draw"
            return Reduction(state, listOf(GameEvent.Rejected(reason)))
        }
        return Reduction(next, if (isSolved(next)) listOf(GameEvent.Moved, GameEvent.Won) else listOf(GameEvent.Moved))
    }

    override fun isSolved(state: SolitaireState) = SolitaireRules.isWon(state)

    /** The first move of a win found from this position, or null if none is found (the position may be lost). */
    override fun hint(state: SolitaireState): Hint<SolitaireAction>? {
        if (isSolved(state)) return null
        val move = Solver(HINT_BUDGET).solve(state)?.firstOrNull() ?: return null
        val key = when {
            move is SolitaireAction.Move && Spot.isFoundation(move.to) -> HINT_FOUNDATION
            move is SolitaireAction.Move -> HINT_MOVE
            else -> HINT_DRAW
        }
        return Hint(move, key)
    }

    override fun describe(state: SolitaireState, focus: CellRef?): A11yModel {
        val onFoundation = state.foundation.sum()
        val summary = if (isSolved(state)) {
            A11yText("solitaire_a11y_solved")
        } else {
            A11yText("solitaire_a11y_summary", listOf(onFoundation, state.stock.size, state.waste.size))
        }
        return A11yModel(summary, focus?.let { describeSpot(state, it) })
    }

    override fun migrate(from: Int, json: JsonElement): JsonElement = error("no migrations from $from")
}

/**
 * Focus is a [CellRef] of `row` = [Spot] and `col` = the card's index in a tableau pile (bottom is 0).
 * Card args are rank 1..13 then suit 0..3.
 */
private fun describeSpot(state: SolitaireState, focus: CellRef): A11yText? {
    val spot = focus.row
    return when {
        spot == Spot.STOCK -> describeStock(state)
        spot == Spot.WASTE -> state.waste.lastOrNull()?.let { cardText("solitaire_a11y_waste", it) }
            ?: A11yText("solitaire_a11y_waste_empty")
        Spot.isFoundation(spot) -> describeFoundation(state, Spot.suitOf(spot))
        Spot.isTableau(spot) -> describePile(state, Spot.pileOf(spot), focus.col)
        else -> null
    }
}

private fun describeStock(state: SolitaireState) = when {
    state.stock.isNotEmpty() -> A11yText("solitaire_a11y_stock", listOf(state.stock.size))
    state.waste.isNotEmpty() -> A11yText("solitaire_a11y_stock_recycle", listOf(state.waste.size))
    else -> A11yText("solitaire_a11y_stock_empty")
}

private fun describeFoundation(state: SolitaireState, suit: Int): A11yText {
    val n = state.foundation[suit]
    return if (n == 0) A11yText("solitaire_a11y_foundation_empty", listOf(suit)) else A11yText("solitaire_a11y_foundation", listOf(n, suit))
}

private fun describePile(state: SolitaireState, pile: Int, index: Int): A11yText {
    val cards = state.tableau[pile]
    val card = cards.getOrNull(index)
    if (card == null) return A11yText("solitaire_a11y_pile_empty", listOf(pile + 1))
    if (index < state.down[pile]) return A11yText("solitaire_a11y_card_down", listOf(pile + 1))
    val below = cards.size - index - 1
    val args = listOf(Card.rank(card) + 1, Card.suit(card), pile + 1, below)
    return A11yText(if (below == 0) "solitaire_a11y_card" else "solitaire_a11y_card_run", args)
}

private fun cardText(key: String, card: Int) = A11yText(key, listOf(Card.rank(card) + 1, Card.suit(card)))
