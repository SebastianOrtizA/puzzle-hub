package app.puzzles.games.binary

import app.puzzles.core.engine.game.GameEvent
import app.puzzles.core.engine.game.History
import app.puzzles.games.binary.generators.v1.Logic
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BinaryEngineTest {
    private fun game(difficulty: Difficulty, seed: Long) = BinaryEngine.newGame(BinaryConfig(difficulty), seed)

    @Test fun everyPuzzleHasExactlyOneSolution() {
        for (difficulty in Difficulty.entries) {
            for (seed in 0L until 12L) {
                val state = game(difficulty, seed)
                assertEquals(1, Logic(state.size).countSolutions(state.givens.toIntArray(), 2), "$difficulty seed $seed")
            }
        }
    }

    @Test fun easyAndMediumNeedNoGuessing() {
        for (difficulty in listOf(Difficulty.EASY, Difficulty.MEDIUM)) {
            for (seed in 0L until 12L) {
                val state = game(difficulty, seed)
                assertTrue(Logic(state.size).solvesByLogic(state.givens.toIntArray()), "$difficulty seed $seed")
            }
        }
    }

    @Test fun puzzlesLeaveSomethingToDo() {
        for (difficulty in Difficulty.entries) {
            val state = game(difficulty, 7)
            assertTrue(state.givens.any { it == 0 })
            assertTrue(state.givens.any { it != 0 })
            assertEquals(state.givens, state.values)
        }
    }

    @Test fun theSameSeedGivesTheSamePuzzle() {
        assertEquals(game(Difficulty.HARD, 99), game(Difficulty.HARD, 99))
    }

    private fun state(rows: String): BinaryState {
        val values = rows.filter { it in ".01" }.map { if (it == '.') 0 else it - '0' + 1 }
        return BinaryState(Difficulty.EASY, List(36) { 0 }, values)
    }

    @Test fun threeInARowIsAConflict() {
        val s = state("000" + ".".repeat(33))
        assertEquals(setOf(0, 1, 2), BinaryEngine.conflicts(s))
    }

    @Test fun tooManyOfOneSymbolInALineIsAConflict() {
        val s = state("0.00.0" + ".".repeat(30))
        assertEquals(setOf(0, 2, 3, 5), BinaryEngine.conflicts(s))
    }

    @Test fun repeatedCompleteRowsAreConflicts() {
        val row = "010011"
        val s = state(row + row + ".".repeat(24))
        assertTrue((0 until 12).all { it in BinaryEngine.conflicts(s) })
    }

    @Test fun aSolvedGridWinsAndGivensStayPut() {
        val start = game(Difficulty.EASY, 5)
        val solution = Logic(start.size).solution(start.givens.toIntArray())!!
        var history = History.start<BinaryState, BinaryAction>(start)
        val given = start.givens.indexOfFirst { it != 0 }
        val (_, rejected) = history.apply(BinaryEngine, BinaryAction.Set(given, 0))
        assertTrue(rejected.isRejected)
        var last = emptyList<GameEvent>()
        for (cell in start.values.indices.filter { start.values[it] == 0 }) {
            val (next, reduction) = history.apply(BinaryEngine, BinaryAction.Set(cell, solution[cell]))
            history = next
            last = reduction.events
        }
        assertTrue(BinaryEngine.isSolved(history.current))
        assertTrue(GameEvent.Won in last)
    }

    @Test fun anIllegalActionIsRejected() {
        val start = game(Difficulty.EASY, 5)
        assertTrue(BinaryEngine.reduce(start, BinaryAction.Set(99, 1)).isRejected)
        assertTrue(BinaryEngine.reduce(start, BinaryAction.Set(0, 3)).isRejected)
        val empty = start.values.indexOf(0)
        assertTrue(BinaryEngine.reduce(start, BinaryAction.Set(empty, 0)).isRejected)
    }

    @Test fun hintsAloneSolveThePuzzle() {
        for (difficulty in Difficulty.entries) {
            var state = game(difficulty, 3)
            var steps = 0
            while (!BinaryEngine.isSolved(state)) {
                val hint = assertNotNull(BinaryEngine.hint(state), "$difficulty after $steps hints")
                state = BinaryEngine.reduce(state, hint.action).state
                check(++steps < 200)
            }
            assertNull(BinaryEngine.hint(state))
        }
    }

    @Test fun aWrongEntryIsHintedFirst() {
        val start = game(Difficulty.EASY, 4)
        val solution = Logic(start.size).solution(start.givens.toIntArray())!!
        val cell = start.values.indexOf(0)
        val wrong = BinaryEngine.reduce(start, BinaryAction.Set(cell, 3 - solution[cell])).state
        val hint = BinaryEngine.hint(wrong)!!
        assertEquals(BinaryEngine.WRONG, hint.reasonKey)
        assertEquals(BinaryAction.Set(cell, 0), hint.action)
    }

    @Test fun savesRoundTrip() {
        val state = game(Difficulty.MEDIUM, 1)
        val json = kotlinx.serialization.json.Json
        assertEquals(state, json.decodeFromString(BinaryEngine.stateSerializer, json.encodeToString(BinaryEngine.stateSerializer, state)))
    }

    @Test fun describeMentionsTheFocusedCell() {
        val state = game(Difficulty.EASY, 2)
        val given = state.givens.indexOfFirst { it != 0 }
        val focus = BinaryEngine.describe(state, app.puzzles.core.engine.game.CellRef(given / 6, given % 6)).focus!!
        assertEquals("binary_a11y_cell_given", focus.key)
        assertEquals(3, focus.args.size)
    }
}
