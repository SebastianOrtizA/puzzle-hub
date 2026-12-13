package app.puzzles.spike

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.puzzles.R
import app.puzzles.board.drawSwitchesBoard
import app.puzzles.design.PuzzleColors

/**
 * Week-1 spike: Switches 5x5 drawn on one Canvas.
 *
 * The board is a pure function of [lit] -> drawing (screenshot-testable). Lit cells carry a
 * filled dot, so state is never colour-only.
 *
 * Deliberately NOT here: reduce / undo / save. Go/no-go criterion 6 is the founder writing those
 * in <= 2 days, so [lit] is a fixed mock and taps are not wired. Hook point: [onCellTap].
 */
const val SWITCHES_SIZE = 5

val MockSwitchesLit: BooleanArray = BooleanArray(SWITCHES_SIZE * SWITCHES_SIZE).also {
    // A plus shape plus one corner: obviously not a solved board.
    intArrayOf(2, 7, 10, 11, 12, 13, 14, 17, 22, 24).forEach { i -> it[i] = true }
}

@Composable
fun SwitchesBoard(
    lit: BooleanArray,
    colors: PuzzleColors,
    modifier: Modifier = Modifier,
    onCellTap: (Int) -> Unit = {},
) {
    val description = stringResource(R.string.spike_switches_board, lit.count { it })
    Canvas(
        modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .semantics { contentDescription = description }
            .pointerInput(Unit) {
                detectTapGestures { p ->
                    val cell = size.width / SWITCHES_SIZE.toFloat()
                    val col = (p.x / cell).toInt().coerceIn(0, SWITCHES_SIZE - 1)
                    val row = (p.y / cell).toInt().coerceIn(0, SWITCHES_SIZE - 1)
                    onCellTap(row * SWITCHES_SIZE + col)
                }
            },
    ) {
        drawSwitchesBoard(lit, SWITCHES_SIZE, colors)
    }
}
