package app.puzzles.games.merge.ui

import androidx.compose.ui.graphics.Color
import app.puzzles.design.DarkPuzzleColors
import app.puzzles.design.LightPuzzleColors
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class TileRampTest {
    private val themes = listOf("light" to LightPuzzleColors, "dark" to DarkPuzzleColors)

    private fun distance(a: Color, b: Color) = abs(a.red - b.red) + abs(a.green - b.green) + abs(a.blue - b.blue)

    @Test fun firstTileStandsOutFromAnEmptyCell() {
        for ((name, c) in themes) assertTrue("$name: 2 vs empty", distance(tileFill(1, c), c.boardBg) >= 0.15f)
    }

    @Test fun neighbouringTilesDiffer() {
        for ((name, c) in themes) {
            for (e in 1..13) {
                val d = distance(tileFill(e, c), tileFill(e + 1, c))
                assertTrue("$name: $e vs ${e + 1} distance $d", d >= 0.07f)
            }
        }
    }

    @Test fun numbersAreReadableOnEveryTile() {
        for ((name, c) in themes) {
            for (e in 1..16) {
                val fill = tileFill(e, c)
                val ratio = contrast(readableOn(fill, c), fill)
                assertTrue("$name: tile $e text contrast $ratio", ratio >= 4.5f)
            }
        }
    }
}
