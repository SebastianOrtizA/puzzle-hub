package app.puzzles.games.solitaire.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.puzzles.board.drawHintRing
import app.puzzles.core.engine.game.CellRef
import app.puzzles.design.LocalPuzzleColors
import app.puzzles.design.PuzzleColors
import app.puzzles.games.solitaire.Card
import app.puzzles.games.solitaire.SolitaireAction
import app.puzzles.games.solitaire.SolitaireEngine
import app.puzzles.games.solitaire.SolitaireState
import app.puzzles.games.solitaire.Spot
import kotlin.math.roundToInt

private const val TEXT_CACHE = 32
private const val COLUMNS = 7
private const val GAP = 0.02f
private const val CARD_RATIO = 1.4f
private const val DOWN_STEP = 0.14f
private const val UP_STEP = 0.3f
private const val MIN_TABLEAU_CARDS = 3.2f
private const val FAN = 0.42f

/** What the player has picked up: the top [count] cards of [spot]. */
data class Selection(val spot: Int, val count: Int)

/** Where everything sits for a board [width] pixels wide. A pure function of the width and the state, shared by drawing and touch. */
internal class BoardLayout(width: Float, private val state: SolitaireState) {
    val gap = width * GAP
    val cardW = (width - gap * (COLUMNS - 1)) / COLUMNS
    val cardH = cardW * CARD_RATIO
    val downStep = cardH * DOWN_STEP
    val upStep = cardH * UP_STEP
    val tableauTop = cardH + gap * 3

    fun x(column: Int) = column * (cardW + gap)

    /** The top of the card at [index] of tableau pile [pile]. */
    fun cardTop(pile: Int, index: Int): Float {
        val down = state.down[pile]
        return tableauTop + minOf(index, down) * downStep + maxOf(0, index - down) * upStep
    }

    fun pileBottom(pile: Int) = state.tableau[pile].size.let { n -> if (n == 0) tableauTop + cardH else cardTop(pile, n - 1) + cardH }

    val height: Float get() = maxOf((0 until Spot.TABLEAU_PILES).maxOf { pileBottom(it) }, tableauTop + cardH + upStep * MIN_TABLEAU_CARDS)

}

/**
 * Klondike board: stock and waste top left, the four foundations top right, seven piles below. Touch targets are
 * one clickable node per card strip, which is also what TalkBack walks over.
 *
 * [onTap] gets the tapped [Spot] and how many cards from the tapped one to the top of its pile.
 */
@Composable
fun SolitaireBoardView(
    state: SolitaireState,
    selection: Selection?,
    hint: SolitaireAction?,
    onTap: (spot: Int, count: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPuzzleColors.current
    val text = rememberTextMeasurer(TEXT_CACHE)
    val ranks = stringArrayResource(R.array.solitaire_ranks)
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val widthPx = constraints.maxWidth.toFloat()
        val layout = BoardLayout(widthPx, state)
        val density = LocalDensity.current
        val boardHeight = with(density) { layout.height.toDp() }
        Box(Modifier.fillMaxWidth().height(boardHeight)) {
            Canvas(Modifier.fillMaxSize()) { drawBoard(state, layout, selection, hint, ranks, text, colors) }
            Touch(state, layout, selection, onTap)
        }
    }
}

@Composable
private fun Touch(state: SolitaireState, layout: BoardLayout, selection: Selection?, onTap: (Int, Int) -> Unit) {
    val density = LocalDensity.current
    @Composable
    fun Target(left: Float, top: Float, w: Float, h: Float, spot: Int, index: Int, count: Int) {
        val description = SolitaireEngine.describe(state, CellRef(spot, index)).focus?.resolve().orEmpty()
        Box(
            Modifier
                .offset { IntOffset(left.roundToInt(), top.roundToInt()) }
                .size(with(density) { w.toDp() }, with(density) { h.toDp() })
                .semantics {
                    role = Role.Button
                    contentDescription = description
                    selected = selection != null && selection.spot == spot && count > 0 && count <= selection.count
                }
                .clickable { onTap(spot, count) },
        )
    }
    Target(layout.x(0), 0f, layout.cardW, layout.cardH, Spot.STOCK, 0, 0)
    Target(layout.x(1), 0f, layout.cardW * (1 + 2 * FAN), layout.cardH, Spot.WASTE, 0, 1)
    for (suit in 0 until Card.SUITS) {
        Target(layout.x(3 + suit), 0f, layout.cardW, layout.cardH, Spot.foundation(suit), 0, 1)
    }
    for (pile in 0 until Spot.TABLEAU_PILES) {
        val cards = state.tableau[pile]
        val spot = Spot.tableau(pile)
        if (cards.isEmpty()) {
            Target(layout.x(pile), layout.tableauTop, layout.cardW, layout.cardH, spot, 0, 1)
            continue
        }
        for (index in state.down[pile] until cards.size) {
            val last = index == cards.lastIndex
            val h = if (last) layout.cardH else layout.upStep
            Target(layout.x(pile), layout.cardTop(pile, index), layout.cardW, h, spot, index, cards.size - index)
        }
    }
}

