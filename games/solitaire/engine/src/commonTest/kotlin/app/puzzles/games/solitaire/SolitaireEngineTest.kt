package app.puzzles.games.solitaire

import app.puzzles.core.engine.game.GameEvent
import app.puzzles.games.solitaire.generators.v1.Solver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SolitaireEngineTest {
    private fun game(draw: Draw, seed: Long) = SolitaireEngine.newGame(SolitaireConfig(draw), seed)

    private fun cards(s: SolitaireState) = (s.tableau.flatten() + s.stock + s.waste).sorted() +
        s.foundation.flatMapIndexed { suit, n -> List(n) { suit * 13 + it } }

    @Test fun aDealUsesEveryCardOnce() {
        for (draw in Draw.entries) {
            val s = game(draw, 3)
            assertEquals((0 until 52).toList(), cards(s).sorted())
            assertEquals(List(7) { it + 1 }, s.tableau.map { it.size })
            assertEquals(24, s.stock.size)
        }
    }

    @Test fun theSameSeedGivesTheSameDeal() {
        assertEquals(game(Draw.THREE, 42), game(Draw.THREE, 42))
    }

    @Test fun everyDealIsWinnableByFollowingHints() {
        for (draw in Draw.entries) {
            for (seed in 0L until 6L) {
                var s = game(draw, seed)
                var steps = 0
                while (!SolitaireEngine.isSolved(s) && steps++ < 2000) {
                    val hint = assertNotNull(SolitaireEngine.hint(s), "$draw seed $seed step $steps")
                    s = SolitaireEngine.reduce(s, hint.action).state
                    assertEquals(52, cards(s).size)
                }
                assertTrue(SolitaireEngine.isSolved(s), "$draw seed $seed")
            }
        }
    }

    @Test fun drawTurnsCardsOverAndRecycles() {
        val s = game(Draw.THREE, 1)
        val a = SolitaireEngine.reduce(s, SolitaireAction.DrawCards).state
        assertEquals(21, a.stock.size)
        assertEquals(s.stock.takeLast(3).reversed(), a.waste)
        var t = s
        repeat(8) { t = SolitaireEngine.reduce(t, SolitaireAction.DrawCards).state }
        assertTrue(t.stock.isEmpty() && t.waste.size == 24)
        t = SolitaireEngine.reduce(t, SolitaireAction.DrawCards).state
        assertEquals(24, t.stock.size)
        assertEquals(s.stock, t.stock)
    }

    @Test fun illegalMovesAreRejectedAndLeaveTheStateAlone() {
        val s = game(Draw.ONE, 1)
        val r = SolitaireEngine.reduce(s, SolitaireAction.Move(Spot.WASTE, Spot.tableau(0)))
        assertTrue(r.isRejected)
        assertEquals(s, r.state)
        assertTrue(SolitaireEngine.reduce(s, SolitaireAction.Move(Spot.tableau(0), Spot.tableau(0))).isRejected)
    }

    @Test fun movingTheTopFaceUpCardTurnsTheNextOneUp() {
        // Pile 0: 7 of hearts (face up). Pile 1: 8 of spades face down, 6 of clubs face up... build by hand.
        val seven = 1 * 13 + 6 // red
        val eight = 0 * 13 + 7 // black
        val s = SolitaireState(
            Draw.ONE,
            tableau = listOf(listOf(eight), listOf(40, seven)) + List(5) { emptyList() },
            down = listOf(0, 1, 0, 0, 0, 0, 0),
            foundation = listOf(0, 0, 0, 0),
            stock = emptyList(),
            waste = emptyList(),
        )
        val r = SolitaireEngine.reduce(s, SolitaireAction.Move(Spot.tableau(1), Spot.tableau(0)))
        assertEquals(listOf(eight, seven), r.state.tableau[0])
        assertEquals(listOf(40), r.state.tableau[1])
        assertEquals(0, r.state.down[1])
    }

    @Test fun onlyKingsGoOnEmptyPiles() {
        val s = SolitaireState(
            Draw.ONE,
            tableau = listOf(listOf(11), listOf(12)) + List(5) { emptyList() },
            down = List(7) { 0 },
            foundation = listOf(0, 0, 0, 0),
            stock = emptyList(),
            waste = emptyList(),
        )
        assertTrue(SolitaireEngine.reduce(s, SolitaireAction.Move(Spot.tableau(0), Spot.tableau(2))).isRejected)
        assertTrue(!SolitaireEngine.reduce(s, SolitaireAction.Move(Spot.tableau(1), Spot.tableau(2))).isRejected)
    }

    @Test fun finishingTheFoundationsWins() {
        val s = SolitaireState(
            Draw.ONE,
            tableau = listOf(listOf(12)) + List(6) { emptyList() },
            down = List(7) { 0 },
            foundation = listOf(12, 13, 13, 13),
            stock = emptyList(),
            waste = emptyList(),
        )
        val r = SolitaireEngine.reduce(s, SolitaireAction.Move(Spot.tableau(0), Spot.foundation(0)))
        assertTrue(GameEvent.Won in r.events)
        assertTrue(SolitaireEngine.isSolved(r.state))
        assertNull(SolitaireEngine.hint(r.state))
    }

    @Test fun solverStaysWithinItsBudget() {
        assertNull(Solver(1).solve(game(Draw.ONE, 5)))
    }
}
