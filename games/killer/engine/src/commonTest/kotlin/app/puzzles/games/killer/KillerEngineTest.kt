package app.puzzles.games.killer

import app.puzzles.games.killer.generators.v1.KillerGrid
import app.puzzles.games.killer.generators.v1.KillerSolver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class KillerEngineTest {
    private fun games() = Difficulty.entries.flatMap { d -> (0L until 5L).map { d to KillerEngine.newGame(KillerConfig(d), it) } }

    @Test fun everyPuzzleHasExactlyOneSolution() {
        for ((d, s) in games()) {
            val result = KillerSolver(s.cages.toIntArray(), s.sums.toIntArray()).search(2, 5_000_000)
            assertEquals(1, result.solutions.size, "$d")
        }
    }

    @Test fun cagesAreConnectedAndHoldDifferentDigits() {
        for ((_, s) in games()) {
            val solution = KillerSolver(s.cages.toIntArray(), s.sums.toIntArray()).search(1, 5_000_000).solutions.single()
            for ((g, cage) in KillerEngine.cells(s).withIndex()) {
                assertEquals(cage.size, cage.map { solution[it] }.toSet().size)
                assertEquals(s.sums[g], cage.sumOf { solution[it] })
                val seen = mutableSetOf(cage.first())
                val todo = mutableListOf(cage.first())
                while (todo.isNotEmpty()) {
                    for (n in KillerGrid.neighbours[todo.removeLast()]) if (n in cage && seen.add(n)) todo += n
                }
                assertEquals(cage.size, seen.size)
            }
        }
    }

    @Test fun singleCellCagesAreGivens() {
        for ((_, s) in games()) {
            for (cage in KillerEngine.cells(s)) {
                assertEquals(cage.size == 1, cage.all { s.givens[it] != 0 })
            }
        }
    }

    @Test fun hintsSolveThePuzzle() {
        for (d in Difficulty.entries) {
            var s = KillerEngine.newGame(KillerConfig(d), 3L)
            while (!KillerEngine.isSolved(s)) {
                val hint = assertNotNull(KillerEngine.hint(s))
                s = KillerEngine.reduce(s, hint.action).state
            }
            assertTrue(KillerEngine.isSolved(s))
        }
    }

    @Test fun aWrongDigitIsHintedFirst() {
        val s = KillerEngine.newGame(KillerConfig(Difficulty.MEDIUM), 1L)
        val cell = s.values.indexOfFirst { it == 0 }
        val solved = generateSequence(s) { KillerEngine.hint(it)?.let { h -> KillerEngine.reduce(it, h.action).state } }.last()
        val wrongDigit = (1..9).first { it != solved.values[cell] }
        val wrong = KillerEngine.reduce(s, KillerAction.Set(cell, wrongDigit)).state
        val hint = assertNotNull(KillerEngine.hint(wrong))
        assertEquals(KillerEngine.HINT_WRONG, hint.reasonKey)
        assertEquals(KillerAction.Set(cell, 0), hint.action)
    }

    @Test fun givensCannotBeChanged() {
        val s = KillerEngine.newGame(KillerConfig(Difficulty.EASY), 2L)
        val given = s.givens.indexOfFirst { it != 0 }
        assertTrue(KillerEngine.reduce(s, KillerAction.Set(given, 0)).isRejected)
    }
}