private fun DrawScope.drawBoard(
    state: SolitaireState,
    layout: BoardLayout,
    selection: Selection?,
    hint: SolitaireAction?,
    ranks: Array<String>,
    text: TextMeasurer,
    colors: PuzzleColors,
) {
    val w = layout.cardW
    val h = layout.cardH
    // Stock.
    val stockAt = Offset(layout.x(0), 0f)
    if (state.stock.isNotEmpty()) {
        drawBack(stockAt, w, h, colors)
    } else {
        drawSlot(stockAt, w, h, colors)
        if (state.waste.isNotEmpty()) drawRecycle(stockAt + Offset(w / 2, h / 2), w * 0.22f, colors)
    }
    // Waste: the last few cards fanned out (all of the last drawn three when drawing three).
    val shownWaste = state.waste.takeLast(state.draw.count)
    if (shownWaste.isEmpty()) drawSlot(Offset(layout.x(1), 0f), w, h, colors)
    for ((i, card) in shownWaste.withIndex()) {
        val at = Offset(layout.x(1) + i * w * FAN, 0f)
        val top = i == shownWaste.lastIndex
        drawFace(at, w, h, card, ranks[Card.rank(card)], text, colors, selection?.spot == Spot.WASTE && top, full = top)
    }
    // Foundations.
    for (suit in 0 until Card.SUITS) {
        val at = Offset(layout.x(3 + suit), 0f)
        val n = state.foundation[suit]
        val spot = Spot.foundation(suit)
        if (n == 0) {
            drawSlot(at, w, h, colors)
            drawSuit(suit, at.x + w / 2, at.y + h / 2, w * 0.4f, colors.boardLineMinor)
        } else {
            val card = suit * Card.RANKS + n - 1
            drawFace(at, w, h, card, ranks[Card.rank(card)], text, colors, selection?.spot == spot, full = true)
        }
    }
    // Tableau.
    for (pile in 0 until Spot.TABLEAU_PILES) {
        val cards = state.tableau[pile]
        val spot = Spot.tableau(pile)
        if (cards.isEmpty()) {
            drawSlot(Offset(layout.x(pile), layout.tableauTop), w, h, colors)
            continue
        }
        for ((index, card) in cards.withIndex()) {
            val at = Offset(layout.x(pile), layout.cardTop(pile, index))
            if (index < state.down[pile]) {
                drawBack(at, w, h, colors)
                continue
            }
            val selected = selection != null && selection.spot == spot && index >= cards.size - selection.count
            drawFace(at, w, h, card, ranks[Card.rank(card)], text, colors, selected, full = index == cards.lastIndex)
        }
    }
    for ((spot, count) in hintSpots(hint)) {
        val (at, size) = ringFor(state, layout, spot, count)
        drawHintRing(at, size, colors, cardCorner(w))
    }
}

/** The spots a hint points at and how many cards of each: the run it moves, and the pile or foundation it goes to. */
private fun hintSpots(hint: SolitaireAction?): List<Pair<Int, Int>> = when (hint) {
    null -> emptyList()
    SolitaireAction.DrawCards -> listOf(Spot.STOCK to 1)
    is SolitaireAction.Move -> listOf(hint.from to hint.count, hint.to to 1)
}

private fun ringFor(state: SolitaireState, layout: BoardLayout, spot: Int, count: Int): Pair<Offset, Size> {
    val card = Size(layout.cardW, layout.cardH)
    return when {
        spot == Spot.STOCK -> Offset(layout.x(0), 0f) to card
        spot == Spot.WASTE -> Offset(layout.x(1) + (state.waste.takeLast(state.draw.count).size - 1) * layout.cardW * FAN, 0f) to card
        Spot.isFoundation(spot) -> Offset(layout.x(3 + Spot.suitOf(spot)), 0f) to card
        else -> {
            val pile = Spot.pileOf(spot)
            val index = (state.tableau[pile].size - count).coerceAtLeast(0)
            val top = if (state.tableau[pile].isEmpty()) layout.tableauTop else layout.cardTop(pile, index)
            Offset(layout.x(pile), top) to Size(layout.cardW, layout.pileBottom(pile) - top)
        }
    }
}

/** A circle with a gap, to say that tapping the empty stock turns the waste over. */
private fun DrawScope.drawRecycle(centre: Offset, radius: Float, colors: PuzzleColors) {
    drawArc(
        colors.boardLineMajor,
        startAngle = -60f,
        sweepAngle = 300f,
        useCenter = false,
        topLeft = centre - Offset(radius, radius),
        size = Size(radius * 2, radius * 2),
        style = Stroke(radius * 0.3f),
    )
}
