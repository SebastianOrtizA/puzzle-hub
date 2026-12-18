package app.puzzles.games.sudoku.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.rememberTextMeasurer
import app.puzzles.board.SudokuBoardModel
import app.puzzles.board.ZoomPanGrid
import app.puzzles.board.drawSudokuBoard
import app.puzzles.core.engine.game.CellRef
import app.puzzles.design.LocalPuzzleColors
import app.puzzles.games.sudoku.SudokuEngine
import app.puzzles.games.sudoku.SudokuState

private const val SIDE = 9
private const val TEXT_CACHE = 64

/** Sudoku board: a pure function of its arguments to drawing, plus one TalkBack node per cell. */
@Composable
fun SudokuBoardView(
    state: SudokuState,
    selected: Int?,
    hint: Set<Int>,
    onTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
    hintTarget: Int? = null,
) {
    val colors = LocalPuzzleColors.current
    val text = rememberTextMeasurer(TEXT_CACHE)
    val model = SudokuBoardModel(state.givens, state.values, state.notes, SudokuEngine.conflicts(state), selected, hint)
    val description = SudokuEngine.describe(state).summary.resolve()
    val hinted = stringResource(R.string.sudoku_a11y_hinted)
    val target = stringResource(R.string.sudoku_a11y_hint_target)
    BoxWithConstraints(modifier.fillMaxWidth()) {
        ZoomPanGrid(
            cols = SIDE,
            rows = SIDE,
            cellPx = constraints.maxWidth.toFloat() / SIDE,
            description = description,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            maxZoom = 1f,
            onTap = onTap,
            cellSemantics = { i ->
                val label = SudokuEngine.describe(state, CellRef(i / SIDE, i % SIDE)).focus?.resolve().orEmpty()
                Box(
                    Modifier.fillMaxSize().semantics {
                        contentDescription = label
                        role = Role.Button
                        this.selected = i == selected
                        if (i in hint) stateDescription = if (i == hintTarget) target else hinted
                        onClick { onTap(i); true }
                    },
                )
            },
            draw = { drawSudokuBoard(model, colors, text) },
        )
    }
}
