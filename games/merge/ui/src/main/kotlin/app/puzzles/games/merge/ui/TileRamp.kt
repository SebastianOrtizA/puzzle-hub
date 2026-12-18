package app.puzzles.games.merge.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import app.puzzles.design.PuzzleColors

// Exponents 1..LIGHT_TILES tint the empty cell towards the accent; the rest start at the accent and move
// towards the text colour. The band in between is skipped on purpose: it is where neither text colour reads well.
private const val LIGHT_TILES = 6
private const val LIGHT_FIRST = 0.12f
private const val LIGHT_STEP = 0.07f
private const val DEEP_FIRST = 0.1f
private const val DEEP_STEP = 0.12f
private const val DEEP_MAX = 0.94f

/**
 * Tile colour, distinct for every value up to well past the goal (2048, 4096 and 8192 differ too).
 * The number is the cue; this only helps the eye.
 */
internal fun tileFill(exponent: Int, colors: PuzzleColors): Color {
    val step = (exponent - 1).coerceAtLeast(0)
    if (step < LIGHT_TILES) return lerp(colors.boardBg, colors.gameMerge, LIGHT_FIRST + LIGHT_STEP * step)
    return lerp(colors.gameMerge, colors.onSurface, (DEEP_FIRST + DEEP_STEP * (step - LIGHT_TILES)).coerceAtMost(DEEP_MAX))
}

/** Whichever of the text and surface colours contrasts more with [fill]. */
internal fun readableOn(fill: Color, colors: PuzzleColors): Color =
    if (contrast(colors.onSurface, fill) >= contrast(colors.surface, fill)) colors.onSurface else colors.surface

internal fun contrast(a: Color, b: Color) = (maxOf(a.luminance(), b.luminance()) + 0.05f) / (minOf(a.luminance(), b.luminance()) + 0.05f)
