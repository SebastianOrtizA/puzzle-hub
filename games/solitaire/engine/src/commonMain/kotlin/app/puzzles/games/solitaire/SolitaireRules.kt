@file:Suppress("ReturnCount")

package app.puzzles.games.solitaire

/** The pure rules of Klondike: legality and the result of an action. No randomness. */
object SolitaireRules {
    /** The top [count] cards at [spot], bottom first, or null if they cannot be taken. */
    fun take(state: SolitaireState, spot: Int, count: Int): List<Int>? = when {
        spot == Spot.WASTE -> if (count == 1) state.waste.lastOrNull()?.let { listOf(it) } else null
        Spot.isFoundation(spot) -> {
            val have = state.foundation[Spot.suitOf(spot)]
            if (count == 1 && have > 0) listOf(Spot.suitOf(spot) * Card.RANKS + have - 1) else null
        }
        Spot.isTableau(spot) -> {
            val pile = state.tableau[Spot.pileOf(spot)]
            if (count in 1..(pile.size - state.down[Spot.pileOf(spot)])) pile.takeLast(count) else null
        }
        else -> null
    }

    /** Whether [cards] (bottom first) may be put on [to]. */
    fun accepts(state: SolitaireState, to: Int, cards: List<Int>): Boolean {
        val first = cards.first()
        if (Spot.isFoundation(to)) {
            return cards.size == 1 && Card.suit(first) == Spot.suitOf(to) && Card.rank(first) == state.foundation[Spot.suitOf(to)]
        }
        if (!Spot.isTableau(to)) return false
        val pile = state.tableau[Spot.pileOf(to)]
        val top = pile.lastOrNull() ?: return Card.rank(first) == Card.KING
        return Card.rank(top) == Card.rank(first) + 1 && Card.isRed(top) != Card.isRed(first)
    }

    /** The state after [action], or null if it is illegal. A tableau pile left with only face-down cards turns one up. */
    fun apply(state: SolitaireState, action: SolitaireAction): SolitaireState? = when (action) {
        SolitaireAction.DrawCards -> drawCards(state)
        is SolitaireAction.Move -> move(state, action)
    }

    private fun drawCards(state: SolitaireState): SolitaireState? = when {
        state.stock.isNotEmpty() -> {
            val n = minOf(state.draw.count, state.stock.size)
            state.copy(stock = state.stock.dropLast(n), waste = state.waste + state.stock.takeLast(n).reversed())
        }
        state.waste.isNotEmpty() -> state.copy(stock = state.waste.reversed(), waste = emptyList())
        else -> null
    }

    private fun move(state: SolitaireState, action: SolitaireAction.Move): SolitaireState? {
        val (from, to, count) = action
        if (from == to) return null
        val cards = take(state, from, count) ?: return null
        if (!accepts(state, to, cards)) return null
        var next = remove(state, from, count)
        next = when {
            Spot.isFoundation(to) -> next.copy(foundation = next.foundation.toMutableList().also { it[Spot.suitOf(to)]++ })
            else -> {
                val tableau = next.tableau.toMutableList()
                tableau[Spot.pileOf(to)] = tableau[Spot.pileOf(to)] + cards
                next.copy(tableau = tableau)
            }
        }
        return next
    }

    private fun remove(state: SolitaireState, spot: Int, count: Int): SolitaireState = when {
        spot == Spot.WASTE -> state.copy(waste = state.waste.dropLast(1))
        Spot.isFoundation(spot) -> state.copy(foundation = state.foundation.toMutableList().also { it[Spot.suitOf(spot)]-- })
        else -> {
            val i = Spot.pileOf(spot)
            val pile = state.tableau[i].dropLast(count)
            val tableau = state.tableau.toMutableList().also { it[i] = pile }
            val down = state.down.toMutableList()
            if (pile.isNotEmpty() && down[i] == pile.size) down[i] = pile.size - 1
            state.copy(tableau = tableau, down = down)
        }
    }

    /** A move of a top card (waste or tableau) onto its foundation, or null if there is none. */
    fun toFoundation(state: SolitaireState): SolitaireAction.Move? {
        val sources = listOf(Spot.WASTE) + List(Spot.TABLEAU_PILES) { Spot.tableau(it) }
        for (from in sources) {
            val card = take(state, from, 1)?.first() ?: continue
            val to = Spot.foundation(Card.suit(card))
            if (accepts(state, to, listOf(card))) return SolitaireAction.Move(from, to, 1)
        }
        return null
    }

    /** Every card is face up and the stock and waste are empty: the rest is only moving cards up. */
    fun canAutoFinish(state: SolitaireState) = state.stock.isEmpty() && state.waste.isEmpty() && state.down.all { it == 0 } && !isWon(state)

    fun isWon(state: SolitaireState) = state.foundation.all { it == Card.RANKS }

    /** Every legal move that is not a draw, plus [SolitaireAction.DrawCards] last if it is legal. */
    fun moves(state: SolitaireState): List<SolitaireAction> {
        val out = ArrayList<SolitaireAction>()
        val sources = ArrayList<Pair<Int, Int>>() // spot to the number of cards that could move
        sources += Spot.WASTE to 1
        for (i in 0 until Spot.TABLEAU_PILES) sources += Spot.tableau(i) to (state.tableau[i].size - state.down[i])
        for ((spot, max) in sources) {
            for (count in 1..max) {
                val cards = take(state, spot, count) ?: continue
                for (to in 1..Spot.tableau(Spot.TABLEAU_PILES - 1)) {
                    if (to != spot && accepts(state, to, cards)) out += SolitaireAction.Move(spot, to, count)
                }
            }
        }
        if (drawCards(state) != null) out += SolitaireAction.DrawCards
        return out
    }
}
