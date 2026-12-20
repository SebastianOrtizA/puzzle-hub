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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import app.puzzles.board.PanZoom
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

/** A clue slot is narrower than a cell: a number needs less room than a cell does. */
private const val ROW_SLOT = 0.75f
private const val COL_SLOT = 0.7f
private const val SMALL_BOARD = 5
private const val MEDIUM_BOARD = 10
private const val MEDIUM_ZOOM = 2f
private const val LARGE_ZOOM = 3f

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
    // Where the grid is panned and zoomed to; the clue strips read it while drawing so that they follow the grid.
    val transform = remember { mutableStateOf(PanZoom(0f, 0f, 0f)) }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        // The clue strips are narrower than a grid cell (each number has a slot of its own size), which leaves the cells more room.
        val cellPx = constraints.maxWidth.toFloat() / (n + rowDepth * ROW_SLOT)
        val rowSlotPx = cellPx * ROW_SLOT
        val colSlotPx = cellPx * COL_SLOT
        val density = LocalDensity.current
        val cell = with(density) { cellPx.toDp() }
        val rowStrip = with(density) { (rowSlotPx * rowDepth).toDp() }
        val colStrip = with(density) { (colSlotPx * colDepth).toDp() }
        Column {
            Row {
                Box(Modifier.size(rowStrip, colStrip))
                Canvas(Modifier.size(cell * n, colStrip).clipToBounds().semantics { contentDescription = colsText }) {
                    drawClues(state, colsAxis = true, depth = colDepth, cellPx, colSlotPx, transform.value, colors, text)
                }
            }
            Row {
                Canvas(Modifier.size(rowStrip, cell * n).clipToBounds().semantics { contentDescription = rowsText }) {
                    drawClues(state, colsAxis = false, depth = rowDepth, cellPx, rowSlotPx, transform.value, colors, text)
                }
                ZoomPanGrid(
                    cols = n,
                    rows = n,
                    cellPx = cellPx,
                    description = description,
                    modifier = Modifier.size(cell * n),
                    maxZoom = maxZoomFor(n),
                    transform = transform,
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
                    draw = { drawPixelBoard(state, hint, colors, transform.value.scale.coerceAtLeast(1f)) },
                )
            }
        }
    }
}

/** How far a board of [n] lines can be zoomed: the bigger it is, the smaller its cells, so the more it may grow. */
private fun maxZoomFor(n: Int): Float = when {
    n <= SMALL_BOARD -> 1f
    n <= MEDIUM_BOARD -> MEDIUM_ZOOM
    else -> LARGE_ZOOM
}

/**
 * Clues sit against the grid: columns read top to bottom ending at the grid, rows left to right ending at it. A finished line is dimmed.
 * Along the strip the lines follow the grid's [transform] (the numbers keep their size); across it each number has a slot of [slotPx].
 */
private fun DrawScope.drawClues(
    state: PixelState,
    colsAxis: Boolean,
    depth: Int,
    cellPx: Float,
    slotPx: Float,
    transform: PanZoom,
    colors: PuzzleColors,
    text: TextMeasurer,
) {
    val n = state.size
    // Until the grid has been measured it has no transform: show the clues unzoomed.
    val t = if (transform.scale > 0f) transform else PanZoom(1f, 0f, 0f)
    val pitch = cellPx * t.scale
    val origin = if (colsAxis) t.offX else t.offY
    val extent = if (colsAxis) size.width else size.height
    val clues = if (colsAxis) state.colClues else state.rowClues
    for (line in 0 until n) {
        val along = origin + (line + 0.5f) * pitch
        if (along < -pitch || along > extent + pitch) continue
        val done = if (colsAxis) PixelEngine.colDone(state, line) else PixelEngine.rowDone(state, line)
        val numbers = clues[line].ifEmpty { listOf(0) }
        val style = TextStyle(
            fontFamily = PuzzleFontFamily,
            color = if (done) colors.onSurfaceVariant.copy(alpha = 0.55f) else colors.onSurface,
            fontSize = (cellPx * CLUE_SIZE).toSp(),
            fontWeight = if (done) FontWeight.Normal else FontWeight.Bold,
        )
        for ((k, value) in numbers.withIndex()) {
            val layout = text.measure(value.toString(), style)
            // Slot 0 is the one next to the grid for the last number.
            val slot = depth - numbers.size + k
            val across = (slot + 0.5f) * slotPx
            val centre = if (colsAxis) Offset(along, across) else Offset(across, along)
            drawText(layout, topLeft = centre - Offset(layout.size.width / 2f, layout.size.height / 2f))
        }
        if (done) {
            // Not colour alone: a line through the finished clue.
            val from = (depth - numbers.size) * slotPx
            val to = depth * slotPx
            if (colsAxis) drawLine(style.color, Offset(along, from), Offset(along, to), 1.dp.toPx()) else drawLine(style.color, Offset(from, along), Offset(to, along), 1.dp.toPx())
        }
    }
}

private fun DrawScope.drawPixelBoard(state: PixelState, hint: Set<Int>, colors: PuzzleColors, zoom: Float) {
    val n = state.size
    val cell = size.width / n
    drawRect(colors.boardBg)
    for (i in 0 until n * n) {
        val topLeft = Offset(i % n * cell, i / n * cell)
        when (state.values[i]) {
            PixelState.FILLED -> drawRect(colors.cellUser, topLeft + Offset(cell * INK_INSET, cell * INK_INSET), Size(cell * (1 - 2 * INK_INSET), cell * (1 - 2 * INK_INSET)))
            PixelState.CROSSED -> cross(topLeft, cell, colors.onSurfaceVariant, 1.5.dp.toPx() / zoom)
        }
    }
    for (i in 0..n) {
        val major = i == 0 || i == n || i % MAJOR_EVERY == 0
        // The board is scaled up by the zoom, and so are its lines: draw them thinner by as much to keep their width on screen.
        val width = (if (major) 2.dp.toPx() else 1.dp.toPx()) / zoom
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

private fun DrawScope.cross(topLeft: Offset, cell: Float, color: Color, stroke: Float) {
    val a = cell * CROSS_INSET
    val b = cell - a
    drawLine(color, topLeft + Offset(a, a), topLeft + Offset(b, b), stroke)
    drawLine(color, topLeft + Offset(a, b), topLeft + Offset(b, a), stroke)
}
