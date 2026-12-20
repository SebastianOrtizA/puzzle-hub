@file:Suppress("ReturnCount")

package app.puzzles.games.stars

import app.puzzles.core.engine.game.A11yModel
import app.puzzles.core.engine.game.A11yText
import app.puzzles.core.engine.game.CellRef
import app.puzzles.core.engine.game.GameEngine
import app.puzzles.core.engine.game.GameEvent
import app.puzzles.core.engine.game.GameId
import app.puzzles.core.engine.game.Hint
import app.puzzles.core.engine.game.Reduction
import app.puzzles.games.stars.generators.v1.Rules
import app.puzzles.games.stars.generators.v1.StarsGeneratorV1
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.JsonElement

/** Wrong stars are allowed (the UI marks [conflicts]); the game is won when every line and region holds its stars. */
object StarsEngine : GameEngine<StarsState, StarsAction, StarsConfig> {
    const val WRONG = "stars_hint_wrong"
    const val PLACE = "stars_hint_place"

    override val id = GameId("stars")
    override val generatorVersion = 1
    override val saveVersion = 1
    override val stateSerializer: KSerializer<StarsState> = StarsState.serializer()
    override val actionSerializer: KSerializer<StarsAction> = StarsAction.serializer()

    override fun newGame(config: StarsConfig, seed: Long, isActive: () -> Boolean): StarsState {
        val regions = StarsGeneratorV1.generate(config.difficulty.level, seed).toList()
        return StarsState(config.difficulty, regions, List(regions.size) { StarsState.EMPTY })
    }

    private fun rules(state: StarsState) = Rules(state.size, state.difficulty.stars, state.regions.toIntArray())

    private fun stars(state: StarsState) = state.marks.indices.filter { state.marks[it] == StarsState.STAR }

    override fun reduce(state: StarsState, action: StarsAction): Reduction<StarsState> = when (action) {
        is StarsAction.Set -> set(state, action.cell, action.mark)
    }

    private fun set(state: StarsState, cell: Int, mark: Int): Reduction<StarsState> {
        val error = when {
            cell !in state.marks.indices || mark !in 0..2 -> "stars_error_out_of_range"
            state.marks[cell] == mark -> "stars_error_no_change"
            else -> null
        }
        if (error != null) return Reduction(state, listOf(GameEvent.Rejected(error)))
        val next = state.copy(marks = state.marks.toMutableList().also { it[cell] = mark })
        return Reduction(next, if (isSolved(next)) listOf(GameEvent.Moved, GameEvent.Won) else listOf(GameEvent.Moved))
    }

    /** Stars that touch another star or sit in a row, column or region holding too many. */
    fun conflicts(state: StarsState): Set<Int> = rules(state).conflicts(stars(state))

    override fun isSolved(state: StarsState): Boolean {
        val rules = rules(state)
        val set = stars(state).toSet()
        return rules.conflicts(set).isEmpty() && rules.groups().all { g -> g.count { it in set } == state.difficulty.stars }
    }

    /** First a wrong star (to be taken off), then the next star of the solution. */
    override fun hint(state: StarsState): Hint<StarsAction>? {
        val n = state.size
        val solution = rules(state).solution()?.toSet() ?: return null
        val wrong = stars(state).firstOrNull { it !in solution }
        if (wrong != null) return Hint(StarsAction.Set(wrong, StarsState.EMPTY), WRONG, listOf(ref(wrong, n)))
        val missing = solution.sorted().firstOrNull { state.marks[it] != StarsState.STAR } ?: return null
        return Hint(StarsAction.Set(missing, StarsState.STAR), PLACE, listOf(ref(missing, n)))
    }

    private fun ref(cell: Int, n: Int) = CellRef(cell / n, cell % n)

    override fun describe(state: StarsState, focus: CellRef?): A11yModel {
        val n = state.size
        val summary = if (isSolved(state)) {
            A11yText("stars_a11y_solved", listOf(n, n))
        } else {
            A11yText("stars_a11y_summary", listOf(n, n, state.marks.count { it == StarsState.STAR }, conflicts(state).size))
        }
        val text = focus?.takeIf { it.row in 0 until n && it.col in 0 until n }?.let {
            val cell = it.row * n + it.col
            val key = when {
                state.marks[cell] == StarsState.STAR && cell in conflicts(state) -> "stars_a11y_cell_star_conflict"
                state.marks[cell] == StarsState.STAR -> "stars_a11y_cell_star"
                state.marks[cell] == StarsState.CROSS -> "stars_a11y_cell_cross"
                else -> "stars_a11y_cell_empty"
            }
            A11yText(key, listOf(it.row + 1, it.col + 1, state.regions[cell] + 1))
        }
        return A11yModel(summary, text)
    }

    override fun migrate(from: Int, json: JsonElement): JsonElement = error("no migrations from $from")
}
