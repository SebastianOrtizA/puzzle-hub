package app.puzzles.games.switches

import app.puzzles.core.engine.game.GameEvent
import app.puzzles.core.engine.game.History
import app.puzzles.core.engine.game.LoadResult
import app.puzzles.core.engine.game.SaveCodec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SwitchesEngineTest {
    private val engine = SwitchesEngine
    private fun board(n: Int, vararg on: Int) = SwitchesState(n, List(n * n) { it in on })

    @Test fun tapTogglesCellAndOrthogonalNeighbours() {
        val s = engine.reduce(board(3), SwitchesAction.Tap(4)).state
        assertEquals(board(3, 1, 3, 4, 5, 7), s)
    }

    @Test fun cornerAndEdgeDoNotWrap() {
        assertEquals(board(3, 0, 1, 3), engine.reduce(board(3), SwitchesAction.Tap(0)).state)
        assertEquals(board(3, 2, 4, 5, 8), engine.reduce(board(3), SwitchesAction.Tap(5)).state)
    }

    @Test fun tapTwiceIsIdentity() {
        val start = engine.newGame(SwitchesConfig(), 7)
        val twice = engine.reduce(engine.reduce(start, SwitchesAction.Tap(12)).state, SwitchesAction.Tap(12)).state
        assertEquals(start, twice)
    }

    @Test fun outOfRangeIsRejectedAndStateKept() {
        val s = board(3, 1)
        val r = engine.reduce(s, SwitchesAction.Tap(9))
        assertTrue(r.isRejected)
        assertEquals(s, r.state)
        assertTrue(engine.reduce(s, SwitchesAction.Tap(-1)).isRejected)
    }

    @Test fun solvingEmitsWon() {
        val r = engine.reduce(board(3, 1, 3, 4, 5, 7), SwitchesAction.Tap(4))
        assertTrue(engine.isSolved(r.state))
        assertTrue(GameEvent.Won in r.events)
    }

    @Test fun generatedBoardsAreUnsolvedDeterministicAndSolvable() {
        for (seed in 0L until 200L) {
            val a = engine.newGame(SwitchesConfig(), seed)
            assertEquals(a, engine.newGame(SwitchesConfig(), seed))
            assertFalse(engine.isSolved(a), "seed $seed")
            // Solvable by construction: the generator's taps (any order) undo it, so a solution exists.
            // Check via Gaussian elimination over GF(2).
            assertTrue(solvable(a), "seed $seed")
        }
    }

    @Test fun undoRedoAndSaveRoundTrip() {
        var h = History.start<SwitchesState, SwitchesAction>(engine.newGame(SwitchesConfig(), 42))
        for (c in listOf(0, 6, 12, 18, 24)) h = h.apply(engine, SwitchesAction.Tap(c)).first
        val undone = h.undo(engine).undo(engine)
        val loaded = assertIs<LoadResult.Loaded<SwitchesState, SwitchesAction>>(
            SaveCodec.decode(engine, SaveCodec.encode(engine, undone)),
        )
        assertEquals(undone.current, loaded.history.current)
        assertEquals(h.current, loaded.history.redo(engine).redo(engine).current)
    }

    /** True if some set of taps turns [s] all off (linear system over GF(2)). */
    private fun solvable(s: SwitchesState): Boolean {
        val n = s.size
        val m = n * n
        // Row i: which taps affect cell i, plus the augmented column.
        val rows = Array(m) { i -> BooleanArray(m + 1) { j -> if (j == m) s.lit[i] else engine.toggle(List(m) { false }, n, j)[i] } }
        var rank = 0
        for (col in 0 until m) {
            val pivot = (rank until m).firstOrNull { rows[it][col] } ?: continue
            rows[pivot] = rows[rank].also { rows[rank] = rows[pivot] }
            for (r in 0 until m) if (r != rank && rows[r][col]) for (k in col..m) rows[r][k] = rows[r][k] xor rows[rank][k]
            rank++
        }
        return (rank until m).none { rows[it][m] }
    }
}
