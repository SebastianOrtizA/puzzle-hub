package app.puzzles.feature.hub

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import app.puzzles.data.Thumbnail
import app.puzzles.design.LocalPuzzleColors
import app.puzzles.design.PuzzleColors

private const val PADDING = 0.04f
private const val GAP = 0.1f
private const val FAINTEST = 0.3f
private const val TOP_RANK = 9

/** A board in miniature. Decorative: what matters about it is said in text beside it. */
@Composable
internal fun BoardThumbnail(thumbnail: Thumbnail, accent: Color, modifier: Modifier = Modifier) {
    val colors = LocalPuzzleColors.current
    Canvas(modifier) { draw(thumbnail, accent, colors) }
}

private fun DrawScope.draw(thumbnail: Thumbnail, accent: Color, colors: PuzzleColors) {
    val cols = thumbnail.width
    // A cache from elsewhere could hold anything: draw nothing rather than fail on it.
    if (cols <= 0 || thumbnail.cells.isEmpty() || thumbnail.cells.length % cols != 0) return
    val rows = thumbnail.cells.length / cols
    val padding = size.minDimension * PADDING
    val cell = minOf((size.width - padding * 2) / cols, (size.height - padding * 2) / rows)
    val origin = Offset((size.width - cell * cols) / 2, (size.height - cell * rows) / 2)
    val frame = Offset(padding, padding)
    drawRoundRect(colors.boardBg, origin - frame, Size(cell * cols + padding * 2, cell * rows + padding * 2), CornerRadius(8.dp.toPx()))
    thumbnail.cells.forEachIndexed { i, code ->
        cell(code, origin + Offset(i % cols * cell, i / cols * cell), cell, thumbnail.block > 0, accent, colors)
    }
    if (thumbnail.block > 0) lines(thumbnail.block, cols, rows, origin, cell, colors)
}

private fun DrawScope.cell(code: Char, at: Offset, cell: Float, ruled: Boolean, accent: Color, colors: PuzzleColors) {
    // Ruled boards have their lines drawn over them; the others are separate squares.
    val inset = if (ruled) 0f else cell * GAP / 2
    val topLeft = at + Offset(inset, inset)
    val side = Size(cell - inset * 2, cell - inset * 2)
    val radius = CornerRadius(2.dp.toPx())
    val centre = at + Offset(cell / 2, cell / 2)
    val fill = when (code) {
        '#' -> accent
        'c' -> colors.cellHidden
        in '1'..'9' -> accent.copy(alpha = FAINTEST + (1 - FAINTEST) * code.digitToInt() / TOP_RANK)
        'f' -> colors.cellHidden
        else -> if (ruled) null else colors.surfaceContainer
    }
    if (fill != null) drawRoundRect(fill, topLeft, side, radius)
    when (code) {
        // The dot keeps a lit cell apart from an unlit one without colour.
        '#' -> drawCircle(colors.boardBg, cell * 0.14f, centre)
        'o' -> drawCircle(colors.cellGiven, cell * 0.22f, centre)
        'x' -> drawCircle(accent, cell * 0.18f, centre)
        'f' -> {
            val flag = Path().apply {
                moveTo(at.x + cell * 0.3f, at.y + cell * 0.2f)
                lineTo(at.x + cell * 0.8f, at.y + cell * 0.42f)
                lineTo(at.x + cell * 0.3f, at.y + cell * 0.66f)
                close()
            }
            drawPath(flag, colors.stateFlag)
        }
    }
}

private fun DrawScope.lines(block: Int, cols: Int, rows: Int, origin: Offset, cell: Float, colors: PuzzleColors) {
    for (i in 0..cols) {
        val color = if (i % block == 0) colors.boardLineMajor else colors.boardLineMinor
        drawLine(color, origin + Offset(i * cell, 0f), origin + Offset(i * cell, rows * cell), 1.dp.toPx())
    }
    for (i in 0..rows) {
        val color = if (i % block == 0) colors.boardLineMajor else colors.boardLineMinor
        drawLine(color, origin + Offset(0f, i * cell), origin + Offset(cols * cell, i * cell), 1.dp.toPx())
    }
}
