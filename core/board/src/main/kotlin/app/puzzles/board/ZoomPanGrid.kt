package app.puzzles.board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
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
import kotlin.math.abs
import kotlin.math.roundToInt

/** Converts a cell size in dp to pixels for the current density; pass the result to [ZoomPanGrid]. */
@Composable
fun rememberCellPx(cellSize: Dp): Float = with(LocalDensity.current) { cellSize.toPx() }

/**
 * A [cols] x [rows] board drawn on one Canvas with pinch-zoom, pan, tap and long-press, and (when [onDragCell] is set) one-finger painting across cells,
 * in which case pan and zoom need two fingers.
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
    /** The current pan/zoom. Pass your own to draw something that follows the board (read it only while drawing, so a pinch does not recompose). */
    transform: MutableState<PanZoom> = remember { mutableStateOf(PanZoom(0f, 0f, 0f)) },
    onTap: (Int) -> Unit = {},
    onLongPress: (Int) -> Unit = {},
    onDragStart: (Int) -> Unit = {},
    onDragCell: ((Int) -> Unit)? = null,
    onDragEnd: () -> Unit = {},
    cellSemantics: @Composable (index: Int) -> Unit = {},
    draw: DrawScope.() -> Unit,
) {
    val boardW = (cols * cellPx).toInt()
    val boardH = (rows * cellPx).toInt()
    var pz by transform
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnLongPress by rememberUpdatedState(onLongPress)
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDragCell by rememberUpdatedState(onDragCell)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val paints = onDragCell != null

    fun PanZoom.fit() = clamped(boardW.toFloat(), boardH.toFloat(), viewport.width.toFloat(), viewport.height.toFloat())

    Box(
        modifier
            .clipToBounds()
            .onSizeChanged {
                viewport = it
                pz = if (pz.scale == 0f) PanZoom(maxOf(it.width / boardW.toFloat(), startScale), 0f, 0f).fit() else pz.fit()
            }
            .pointerInput(paints) {
                fun applyGesture(centroid: Offset, pan: Offset, zoom: Float) {
                    // Read here, not captured: the viewport is unknown when this handler is first created.
                    val fitScale = PanZoom.fitScale(boardW.toFloat(), viewport.width.toFloat())
                    pz = pz.transformed(centroid, pan, zoom, fitScale, maxZoom * fitScale).fit()
                }
                // One finger paints on a painting board, so only two fingers move or zoom it.
                if (paints) {
                    detectTwoFingerTransform { centroid, pan, zoom -> applyGesture(centroid, pan, zoom) }
                } else {
                    detectTransformGestures { centroid, pan, zoom, _ -> applyGesture(centroid, pan, zoom) }
                }
            }
            .pointerInput(cols, rows, cellPx) {
                detectTapGestures(
                    onTap = { p -> pz.hitCell(p, cellPx, cols, rows)?.let(currentOnTap) },
                    onLongPress = { p -> pz.hitCell(p, cellPx, cols, rows)?.let(currentOnLongPress) },
                )
            }
            .pointerInput(cols, rows, cellPx, paints) {
                if (!paints) return@pointerInput
                var last = -1
                detectDragGestures(
                    onDragStart = { p ->
                        last = pz.hitCell(p, cellPx, cols, rows) ?: -1
                        if (last >= 0) currentOnDragStart(last)
                    },
                    onDragEnd = { currentOnDragEnd() },
                    onDragCancel = { currentOnDragEnd() },
                    onDrag = { change, _ ->
                        val cell = pz.hitCell(change.position, cellPx, cols, rows)
                        if (cell != null && cell != last) {
                            // A fast finger can jump cells between two events: visit the ones in between too.
                            for (step in cellsBetween(last, cell, cols)) currentOnDragCell?.invoke(step)
                            last = cell
                        }
                    },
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

/** Like `detectTransformGestures`, but a gesture only counts while at least two fingers are down. */
private suspend fun PointerInputScope.detectTwoFingerTransform(onGesture: (centroid: Offset, pan: Offset, zoom: Float) -> Unit) {
    awaitEachGesture {
        var zoom = 1f
        var pan = Offset.Zero
        var pastTouchSlop = false
        val touchSlop = viewConfiguration.touchSlop
        // Initial pass: the paint-drag detector below consumes one-finger movement in the main pass, which would
        // otherwise make this detector give up before the second finger lands. Consuming here cancels that drag.
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.changes.count { it.pressed } >= 2) {
                val zoomChange = event.calculateZoom()
                val panChange = event.calculatePan()
                if (!pastTouchSlop) {
                    zoom *= zoomChange
                    pan += panChange
                    val zoomMotion = abs(1 - zoom) * event.calculateCentroidSize(useCurrent = false)
                    if (zoomMotion > touchSlop || pan.getDistance() > touchSlop) pastTouchSlop = true
                }
                if (pastTouchSlop) {
                    val centroid = event.calculateCentroid(useCurrent = false)
                    if (zoomChange != 1f || panChange != Offset.Zero) onGesture(centroid, panChange, zoomChange)
                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                }
            }
        } while (event.changes.any { it.pressed })
    }
}

/** The cells on the line from [from] (excluded) to [to] (included) in a grid [cols] wide; just [to] when there is no [from]. */
internal fun cellsBetween(from: Int, to: Int, cols: Int): List<Int> {
    if (from < 0) return listOf(to)
    val r0 = from / cols
    val c0 = from % cols
    val dr = to / cols - r0
    val dc = to % cols - c0
    val steps = maxOf(abs(dr), abs(dc))
    return (1..steps).map { s ->
        val row = r0 + (dr * s.toFloat() / steps).roundToInt()
        val col = c0 + (dc * s.toFloat() / steps).roundToInt()
        row * cols + col
    }
}
