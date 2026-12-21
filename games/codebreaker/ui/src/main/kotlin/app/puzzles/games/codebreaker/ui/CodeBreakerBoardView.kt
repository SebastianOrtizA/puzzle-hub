package app.puzzles.games.codebreaker.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.puzzles.core.engine.game.CellRef
import app.puzzles.design.LocalPuzzleColors
import app.puzzles.design.PuzzleColors
import app.puzzles.games.codebreaker.CodeBreakerEngine
import app.puzzles.games.codebreaker.CodeBreakerState
import app.puzzles.games.codebreaker.Feedback
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal val PEG_SIZE = 40.dp
private val GAP = 8.dp
private val PINS_WIDTH = 40.dp
private const val EMPTY = -1
private const val STAR_POINTS = 5
private const val DISABLED_ALPHA = 0.35f
private const val GLYPH = 0.42f

internal fun pegColour(colors: PuzzleColors, id: Int): Color = listOf(
    colors.pegP0, colors.pegP1, colors.pegP2, colors.pegP3, colors.pegP4, colors.pegP5, colors.pegP6, colors.pegP7,
)[id]

/**
 * A pure function of its arguments to drawing: the hidden code on top, the guesses with their scores, the row being
 * typed ([draft], [EMPTY] for a free slot) and the rows still to come. Tapping a draft slot clears it.
 */
@Composable
fun CodeBreakerBoardView(
    state: CodeBreakerState,
    draft: List<Int>,
    onSlot: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val d = state.difficulty
    val over = state.isCracked || state.isLost
    val summary = CodeBreakerEngine.describe(state).summary.resolve()
    val feedback = state.feedback
    Column(modifier.semantics { contentDescription = summary }, verticalArrangement = Arrangement.spacedBy(GAP)) {
        SecretRow(state, revealed = over)
        for (row in 0 until d.maxGuesses) {
            when {
                row < state.guesses.size -> GuessRow(state, row, feedback[row])
                row == state.guesses.size && !over -> DraftRow(row, draft, onSlot)
                else -> FutureRow(row, d.pegs)
            }
        }
    }
}

