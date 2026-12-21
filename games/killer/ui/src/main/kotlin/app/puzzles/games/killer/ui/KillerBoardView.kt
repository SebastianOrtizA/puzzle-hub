package app.puzzles.games.killer.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import app.puzzles.board.SudokuBoardModel
import app.puzzles.board.ZoomPanGrid
import app.puzzles.board.drawSudokuBoard
import app.puzzles.core.engine.game.CellRef
import app.puzzles.design.LocalPuzzleColors
import app.puzzles.design.PuzzleColors
import app.puzzles.design.PuzzleFontFamily
import app.puzzles.games.killer.KillerEngine
import app.puzzles.games.killer.KillerState

private const val SIDE = 9
private const val TEXT_CACHE = 64
private const val SUM_SIZE = 0.24f

/** The cell that carries the sum of each cage: its first in reading order. Cages of one cell are givens and carry none. */
internal fun sumCells(state: KillerState): Map<Int, Int> {
    val cages = KillerEngine.cells(state)
    return cages.withIndex().filter { it.value.size > 1 }.associate { (g, cells) -> cells.min() to state.sums[g] }
}

/** Killer board: a pure function of its arguments to drawing (a Sudoku board plus dashed cage outlines and sums), with one TalkBack node per cell. */
@Composable
fun KillerBoardView(
    state: KillerState,
    selected: Int?,
    hint: Set<Int>,
    onTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
    hintTarget: Int? = null,
) {
    val colors = LocalPuzzleColors.current
    val text = rememberTextMeasurer(TEXT_CACHE)
    val sums = sumCells(state)
    val model = SudokuBoardModel(state.givens, state.values, state.notes, KillerEngine.conflicts(state), selected, hint, sums.keys)
    val description = KillerEngine.describe(state).summary.resolve()
    val hinted = stringResource(R.string.killer_a11y_hinted)
    val target = stringResource(R.string.killer_a11y_hint_target)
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
                val label = KillerEngine.describe(state, CellRef(i / SIDE, i % SIDE)).focus?.resolve().orEmpty()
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
            draw = {
                drawSudokuBoard(model, colors, text)
                drawCages(state, sums, colors, text)
            },
        )
    }
}

/** Dashed outline just inside each cage (a pattern, not a colour) and its sum in the first cell. */
private fun DrawScope.drawCages(state: KillerState, sums: Map<Int, Int>, colors: PuzzleColors, text: TextMeasurer) {
    val cell = size.width / SIDE
    val inset = 3.dp.toPx()
    val width = 1.25.dp.toPx()
    val dash = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx()))
    val size = IntArray(state.sums.size).also { for (g in state.cages) it[g]++ }
    fun same(a: Int, b: Int) = state.cages[a] == state.cages[b]
    for (i in 0 until SIDE * SIDE) {
        if (size[state.cages[i]] == 1) continue
        val row = i / SIDE
        val col = i % SIDE
        val x = col * cell
        val y = row * cell
        val left = col > 0 && same(i, i - 1)
        val right = col < SIDE - 1 && same(i, i + 1)
        val up = row > 0 && same(i, i - SIDE)
        val down = row < SIDE - 1 && same(i, i + SIDE)
        val x0 = x + if (left) 0f else inset
        val x1 = x + cell - if (right) 0f else inset
        val y0 = y + if (up) 0f else inset
        val y1 = y + cell - if (down) 0f else inset
        if (!up) drawLine(colors.onSurfaceVariant, Offset(x0, y + inset), Offset(x1, y + inset), width, pathEffect = dash)
        if (!down) drawLine(colors.onSurfaceVariant, Offset(x0, y + cell - inset), Offset(x1, y + cell - inset), width, pathEffect = dash)
        if (!left) drawLine(colors.onSurfaceVariant, Offset(x + inset, y0), Offset(x + inset, y1), width, pathEffect = dash)
        if (!right) drawLine(colors.onSurfaceVariant, Offset(x + cell - inset, y0), Offset(x + cell - inset, y1), width, pathEffect = dash)
    }
    val style = TextStyle(fontFamily = PuzzleFontFamily, color = colors.onSurfaceVariant, fontSize = (cell * SUM_SIZE).toSp())
    for ((i, sum) in sums) {
        drawText(text.measure(sum.toString(), style), topLeft = Offset(i % SIDE * cell + inset + 1.dp.toPx(), i / SIDE * cell + inset))
    }
}
