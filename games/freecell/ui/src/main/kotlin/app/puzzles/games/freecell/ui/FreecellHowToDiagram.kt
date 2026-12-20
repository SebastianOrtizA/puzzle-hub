package app.puzzles.games.freecell.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import app.puzzles.design.LocalPuzzleColors
import app.puzzles.games.solitaire.ui.drawFace
import app.puzzles.games.solitaire.ui.drawSlot
import app.puzzles.games.solitaire.ui.R as CardR

private const val SPADES = 0
private const val HEARTS = 1
private const val TEXT_CACHE = 8
private val DIAGRAM_WIDTH = 220.dp
private val DIAGRAM_HEIGHT = 130.dp

private fun card(suit: Int, rank: Int) = suit * 13 + rank

/** A free cell holding a card, an empty one, and a pile built down in alternating colours (8 of spades, 7 of hearts, 6 of spades). */
@Composable
internal fun FreecellHowToDiagram() {
    val description = stringResource(R.string.freecell_help_diagram)
    val colors = LocalPuzzleColors.current
    val ranks = stringArrayResource(CardR.array.solitaire_ranks)
    val text = rememberTextMeasurer(TEXT_CACHE)
    Canvas(Modifier.width(DIAGRAM_WIDTH).height(DIAGRAM_HEIGHT).semantics { contentDescription = description }.clearAndSetSemantics {}) {
        val w = size.width * 0.2f
        val h = w * 1.4f
        val step = h * 0.3f
        drawFace(Offset(0f, 0f), w, h, card(HEARTS, 11), ranks[11], text, colors, selected = false, full = true)
        drawSlot(Offset(w * 1.2f, 0f), w, h, colors)
        val pile = Offset(size.width - w, 0f)
        val run = listOf(card(SPADES, 7), card(HEARTS, 6), card(SPADES, 5))
        for ((i, c) in run.withIndex()) {
            drawFace(pile + Offset(0f, step * i), w, h, c, ranks[c % 13], text, colors, selected = false, full = i == run.lastIndex)
        }
    }
}
