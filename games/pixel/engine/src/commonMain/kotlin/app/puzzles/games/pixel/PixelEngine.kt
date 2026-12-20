@file:Suppress("ReturnCount")

package app.puzzles.games.pixel

import app.puzzles.core.engine.game.A11yModel
import app.puzzles.core.engine.game.A11yText
import app.puzzles.core.engine.game.CellRef
import app.puzzles.core.engine.game.GameEngine
import app.puzzles.core.engine.game.GameEvent
import app.puzzles.core.engine.game.GameId
import app.puzzles.core.engine.game.Hint
import app.puzzles.core.engine.game.Reduction
import app.puzzles.games.pixel.generators.v1.Cell
import app.puzzles.games.pixel.generators.v1.Lines
import app.puzzles.games.pixel.generators.v1.PixelGeneratorV1
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.JsonElement

/** Mistakes are not flagged; the game is won when every row and column shows exactly its clue. */
object PixelEngine : GameEngine<PixelState, PixelAction, PixelConfig> {
    const val WRONG = "pixel_hint_wrong"
    const val ROW = "pixel_hint_row"
    const val COL = "pixel_hint_col"
    const val DEDUCE = "pixel_hint_deduce"

    override val id = GameId("pixel")
    override val generatorVersion = 1
    override val saveVersion = 1
    override val stateSerializer: KSerializer<PixelState> = PixelState.serializer()
    override val actionSerializer: KSerializer<PixelAction> = PixelAction.serializer()

    override fun newGame(config: PixelConfig, seed: Long, isActive: () -> Boolean): PixelState {
        val n = config.difficulty.size
        val image = PixelGeneratorV1.generate(config.difficulty.level, seed)
        val (rows, cols) = PixelGeneratorV1.clues(n, image)
        return PixelState(config.difficulty, rows, cols, List(n * n) { PixelState.EMPTY })
    }

    override fun reduce(state: PixelState, action: PixelAction): Reduction<PixelState> = when (action) {
        is PixelAction.Set -> paint(state, listOf(action.cell), action.value)
        is PixelAction.Paint -> paint(state, action.cells, action.value)
    }

    private fun paint(state: PixelState, cells: List<Int>, value: Int): Reduction<PixelState> {
        if (value !in 0..2 || cells.any { it !in state.values.indices }) {
            return Reduction(state, listOf(GameEvent.Rejected("pixel_error_out_of_range")))
        }
        val values = state.values.toMutableList()
        for (cell in cells) values[cell] = value
        if (values == state.values) return Reduction(state, listOf(GameEvent.Rejected("pixel_error_no_change")))
        val next = state.copy(values = values)
        return Reduction(next, if (isSolved(next)) listOf(GameEvent.Moved, GameEvent.Won) else listOf(GameEvent.Moved))
    }

    /** What the filled cells of row (axis 0) or column (axis 1) [index] read as. */
    private fun shown(state: PixelState, axis: Int, index: Int): List<Int> {
        val n = state.size
        return Lines.clue(IntArray(n) { if (state.values[Lines.at(n, axis, index, it)] == PixelState.FILLED) Cell.FILLED else Cell.EMPTY })
    }

    /** The row [row] shows exactly its clue (the UI greys the clue out). */
    fun rowDone(state: PixelState, row: Int) = shown(state, 0, row) == state.rowClues[row]

    fun colDone(state: PixelState, col: Int) = shown(state, 1, col) == state.colClues[col]

    override fun isSolved(state: PixelState) = (0 until state.size).all { rowDone(state, it) && colDone(state, it) }

    /** First a wrong mark, then a cell one line forces from the player's marks, then the next undecided cell. */
    override fun hint(state: PixelState): Hint<PixelAction>? {
        val n = state.size
        val solution = Lines.solution(n, state.rowClues, state.colClues) ?: return null
        val wrong = state.values.indices.firstOrNull { cell ->
            val v = state.values[cell]
            (v == PixelState.FILLED && solution[cell] != Cell.FILLED) || (v == PixelState.CROSSED && solution[cell] == Cell.FILLED)
        }
        if (wrong != null) return Hint(PixelAction.Set(wrong, PixelState.EMPTY), WRONG, listOf(ref(wrong, n)))
        val marks = IntArray(n * n) {
            when (state.values[it]) {
                PixelState.FILLED -> Cell.FILLED
                PixelState.CROSSED -> Cell.EMPTY
                else -> Cell.UNKNOWN
            }
        }
        Lines.firstStep(n, state.rowClues, state.colClues, marks)?.let { step ->
            val value = if (step.code == Cell.FILLED) PixelState.FILLED else PixelState.CROSSED
            return Hint(PixelAction.Set(step.cell, value), if (step.inRow) ROW else COL, listOf(ref(step.cell, n)))
        }
        val empty = state.values.indices.firstOrNull { state.values[it] == PixelState.EMPTY } ?: return null
        val value = if (solution[empty] == Cell.FILLED) PixelState.FILLED else PixelState.CROSSED
        return Hint(PixelAction.Set(empty, value), DEDUCE, listOf(ref(empty, n)))
    }

    private fun ref(cell: Int, n: Int) = CellRef(cell / n, cell % n)

    override fun describe(state: PixelState, focus: CellRef?): A11yModel {
        val n = state.size
        val summary = if (isSolved(state)) {
            A11yText("pixel_a11y_solved", listOf(n, n))
        } else {
            A11yText("pixel_a11y_summary", listOf(n, n, state.values.count { it == PixelState.FILLED }))
        }
        val text = focus?.takeIf { it.row in 0 until n && it.col in 0 until n }?.let {
            val key = when (state.values[it.row * n + it.col]) {
                PixelState.FILLED -> "pixel_a11y_cell_filled"
                PixelState.CROSSED -> "pixel_a11y_cell_crossed"
                else -> "pixel_a11y_cell_empty"
            }
            A11yText(key, listOf(it.row + 1, it.col + 1))
        }
        return A11yModel(summary, text)
    }

    override fun migrate(from: Int, json: JsonElement): JsonElement = error("no migrations from $from")
}
