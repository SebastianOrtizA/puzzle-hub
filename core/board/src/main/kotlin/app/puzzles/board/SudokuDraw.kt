package app.puzzles.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.puzzles.design.PuzzleColors
import app.puzzles.design.PuzzleFontFamily

/** Everything the Sudoku board shows: 81 cells row-major, 0 = empty, notes as bit masks (bit `d - 1` for digit `d`). */
data class SudokuBoardModel(
    val givens: List<Int>,
    val values: List<Int>,
    val notes: List<Int>,
    val conflicts: Set<Int> = emptySet(),
    val selected: Int? = null,
    val hint: Set<Int> = emptySet(),
    /** Cells whose top-left corner is taken by a label (a cage sum): their pencil marks start lower. */
    val labelled: Set<Int> = emptySet(),
)

private const val SIDE = 9
private const val BOX = 3
private const val LABEL_ROOM = 0.22f

/**
 * Draws a 9x9 board filling the scope. Givens are bold, entered digits regular (not colour alone),
 * conflicting digits are also underlined, and hint cells get a ring.
 */
fun DrawScope.drawSudokuBoard(model: SudokuBoardModel, colors: PuzzleColors, text: TextMeasurer) {
    val cell = size.width / SIDE
    drawRect(colors.boardBg)
    for (i in 0 until SIDE * SIDE) {
        val topLeft = Offset(i % SIDE * cell, i / SIDE * cell)
        background(model, i, colors)?.let { drawRect(it, topLeft, Size(cell, cell)) }
        val value = model.values[i]
        if (value != 0) digit(model, i, topLeft, cell, colors, text) else notes(model.notes[i], topLeft, cell, if (i in model.labelled) LABEL_ROOM else 0f, colors, text)
    }
    gridLines(cell, colors)
    model.selected?.let {
        val width = 3.dp.toPx()
        val topLeft = Offset(it % SIDE * cell + width / 2, it / SIDE * cell + width / 2)
        drawRect(colors.boardLineMajor, topLeft, Size(cell - width, cell - width), style = Stroke(width))
    }
    for (i in model.hint) {
        val inset = 1.dp.toPx()
        val topLeft = Offset(i % SIDE * cell + inset, i / SIDE * cell + inset)
        drawHintRing(topLeft, Size(cell - inset * 2, cell - inset * 2), colors)
    }
}

private fun background(model: SudokuBoardModel, i: Int, colors: PuzzleColors): Color? {
    val selected = model.selected ?: return null
    val value = model.values[selected]
    val sameRow = i / SIDE == selected / SIDE
    val sameColumn = i % SIDE == selected % SIDE
    val sameBox = i / SIDE / BOX == selected / SIDE / BOX && i % SIDE / BOX == selected % SIDE / BOX
    return when {
        i == selected -> colors.cellSelected
        value != 0 && model.values[i] == value -> colors.cellSameValue
        sameRow || sameColumn || sameBox -> colors.cellPeer
        else -> null
    }
}

private fun DrawScope.digit(
    model: SudokuBoardModel,
    i: Int,
    topLeft: Offset,
    cell: Float,
    colors: PuzzleColors,
    text: TextMeasurer,
) {
    val given = model.givens[i] != 0
    val conflict = i in model.conflicts
    val color = when {
        conflict -> colors.stateError
        given || i == model.selected -> colors.cellGiven
        else -> colors.cellUser
    }
    // Sized from the cell, not the user's font scale: the digit has to fit its box.
    val style = TextStyle(fontFamily = PuzzleFontFamily, color = color, fontSize = (cell * 0.6f).toSp(), fontWeight = if (given) FontWeight.Bold else FontWeight.Normal)
    centred(text, model.values[i], style, topLeft + Offset(cell / 2, cell / 2))
    if (conflict) {
        drawLine(color, topLeft + Offset(cell * 0.25f, cell * 0.86f), topLeft + Offset(cell * 0.75f, cell * 0.86f), 2.dp.toPx())
    }
}

private fun DrawScope.notes(mask: Int, topLeft: Offset, cell: Float, room: Float, colors: PuzzleColors, text: TextMeasurer) {
    if (mask == 0) return
    val slot = cell / BOX
    val slotHeight = cell * (1f - room) / BOX
    val style = TextStyle(fontFamily = PuzzleFontFamily, color = colors.onSurfaceVariant, fontSize = (minOf(slot, slotHeight) * 0.8f).toSp())
    for (d in 1..SIDE) {
        if (mask and (1 shl (d - 1)) == 0) continue
        centred(text, d, style, topLeft + Offset(((d - 1) % BOX + 0.5f) * slot, cell * room + ((d - 1) / BOX + 0.5f) * slotHeight))
    }
}

private fun DrawScope.centred(text: TextMeasurer, digit: Int, style: TextStyle, center: Offset) {
    val layout = text.measure(digit.toString(), style)
    drawText(layout, topLeft = center - Offset(layout.size.width / 2f, layout.size.height / 2f))
}

private fun DrawScope.gridLines(cell: Float, colors: PuzzleColors) {
    for (i in 0..SIDE) {
        val major = i % BOX == 0
        val width = if (major) 2.dp.toPx() else 1.dp.toPx()
        val color = if (major) colors.boardLineMajor else colors.boardLineMinor
        val at = (i * cell).coerceIn(width / 2, size.width - width / 2)
        drawLine(color, Offset(at, 0f), Offset(at, size.height), width)
        drawLine(color, Offset(0f, at), Offset(size.width, at), width)
    }
}
