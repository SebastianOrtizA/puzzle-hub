@file:Suppress("NestedBlockDepth")

package app.puzzles.games.stars

import app.puzzles.core.engine.game.GameEvent
import app.puzzles.games.stars.generators.v1.Rules
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class StarsEngineTest {
    private fun game(difficulty: Difficulty, seed: Long) = StarsEngine.newGame(StarsConfig(difficulty), seed)

    private fun rules(s: StarsState) = Rules(s.size, s.difficulty.stars, s.regions.toIntArray())

    @Test fun everyPuzzleHasExactlyOneSolution() {
        for (difficulty in Difficulty.entries) {
            for (seed in 0L until 10L) {
                assertEquals(1, rules(game(difficulty, seed)).countSolutions(2), "$difficulty seed $seed")
            }
        }
    }

    @Test fun regionsAreConnectedAndAllUsed() {
        for (difficulty in Difficulty.entries) {
            val s = game(difficulty, 3)
            val n = s.size
            for (id in 0 until n) {
                val cells = s.regions.indices.filter { s.regions[it] == id }
                assertTrue(cells.isNotEmpty(), "$difficulty region $id")
                val seen = mutableSetOf(cells.first())
                val todo = ArrayDeque(listOf(cells.first()))
                while (todo.isNotEmpty()) {
                    val c = todo.removeFirst()
                    for (m in listOf(c - n, c + n, if (c % n > 0) c - 1 else -1, if (c % n < n - 1) c + 1 else -1)) {
                        if (m in s.regions.indices && s.regions[m] == id && seen.add(m)) todo += m
                    }
                }
                assertEquals(cells.size, seen.size, "$difficulty region $id is connected")
            }
        }
    }

    @Test fun theSameSeedGivesTheSamePuzzle() {
        assertEquals(game(Difficulty.HARD, 99), game(Difficulty.HARD, 99))
    }

    @Test fun playingTheSolutionWins() {
        for (difficulty in Difficulty.entries) {
            var s = game(difficulty, 4)
            val solution = assertNotNull(rules(s).solution())
            for ((i, cell) in solution.withIndex()) {
                val r = StarsEngine.reduce(s, StarsAction.Set(cell, StarsState.STAR))
                s = r.state
                assertEquals(i == solution.size - 1, r.events.contains(GameEvent.Won), "$difficulty star $i")
            }
            assertTrue(StarsEngine.isSolved(s))
        }
    }

    @Test fun touchingStarsConflict() {
        val s = game(Difficulty.EASY, 1)
        val marks = s.marks.toMutableList().also {
            it[0] = StarsState.STAR
            it[7] = StarsState.STAR
        }
        assertEquals(setOf(0, 7), StarsEngine.conflicts(s.copy(marks = marks)))
    }

    @Test fun hintsLeadToTheSolution() {
        for (difficulty in Difficulty.entries) {
            var s = game(difficulty, 2)
            var steps = 0
            while (!StarsEngine.isSolved(s)) {
                val hint = assertNotNull(StarsEngine.hint(s), "$difficulty step $steps")
                s = StarsEngine.reduce(s, hint.action).state
                assertTrue(++steps <= s.size * s.difficulty.stars + 1)
            }
        }
    }

    @Test fun aWrongStarIsHintedFirst() {
        val s = game(Difficulty.EASY, 5)
        val solution = assertNotNull(rules(s).solution()).toSet()
        val wrong = s.marks.indices.first { it !in solution }
        val marked = s.copy(marks = s.marks.toMutableList().also { it[wrong] = StarsState.STAR })
        assertEquals(StarsAction.Set(wrong, StarsState.EMPTY), StarsEngine.hint(marked)?.action)
    }

    @Test fun noChangeIsRejected() {
        val s = game(Difficulty.EASY, 1)
        assertTrue(StarsEngine.reduce(s, StarsAction.Set(0, StarsState.EMPTY)).isRejected)
    }
}
