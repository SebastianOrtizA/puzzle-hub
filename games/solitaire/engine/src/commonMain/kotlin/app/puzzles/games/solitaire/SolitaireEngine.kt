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
        return A11yModel(summary)
    }

    override fun migrate(from: Int, json: JsonElement): JsonElement = error("no migrations from $from")
}
