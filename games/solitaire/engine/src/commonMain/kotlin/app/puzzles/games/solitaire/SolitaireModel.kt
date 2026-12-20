package app.puzzles.games.solitaire

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private const val THREE_CARDS = 3

/** How many cards one draw turns over. */
@Serializable
enum class Draw(val count: Int) {
    @SerialName("one")
    ONE(1),

    @SerialName("three")
    THREE(THREE_CARDS),
}

/** Cards are 0..51: `suit * 13 + rank`, rank 0 = ace .. 12 = king. Odd suits are red. */
object Card {
    const val DECK = 52
    const val RANKS = 13
    const val SUITS = 4
    const val KING = 12

    fun suit(card: Int) = card / RANKS
    fun rank(card: Int) = card % RANKS
    fun isRed(card: Int) = suit(card) % 2 == 1
}

/** Where cards can be taken from or put: the waste, a foundation (one per suit) or a tableau pile. */
object Spot {
    const val WASTE = 0

    /** Only for [app.puzzles.core.engine.game.CellRef] focus in `describe`: cards are never moved to or from the stock. */
    const val STOCK = 12
    const val TABLEAU_PILES = 7

    fun foundation(suit: Int) = 1 + suit
    fun tableau(pile: Int) = 1 + Card.SUITS + pile
    fun isFoundation(spot: Int) = spot in 1..Card.SUITS
    fun isTableau(spot: Int) = spot in (1 + Card.SUITS) until (1 + Card.SUITS + TABLEAU_PILES)
    fun suitOf(spot: Int) = spot - 1
    fun pileOf(spot: Int) = spot - 1 - Card.SUITS
}

/**
 * Klondike. Every list holds cards bottom to top. In tableau pile `i` the first `down[i]` cards face down; the
 * rest are face up. [foundation] holds how many cards each suit has (ace upwards). [stock] is face down (its top
 * is the last card), [waste] is face up.
 */
@Serializable
data class SolitaireState(
    @SerialName("draw") val draw: Draw,
    @SerialName("tableau") val tableau: List<List<Int>>,
    @SerialName("down") val down: List<Int>,
    @SerialName("foundation") val foundation: List<Int>,
    @SerialName("stock") val stock: List<Int>,
    @SerialName("waste") val waste: List<Int>,
)

@Serializable
data class SolitaireConfig(val draw: Draw = Draw.ONE)

@Serializable
sealed interface SolitaireAction {
    /** Turns over the next cards of the stock; with the stock empty, turns the waste back into the stock. */
    @Serializable
    @SerialName("draw")
    data object DrawCards : SolitaireAction

    /** Moves the top [count] cards of the [from] spot onto the [to] spot (see [Spot]). */
    @Serializable
    @SerialName("move")
    data class Move(@SerialName("from") val from: Int, @SerialName("to") val to: Int, @SerialName("count") val count: Int = 1) :
        SolitaireAction
}
