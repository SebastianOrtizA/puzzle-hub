package app.puzzles.design

import androidx.compose.material3.contentColorFor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** WCAG contrast of the colour pairs the UI actually puts on top of each other, in both themes. */
class TokenContrastTest {
    private val themes = listOf("light" to LightPuzzleColors, "dark" to DarkPuzzleColors)

    @Test fun textIsReadableOnSurfaces() = check(TEXT) { c ->
        val surfaces = listOf(c.surface, c.surfaceContainer, c.surfaceContainerHigh, c.boardBg)
        listOf(c.onSurface, c.onSurfaceVariant, c.primary, c.stateError).flatMap { fg -> surfaces.map { fg to it } } +
            (c.onPrimary to c.primary) + (c.onSurface to c.stateErrorContainer)
    }

    @Test fun digitsAreReadableOnHighlightedCells() = check(TEXT) { c ->
        val cells = listOf(c.boardBg, c.cellSelected, c.cellPeer, c.cellSameValue)
        listOf(c.cellGiven, c.cellUser, c.stateError).flatMap { fg -> cells.map { fg to it } } +
            // Pencil marks only appear in cells without a value.
            listOf(c.cellSelected, c.cellPeer).map { c.onSurfaceVariant to it }
    }

    @Test fun mineNumbersAreReadableOnOpenCells() = check(TEXT) { c ->
        listOf(c.numberN1, c.numberN2, c.numberN3, c.numberN4, c.numberN5, c.numberN6, c.numberN7, c.numberN8).map { it to c.boardBg }
    }

    @Test fun majorBoardLinesStandOut() = check(MAJOR_LINE) { listOf(it.boardLineMajor to it.boardBg) }

    @Test fun minorBoardLinesStandOut() = check(MINOR_LINE) { listOf(it.boardLineMinor to it.boardBg) }

    /** Material derives text colours from background colours, so two roles with one colour can cross over. */
    @Test fun textOnEverySurfaceRoleIsNeutral() {
        for (dark in listOf(false, true)) {
            val scheme = colorScheme(dark)
            val surfaces = listOf(
                scheme.surface,
                scheme.surfaceContainerLowest,
                scheme.surfaceContainerLow,
                scheme.surfaceContainer,
                scheme.surfaceContainerHigh,
                scheme.surfaceContainerHighest,
            )
            for (background in surfaces) {
                val text = scheme.contentColorFor(background)
                assertTrue("dark=$dark: $text on $background", text == scheme.onSurface || text == scheme.onSurfaceVariant)
            }
        }
    }

    private fun check(min: Float, pairs: (PuzzleColors) -> List<Pair<Color, Color>>) {
        val failures = themes.flatMap { (name, colors) ->
            pairs(colors).mapNotNull { (fg, bg) ->
                val a = fg.luminance() + 0.05f
                val b = bg.luminance() + 0.05f
                val ratio = maxOf(a, b) / minOf(a, b)
                if (ratio >= min) null else "$name: $fg on $bg is $ratio:1, needs $min:1"
            }
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    private companion object {
        const val TEXT = 4.5f
        const val MAJOR_LINE = 3f
        const val MINOR_LINE = 1.8f
    }
}
