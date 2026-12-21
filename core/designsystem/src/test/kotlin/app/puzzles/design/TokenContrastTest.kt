package app.puzzles.design

import androidx.compose.material3.contentColorFor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** WCAG contrast of the colour pairs the UI actually puts on top of each other, in both themes. */
class TokenContrastTest {
    private val standard = listOf("light" to LightPuzzleColors, "dark" to DarkPuzzleColors)
    private val highContrast = listOf("high contrast light" to HighContrastLightPuzzleColors, "high contrast dark" to HighContrastDarkPuzzleColors)

    @Test fun textIsReadableOnSurfaces() = check(TEXT, TEXT_HC) { c ->
        val surfaces = listOf(c.surface, c.surfaceContainer, c.surfaceContainerHigh, c.boardBg)
        listOf(c.onSurface, c.onSurfaceVariant, c.primary, c.stateError).flatMap { fg -> surfaces.map { fg to it } } +
            (c.onPrimary to c.primary) + (c.onSurface to c.stateErrorContainer)
    }

    @Test fun digitsAreReadableOnHighlightedCells() = check(TEXT, TEXT_HC) { c ->
        val cells = listOf(c.boardBg, c.cellSelected, c.cellPeer, c.cellSameValue)
        listOf(c.cellGiven, c.cellUser, c.stateError).flatMap { fg -> cells.map { fg to it } } +
            // Pencil marks only appear in cells without a value.
            listOf(c.cellSelected, c.cellPeer).map { c.onSurfaceVariant to it }
    }

    @Test fun mineNumbersAreReadableOnOpenCells() = check(TEXT, TEXT_HC) { c ->
        listOf(c.numberN1, c.numberN2, c.numberN3, c.numberN4, c.numberN5, c.numberN6, c.numberN7, c.numberN8).map { it to c.boardBg }
    }

    /** Stars and crosses are drawn in the given-cell colour over every region tint. */
    @Test fun regionTintsKeepCellMarksReadable() = check(TEXT, TEXT_HC) { c ->
        listOf(c.regionR0, c.regionR1, c.regionR2, c.regionR3, c.regionR4, c.regionR5, c.regionR6, c.regionR7, c.regionR8, c.regionR9).map { c.cellGiven to it }
    }

    /** Pegs carry a symbol in the given-cell colour. */
    @Test fun pegsKeepSymbolsReadable() = check(TEXT, TEXT_HC) { c ->
        listOf(c.pegP0, c.pegP1, c.pegP2, c.pegP3, c.pegP4, c.pegP5, c.pegP6, c.pegP7).map { c.cellGiven to it }
    }

    /** Game colours are text on the Hub (the daily label) as well as a bar and a thumbnail. */
    @Test fun gameColoursAreReadableOnSurfaces() = check(TEXT, TEXT_HC) { c ->
        listOf(c.gameSudoku, c.gameMines, c.gameMerge, c.gameSwitches, c.gameBinary, c.gamePixel, c.gameSolitaire, c.gameStars, c.gameFreecell, c.gameCodebreaker, c.gameKiller).flatMap { fg -> listOf(c.surface, c.surfaceContainer).map { fg to it } }
    }

    @Test fun majorBoardLinesStandOut() = check(MAJOR_LINE, MAJOR_LINE_HC) { listOf(it.boardLineMajor to it.boardBg) }

    @Test fun minorBoardLinesStandOut() = check(MINOR_LINE, MINOR_LINE_HC) { listOf(it.boardLineMinor to it.boardBg) }

    /** Material derives text colours from background colours, so two roles with one colour can cross over. */
    @Test fun textOnEverySurfaceRoleIsNeutral() {
        for ((dark, hc) in listOf(false to false, true to false, false to true, true to true)) {
            val scheme = colorScheme(dark, hc)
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
                assertTrue("dark=$dark highContrast=$hc: $text on $background", text == scheme.onSurface || text == scheme.onSurfaceVariant)
            }
        }
    }

    private fun check(min: Float, minHighContrast: Float, pairs: (PuzzleColors) -> List<Pair<Color, Color>>) {
        val failures = (standard.map { Triple(it.first, it.second, min) } + highContrast.map { Triple(it.first, it.second, minHighContrast) }).flatMap { (name, colors, need) ->
            pairs(colors).mapNotNull { (fg, bg) ->
                val a = fg.luminance() + 0.05f
                val b = bg.luminance() + 0.05f
                val ratio = maxOf(a, b) / minOf(a, b)
                if (ratio >= need) null else "$name: $fg on $bg is $ratio:1, needs $need:1"
            }
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    private companion object {
        const val TEXT = 4.5f
        const val MAJOR_LINE = 3f
        const val MINOR_LINE = 1.8f
        // High contrast: AAA text, and lines that are easy to see for low vision.
        const val TEXT_HC = 7f
        const val MAJOR_LINE_HC = 7f
        const val MINOR_LINE_HC = 4.5f
    }
}
