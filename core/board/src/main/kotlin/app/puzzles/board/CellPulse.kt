package app.puzzles.board

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import app.puzzles.design.DurationTokens
import app.puzzles.design.LocalPuzzleColors

private const val PEAK_ALPHA = 0.4f
/** A move changes at most a cell and its four neighbours. */
private const val MOVE_CELLS = 5

/**
 * A 100 ms flash on every cell whose entry in [cells] changed since the last composition: the answer to a
 * tap. The board must fill this modifier's bounds as a [cols] by [rows] grid with no zoom. The first
 * composition and reduced motion show nothing.
 */
@Composable
fun Modifier.cellPulse(cells: List<Any>, cols: Int, rows: Int): Modifier {
    val reduced = rememberReducedMotion()
    val color = LocalPuzzleColors.current.primary
    val alpha = remember { Animatable(0f) }
    val state = remember { PulseState() }
    LaunchedEffect(cells, reduced) {
        val before = state.last
        state.last = cells
        if (before == null || before.size != cells.size || reduced) return@LaunchedEffect
        val changed = cells.indices.filter { cells[it] != before[it] }.toSet()
        // A new game replaces most cells at once; only a move's few cells flash.
        if (changed.isEmpty() || changed.size > maxOf(MOVE_CELLS, cells.size / 4)) return@LaunchedEffect
        state.changed = changed
        alpha.snapTo(PEAK_ALPHA)
        alpha.animateTo(0f, tween(DurationTokens.fastMs, easing = LinearEasing))
        state.changed = emptySet()
    }
    return drawWithContent {
        drawContent()
        val a = alpha.value
        if (a > 0f) {
            val w = size.width / cols
            val h = size.height / rows
            state.changed.forEach { i ->
                drawRect(color.copy(alpha = a), Offset(i % cols * w, i / cols * h), Size(w, h))
            }
        }
    }
}

private class PulseState {
    var last: List<Any>? = null
    var changed: Set<Int> = emptySet()
}
