package app.puzzles.board

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import app.puzzles.design.PuzzleColors

/**
 * Draws an [n]x[n] Switches board filling the scope. Pure function of [lit] and [colors], so it can be
 * screenshot-tested. Lit cells carry a dot, so state is never colour-only. [hintCell] gets a thick ring.
 */
fun DrawScope.drawSwitchesBoard(lit: BooleanArray, n: Int, colors: PuzzleColors, hintCell: Int? = null) {
    val gap = 6.dp.toPx()
    val cell = (size.width - gap * (n + 1)) / n
    val radius = CornerRadius(4.dp.toPx())
    drawRoundRect(colors.boardBg, size = size, cornerRadius = CornerRadius(12.dp.toPx()))
    for (r in 0 until n) for (c in 0 until n) {
        val topLeft = Offset(gap + c * (cell + gap), gap + r * (cell + gap))
        val sz = Size(cell, cell)
        if (lit[r * n + c]) {
            drawRoundRect(colors.gameSwitches, topLeft, sz, radius)
            drawCircle(colors.boardBg, cell * 0.16f, topLeft + Offset(cell / 2, cell / 2))
        } else {
            drawRoundRect(colors.surfaceContainer, topLeft, sz, radius)
            drawRoundRect(colors.boardLineMinor, topLeft, sz, radius, style = Stroke(2.dp.toPx()))
        }
        if (hintCell == r * n + c) {
            drawRoundRect(colors.primary, topLeft, sz, radius, style = Stroke(4.dp.toPx()))
        }
    }
}
