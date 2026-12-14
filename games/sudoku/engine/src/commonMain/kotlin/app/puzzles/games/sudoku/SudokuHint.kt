package app.puzzles.games.sudoku

import app.puzzles.core.engine.game.CellRef
import app.puzzles.core.engine.game.Hint
import app.puzzles.games.sudoku.generators.v1.Candidates
import app.puzzles.games.sudoku.generators.v1.Grid
import app.puzzles.games.sudoku.generators.v1.Level
import app.puzzles.games.sudoku.generators.v1.LogicSolver
import app.puzzles.games.sudoku.generators.v1.Step

/**
 * First, point at a wrong digit if there is one. Otherwise the next digit that logic can place,
 * named after the hardest technique needed to reach it. The action is the fill; the highlighted
 * cells are that technique's pattern followed by the target cell. Pencil marks are ignored.
 */
internal fun sudokuHint(state: SudokuState): Hint<SudokuAction>? = wrongDigitHint(state) ?: nextDigitHint(state)

private fun wrongDigitHint(state: SudokuState): Hint<SudokuAction>? {
    val solution = Candidates(state.givens).also { LogicSolver.solve(it, Level.EXPERT) }.values
    val wrong = (0 until Grid.CELLS).firstOrNull { state.values[it] != 0 && state.values[it] != solution[it] }
    return wrong?.let { Hint(SudokuAction.Set(it, 0), "sudoku_hint_wrong", listOf(cellRef(it))) }
}

private fun nextDigitHint(state: SudokuState): Hint<SudokuAction>? {
    val grid = Candidates(state.values)
    val steps = generateSequence { if (grid.empty > 0) LogicSolver.step(grid, Level.EXPERT) else null }
    var hardest: Step? = null
    for (step in steps) {
        val best = hardest?.takeIf { it.technique >= step.technique } ?: step
        hardest = best
        val target = step.cell ?: continue
        return Hint(
            SudokuAction.Set(target, step.digit),
            "sudoku_hint_" + best.technique.name.lowercase(),
            (best.pattern - target + target).map(::cellRef),
        )
    }
    return null
}

internal fun cellRef(cell: Int) = CellRef(cell / Grid.SIDE, cell % Grid.SIDE)