@Composable
private fun RowNumber(row: Int?) {
    Box(Modifier.width(24.dp).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        if (row != null) Text("${row + 1}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SecretRow(state: CodeBreakerState, revealed: Boolean) {
    val colors = LocalPuzzleColors.current
    val label = stringResource(if (revealed) R.string.codebreaker_a11y_secret else R.string.codebreaker_a11y_secret_hidden)
    val spoken = if (revealed) {
        label + ": " + state.secret.map { stringResource(colourNameRes(it)) }.joinToString(", ")
    } else {
        label
    }
    Row(Modifier.semantics(mergeDescendants = true) { contentDescription = spoken }, verticalAlignment = Alignment.CenterVertically) {
        RowNumber(null)
        Row(horizontalArrangement = Arrangement.spacedBy(GAP)) {
            for (id in state.secret) {
                if (revealed) {
                    Peg(id, PEG_SIZE)
                } else {
                    Box(Modifier.size(PEG_SIZE).border(2.dp, colors.boardLineMajor, CircleShape), contentAlignment = Alignment.Center) {
                        Text("?", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun GuessRow(state: CodeBreakerState, row: Int, feedback: Feedback) {
    val pegs = state.guesses[row]
    val description = pegs.indices.map { col ->
        CodeBreakerEngine.describe(state, CellRef(row, col)).focus?.resolve().orEmpty()
    }.joinToString(", ")
    val spoken = stringResource(R.string.codebreaker_a11y_row, row + 1, description, feedback.exact, feedback.misplaced)
    Row(Modifier.semantics(mergeDescendants = true) { contentDescription = spoken }, verticalAlignment = Alignment.CenterVertically) {
        RowNumber(row)
        Row(horizontalArrangement = Arrangement.spacedBy(GAP)) { for (id in pegs) Peg(id, PEG_SIZE) }
        Spacer(Modifier.width(GAP))
        Pins(feedback, pegs.size)
    }
}

@Composable
private fun DraftRow(row: Int, draft: List<Int>, onSlot: (Int) -> Unit) {
    val colors = LocalPuzzleColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        RowNumber(row)
        Row(horizontalArrangement = Arrangement.spacedBy(GAP)) {
            draft.forEachIndexed { slot, id ->
                val empty = stringResource(R.string.codebreaker_a11y_slot_empty, slot + 1)
                val filled = stringResource(R.string.codebreaker_a11y_slot_filled, slot + 1, if (id == EMPTY) "" else stringResource(colourNameRes(id)))
                Box(
                    Modifier
                        .size(PEG_SIZE)
                        .semantics(mergeDescendants = true) {
                            role = Role.Button
                            contentDescription = if (id == EMPTY) empty else filled
                        }
                        .clickable(enabled = id != EMPTY) { onSlot(slot) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (id == EMPTY) {
                        Box(Modifier.size(PEG_SIZE).border(2.dp, colors.cellUser, CircleShape))
                    } else {
                        Peg(id, PEG_SIZE)
                    }
                }
            }
        }
    }
}

@Composable
private fun FutureRow(row: Int, pegs: Int) {
    val colors = LocalPuzzleColors.current
    Row(Modifier.alpha(DISABLED_ALPHA).clearAndSetSemantics {}, verticalAlignment = Alignment.CenterVertically) {
        RowNumber(row)
        Row(horizontalArrangement = Arrangement.spacedBy(GAP)) {
            repeat(pegs) { Box(Modifier.size(PEG_SIZE).border(1.dp, colors.boardLineMinor, CircleShape)) }
        }
    }
}

/** A peg: its colour with a symbol of its own on top, so that colour is not the only cue. */
@Composable
internal fun Peg(id: Int, size: Dp, modifier: Modifier = Modifier) {
    val colors = LocalPuzzleColors.current
    Canvas(modifier.size(size).clearAndSetSemantics {}) {
        val r = this.size.minDimension / 2
        drawCircle(pegColour(colors, id), r)
        drawCircle(colors.boardLineMajor, r - 1.dp.toPx(), style = Stroke(2.dp.toPx()))
        drawGlyph(id, Offset(r, r), r * GLYPH, colors.cellGiven)
    }
}

/** Dark pin: right colour, right place. Ring: right colour, wrong place. */
@Composable
internal fun Pins(feedback: Feedback, pegs: Int) {
    val colors = LocalPuzzleColors.current
    Canvas(Modifier.size(PINS_WIDTH, PEG_SIZE).clearAndSetSemantics {}) {
        val perRow = (pegs + 1) / 2
        val cell = size.width / perRow
        val radius = cell * 0.3f
        val rowGap = size.height / 2
        for (i in 0 until pegs) {
            val centre = Offset(i % perRow * cell + cell / 2, i / perRow * rowGap + rowGap / 2)
            when {
                i < feedback.exact -> drawCircle(colors.cellGiven, radius, centre)
                i < feedback.exact + feedback.misplaced -> drawCircle(colors.cellGiven, radius, centre, style = Stroke(2.dp.toPx()))
                else -> drawCircle(colors.boardLineMinor, radius * 0.5f, centre)
            }
        }
    }
}

private fun DrawScope.drawGlyph(id: Int, c: Offset, r: Float, color: Color) {
    val line = 2.5.dp.toPx()
    when (id) {
        0 -> drawCircle(color, r, c)
        1 -> drawRect(color, c - Offset(r, r), Size(r * 2, r * 2))
        2 -> drawPath(polygon(c, r * 1.2f, 3, -PI / 2), color)
        3 -> drawPath(polygon(c, r * 1.3f, 4, -PI / 2), color)
        4 -> {
            drawLine(color, c - Offset(r, 0f), c + Offset(r, 0f), line)
            drawLine(color, c - Offset(0f, r), c + Offset(0f, r), line)
        }
        5 -> {
            drawLine(color, c - Offset(r, r), c + Offset(r, r), line)
            drawLine(color, c + Offset(-r, r), c + Offset(r, -r), line)
        }
        6 -> drawPath(star(c, r * 1.3f, r * 0.55f), color)
        else -> drawCircle(color, r, c, style = Stroke(line))
    }
}

private fun polygon(c: Offset, r: Float, sides: Int, start: Double): Path = Path().apply {
    for (k in 0 until sides) {
        val a = start + k * 2 * PI / sides
        val p = Offset(c.x + (r * cos(a)).toFloat(), c.y + (r * sin(a)).toFloat())
        if (k == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
    }
    close()
}

private fun star(c: Offset, outer: Float, inner: Float): Path = Path().apply {
    for (k in 0 until STAR_POINTS * 2) {
        val r = if (k % 2 == 0) outer else inner
        val a = -PI / 2 + k * PI / STAR_POINTS
        val p = Offset(c.x + (r * cos(a)).toFloat(), c.y + (r * sin(a)).toFloat())
        if (k == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
    }
    close()
}
