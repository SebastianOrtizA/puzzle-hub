package app.puzzles.games.merge.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import app.puzzles.core.engine.game.CellRef
import app.puzzles.design.LocalPuzzleColors
import app.puzzles.design.PuzzleColors
import app.puzzles.design.PuzzleFontFamily
import app.puzzles.design.RadiusTokens
import app.puzzles.games.merge.MergeEngine
import app.puzzles.games.merge.MergeState
import app.puzzles.games.merge.TileMove
import kotlin.math.PI
import kotlin.math.sin

/** A slide being shown: the board it started from and where each of its tiles goes. */
data class MergeMotion(val from: MergeState, val moves: List<TileMove>)

/**
 * The board, drawn from [state]. While [motion] is set, [slide] (0..1) moves the old tiles to their places;
 * after that [pop] (0..1) pulses the merged tiles and grows the spawned one.
 */
@Composable
fun MergeBoardView(
    state: MergeState,
    actions: List<CustomAccessibilityAction>,
    modifier: Modifier = Modifier,
    motion: MergeMotion? = null,
    slide: () -> Float = { 1f },
    pop: () -> Float = { 1f },
) {
    val colors = LocalPuzzleColors.current
    val measurer = rememberTextMeasurer()
    val summary = MergeEngine.describe(state).summary.resolve()
    Box(modifier.aspectRatio(1f)) {
        Canvas(
            Modifier.matchParentSize().semantics {
                contentDescription = summary
                customActions = actions
            },
        ) {
            val grid = Grid(size.width, state.size)
            drawRoundRect(colors.surfaceContainer, cornerRadius = corner())
            for (cell in state.cells.indices) drawRoundRect(colors.boardBg, grid.topLeft(cell), grid.tile, corner())
            val progress = slide()
            if (motion != null && progress < 1f) {
                drawSliding(motion, progress, grid, colors, measurer)
            } else {
                drawSettled(state, motion, pop(), grid, colors, measurer)
            }
        }
        // One TalkBack node per cell, laid over the drawing.
        Column(Modifier.matchParentSize()) {
            for (row in 0 until state.size) {
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    for (col in 0 until state.size) {
                        val label = MergeEngine.describe(state, CellRef(row, col)).focus!!.resolve()
                        Spacer(Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = label })
                    }
                }
            }
        }
    }
}

private class Grid(width: Float, private val size: Int) {
    private val gap = width / size * GAP
    private val step = (width - gap) / size
    val tile = Size(step - gap, step - gap)

    fun topLeft(cell: Int) = Offset(gap + cell % size * step, gap + cell / size * step)

    private companion object {
        const val GAP = 0.08f
    }
}

private fun DrawScope.corner() = CornerRadius(RadiusTokens.cell.toPx())

private fun DrawScope.drawSliding(
    motion: MergeMotion,
    progress: Float,
    grid: Grid,
    colors: PuzzleColors,
    measurer: TextMeasurer,
) {
    for (move in motion.moves) {
        val start = grid.topLeft(move.from)
        val at = start + (grid.topLeft(move.to) - start) * progress
        drawTile(motion.from.cells[move.from], at, grid.tile, colors, measurer)
    }
}

private fun DrawScope.drawSettled(
    state: MergeState,
    motion: MergeMotion?,
    pop: Float,
    grid: Grid,
    colors: PuzzleColors,
    measurer: TextMeasurer,
) {
    val merged = motion?.moves.orEmpty().filter { it.merged }.map { it.to }.toSet()
    // The spawned tile is on a cell no move ended on.
    val targets = motion?.moves?.map { it.to }?.toSet()
    for ((cell, exponent) in state.cells.withIndex()) {
        if (exponent == 0) continue
        val at = grid.topLeft(cell)
        val factor = when {
            cell in merged -> 1f + POP * sin(pop * PI).toFloat()
            targets != null && cell !in targets -> pop
            else -> 1f
        }
        if (factor <= 0f) continue
        scale(factor, pivot = at + Offset(grid.tile.width / 2, grid.tile.height / 2)) {
            drawTile(exponent, at, grid.tile, colors, measurer)
        }
    }
}

/** The number is the cue; the colour only deepens with it. */
private fun DrawScope.drawTile(exponent: Int, at: Offset, size: Size, colors: PuzzleColors, measurer: TextMeasurer) {
    val depth = (exponent.toFloat() / MergeEngine.GOAL).coerceAtMost(1f)
    val fill = lerp(colors.boardBg, colors.gameMerge, depth)
    drawRoundRect(fill, at, size, corner())
    val text = MergeEngine.tileValue(exponent).toString()
    val height = size.height * if (text.length <= 2) FONT else FONT * 3f / (text.length + 1)
    val style = TextStyle(fontFamily = PuzzleFontFamily, color = readableOn(fill, colors), fontSize = height.toSp(), fontWeight = FontWeight.Bold)
    val layout = measurer.measure(text, style)
    drawText(layout, topLeft = at + Offset((size.width - layout.size.width) / 2, (size.height - layout.size.height) / 2))
}

/** Whichever of the text and surface colours contrasts more with [fill]. */
private fun readableOn(fill: Color, colors: PuzzleColors): Color {
    fun contrast(c: Color) = (maxOf(c.luminance(), fill.luminance()) + 0.05f) / (minOf(c.luminance(), fill.luminance()) + 0.05f)
    return if (contrast(colors.onSurface) >= contrast(colors.surface)) colors.onSurface else colors.surface
}

private const val FONT = 0.42f
private const val POP = 0.12f
