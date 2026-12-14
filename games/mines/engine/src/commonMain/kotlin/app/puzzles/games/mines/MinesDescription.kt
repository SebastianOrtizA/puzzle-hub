package app.puzzles.games.mines

import app.puzzles.core.engine.game.A11yModel
import app.puzzles.core.engine.game.A11yText
import app.puzzles.core.engine.game.CellRef
import app.puzzles.games.mines.generators.v1.Grid

internal fun minesDescription(state: MinesState, focus: CellRef?): A11yModel {
    val summary = when {
        state.isLost -> A11yText("mines_a11y_lost")
        MinesEngine.isSolved(state) -> A11yText("mines_a11y_won")
        else -> A11yText("mines_a11y_summary", listOf(state.height, state.width, state.minesLeft))
    }
    val focusText = focus
        ?.takeIf { it.row in 0 until state.height && it.col in 0 until state.width }
        ?.let { cellDescription(state, it) }
    return A11yModel(summary, focusText)
}

private fun cellDescription(state: MinesState, ref: CellRef): A11yText {
    val cell = ref.row * state.width + ref.col
    val position = listOf(ref.row + 1, ref.col + 1)
    if (cell in state.revealed) {
        val number = Grid(state.width, state.height).neighbours[cell].count { it in state.mines }
        return if (number == 0) {
            A11yText("mines_a11y_cell_empty", position)
        } else {
            A11yText("mines_a11y_cell_number", position + number)
        }
    }
    val flagged = cell in state.flags
    val key = when {
        state.isLost && cell == state.exploded -> "mines_a11y_cell_exploded"
        state.isLost && flagged && cell !in state.mines -> "mines_a11y_cell_wrong_flag"
        flagged -> "mines_a11y_cell_flagged"
        state.isLost && cell in state.mines -> "mines_a11y_cell_mine"
        else -> "mines_a11y_cell_hidden"
    }
    return A11yText(key, position)
}
