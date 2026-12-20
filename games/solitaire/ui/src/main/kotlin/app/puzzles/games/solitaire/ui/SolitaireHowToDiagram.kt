package app.puzzles.games.solitaire.ui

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

private const val SPADES = 0
private const val HEARTS = 1
private const val TEXT_CACHE = 8
private val DIAGRAM_WIDTH = 200.dp
private val DIAGRAM_HEIGHT = 170.dp

private fun card(suit: Int, rank: Int) = suit * 13 + rank

/** A pile built down in alternating colours (8 of spades, 7 of hearts, 6 of spades over a face-down card) and a foundation with the ace of hearts. */
@Composable
internal fun SolitaireHowToDiagram() {
    val description = stringResource(R.string.solitaire_help_diagram)
    val colors = LocalPuzzleColors.current
    val ranks = stringArrayResource(R.array.solitaire_ranks)
    val text = rememberTextMeasurer(TEXT_CACHE)
    Canvas(Modifier.width(DIAGRAM_WIDTH).height(DIAGRAM_HEIGHT).semantics { contentDescription = description }.clearAndSetSemantics {}) {
        val w = size.width * 0.3f
        val h = w * 1.4f
        val step = h * 0.3f
        // Foundation: a slot with the ace of hearts.
        val foundation = Offset(size.width - w, 0f)
        drawFace(foundation, w, h, card(HEARTS, 0), ranks[0], text, colors, selected = false, full = true)
        // Pile: one card face down, then three face up, each a rank lower and the other colour.
        val pile = Offset(0f, 0f)
        drawBack(pile, w, h, colors)
        val run = listOf(card(SPADES, 7), card(HEARTS, 6), card(SPADES, 5))
        for ((i, c) in run.withIndex()) {
            drawFace(pile + Offset(0f, step * (i + 1)), w, h, c, ranks[c % 13], text, colors, selected = false, full = i == run.lastIndex)
        }
    }
}
