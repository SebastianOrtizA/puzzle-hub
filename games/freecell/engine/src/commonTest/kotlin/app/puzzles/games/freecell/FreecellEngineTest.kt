package app.puzzles.games.freecell

import app.puzzles.core.engine.game.GameEvent
import app.puzzles.games.solitaire.Card
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class FreecellEngineTest {
    private fun game(cells: Cells, seed: Long) = FreecellEngine.newGame(FreecellConfig(cells), seed)

    private fun card(suit: Int, rank: Int) = suit * 13 + rank

    private fun blank(cells: Int = 4, tableau: List<List<Int>> = List(8) { emptyList() }) =
        FreecellState(if (cells == 4) Cells.FOUR else Cells.THREE, tableau, List(cells) { FreecellState.EMPTY }, listOf(0, 0, 0, 0))

    @Test fun dealHasEveryCardOnceAndTheUsualShape() {
        for (cells in Cells.entries) {
            val s = game(cells, 3)
            assertEquals((0 until 52).toSet(), s.tableau.flatten().toSet())
            assertEquals(listOf(7, 7, 7, 7, 6, 6, 6, 6), s.tableau.map { it.size })
            assertEquals(cells.count, s.cells.size)
        }
    }

    @Test fun theSameSeedGivesTheSameDeal() {
        assertEquals(game(Cells.FOUR, 11), game(Cells.FOUR, 11))
    }

    @Test fun dealsCanBeWonFollowingTheHints() {
        for (cells in Cells.entries) {
            for (seed in 0L until 3L) {
                var s = game(cells, seed)
                var steps = 0
                while (!FreecellEngine.isSolved(s)) {
                    val hint = assertNotNull(FreecellEngine.hint(s), "$cells seed $seed step $steps")
                    val r = FreecellEngine.reduce(s, hint.action)
                    assertTrue(!r.isRejected, "$cells seed $seed step $steps")
                    s = r.state
                    assertTrue(++steps < 400, "$cells seed $seed loops")
                }
            }
        }
    }

    @Test fun aRunMovesInOneGoWhenThereIsRoom() {
        // 9H, 8S, 7H on pile 0; 10S on pile 1: moving 9H-run (3 cards) needs capacity 3 with 4 free cells (5).
        val s =
            blank(
                tableau = listOf(
                    listOf(card(1, 8), card(0, 7), card(1, 6)),
                    listOf(card(0, 9)),
                    emptyList(),
                    emptyList(),
                    emptyList(),
                    emptyList(),
                    emptyList(),
                    emptyList(),
                ),
            )
        val r = FreecellEngine.reduce(s, FreecellAction.Move(Spot.tableau(0), Spot.tableau(1), 3))
        assertTrue(!r.isRejected)
        assertEquals(4, r.state.tableau[1].size)
        assertEquals(0, r.state.tableau[0].size)
    }

    @Test fun aRunTooLongForTheCellsIsRejected() {
        val cells = List(4) { card(2, it + 1) }
        val s = blank(
            tableau = listOf(
                listOf(card(1, 8), card(0, 7), card(1, 6)),
                listOf(card(0, 9)),
                List(1) {
                    card(3, 12)
                },
                List(1) { card(3, 11) },
                List(1) { card(3, 10) },
                List(1) { card(3, 9) },
                List(1) { card(3, 8) },
                List(1) { card(3, 7) },
            ),
        )
            .copy(cells = cells)
        assertTrue(FreecellEngine.reduce(s, FreecellAction.Move(Spot.tableau(0), Spot.tableau(1), 3)).isRejected)
    }

    @Test fun everyEmptyPileDoublesTheCapacity() {
        assertEquals(5 shl 7, FreecellRules.capacity(blank(), Spot.tableau(7)))
    }

    @Test fun foundationBuildsUpBySuit() {
        val s =
            blank(
                tableau = listOf(
                    listOf(card(0, 0)),
                    listOf(card(0, 1)),
                    emptyList(),
                    emptyList(),
                    emptyList(),
                    emptyList(),
                    emptyList(),
                    emptyList(),
                ),
            )
        assertTrue(FreecellEngine.reduce(s, FreecellAction.Move(Spot.tableau(1), Spot.foundation(0))).isRejected)
        val r = FreecellEngine.reduce(s, FreecellAction.Move(Spot.tableau(0), Spot.foundation(0)))
        assertEquals(1, r.state.foundation[0])
        assertTrue(!FreecellEngine.reduce(r.state, FreecellAction.Move(Spot.tableau(1), Spot.foundation(0))).isRejected)
    }

    @Test fun lastCardWins() {
        val s = blank(
            tableau = listOf(
                listOf(Card.RANKS * 3 + 12),
                emptyList(),
                emptyList(),
                emptyList(),
                emptyList(),
                emptyList(),
                emptyList(),
                emptyList(),
            ),
        )
            .copy(foundation = listOf(13, 13, 13, 12))
        val r = FreecellEngine.reduce(s, FreecellAction.Move(Spot.tableau(0), Spot.foundation(3)))
        assertTrue(r.events.contains(GameEvent.Won))
    }

    @Test fun cardsGoIntoAFreeCellAndBack() {
        val s =
            blank(
                tableau = listOf(
                    listOf(card(0, 5)),
                    listOf(card(1, 6)),
                    emptyList(),
                    emptyList(),
                    emptyList(),
                    emptyList(),
                    emptyList(),
                    emptyList(),
                ),
            )
        val inCell = FreecellEngine.reduce(s, FreecellAction.Move(Spot.tableau(0), Spot.cell(2))).state
        assertEquals(card(0, 5), inCell.cells[2])
        val back = FreecellEngine.reduce(inCell, FreecellAction.Move(Spot.cell(2), Spot.tableau(1))).state
        assertEquals(listOf(card(1, 6), card(0, 5)), back.tableau[1])
    }
}
