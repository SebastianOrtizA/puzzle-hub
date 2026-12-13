package app.puzzles.spike

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.puzzles.R
import app.puzzles.design.PuzzleColors
import kotlinx.coroutines.launch

/**
 * Week-1 spike, go/no-go criterion 4: a 100 ms tile slide at 60 fps.
 *
 * 4x4 board on one Canvas. Tapping a tile next to the blank slides it over [SLIDE_MS] ms. The
 * animation progress is read only inside the draw scope, so a slide causes redraws and no
 * recomposition. [Board] is a throwaway mock (no reduce/undo/save).
 */
const val SLIDE_N = 4
const val SLIDE_MS = 100

class SlideState {
    /** tiles[i] = number at cell i, 0 = blank. */
    val tiles = IntArray(SLIDE_N * SLIDE_N) { (it + 1) % (SLIDE_N * SLIDE_N) }
    var blank = SLIDE_N * SLIDE_N - 1
    val moves = mutableStateOf(0)

    /** Cell index of the tile being animated and its offset (cells) from its target cell. */
    var movingCell = -1
    val progress = Animatable(0f)
    var dx = 0
    var dy = 0

    fun adjacentToBlank(i: Int): Boolean {
        val r = i / SLIDE_N; val c = i % SLIDE_N
        val br = blank / SLIDE_N; val bc = blank % SLIDE_N
        return (r == br && kotlin.math.abs(c - bc) == 1) || (c == bc && kotlin.math.abs(r - br) == 1)
    }
}

@Composable
fun SlideBoard(colors: PuzzleColors, modifier: Modifier = Modifier) {
    val state = remember { SlideState() }
    val scope = rememberCoroutineScope()
    val description = stringResource(R.string.spike_slide_board, state.moves.value)
    val paint = remember { android.graphics.Paint().apply { isAntiAlias = true; textAlign = android.graphics.Paint.Align.CENTER } }

    Canvas(
        modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .semantics { contentDescription = description }
            .pointerInput(Unit) {
                detectTapGestures { p ->
                    val cell = size.width / SLIDE_N.toFloat()
                    val i = (p.y / cell).toInt().coerceIn(0, SLIDE_N - 1) * SLIDE_N +
                        (p.x / cell).toInt().coerceIn(0, SLIDE_N - 1)
                    if (state.movingCell >= 0 || !state.adjacentToBlank(i)) return@detectTapGestures
                    val from = i; val to = state.blank
                    state.tiles[to] = state.tiles[from]; state.tiles[from] = 0; state.blank = from
                    state.movingCell = to
                    state.dx = from % SLIDE_N - to % SLIDE_N
                    state.dy = from / SLIDE_N - to / SLIDE_N
                    state.moves.value += 1
                    scope.launch {
                        state.progress.snapTo(1f)
                        state.progress.animateTo(0f, tween(SLIDE_MS, easing = LinearEasing))
                        state.movingCell = -1
                    }
                }
            },
    ) {
        val gap = 4.dp.toPx()
        val cell = (size.width - gap * (SLIDE_N + 1)) / SLIDE_N
        val radius = CornerRadius(6.dp.toPx())
        drawRoundRect(colors.boardBg, size = size, cornerRadius = CornerRadius(12.dp.toPx()))
        paint.textSize = cell * 0.4f
        paint.color = colors.onSurface.toArgb()
        for (i in 0 until SLIDE_N * SLIDE_N) {
            val n = state.tiles[i]
            if (n == 0) continue
            var x = gap + (i % SLIDE_N) * (cell + gap)
            var y = gap + (i / SLIDE_N) * (cell + gap)
            if (i == state.movingCell) {
                val p = state.progress.value // read in draw scope only
                x += state.dx * (cell + gap) * p
                y += state.dy * (cell + gap) * p
            }
            drawRoundRect(colors.cellGiven, Offset(x, y), Size(cell, cell), radius)
            drawContext.canvas.nativeCanvas.drawText(n.toString(), x + cell / 2, y + cell / 2 + paint.textSize / 3, paint)
        }
    }
}
