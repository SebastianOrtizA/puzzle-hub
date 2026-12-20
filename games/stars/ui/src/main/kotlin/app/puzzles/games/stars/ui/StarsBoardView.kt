package app.puzzles.games.stars.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import app.puzzles.board.ZoomPanGrid
import app.puzzles.board.drawHintRing
import app.puzzles.core.engine.game.CellRef
import app.puzzles.design.LocalPuzzleColors
import app.puzzles.design.PuzzleColors
import app.puzzles.games.stars.StarsEngine
import app.puzzles.games.stars.StarsState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val POINTS = 5
private const val OUTER = 0.38f
private const val INNER = 0.16f
private const val CROSS = 0.2f

/** Stars board: a pure function of its arguments to drawing, plus one TalkBack node per cell. */
@Composable
fun StarsBoardView(
    state: StarsState,
    hint: Set<Int>,
    onTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
    hintTarget: Int? = null,
) {
    val colors = LocalPuzzleColors.current
    val n = state.size
    val conflicts = StarsEngine.conflicts(state)
    val description = StarsEngine.describe(state).summary.resolve()
    val hinted = stringResource(R.string.stars_a11y_hinted)
    val target = stringResource(R.string.stars_a11y_hint_target)
    BoxWithConstraints(modifier.fillMaxWidth()) {
        ZoomPanGrid(
            cols = n,
            rows = n,
            cellPx = constraints.maxWidth.toFloat() / n,
            description = description,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            maxZoom = 1f,
            onTap = onTap,
            cellSemantics = { i ->
                val label = StarsEngine.describe(state, CellRef(i / n, i % n)).focus?.resolve().orEmpty()
                Box(
                    Modifier.fillMaxSize().semantics {
                        contentDescription = label
                        role = Role.Button
                        if (i in hint) stateDescription = if (i == hintTarget) target else hinted
                        onClick { onTap(i); true }
                    },
                )
            },
            draw = { drawStarsBoard(state, conflicts, hint, colors) },
        )
    }
}

internal fun regionTint(colors: PuzzleColors, id: Int): Color = listOf(
    colors.regionR0, colors.regionR1, colors.regionR2, colors.regionR3, colors.regionR4,
    colors.regionR5, colors.regionR6, colors.regionR7, colors.regionR8, colors.regionR9,
)[id % POINTS * 2 + id / POINTS % 2]

/** Regions are tinted and walled with thick lines (not colour alone); a star that breaks a rule is red and underlined. */
private fun DrawScope.drawStarsBoard(state: StarsState, conflicts: Set<Int>, hint: Set<Int>, colors: PuzzleColors) {
    val n = state.size
    val cell = size.width / n
    drawRect(colors.boardBg)
    for (i in 0 until n * n) {
        drawRect(regionTint(colors, state.regions[i]), Offset(i % n * cell, i / n * cell), Size(cell, cell))
    }
    val thin = 1.dp.toPx()
    val thick = 3.dp.toPx()
    for (i in 0 until n * n) {
        val x = i % n * cell
        val y = i / n * cell
        if (i % n < n - 1) {
            val wall = state.regions[i] != state.regions[i + 1]
            drawLine(if (wall) colors.boardLineMajor else colors.boardLineMinor, Offset(x + cell, y), Offset(x + cell, y + cell), if (wall) thick else thin)
        }
        if (i / n < n - 1) {
            val wall = state.regions[i] != state.regions[i + n]
            drawLine(if (wall) colors.boardLineMajor else colors.boardLineMinor, Offset(x, y + cell), Offset(x + cell, y + cell), if (wall) thick else thin)
        }
    }
    val outer = 2.dp.toPx()
    drawRect(colors.boardLineMajor, Offset(outer / 2, outer / 2), Size(size.width - outer, size.height - outer), style = androidx.compose.ui.graphics.drawscope.Stroke(outer))
    for (i in 0 until n * n) {
        val centre = Offset(i % n * cell + cell / 2, i / n * cell + cell / 2)
        when (state.marks[i]) {
            StarsState.STAR -> {
                val wrong = i in conflicts
                val color = if (wrong) colors.stateError else colors.cellGiven
                drawPath(starPath(centre, cell * OUTER, cell * INNER), color)
                if (wrong) drawLine(color, centre + Offset(-cell * 0.25f, cell * 0.42f), centre + Offset(cell * 0.25f, cell * 0.42f), 2.dp.toPx())
            }
            StarsState.CROSS -> {
                val d = cell * CROSS
                drawLine(colors.cellUser, centre - Offset(d, d), centre + Offset(d, d), 2.dp.toPx())
                drawLine(colors.cellUser, centre + Offset(-d, d), centre + Offset(d, -d), 2.dp.toPx())
            }
        }
    }
    for (i in hint) {
        val inset = 1.dp.toPx()
        drawHintRing(Offset(i % n * cell + inset, i / n * cell + inset), Size(cell - inset * 2, cell - inset * 2), colors)
    }
}

private fun starPath(centre: Offset, outer: Float, inner: Float): Path = Path().apply {
    for (k in 0 until POINTS * 2) {
        val r = if (k % 2 == 0) outer else inner
        val angle = -PI / 2 + k * PI / POINTS
        val p = Offset(centre.x + (r * cos(angle)).toFloat(), centre.y + (r * sin(angle)).toFloat())
        if (k == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
    }
    close()
}
