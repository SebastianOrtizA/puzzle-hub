@file:Suppress("ReturnCount", "CyclomaticComplexMethod", "NestedBlockDepth")

package app.puzzles.games.solitaire.generators.v1

import app.puzzles.core.engine.random.Pcg32
import app.puzzles.core.engine.random.SplitMix64
import app.puzzles.games.solitaire.Card
import app.puzzles.games.solitaire.Draw
import app.puzzles.games.solitaire.SolitaireAction
import app.puzzles.games.solitaire.SolitaireRules
import app.puzzles.games.solitaire.SolitaireState
import app.puzzles.games.solitaire.Spot

/**
 * FROZEN once released: never edit, add a `v2` package instead. Shuffles with [Pcg32] and deals the usual way
 * (pile `i` gets `i + 1` cards, the last face up, the rest is the stock), and keeps the first deal that [Solver]
 * wins within [NODE_BUDGET] nodes, so every deal is known to be winnable.
 */
object SolitaireGeneratorV1 {
    private const val STREAM = 5L
    internal const val NODE_BUDGET = 60_000
    private const val MAX_DEALS = 200

    fun generate(draw: Draw, seed: Long): SolitaireState {
        val rng = Pcg32(SplitMix64(seed).nextLong(), STREAM)
        var deal = deal(draw, shuffled(rng))
        repeat(MAX_DEALS) {
            if (Solver(NODE_BUDGET).solve(deal, allowShuffling = false) != null) return deal
            deal = deal(draw, shuffled(rng))
        }
        return deal
    }

    private fun shuffled(rng: Pcg32): IntArray = IntArray(Card.DECK) { it }.also { rng.shuffle(it) }

    internal fun deal(draw: Draw, cards: IntArray): SolitaireState {
        var next = 0
        val tableau = List(Spot.TABLEAU_PILES) { i -> List(i + 1) { cards[next++] } }
        return SolitaireState(
            draw = draw,
            tableau = tableau,
            down = List(Spot.TABLEAU_PILES) { it },
            foundation = List(Card.SUITS) { 0 },
            stock = cards.drop(next).reversed(),
            waste = emptyList(),
        )
    }
}

/** Depth-first search with a visited set and a node limit; moves that expose cards or reach the foundations come first. */
internal class Solver(private val budget: Int) {
    private var nodes = 0
    private var shuffling = false
    private val seen = HashSet<Long>()
    private val path = ArrayList<SolitaireAction>()

    /**
     * The moves that win from [start], or null if none was found within the budget. A first search leaves out
     * tableau moves that reveal nothing (they are reversible, and a hint that follows them can go in circles);
     * a second search allows them (unless [allowShuffling] is off, as when dealing: a deal must win without them).
     */
    fun solve(start: SolitaireState, allowShuffling: Boolean = true): List<SolitaireAction>? {
        for (phase in if (allowShuffling) listOf(false, true) else listOf(false)) {
            nodes = 0
            shuffling = phase
            seen.clear()
            path.clear()
            if (dfs(start)) return path.toList()
        }
        return null
    }

    private fun dfs(state: SolitaireState): Boolean {
        if (SolitaireRules.isWon(state)) return true
        if (++nodes > budget || !seen.add(hash(state))) return false
        for (move in ordered(state)) {
            val next = SolitaireRules.apply(state, move) ?: continue
            path += move
            if (dfs(next)) return true
            path.removeAt(path.lastIndex)
            if (nodes > budget) return false
        }
        return false
    }

    private fun ordered(state: SolitaireState): List<SolitaireAction> {
        val moves = SolitaireRules.moves(state).filter { useful(state, it) && (shuffling || priority(state, it) != SHUFFLE) }
        return moves.sortedBy { priority(state, it) }
    }

    /** Skips moves that only shuffle a pile whose bottom card is already a king onto an empty pile. */
    private fun useful(state: SolitaireState, move: SolitaireAction): Boolean {
        if (move !is SolitaireAction.Move) return true
        if (!Spot.isTableau(move.from)) return true
        val i = Spot.pileOf(move.from)
        val pile = state.tableau[i]
        val wholePile = pile.size - move.count == 0 && state.down[i] == 0
        return !(wholePile && Spot.isTableau(move.to) && state.tableau[Spot.pileOf(move.to)].isEmpty())
    }

    private fun priority(state: SolitaireState, move: SolitaireAction): Int {
        if (move !is SolitaireAction.Move) return DRAW
        if (Spot.isFoundation(move.to)) return FOUNDATION
        if (Spot.isTableau(move.from)) {
            val i = Spot.pileOf(move.from)
            if (state.down[i] > 0 && state.tableau[i].size - state.down[i] == move.count) return REVEAL
        }
        return if (move.from == Spot.WASTE) FROM_WASTE else SHUFFLE
    }

    private fun hash(state: SolitaireState): Long {
        var h = FNV_OFFSET
        fun mix(v: Int) {
            h = (h xor v.toLong()) * FNV_PRIME
        }
        for (pile in state.tableau) {
            pile.forEach(::mix)
            mix(SEPARATOR)
        }
        state.down.forEach(::mix)
        state.foundation.forEach(::mix)
        mix(SEPARATOR)
        state.stock.forEach(::mix)
        mix(SEPARATOR)
        state.waste.forEach(::mix)
        return h
    }

    private companion object {
        const val FOUNDATION = 0
        const val REVEAL = 1
        const val FROM_WASTE = 2
        const val SHUFFLE = 3
        const val DRAW = 4
        const val SEPARATOR = 99
        const val FNV_OFFSET = -3750763034362895579L
        const val FNV_PRIME = 1099511628211L
    }
}
