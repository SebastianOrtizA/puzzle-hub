package app.puzzles.games.sudoku

import app.puzzles.core.engine.game.A11yModel
import app.puzzles.core.engine.game.CellRef
import app.puzzles.core.engine.game.GameEngine
import app.puzzles.core.engine.game.GameEvent
import app.puzzles.core.engine.game.GameId
import app.puzzles.core.engine.game.Hint
import app.puzzles.core.engine.game.Reduction
import app.puzzles.games.sudoku.generators.v1.Grid
import app.puzzles.games.sudoku.generators.v1.SudokuGeneratorV1
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.JsonElement

/** Wrong digits are allowed (the UI marks [conflicts]); the game is won when the grid is full and conflict-free. */
object SudokuEngine : GameEngine<SudokuState, SudokuAction, SudokuConfig> {
    override val id = GameId("sudoku")
    override val generatorVersion = 1
    override val saveVersion = 1
    override val stateSerializer: KSerializer<SudokuState> = SudokuState.serializer()
    override val actionSerializer: KSerializer<SudokuAction> = SudokuAction.serializer()

    override fun newGame(config: SudokuConfig, seed: Long, isActive: () -> Boolean): SudokuState {
        val givens = SudokuGeneratorV1.generate(config.difficulty.level, seed, isActive)
        return SudokuState(config.difficulty, givens, givens, List(Grid.CELLS) { 0 })
    }

    override fun reduce(state: SudokuState, action: SudokuAction): Reduction<SudokuState> = when (action) {
        is SudokuAction.Set -> set(state, action.cell, action.digit)
        is SudokuAction.ToggleNote -> toggleNote(state, action.cell, action.digit)
    }

    private fun set(state: SudokuState, cell: Int, digit: Int): Reduction<SudokuState> {
        val error = setError(state, cell, digit)
        if (error != null) return rejected(state, error)

        val values = state.values.toMutableList().also { it[cell] = digit }
        val notes = state.notes.toMutableList().also { it[cell] = 0 }
        // A placed digit is no longer a candidate for its peers.
        if (digit != 0) for (peer in Grid.peers[cell]) notes[peer] = notes[peer] and Grid.bit(digit).inv()

        val next = state.copy(values = values, notes = notes)
        return Reduction(next, if (isSolved(next)) listOf(GameEvent.Moved, GameEvent.Won) else listOf(GameEvent.Moved))
    }

    private fun setError(state: SudokuState, cell: Int, digit: Int): String? = when {
        cell !in 0 until Grid.CELLS || digit !in 0..Grid.SIDE -> "sudoku_error_out_of_range"
        state.givens[cell] != 0 -> "sudoku_error_given"
        state.values[cell] == digit && (digit != 0 || state.notes[cell] == 0) -> "sudoku_error_no_change"
        else -> null
    }

    private fun toggleNote(state: SudokuState, cell: Int, digit: Int): Reduction<SudokuState> {
        val error = when {
            cell !in 0 until Grid.CELLS || digit !in 1..Grid.SIDE -> "sudoku_error_out_of_range"
            state.values[cell] != 0 -> "sudoku_error_filled"
            else -> null
        }
        if (error != null) return rejected(state, error)
        val notes = state.notes.toMutableList().also { it[cell] = it[cell] xor Grid.bit(digit) }
        return Reduction(state.copy(notes = notes), listOf(GameEvent.Moved))
    }

    private fun rejected(state: SudokuState, reason: String) = Reduction(state, listOf(GameEvent.Rejected(reason)))

    /** Filled cells that repeat a digit within their row, column or box. */
    fun conflicts(state: SudokuState): Set<Int> = (0 until Grid.CELLS).filterTo(mutableSetOf()) { cell ->
        val digit = state.values[cell]
        digit != 0 && Grid.peers[cell].any { state.values[it] == digit }
    }

    override fun isSolved(state: SudokuState) = state.values.none { it == 0 } && conflicts(state).isEmpty()

    override fun hint(state: SudokuState): Hint<SudokuAction>? = sudokuHint(state)

    override fun describe(state: SudokuState, focus: CellRef?): A11yModel = sudokuDescription(state, focus)

    override fun migrate(from: Int, json: JsonElement): JsonElement = error("no migrations from $from")
}
