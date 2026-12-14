package app.puzzles.board

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import app.puzzles.design.PuzzleColors

/**
 * Marks a hinted cell with two rings, surface outside and onSurface inside, just within [topLeft] and [size].
 * One of the two contrasts with any cell colour, in either theme.
 */
fun DrawScope.drawHintRing(topLeft: Offset, size: Size, colors: PuzzleColors, cornerRadius: CornerRadius = CornerRadius.Zero) {
    val width = 2.5.dp.toPx().coerceAtMost(size.width * 0.08f)
    listOf(colors.surface, colors.onSurface).forEachIndexed { ring, color ->
        val inset = width * (ring + 0.5f)
        val radius = CornerRadius((cornerRadius.x - inset).coerceAtLeast(0f))
        val inner = Size(size.width - inset * 2, size.height - inset * 2)
        drawRoundRect(color, topLeft + Offset(inset, inset), inner, radius, Stroke(width))
    }
}
