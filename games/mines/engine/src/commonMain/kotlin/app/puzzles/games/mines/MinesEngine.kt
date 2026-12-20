package app.puzzles.games.mines

import app.puzzles.core.engine.game.A11yModel
import app.puzzles.core.engine.game.CellRef
import app.puzzles.core.engine.game.GameEngine
import app.puzzles.core.engine.game.GameEvent
import app.puzzles.core.engine.game.GameId
import app.puzzles.core.engine.game.Hint
import app.puzzles.core.engine.game.Reduction
import app.puzzles.games.mines.generators.v1.Deal
import app.puzzles.games.mines.generators.v1.Grid
import app.puzzles.games.mines.generators.v1.MinesGeneratorV1
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.JsonElement

private fun rejected(state: MinesState, reason: String) = Reduction(state, listOf(GameEvent.Rejected(reason)))

private fun flag(state: MinesState, cell: Int): Reduction<MinesState> {
    if (cell in state.revealed) return rejected(state, "mines_error_already_revealed")
    val flags = if (cell in state.flags) state.flags - cell else state.flags + cell
    return Reduction(state.copy(flags = flags), listOf(GameEvent.Moved, GameEvent.Flagged(cell in flags)))
}

/**
 * [newGame] returns a board with no mines yet. The first tap goes to [start], which is slow (it runs
 * the generator) and therefore is not an action: call it off the main thread and begin the history
 * with its result, so undo never replays generation or takes back the opening.
 */
object MinesEngine : GameEngine<MinesState, MinesAction, MinesConfig> {
    override val id = GameId("mines")
    override val generatorVersion = 1
    override val saveVersion = 1
    override val stateSerializer: KSerializer<MinesState> = MinesState.serializer()
    override val actionSerializer: KSerializer<MinesAction> = MinesAction.serializer()

    override fun newGame(config: MinesConfig, seed: Long, isActive: () -> Boolean) = MinesState(config.difficulty, config.noGuess, seed)

    /** Places the mines around a first tap on [cell] and opens it. The 3x3 block around [cell] is mine-free. */
    fun start(state: MinesState, cell: Int, isActive: () -> Boolean = { true }): Reduction<MinesState> {
        val error = when {
            state.isStarted -> "mines_error_already_started"
            cell !in 0 until state.cellCount -> "mines_error_out_of_range"
            else -> null
        }
        if (error != null) return rejected(state, error)
        val deal = Deal(state.width, state.height, state.difficulty.mines, cell, state.noGuess)
        return open(state.copy(mines = MinesGeneratorV1.generate(deal, state.seed, isActive)), listOf(cell))
    }

    override fun reduce(state: MinesState, action: MinesAction): Reduction<MinesState> {
        val cell = when (action) {
            is MinesAction.Reveal -> action.cell
            is MinesAction.Flag -> action.cell
            is MinesAction.Chord -> action.cell
        }
        val error = when {
            cell !in 0 until state.cellCount -> "mines_error_out_of_range"
            !state.isStarted -> "mines_error_not_started"
            state.isLost || isSolved(state) -> "mines_error_game_over"
            else -> null
        }
        if (error != null) return rejected(state, error)
        return when (action) {
            is MinesAction.Reveal -> reveal(state, cell)
            is MinesAction.Flag -> flag(state, cell)
            is MinesAction.Chord -> chord(state, cell)
        }
    }

    private fun reveal(state: MinesState, cell: Int) = when (cell) {
        in state.revealed -> rejected(state, "mines_error_already_revealed")
        in state.flags -> rejected(state, "mines_error_flagged")
        else -> open(state, listOf(cell))
    }

    private fun chord(state: MinesState, cell: Int): Reduction<MinesState> {
        if (cell !in state.revealed) return rejected(state, "mines_error_not_a_number")
        val around = Grid(state.width, state.height).neighbours[cell]
        val number = state.number(cell)
        val targets = around.filter { it !in state.revealed && it !in state.flags }
        return when {
            number == 0 -> rejected(state, "mines_error_not_a_number")
            around.count { it in state.flags } != number -> rejected(state, "mines_error_flag_count")
            targets.isEmpty() -> rejected(state, "mines_error_no_change")
            else -> open(state, targets)
        }
    }

    /** Reveals [cells], spreading out from every cell that has no neighbouring mine. Flags stop the spread. */
    private fun open(state: MinesState, cells: List<Int>): Reduction<MinesState> {
        val hit = cells.firstOrNull { it in state.mines }
        return if (hit == null) spread(state, cells) else Reduction(state.copy(exploded = hit), listOf(GameEvent.Moved, GameEvent.Lost))
    }

    private fun spread(state: MinesState, cells: List<Int>): Reduction<MinesState> {
        val grid = Grid(state.width, state.height)
        val revealed = state.revealed.toMutableSet()
        val queue = cells.filterTo(ArrayDeque()) { revealed.add(it) }
        while (queue.isNotEmpty()) {
            val around = grid.neighbours[queue.removeFirst()]
            if (around.any { it in state.mines }) continue
            for (next in around) if (next !in state.flags && revealed.add(next)) queue.add(next)
        }

        val next = state.copy(revealed = revealed)
        if (!isSolved(next)) return Reduction(next, listOf(GameEvent.Moved))
        return Reduction(next.copy(flags = next.mines), listOf(GameEvent.Moved, GameEvent.Won))
    }

    override fun isSolved(state: MinesState) = state.isStarted && !state.isLost && state.revealed.size == state.cellCount - state.mines.size

    override fun hint(state: MinesState): Hint<MinesAction>? = minesHint(state)

    override fun describe(state: MinesState, focus: CellRef?): A11yModel = minesDescription(state, focus)

    override fun migrate(from: Int, json: JsonElement): JsonElement = error("no migrations from $from")
}
