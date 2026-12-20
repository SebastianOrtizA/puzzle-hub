@file:Suppress("ReturnCount")

package app.puzzles.games.binary

import app.puzzles.core.engine.game.A11yModel
import app.puzzles.core.engine.game.A11yText
import app.puzzles.core.engine.game.CellRef
import app.puzzles.core.engine.game.GameEngine
import app.puzzles.core.engine.game.GameEvent
import app.puzzles.core.engine.game.GameId
import app.puzzles.core.engine.game.Hint
import app.puzzles.core.engine.game.Reduction
import app.puzzles.games.binary.generators.v1.BinaryGeneratorV1
import app.puzzles.games.binary.generators.v1.Logic
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.JsonElement

/** Wrong entries are allowed (the UI marks [conflicts]); the game is won when the grid is full and breaks no rule. */
object BinaryEngine : GameEngine<BinaryState, BinaryAction, BinaryConfig> {
    const val DEDUCE = "binary_hint_deduce"
    const val WRONG = "binary_hint_wrong"

    override val id = GameId("binary")
    override val generatorVersion = 1
    override val saveVersion = 1
    override val stateSerializer: KSerializer<BinaryState> = BinaryState.serializer()
    override val actionSerializer: KSerializer<BinaryAction> = BinaryAction.serializer()

    override fun newGame(config: BinaryConfig, seed: Long, isActive: () -> Boolean): BinaryState {
        val givens = BinaryGeneratorV1.generate(config.difficulty.level, seed).toList()
        return BinaryState(config.difficulty, givens, givens)
    }

    override fun reduce(state: BinaryState, action: BinaryAction): Reduction<BinaryState> = when (action) {
        is BinaryAction.Set -> set(state, action.cell, action.value)
    }

    private fun set(state: BinaryState, cell: Int, value: Int): Reduction<BinaryState> {
        val error = when {
            cell !in state.values.indices || value !in 0..2 -> "binary_error_out_of_range"
            state.givens[cell] != 0 -> "binary_error_given"
            state.values[cell] == value -> "binary_error_no_change"
            else -> null
        }
        if (error != null) return Reduction(state, listOf(GameEvent.Rejected(error)))
        val next = state.copy(values = state.values.toMutableList().also { it[cell] = value })
        return Reduction(next, if (isSolved(next)) listOf(GameEvent.Moved, GameEvent.Won) else listOf(GameEvent.Moved))
    }

    /** Filled cells that break a rule: three in a row, too many of one symbol in a line, or a line repeated. */
    fun conflicts(state: BinaryState): Set<Int> = Logic(state.size).conflicts(state.values.toIntArray())

    override fun isSolved(state: BinaryState) = state.values.none { it == 0 } && conflicts(state).isEmpty()

    /** First a wrong entry, then a move the rules force, then (for the hardest grids) the next cell from the solution. */
    override fun hint(state: BinaryState): Hint<BinaryAction>? {
        val n = state.size
        val logic = Logic(n)
        val solution = logic.solution(state.givens.toIntArray()) ?: return null
        val wrong = state.values.indices.firstOrNull { state.values[it] != 0 && state.values[it] != solution[it] }
        if (wrong != null) return Hint(BinaryAction.Set(wrong, 0), WRONG, listOf(ref(wrong, n)))
        val step = logic.forced(state.values.toIntArray())
        if (step != null) return Hint(BinaryAction.Set(step.cell, step.value), step.reason, step.cells.map { ref(it, n) })
        val empty = state.values.indexOf(0)
        return if (empty < 0) null else Hint(BinaryAction.Set(empty, solution[empty]), DEDUCE, listOf(ref(empty, n)))
    }

    private fun ref(cell: Int, n: Int) = CellRef(cell / n, cell % n)

    override fun describe(state: BinaryState, focus: CellRef?): A11yModel {
        val n = state.size
        val summary = if (isSolved(state)) {
            A11yText("binary_a11y_solved", listOf(n, n))
        } else {
            A11yText("binary_a11y_summary", listOf(n, n, state.values.count { it != 0 }, conflicts(state).size))
        }
        val text = focus?.takeIf { it.row in 0 until n && it.col in 0 until n }?.let {
            val cell = it.row * n + it.col
            val value = state.values[cell]
            val key = when {
                value == 0 -> "binary_a11y_cell_empty"
                state.givens[cell] != 0 -> "binary_a11y_cell_given"
                cell in conflicts(state) -> "binary_a11y_cell_conflict"
                else -> "binary_a11y_cell_filled"
            }
            // The symbols are spoken as 0 and 1.
            A11yText(key, listOf(it.row + 1, it.col + 1) + if (value == 0) emptyList() else listOf(value - 1))
        }
        return A11yModel(summary, text)
    }

    override fun migrate(from: Int, json: JsonElement): JsonElement = error("no migrations from $from")
}
