package app.puzzles.games.killer.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import app.puzzles.design.LocalPuzzleColors
import app.puzzles.design.PuzzleFontFamily


/** Two cells in a dashed cage with the sum 3: they can only be 1 and 2. */
@Composable
internal fun KillerHowToDiagram() {
    val description = stringResource(R.string.killer_help_diagram)
    val colors = LocalPuzzleColors.current
    val text = rememberTextMeasurer()
    Canvas(Modifier.size(120.dp, 60.dp).semantics { contentDescription = description }.clearAndSetSemantics {}) {
        val cell = 56.dp.toPx()
        val big = TextStyle(fontFamily = PuzzleFontFamily, color = colors.cellGiven, fontSize = (cell * 0.5f).toSp())
        val small = TextStyle(fontFamily = PuzzleFontFamily, color = colors.onSurfaceVariant, fontSize = (cell * 0.24f).toSp())
        drawRect(colors.boardBg)
        for (c in 0 until 2) {
            val layout = text.measure("12"[c].toString(), big)
            drawText(layout, topLeft = Offset(c * cell + (cell - layout.size.width) / 2, (cell - layout.size.height) / 2))
        }
        val dash = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx()))
        val inset = 3.dp.toPx()
        drawLine(colors.onSurfaceVariant, Offset(inset, inset), Offset(2 * cell - inset, inset), 1.25.dp.toPx(), pathEffect = dash)
        drawLine(colors.onSurfaceVariant, Offset(inset, cell - inset), Offset(2 * cell - inset, cell - inset), 1.25.dp.toPx(), pathEffect = dash)
        drawLine(colors.onSurfaceVariant, Offset(inset, inset), Offset(inset, cell - inset), 1.25.dp.toPx(), pathEffect = dash)
        drawLine(colors.onSurfaceVariant, Offset(2 * cell - inset, inset), Offset(2 * cell - inset, cell - inset), 1.25.dp.toPx(), pathEffect = dash)
        drawText(text.measure("3", small), topLeft = Offset(inset + 2.dp.toPx(), inset))
        drawLine(colors.boardLineMajor, Offset(cell, 0f), Offset(cell, cell), 1.dp.toPx())
    }
}
