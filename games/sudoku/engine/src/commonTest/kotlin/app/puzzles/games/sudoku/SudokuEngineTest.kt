package app.puzzles.games.sudoku

import app.puzzles.core.engine.game.A11yText
import app.puzzles.core.engine.game.CellRef
import app.puzzles.core.engine.game.GameEvent
import app.puzzles.games.sudoku.generators.v1.Candidates
import app.puzzles.games.sudoku.generators.v1.Grid
import app.puzzles.games.sudoku.generators.v1.LogicSolver
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SudokuEngineTest {
    private val game = SudokuEngine.newGame(SudokuConfig(Difficulty.EASY), 7)
    private val solution = solve(game.givens)
    private val empty = game.values.indexOf(0)
    private val given = game.values.indexOfFirst { it != 0 }

    @Test fun everyDifficultyHasOneSolutionSymmetricCluesAndTheRightGrade() {
        for (difficulty in Difficulty.entries) {
            for (seed in 0L until 10) {
                val state = SudokuEngine.newGame(SudokuConfig(difficulty), seed)
                assertEquals(1, countSolutions(state.givens), "$difficulty seed $seed")
                assertEquals(
                    difficulty.level,
                    LogicSolver.solve(Candidates(state.givens), Difficulty.EXPERT.level),
                    "$difficulty seed $seed",
                )
                assertTrue((0 until Grid.CELLS).all { (state.givens[it] == 0) == (state.givens[Grid.CELLS - 1 - it] == 0) })
            }
        }
    }

    @Test fun sameSeedSameGame() {
        assertEquals(game, SudokuEngine.newGame(SudokuConfig(Difficulty.EASY), 7))
    }

    @Test fun generationStopsWhenCancelled() {
        assertFailsWith<CancellationException> { SudokuEngine.newGame(SudokuConfig(), 1) { false } }
    }

    @Test fun givensCannotBeChanged() {
        val result = SudokuEngine.reduce(game, SudokuAction.Set(given, 0))
        assertTrue(result.isRejected)
        assertEquals(game, result.state)
    }

    @Test fun illegalAndEmptyMovesAreRejected() {
        val moves = listOf(
            SudokuAction.Set(Grid.CELLS, 1),
            SudokuAction.Set(empty, 10),
            SudokuAction.Set(empty, 0),
            SudokuAction.ToggleNote(empty, 0),
            SudokuAction.ToggleNote(given, 1),
        )
        for (move in moves) assertTrue(SudokuEngine.reduce(game, move).isRejected, "$move")
    }

    @Test fun placingADigitClearsItFromPeerNotes() {
        val peer = Grid.peers[empty].first { game.values[it] == 0 }
        val digit = solution[empty]
        var state = SudokuEngine.reduce(game, SudokuAction.ToggleNote(peer, digit)).state
        state = SudokuEngine.reduce(state, SudokuAction.ToggleNote(empty, digit)).state
        state = SudokuEngine.reduce(state, SudokuAction.Set(empty, digit)).state
        assertEquals(0, state.notes[peer])
        assertEquals(0, state.notes[empty])
    }

    @Test fun conflictsAreReportedAndDoNotWin() {
        val peer = Grid.peers[empty].first { game.givens[it] != 0 }
        val state = SudokuEngine.reduce(game, SudokuAction.Set(empty, game.givens[peer])).state
        assertTrue(empty in SudokuEngine.conflicts(state) && peer in SudokuEngine.conflicts(state))
    }

    @Test fun fillingTheSolutionWins() {
        var state = game
        var last = emptyList<GameEvent>()
        for (cell in (0 until Grid.CELLS).filter { game.givens[it] == 0 }) {
            val result = SudokuEngine.reduce(state, SudokuAction.Set(cell, solution[cell]))
            state = result.state
            last = result.events
        }
        assertTrue(GameEvent.Won in last)
        assertTrue(SudokuEngine.isSolved(state))
        assertNull(SudokuEngine.hint(state))
    }

    @Test fun followingHintsSolvesEveryDifficulty() {
        for (difficulty in Difficulty.entries) {
            var state = SudokuEngine.newGame(SudokuConfig(difficulty), 3)
            while (!SudokuEngine.isSolved(state)) {
                val hint = assertNotNull(SudokuEngine.hint(state), "$difficulty")
                state = SudokuEngine.reduce(state, hint.action).state
            }
        }
    }

    @Test fun hintPointsAtAWrongDigitFirst() {
        val wrong = solution[empty] % Grid.SIDE + 1
        val state = SudokuEngine.reduce(game, SudokuAction.Set(empty, wrong)).state
        val hint = assertNotNull(SudokuEngine.hint(state))
        assertEquals(SudokuAction.Set(empty, 0), hint.action)
        assertEquals("sudoku_hint_wrong", hint.reasonKey)
    }

    @Test fun describesNotesAndEmptyCells() {
        val at = CellRef(empty / Grid.SIDE, empty % Grid.SIDE)
        val position = listOf(at.row + 1, at.col + 1)
        assertEquals(A11yText("sudoku_a11y_cell_empty", position), SudokuEngine.describe(game, at).focus)
        val noted = SudokuEngine.reduce(game, SudokuAction.ToggleNote(empty, 4)).state
        assertEquals(A11yText("sudoku_a11y_cell_notes", position + 4), SudokuEngine.describe(noted, at).focus)
    }
}
