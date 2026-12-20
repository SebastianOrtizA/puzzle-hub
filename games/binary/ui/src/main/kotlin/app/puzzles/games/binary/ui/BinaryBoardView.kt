package app.puzzles.games.binary.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import app.puzzles.board.ZoomPanGrid
import app.puzzles.board.drawHintRing
import app.puzzles.core.engine.game.CellRef
import app.puzzles.design.LocalPuzzleColors
import app.puzzles.design.PuzzleColors
import app.puzzles.design.PuzzleFontFamily
import app.puzzles.games.binary.BinaryEngine
import app.puzzles.games.binary.BinaryState

private const val TEXT_CACHE = 16
private const val DIGIT_SIZE = 0.6f

/** Binary board: a pure function of its arguments to drawing, plus one TalkBack node per cell. */
@Composable
fun BinaryBoardView(
    state: BinaryState,
    hint: Set<Int>,
    onTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
    hintTarget: Int? = null,
) {
    val colors = LocalPuzzleColors.current
    val text = rememberTextMeasurer(TEXT_CACHE)
    val n = state.size
    val conflicts = BinaryEngine.conflicts(state)
    val description = BinaryEngine.describe(state).summary.resolve()
    val hinted = stringResource(R.string.binary_a11y_hinted)
    val target = stringResource(R.string.binary_a11y_hint_target)
    BoxWithConstraints(modifier.fillMaxWidth()) {
        ZoomPanGrid(
            cols = n,
            rows = n,
            cellPx = constraints.maxWidth.toFloat() / n,
            description = description,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            maxZoom = 1f,
            onTap = onTap,
            cellSemantics = { i ->
                val label = BinaryEngine.describe(state, CellRef(i / n, i % n)).focus?.resolve().orEmpty()
                Box(
                    Modifier.fillMaxSize().semantics {
                        contentDescription = label
                        role = Role.Button
                        if (i in hint) stateDescription = if (i == hintTarget) target else hinted
                        if (state.givens[i] == 0) onClick { onTap(i); true }
                    },
                )
            },
            draw = { drawBinaryBoard(state, conflicts, hint, colors, text) },
        )
    }
}

/** Givens sit on a tinted cell and in bold; a rule-breaking entry is red and underlined (not colour alone). */
private fun DrawScope.drawBinaryBoard(state: BinaryState, conflicts: Set<Int>, hint: Set<Int>, colors: PuzzleColors, text: TextMeasurer) {
    val n = state.size
    val cell = size.width / n
    drawRect(colors.boardBg)
    for (i in 0 until n * n) {
        val topLeft = Offset(i % n * cell, i / n * cell)
        val given = state.givens[i] != 0
        if (given) drawRect(colors.cellPeer, topLeft, Size(cell, cell))
        val value = state.values[i]
        if (value == 0) continue
        val wrong = i in conflicts
        val style = TextStyle(
            fontFamily = PuzzleFontFamily,
            color = if (wrong) colors.stateError else if (given) colors.cellGiven else colors.cellUser,
            fontSize = (cell * DIGIT_SIZE).toSp(),
            fontWeight = if (given) FontWeight.Bold else FontWeight.Normal,
        )
        val layout = text.measure((value - 1).toString(), style)
        val centre = topLeft + Offset(cell / 2, cell / 2)
        drawText(layout, topLeft = centre - Offset(layout.size.width / 2f, layout.size.height / 2f))
        if (wrong) drawLine(style.color, topLeft + Offset(cell * 0.25f, cell * 0.86f), topLeft + Offset(cell * 0.75f, cell * 0.86f), 2.dp.toPx())
    }
    for (i in 0..n) {
        val width = if (i == 0 || i == n) 2.dp.toPx() else 1.dp.toPx()
        val color = if (i == 0 || i == n) colors.boardLineMajor else colors.boardLineMinor
        val at = (i * cell).coerceIn(width / 2, size.width - width / 2)
        drawLine(color, Offset(at, 0f), Offset(at, size.height), width)
        drawLine(color, Offset(0f, at), Offset(size.width, at), width)
    }
    for (i in hint) {
        val inset = 1.dp.toPx()
        drawHintRing(Offset(i % n * cell + inset, i / n * cell + inset), Size(cell - inset * 2, cell - inset * 2), colors)
    }
}
