package app.puzzles.board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize

/** Converts a cell size in dp to pixels for the current density; pass the result to [ZoomPanGrid]. */
@Composable
fun rememberCellPx(cellSize: Dp): Float = with(LocalDensity.current) { cellSize.toPx() }

/**
 * A [cols] x [rows] board drawn on one Canvas with pinch-zoom, pan, tap and long-press.
 *
 * The transform is read only inside `graphicsLayer {}`, so pinch/pan never recomposes. The board starts
 * fitted to the viewport width and can zoom up to [maxZoom] times that.
 * A [startScale] above the fitted zoom (1 = [cellPx] per cell) opens the board zoomed in. [draw] paints the cells in board
 * space (cell `i` at `col * cellPx, row * cellPx`); [cellSemantics] emits one TalkBack node per cell
 * (see [CellSemanticsLayer] callers) laid out in row-major order over the canvas.
 */
@Composable
fun ZoomPanGrid(
    cols: Int,
    rows: Int,
    cellPx: Float,
    description: String,
    modifier: Modifier = Modifier,
    maxZoom: Float = 4f,
    startScale: Float = 0f,
    onTap: (Int) -> Unit = {},
    onLongPress: (Int) -> Unit = {},
    cellSemantics: @Composable (index: Int) -> Unit = {},
    draw: DrawScope.() -> Unit,
) {
    val boardW = (cols * cellPx).toInt()
    val boardH = (rows * cellPx).toInt()
    var pz by remember { mutableStateOf(PanZoom(0f, 0f, 0f)) }
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnLongPress by rememberUpdatedState(onLongPress)

    fun PanZoom.fit() = clamped(boardW.toFloat(), boardH.toFloat(), viewport.width.toFloat(), viewport.height.toFloat())

    Box(
        modifier
            .clipToBounds()
            .onSizeChanged {
                viewport = it
                pz = if (pz.scale == 0f) PanZoom(maxOf(it.width / boardW.toFloat(), startScale), 0f, 0f).fit() else pz.fit()
            }
            .pointerInput(Unit) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    // Read here, not captured: the viewport is unknown when this handler is first created.
                    val fitScale = PanZoom.fitScale(boardW.toFloat(), viewport.width.toFloat())
                    pz = pz.transformed(centroid, pan, zoom, fitScale, maxZoom * fitScale).fit()
                }
            }
            .pointerInput(cols, rows, cellPx) {
                detectTapGestures(
                    onTap = { p -> pz.hitCell(p, cellPx, cols, rows)?.let(currentOnTap) },
                    onLongPress = { p -> pz.hitCell(p, cellPx, cols, rows)?.let(currentOnLongPress) },
                )
            }
            .semantics { contentDescription = description; isTraversalGroup = true },
    ) {
        Box(
            Modifier
                .layout { m, c ->
                    val p = m.measure(Constraints.fixed(boardW, boardH))
                    layout(c.maxWidth, c.maxHeight) { p.place(0, 0) }
                }
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0f, 0f)
                    val t = pz
                    scaleX = t.scale
                    scaleY = t.scale
                    translationX = t.offX
                    translationY = t.offY
                },
        ) {
            Canvas(Modifier.fillMaxSize()) { draw() }
            CellSemanticsLayer(cols, rows, cellPx.toInt(), cellSemantics)
        }
    }
}

/**
 * One semantics node per cell in row-major order. Nodes draw nothing; they exist so TalkBack can focus each
 * cell, read it, and offer custom actions. Each cell's composable should read only its own state so a change
 * recomposes just that node.
 */
@Composable
private fun CellSemanticsLayer(cols: Int, rows: Int, cell: Int, cellContent: @Composable (Int) -> Unit) {
    Layout(
        content = { repeat(cols * rows) { cellContent(it) } },
        modifier = Modifier.fillMaxSize().semantics { isTraversalGroup = true },
    ) { measurables, _ ->
        val placeables = measurables.map { it.measure(Constraints.fixed(cell, cell)) }
        layout(cell * cols, cell * rows) {
            placeables.forEachIndexed { i, p -> p.place(i % cols * cell, i / cols * cell) }
        }
    }
}
