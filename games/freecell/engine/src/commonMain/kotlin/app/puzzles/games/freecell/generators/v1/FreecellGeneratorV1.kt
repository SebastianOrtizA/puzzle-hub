@file:Suppress("ReturnCount", "CyclomaticComplexMethod", "NestedBlockDepth", "MagicNumber", "LoopWithTooManyJumpStatements")

package app.puzzles.games.freecell.generators.v1

import app.puzzles.core.engine.random.Pcg32
import app.puzzles.core.engine.random.SplitMix64
import app.puzzles.games.freecell.Cells
import app.puzzles.games.freecell.FreecellAction
import app.puzzles.games.freecell.FreecellRules
import app.puzzles.games.freecell.FreecellState
import app.puzzles.games.freecell.Spot
import app.puzzles.games.solitaire.Card

/**
 * FROZEN once released: never edit, add a `v2` package instead. Shuffles with [Pcg32], deals the usual way
 * (card `i` goes to pile `i % 8`, all face up) and keeps the first deal that [Solver] wins within [NODE_BUDGET]
 * nodes, so every deal is known to be winnable.
 */
object FreecellGeneratorV1 {
    private const val STREAM = 7L
    internal const val NODE_BUDGET = 40_000
    private const val MAX_DEALS = 100

    fun generate(cells: Cells, seed: Long): FreecellState {
        val rng = Pcg32(SplitMix64(seed).nextLong(), STREAM)
        var deal = deal(cells, shuffled(rng))
        repeat(MAX_DEALS) {
            if (Solver(NODE_BUDGET).solve(deal) != null) return deal
            deal = deal(cells, shuffled(rng))
        }
        return deal
    }

    private fun shuffled(rng: Pcg32): IntArray = IntArray(Card.DECK) { it }.also { rng.shuffle(it) }

    internal fun deal(cells: Cells, cards: IntArray): FreecellState = FreecellState(
        mode = cells,
        tableau = List(Spot.PILES) { p -> cards.filterIndexed { i, _ -> i % Spot.PILES == p } },
        cells = List(cells.count) { FreecellState.EMPTY },
        foundation = List(Card.SUITS) { 0 },
    )
}

/**
 * Greedy best-first search over single-card moves (cards that are safe to send up go at once), with a node limit.
 * Positions that differ only in the order of the piles are the same node.
 */
internal class Solver(private val budget: Int) {
    private class Node(val state: FreecellState, val parent: Node?, val moves: List<FreecellAction.Move>)

    /** The moves that win from [start], or null if none was found within the budget. */
    fun solve(start: FreecellState): List<FreecellAction>? {
        val seen = HashSet<Long>()
        val heap = Heap()
        val (settled, forcedFirst) = settle(start)
        val root = Node(settled, null, forcedFirst)
        heap.add(score(root.state), root)
        seen.add(key(root.state))
        var nodes = 0
        while (heap.size > 0 && nodes++ < budget) {
            val node = heap.pop()
            if (FreecellRules.isWon(node.state)) return path(node)
            for (move in FreecellRules.singleMoves(node.state)) {
                val applied = FreecellRules.apply(node.state, move) ?: continue
                val (next, forced) = settle(applied)
                if (!seen.add(key(next))) continue
                heap.add(score(next), Node(next, node, listOf(move) + forced))
            }
        }
        return null
    }

    private fun path(end: Node): List<FreecellAction> {
        val out = ArrayList<List<FreecellAction.Move>>()
        var n: Node? = end
        while (n != null) {
            out += n.moves
            n = n.parent
        }
        return out.reversed().flatten()
    }

    /** Sends every safe card up to its foundation. */
    private fun settle(state: FreecellState): Pair<FreecellState, List<FreecellAction.Move>> {
        var s = state
        val moves = ArrayList<FreecellAction.Move>()
        while (true) {
            val move = safeToFoundation(s) ?: break
            s = FreecellRules.apply(s, move) ?: break
            moves += move
        }
        return s to moves
    }

    private fun safeToFoundation(s: FreecellState): FreecellAction.Move? {
        val sources = List(s.cells.size) { Spot.cell(it) } + List(Spot.PILES) { Spot.tableau(it) }
        for (from in sources) {
            val card = FreecellRules.take(s, from, 1)?.first() ?: continue
            val suit = Card.suit(card)
            val rank = Card.rank(card)
            if (rank != s.foundation[suit]) continue
            val safe =
                rank <= 1 ||
                    (0 until Card.SUITS).filter { Card.isRed(it * Card.RANKS) != Card.isRed(card) }.all { s.foundation[it] >= rank }
            if (safe) return FreecellAction.Move(from, Spot.foundation(suit), 1)
        }
        return null
    }

    /** Lower is closer to a win: cards left, cards sitting on the next card a foundation needs, badly built piles, full cells. */
    private fun score(s: FreecellState): Int {
        var h = (Card.DECK - s.foundation.sum()) * 10
        for (pile in s.tableau) {
            var good = 0
            while (good < pile.size && (good == 0 || FreecellRules.isRun(listOf(pile[good - 1], pile[good])))) good++
            h += (pile.size - good) * 3
        }
        for (suit in 0 until Card.SUITS) {
            val need = suit * Card.RANKS + s.foundation[suit]
            if (s.foundation[suit] == Card.RANKS) continue
            for (pile in s.tableau) {
                val at = pile.indexOf(need)
                if (at >= 0) h += (pile.size - at - 1) * 4
            }
        }
        h += s.cells.count { it != FreecellState.EMPTY } * 6
        h -= s.tableau.count { it.isEmpty() } * 6
        return h
    }

    private fun key(s: FreecellState): Long {
        fun mix(h: Long, v: Long) = (h xor v) * 1099511628211L
        val piles = s.tableau.map { pile -> pile.fold(-3750763034362895579L) { h, c -> mix(h, c.toLong()) } }.sorted()
        var h = -3750763034362895579L
        for (p in piles) h = mix(h, p)
        for (c in s.cells.sorted()) h = mix(h, c.toLong() + 100)
        for (f in s.foundation) h = mix(h, f.toLong() + 200)
        return h
    }

    /** A binary min-heap on the score; ties are broken by insertion order so the search is deterministic. */
    private class Heap {
        private val scores = ArrayList<Long>()
        private val items = ArrayList<Node>()
        private var counter = 0L
        val size get() = items.size

        fun add(score: Int, node: Node) {
            scores += score.toLong() * 1_000_000_000L + counter++
            items += node
            var i = items.lastIndex
            while (i > 0) {
                val p = (i - 1) / 2
                if (scores[p] <= scores[i]) break
                swap(i, p)
                i = p
            }
        }

        fun pop(): Node {
            val top = items[0]
            val last = items.lastIndex
            swap(0, last)
            items.removeAt(last)
            scores.removeAt(last)
            var i = 0
            while (true) {
                val l = 2 * i + 1
                val r = l + 1
                var m = i
                if (l < items.size && scores[l] < scores[m]) m = l
                if (r < items.size && scores[r] < scores[m]) m = r
                if (m == i) break
                swap(i, m)
                i = m
            }
            return top
        }

        private fun swap(a: Int, b: Int) {
            val s = scores[a]
            scores[a] = scores[b]
            scores[b] = s
            val n = items[a]
            items[a] = items[b]
            items[b] = n
        }
    }
}
