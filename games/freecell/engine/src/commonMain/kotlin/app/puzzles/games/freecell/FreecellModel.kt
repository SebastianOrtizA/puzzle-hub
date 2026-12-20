@file:Suppress("MagicNumber")

package app.puzzles.games.freecell

import app.puzzles.games.solitaire.Card
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** How many free cells the game has: fewer is harder. */
@Serializable
enum class Cells(val count: Int) {
    @SerialName("four")
    FOUR(4),

    @SerialName("three")
    THREE(3),
}

/**
 * Where cards can be taken from or put: a free cell (0..3), a foundation (one per suit) or a tableau pile.
 * With three cells, spot 3 is simply never used.
 */
object Spot {
    const val MAX_CELLS = 4
    const val PILES = 8

    fun cell(i: Int) = i
    fun foundation(suit: Int) = MAX_CELLS + suit
    fun tableau(pile: Int) = MAX_CELLS + Card.SUITS + pile
    fun isCell(spot: Int) = spot in 0 until MAX_CELLS
    fun isFoundation(spot: Int) = spot in MAX_CELLS until MAX_CELLS + Card.SUITS
    fun isTableau(spot: Int) = spot in (MAX_CELLS + Card.SUITS) until (MAX_CELLS + Card.SUITS + PILES)
    fun suitOf(spot: Int) = spot - MAX_CELLS
    fun pileOf(spot: Int) = spot - MAX_CELLS - Card.SUITS
}

/**
 * FreeCell. Every card is face up. Tableau piles hold cards bottom to top; [cells] has one entry per free cell
 * ([EMPTY] or a card); [foundation] holds how many cards each suit has (ace upwards).
 */
@Serializable
data class FreecellState(
    @SerialName("cells_mode") val mode: Cells,
    @SerialName("tableau") val tableau: List<List<Int>>,
    @SerialName("cells") val cells: List<Int>,
    @SerialName("foundation") val foundation: List<Int>,
) {
    companion object {
        const val EMPTY = -1
    }
}

@Serializable
data class FreecellConfig(val cells: Cells = Cells.FOUR)

@Serializable
sealed interface FreecellAction {
    /** Moves the top [count] cards of the [from] spot onto the [to] spot (see [Spot]). More than one card needs a run. */
    @Serializable
    @SerialName("move")
    data class Move(@SerialName("from") val from: Int, @SerialName("to") val to: Int, @SerialName("count") val count: Int = 1) :
        FreecellAction
}
