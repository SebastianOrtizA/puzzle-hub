package app.puzzles.board

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import app.puzzles.design.PuzzleColors

/**
 * Draws an [n]x[n] sliding-tile board filling the scope. [tiles] holds the number per cell (0 = blank).
 * The tile at [movingCell] is offset by ([dx], [dy]) cells scaled by [progress] (1 = at the old cell,
 * 0 = at rest). Pass [progress] as a lambda-read value from the draw scope so animation never recomposes.
 */
fun DrawScope.drawSlideBoard(
    tiles: IntArray,
    n: Int,
    colors: PuzzleColors,
    paint: android.graphics.Paint,
    movingCell: Int = -1,
    dx: Int = 0,
    dy: Int = 0,
    progress: Float = 0f,
) {
    val gap = 4.dp.toPx()
    val cell = (size.width - gap * (n + 1)) / n
    val radius = CornerRadius(6.dp.toPx())
    drawRoundRect(colors.boardBg, size = size, cornerRadius = CornerRadius(12.dp.toPx()))
    paint.textSize = cell * 0.4f
    paint.color = colors.onSurface.toArgb()
    for (i in 0 until n * n) {
        val number = tiles[i]
        if (number == 0) continue
        var x = gap + (i % n) * (cell + gap)
        var y = gap + (i / n) * (cell + gap)
        if (i == movingCell) {
            x += dx * (cell + gap) * progress
            y += dy * (cell + gap) * progress
        }
        drawRoundRect(colors.cellGiven, Offset(x, y), Size(cell, cell), radius)
        drawContext.canvas.nativeCanvas.drawText(number.toString(), x + cell / 2, y + cell / 2 + paint.textSize / 3, paint)
    }
}
