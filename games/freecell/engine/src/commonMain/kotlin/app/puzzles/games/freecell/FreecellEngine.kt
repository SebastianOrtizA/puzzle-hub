@file:Suppress("ReturnCount")

package app.puzzles.games.freecell

import app.puzzles.core.engine.game.A11yModel
import app.puzzles.core.engine.game.A11yText
import app.puzzles.core.engine.game.CellRef
import app.puzzles.core.engine.game.GameEngine
import app.puzzles.core.engine.game.GameEvent
import app.puzzles.core.engine.game.GameId
import app.puzzles.core.engine.game.Hint
import app.puzzles.core.engine.game.Reduction
import app.puzzles.games.freecell.generators.v1.FreecellGeneratorV1
import app.puzzles.games.freecell.generators.v1.Solver
import app.puzzles.games.solitaire.Card
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.JsonElement

/** FreeCell with winnable deals only. Won when every card is on a foundation. */
object FreecellEngine : GameEngine<FreecellState, FreecellAction, FreecellConfig> {
    const val HINT_FOUNDATION = "freecell_hint_foundation"
    const val HINT_CELL = "freecell_hint_cell"
    const val HINT_MOVE = "freecell_hint_move"
    private const val HINT_BUDGET = 60_000

    override val id = GameId("freecell")
    override val generatorVersion = 1
    override val saveVersion = 1
    override val stateSerializer: KSerializer<FreecellState> = FreecellState.serializer()
    override val actionSerializer: KSerializer<FreecellAction> = FreecellAction.serializer()

    override fun newGame(config: FreecellConfig, seed: Long, isActive: () -> Boolean): FreecellState =
        FreecellGeneratorV1.generate(config.cells, seed)

    override fun reduce(state: FreecellState, action: FreecellAction): Reduction<FreecellState> {
        val next = FreecellRules.apply(state, action)
            ?: return Reduction(state, listOf(GameEvent.Rejected("freecell_error_move")))
        return Reduction(next, if (isSolved(next)) listOf(GameEvent.Moved, GameEvent.Won) else listOf(GameEvent.Moved))
    }

    override fun isSolved(state: FreecellState) = FreecellRules.isWon(state)

    /** The first move of a win found from this position, or null if none is found (the position may be lost). */
    override fun hint(state: FreecellState): Hint<FreecellAction>? {
        if (isSolved(state)) return null
        val move = Solver(HINT_BUDGET).solve(state)?.firstOrNull() as? FreecellAction.Move ?: return null
        val key = when {
            Spot.isFoundation(move.to) -> HINT_FOUNDATION
            Spot.isCell(move.to) -> HINT_CELL
            else -> HINT_MOVE
        }
        return Hint(move, key)
    }

    override fun describe(state: FreecellState, focus: CellRef?): A11yModel {
        val summary = if (isSolved(state)) {
            A11yText("freecell_a11y_solved")
        } else {
            A11yText("freecell_a11y_summary", listOf(state.foundation.sum(), state.cells.count { it == FreecellState.EMPTY }))
        }
        return A11yModel(summary, focus?.let { describeSpot(state, it) })
    }

    override fun migrate(from: Int, json: JsonElement): JsonElement = error("no migrations from $from")
}

/**
 * Focus is a [CellRef] of `row` = [Spot] and `col` = the card's index in a tableau pile (bottom is 0).
 * Card args are rank 1..13 then suit 0..3.
 */
private fun describeSpot(state: FreecellState, focus: CellRef): A11yText? {
    val spot = focus.row
    return when {
        Spot.isCell(spot) -> {
            val card = state.cells.getOrNull(spot)
            when {
                card == null -> null
                card == FreecellState.EMPTY -> A11yText("freecell_a11y_cell_empty", listOf(spot + 1))
                else -> A11yText("freecell_a11y_cell", listOf(Card.rank(card) + 1, Card.suit(card), spot + 1))
            }
        }
        Spot.isFoundation(spot) -> {
            val suit = Spot.suitOf(spot)
            val n = state.foundation[suit]
            if (n == 0) A11yText("freecell_a11y_foundation_empty", listOf(suit)) else A11yText("freecell_a11y_foundation", listOf(n, suit))
        }
        Spot.isTableau(spot) -> describePile(state, Spot.pileOf(spot), focus.col)
        else -> null
    }
}

private fun describePile(state: FreecellState, pile: Int, index: Int): A11yText {
    val cards = state.tableau[pile]
    val card = cards.getOrNull(index) ?: return A11yText("freecell_a11y_pile_empty", listOf(pile + 1))
    val below = cards.size - index - 1
    val args = listOf(Card.rank(card) + 1, Card.suit(card), pile + 1, below)
    return A11yText(if (below == 0) "freecell_a11y_card" else "freecell_a11y_card_run", args)
}
