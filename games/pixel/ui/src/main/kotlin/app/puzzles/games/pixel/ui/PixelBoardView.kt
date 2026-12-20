package app.puzzles.games.pixel.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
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
import app.puzzles.games.pixel.PixelEngine
import app.puzzles.games.pixel.PixelState

private const val TEXT_CACHE = 64
private const val CLUE_SIZE = 0.55f
private const val INK_INSET = 0.1f
private const val CROSS_INSET = 0.3f
private const val MAJOR_EVERY = 5

/** Pixel Logic board: clues above and left of the grid, drawn as pure functions of the state, plus one TalkBack node per cell. */
@Composable
fun PixelBoardView(
    state: PixelState,
    hint: Set<Int>,
    onTap: (Int) -> Unit,
    onLongPress: (Int) -> Unit,
    onDragStart: (Int) -> Unit,
    onDragCell: (Int) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPuzzleColors.current
    val text = rememberTextMeasurer(TEXT_CACHE)
    val n = state.size
    val rowDepth = state.rowClues.maxOf { it.size }.coerceAtLeast(1)
    val colDepth = state.colClues.maxOf { it.size }.coerceAtLeast(1)
    val description = PixelEngine.describe(state).summary.resolve()
    val hinted = stringResource(R.string.pixel_a11y_hinted)
    val rowsText = stringResource(R.string.pixel_a11y_row_clues, state.rowClues.joinToString("; ") { it.joinToString(" ").ifEmpty { "0" } })
    val colsText = stringResource(R.string.pixel_a11y_col_clues, state.colClues.joinToString("; ") { it.joinToString(" ").ifEmpty { "0" } })
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val cellPx = constraints.maxWidth.toFloat() / (n + rowDepth)
        val density = LocalDensity.current
        val cell = with(density) { cellPx.toDp() }
        Column {
            Row {
                Box(Modifier.size(cell * rowDepth, cell * colDepth))
                Canvas(Modifier.size(cell * n, cell * colDepth).semantics { contentDescription = colsText }) {
                    drawClues(state, colsAxis = true, depth = colDepth, colors, text)
                }
            }
            Row {
                Canvas(Modifier.size(cell * rowDepth, cell * n).semantics { contentDescription = rowsText }) {
                    drawClues(state, colsAxis = false, depth = rowDepth, colors, text)
                }
                ZoomPanGrid(
                    cols = n,
                    rows = n,
                    cellPx = cellPx,
                    description = description,
                    modifier = Modifier.size(cell * n),
                    maxZoom = 1f,
                    onTap = onTap,
                    onLongPress = onLongPress,
                    onDragStart = onDragStart,
                    onDragCell = onDragCell,
                    onDragEnd = onDragEnd,
                    cellSemantics = { i ->
                        val label = PixelEngine.describe(state, CellRef(i / n, i % n)).focus?.resolve().orEmpty()
                        Box(
                            Modifier.fillMaxSize().semantics {
                                contentDescription = label
                                role = Role.Button
                                if (i in hint) stateDescription = hinted
                                onClick { onTap(i); true }
                                onLongClick { onLongPress(i); true }
                            },
                        )
                    },
                    draw = { drawPixelBoard(state, hint, colors) },
                )
            }
        }
    }
}

/** Clues sit against the grid: columns read top to bottom ending at the grid, rows left to right ending at it. A finished line is dimmed. */
private fun DrawScope.drawClues(state: PixelState, colsAxis: Boolean, depth: Int, colors: PuzzleColors, text: TextMeasurer) {
    val n = state.size
    val cell = if (colsAxis) size.width / n else size.height / n
    val clues = if (colsAxis) state.colClues else state.rowClues
    for (line in 0 until n) {
        val done = if (colsAxis) PixelEngine.colDone(state, line) else PixelEngine.rowDone(state, line)
        val numbers = clues[line].ifEmpty { listOf(0) }
        val style = TextStyle(
            fontFamily = PuzzleFontFamily,
            color = if (done) colors.onSurfaceVariant.copy(alpha = 0.55f) else colors.onSurface,
            fontSize = (cell * CLUE_SIZE).toSp(),
            fontWeight = if (done) FontWeight.Normal else FontWeight.Bold,
        )
        for ((k, value) in numbers.withIndex()) {
            val layout = text.measure(value.toString(), style)
            // Slot 0 is the one next to the grid for the last number.
            val slot = depth - numbers.size + k
            val centre = if (colsAxis) Offset((line + 0.5f) * cell, (slot + 0.5f) * cell) else Offset((slot + 0.5f) * cell, (line + 0.5f) * cell)
            drawText(layout, topLeft = centre - Offset(layout.size.width / 2f, layout.size.height / 2f))
        }
        if (done) {
            // Not colour alone: a line through the finished clue.
            val a = if (colsAxis) Offset((line + 0.5f) * cell, (depth - numbers.size) * cell) else Offset((depth - numbers.size) * cell, (line + 0.5f) * cell)
            val b = if (colsAxis) Offset(a.x, depth * cell) else Offset(depth * cell, a.y)
            drawLine(style.color, a, b, 1.dp.toPx())
        }
    }
}

private fun DrawScope.drawPixelBoard(state: PixelState, hint: Set<Int>, colors: PuzzleColors) {
    val n = state.size
    val cell = size.width / n
    drawRect(colors.boardBg)
    for (i in 0 until n * n) {
        val topLeft = Offset(i % n * cell, i / n * cell)
        when (state.values[i]) {
            PixelState.FILLED -> drawRect(colors.cellUser, topLeft + Offset(cell * INK_INSET, cell * INK_INSET), Size(cell * (1 - 2 * INK_INSET), cell * (1 - 2 * INK_INSET)))
            PixelState.CROSSED -> cross(topLeft, cell, colors.onSurfaceVariant)
        }
    }
    for (i in 0..n) {
        val major = i == 0 || i == n || i % MAJOR_EVERY == 0
        val width = if (major) 2.dp.toPx() else 1.dp.toPx()
        val color = if (major) colors.boardLineMajor else colors.boardLineMinor
        val at = (i * cell).coerceIn(width / 2, size.width - width / 2)
        drawLine(color, Offset(at, 0f), Offset(at, size.height), width)
        drawLine(color, Offset(0f, at), Offset(size.width, at), width)
    }
    for (i in hint) {
        val inset = 1.dp.toPx()
        drawHintRing(Offset(i % n * cell + inset, i / n * cell + inset), Size(cell - inset * 2, cell - inset * 2), colors)
    }
}

private fun DrawScope.cross(topLeft: Offset, cell: Float, color: Color) {
    val a = cell * CROSS_INSET
    val b = cell - a
    val stroke = Stroke(1.5.dp.toPx()).width
    drawLine(color, topLeft + Offset(a, a), topLeft + Offset(b, b), stroke)
    drawLine(color, topLeft + Offset(a, b), topLeft + Offset(b, a), stroke)
}
