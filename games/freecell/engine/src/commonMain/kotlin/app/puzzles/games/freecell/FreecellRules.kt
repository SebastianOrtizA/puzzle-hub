@file:Suppress("ReturnCount")

package app.puzzles.games.freecell

import app.puzzles.games.solitaire.Card

/** The pure rules of FreeCell: legality and the result of a move. No randomness. */
object FreecellRules {
    fun isRun(cards: List<Int>) = cards.zipWithNext().all { (a, b) -> Card.rank(a) == Card.rank(b) + 1 && Card.isRed(a) != Card.isRed(b) }

    /** How many cards one move may carry onto [to]: every free cell and empty pile (other than [to]) helps. */
    fun capacity(state: FreecellState, to: Int): Int {
        val freeCells = state.cells.count { it == FreecellState.EMPTY }
        var emptyPiles = state.tableau.count { it.isEmpty() }
        if (Spot.isTableau(to) && state.tableau[Spot.pileOf(to)].isEmpty()) emptyPiles--
        return (freeCells + 1) shl emptyPiles
    }

    /** The top [count] cards at [spot], bottom first, or null if they cannot be taken (foundations give nothing back). */
    fun take(state: FreecellState, spot: Int, count: Int): List<Int>? = when {
        Spot.isCell(spot) -> if (count == 1) state.cells.getOrNull(spot)?.takeIf { it != FreecellState.EMPTY }?.let { listOf(it) } else null
        Spot.isTableau(spot) -> {
            val pile = state.tableau[Spot.pileOf(spot)]
            if (count in 1..pile.size) pile.takeLast(count).takeIf { isRun(it) } else null
        }
        else -> null
    }

    /** Whether [cards] (bottom first) may be put on [to]. */
    fun accepts(state: FreecellState, to: Int, cards: List<Int>): Boolean {
        val first = cards.first()
        return when {
            Spot.isFoundation(to) ->
                cards.size == 1 && Card.suit(first) == Spot.suitOf(to) && Card.rank(first) == state.foundation[Spot.suitOf(to)]
            Spot.isCell(to) -> cards.size == 1 && state.cells.getOrNull(to) == FreecellState.EMPTY
            Spot.isTableau(to) -> {
                if (cards.size > capacity(state, to)) return false
                val top = state.tableau[Spot.pileOf(to)].lastOrNull() ?: return true
                Card.rank(top) == Card.rank(first) + 1 && Card.isRed(top) != Card.isRed(first)
            }
            else -> false
        }
    }

    /** The state after [action], or null if it is illegal. */
    fun apply(state: FreecellState, action: FreecellAction): FreecellState? {
        val (from, to, count) = action as FreecellAction.Move
        if (from == to) return null
        val cards = take(state, from, count) ?: return null
        if (!accepts(state, to, cards)) return null
        val tableau = state.tableau.toMutableList()
        val cells = state.cells.toMutableList()
        val foundation = state.foundation.toMutableList()
        if (Spot.isCell(from)) {
            cells[from] = FreecellState.EMPTY
        } else {
            tableau[Spot.pileOf(from)] =
                tableau[Spot.pileOf(from)].dropLast(count)
        }
        when {
            Spot.isCell(to) -> cells[to] = cards.first()
            Spot.isFoundation(to) -> foundation[Spot.suitOf(to)]++
            else -> tableau[Spot.pileOf(to)] = tableau[Spot.pileOf(to)] + cards
        }
        return state.copy(tableau = tableau, cells = cells, foundation = foundation)
    }

    fun isWon(state: FreecellState) = state.foundation.all { it == Card.RANKS }

    /** A move of a top card (cell or pile) onto its foundation, or null if there is none. */
    fun toFoundation(state: FreecellState): FreecellAction.Move? {
        val sources = List(state.cells.size) { Spot.cell(it) } + List(Spot.PILES) { Spot.tableau(it) }
        for (from in sources) {
            val card = take(state, from, 1)?.first() ?: continue
            val to = Spot.foundation(Card.suit(card))
            if (accepts(state, to, listOf(card))) return FreecellAction.Move(from, to, 1)
        }
        return null
    }

    /** No card sits on a higher one of lower rank in any pile and the cells are empty: the rest only goes up. */
    fun canAutoFinish(state: FreecellState) =
        !isWon(state) && state.tableau.all { pile -> pile.zipWithNext().all { (a, b) -> Card.rank(a) > Card.rank(b) } }

    /** Single-card moves: to a foundation, onto a pile (one empty pile only) or into the first free cell. */
    fun singleMoves(state: FreecellState): List<FreecellAction.Move> {
        val out = ArrayList<FreecellAction.Move>()
        val firstFree = state.cells.indexOf(FreecellState.EMPTY)
        val firstEmptyPile = state.tableau.indexOfFirst { it.isEmpty() }
        val sources = List(state.cells.size) { Spot.cell(it) } + List(Spot.PILES) { Spot.tableau(it) }
        for (from in sources) {
            val cards = take(state, from, 1) ?: continue
            val targets = buildList {
                add(Spot.foundation(Card.suit(cards[0])))
                for (p in 0 until Spot.PILES) if (state.tableau[p].isNotEmpty() || p == firstEmptyPile) add(Spot.tableau(p))
                if (firstFree >= 0 && !Spot.isCell(from)) add(Spot.cell(firstFree))
            }
            for (to in targets) if (to != from && accepts(state, to, cards)) out += FreecellAction.Move(from, to, 1)
        }
        return out
    }
}
