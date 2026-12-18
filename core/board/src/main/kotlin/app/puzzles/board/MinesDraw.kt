package app.puzzles.board

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import app.puzzles.design.PuzzleColors
import app.puzzles.design.PuzzleFontFamily

enum class MinesTile { HIDDEN, FLAG, OPEN, MINE, EXPLODED, WRONG_FLAG }

/** Everything the Mines board shows, cells row-major. [numbers] only matter for [MinesTile.OPEN] cells. */
data class MinesBoardModel(
    val cols: Int,
    val tiles: List<MinesTile>,
    val numbers: List<Int>,
    val hint: Set<Int> = emptySet(),
    /** Opened cells whose number is smaller than the flags around it. */
    val warned: Set<Int> = emptySet(),
)

/** Draws the board filling the scope's width. Every state differs by shape, not only by colour. */
fun DrawScope.drawMinesBoard(model: MinesBoardModel, colors: PuzzleColors, text: TextMeasurer) {
    val cell = size.width / model.cols
    drawRect(colors.boardBg, size = Size(size.width, cell * (model.tiles.size / model.cols)))
    model.tiles.forEachIndexed { i, tile ->
        val topLeft = Offset(i % model.cols * cell, i / model.cols * cell)
        drawRect(colors.boardLineMinor, topLeft, Size(cell, cell), style = Stroke(cell * 0.03f))
        when (tile) {
            MinesTile.OPEN -> number(model.numbers[i], i in model.warned, topLeft, cell, colors, text)
            MinesTile.HIDDEN -> cover(topLeft, cell, colors)
            MinesTile.FLAG -> {
                cover(topLeft, cell, colors)
                flag(topLeft, cell, colors)
            }
            MinesTile.WRONG_FLAG -> {
                cover(topLeft, cell, colors)
                flag(topLeft, cell, colors)
                cross(topLeft, cell, colors)
            }
            MinesTile.MINE -> mine(topLeft, cell, colors)
            MinesTile.EXPLODED -> {
                drawRect(colors.stateError, topLeft, Size(cell, cell))
                mine(topLeft, cell, colors)
            }
        }
    }
    for (i in model.hint) {
        val inset = cell * 0.04f
        val topLeft = Offset(i % model.cols * cell + inset, i / model.cols * cell + inset)
        drawHintRing(topLeft, Size(cell - inset * 2, cell - inset * 2), colors)
    }
}

private fun DrawScope.cover(topLeft: Offset, cell: Float, colors: PuzzleColors) {
    val inset = cell * 0.05f
    val size = Size(cell - inset * 2, cell - inset * 2)
    drawRoundRect(colors.cellHidden, topLeft + Offset(inset, inset), size, CornerRadius(cell * 0.12f))
}

/** One hue per count, so a number reads before it is parsed; the digit still carries the meaning. */
private fun PuzzleColors.number(n: Int) = listOf(numberN1, numberN2, numberN3, numberN4, numberN5, numberN6, numberN7, numberN8)[(n - 1).coerceIn(0, 7)]

/** A warned number is underlined as well as coloured; an empty cell that is warned shows its 0. */
private fun DrawScope.number(number: Int, warned: Boolean, topLeft: Offset, cell: Float, colors: PuzzleColors, text: TextMeasurer) {
    if (number == 0 && !warned) return
    val color = if (warned) colors.stateError else colors.number(number)
    // Sized from the cell, not the user's font scale: the digit has to fit its box.
    val style = TextStyle(fontFamily = PuzzleFontFamily, color = color, fontSize = (cell * 0.6f).toSp(), fontWeight = FontWeight.Bold)
    val layout = text.measure(number.toString(), style)
    drawText(layout, topLeft = topLeft + Offset((cell - layout.size.width) / 2, (cell - layout.size.height) / 2))
    if (warned) drawLine(color, topLeft + Offset(cell * 0.28f, cell * 0.85f), topLeft + Offset(cell * 0.72f, cell * 0.85f), cell * 0.07f)
}

private fun DrawScope.flag(topLeft: Offset, cell: Float, colors: PuzzleColors) {
    fun at(x: Float, y: Float) = topLeft + Offset(cell * x, cell * y)
    val pennant = Path().apply {
        moveTo(at(0.42f, 0.2f).x, at(0.42f, 0.2f).y)
        lineTo(at(0.76f, 0.35f).x, at(0.76f, 0.35f).y)
        lineTo(at(0.42f, 0.5f).x, at(0.42f, 0.5f).y)
        close()
    }
    drawPath(pennant, colors.stateFlag)
    drawLine(colors.cellGiven, at(0.42f, 0.2f), at(0.42f, 0.78f), cell * 0.07f)
    drawLine(colors.cellGiven, at(0.28f, 0.78f), at(0.62f, 0.78f), cell * 0.07f)
}

private fun DrawScope.mine(topLeft: Offset, cell: Float, colors: PuzzleColors) {
    val centre = topLeft + Offset(cell / 2, cell / 2)
    val arm = cell * 0.32f
    val diagonal = arm * 0.7f
    for (offset in listOf(Offset(arm, 0f), Offset(0f, arm), Offset(diagonal, diagonal), Offset(diagonal, -diagonal))) {
        drawLine(colors.cellGiven, centre - offset, centre + offset, cell * 0.07f)
    }
    drawCircle(colors.cellGiven, cell * 0.2f, centre)
    drawCircle(colors.boardBg, cell * 0.06f, centre - Offset(cell * 0.07f, cell * 0.07f))
}

private fun DrawScope.cross(topLeft: Offset, cell: Float, colors: PuzzleColors) {
    val near = cell * 0.18f
    val far = cell * 0.82f
    drawLine(colors.stateError, topLeft + Offset(near, near), topLeft + Offset(far, far), cell * 0.09f)
    drawLine(colors.stateError, topLeft + Offset(far, near), topLeft + Offset(near, far), cell * 0.09f)
}
