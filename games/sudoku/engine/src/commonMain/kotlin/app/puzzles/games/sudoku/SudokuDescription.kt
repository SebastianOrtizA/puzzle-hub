package app.puzzles.games.sudoku

import app.puzzles.core.engine.game.A11yModel
import app.puzzles.core.engine.game.A11yText
import app.puzzles.core.engine.game.CellRef
import app.puzzles.games.sudoku.generators.v1.Grid

/** Cell args are row and column (from 1), then the digit, or the noted digits. */
internal fun sudokuDescription(state: SudokuState, focus: CellRef?): A11yModel {
    val filled = state.values.count { it != 0 }
    val summary = if (SudokuEngine.isSolved(state)) {
        A11yText("sudoku_a11y_solved")
    } else {
        A11yText("sudoku_a11y_summary", listOf(filled, Grid.CELLS, SudokuEngine.conflicts(state).size))
    }
    val onBoard = focus?.takeIf { it.row in 0 until Grid.SIDE && it.col in 0 until Grid.SIDE }
    return A11yModel(summary, onBoard?.let { describeCell(state, it) })
}

private fun describeCell(state: SudokuState, at: CellRef): A11yText {
    val cell = at.row * Grid.SIDE + at.col
    val position = listOf(at.row + 1, at.col + 1)
    val value = state.values[cell]
    return when {
        state.givens[cell] != 0 -> A11yText("sudoku_a11y_cell_given", position + value)
        value != 0 && cell in SudokuEngine.conflicts(state) -> A11yText("sudoku_a11y_cell_conflict", position + value)
        value != 0 -> A11yText("sudoku_a11y_cell_filled", position + value)
        state.notes[cell] != 0 -> A11yText("sudoku_a11y_cell_notes", position + Grid.digits(state.notes[cell]))
        else -> A11yText("sudoku_a11y_cell_empty", position)
    }
}
