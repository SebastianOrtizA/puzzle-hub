package app.puzzles.games.mines

import app.puzzles.core.engine.game.CellRef
import app.puzzles.core.engine.game.Hint
import app.puzzles.games.mines.generators.v1.Deducer
import app.puzzles.games.mines.generators.v1.Grid

/**
 * First a wrong flag, else a safe cell to reveal, else a mine to flag. Deductions use only what the
 * player can see (the numbers), so there is no hint when the position needs a guess.
 */
internal fun minesHint(state: MinesState): Hint<MinesAction>? {
    if (!state.isStarted || state.isLost || MinesEngine.isSolved(state)) return null
    val wrongFlag = state.flags.filter { it !in state.mines }.minOrNull()
    return if (wrongFlag == null) deducedHint(state) else state.hintFor(MinesAction.Flag(wrongFlag), wrongFlag, "mines_hint_wrong_flag")
}

private fun deducedHint(state: MinesState): Hint<MinesAction>? {
    val grid = Grid(state.width, state.height)
    val numbers = IntArray(state.cellCount) { cell ->
        if (cell in state.revealed) grid.neighbours[cell].count { it in state.mines } else Deducer.HIDDEN
    }
    val deducer = Deducer(grid, state.difficulty.mines)
    val knownMines = BooleanArray(state.cellCount)
    // A mine that is already flagged is not news: keep deducing past it until something is.
    var found = deducer.deduce(numbers, knownMines)
    while (found.safe.isEmpty() && found.mines.isNotEmpty() && state.flags.containsAll(found.mines)) {
        for (cell in found.mines) knownMines[cell] = true
        found = deducer.deduce(numbers, knownMines)
    }
    val safe = found.safe.firstOrNull()
    val mine = found.mines.firstOrNull { it !in state.flags }
    return when {
        safe != null -> state.hintFor(MinesAction.Reveal(safe), safe, "mines_hint_safe")
        mine != null -> state.hintFor(MinesAction.Flag(mine), mine, "mines_hint_mine")
        else -> null
    }
}

private fun MinesState.hintFor(action: MinesAction, cell: Int, reasonKey: String) =
    Hint(action, reasonKey, listOf(CellRef(cell / width, cell % width)))
