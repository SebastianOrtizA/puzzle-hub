package app.puzzles.games.switches

import app.puzzles.core.engine.game.A11yText
import app.puzzles.core.engine.game.CellRef
import app.puzzles.core.engine.game.GameEvent
import app.puzzles.core.engine.game.History
import app.puzzles.core.engine.game.LoadResult
import app.puzzles.core.engine.game.SaveCodec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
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
            assertNotNull(engine.solveTaps(a), "seed $seed")
        }
    }

    /** Tries all 2^9 sets of taps on a 3x3 and all 2^16 on a 4x4, the latter having free variables. */
    @Test fun parIsTheFewestTaps() {
        for (n in 3..4) {
            for (seed in 0L until 5L) {
                val start = engine.newGame(SwitchesConfig(n), seed)
                val fewest = (0 until (1 shl (n * n)))
                    .filter { set ->
                        var lit = start.lit
                        for (cell in 0 until n * n) if (set and (1 shl cell) != 0) lit = engine.toggle(lit, n, cell)
                        lit.none { it }
                    }.minOf { it.countOneBits() }
                assertEquals(fewest, engine.par(start), "size $n seed $seed")
            }
        }
    }

    @Test fun hintsSolveTheBoardWhenFollowed() {
        for (seed in 0L until 50L) {
            var s = engine.newGame(SwitchesConfig(), seed)
            var steps = 0
            while (!engine.isSolved(s)) {
                val hint = assertNotNull(engine.hint(s), "seed $seed")
                s = engine.reduce(s, hint.action).state
                assertTrue(++steps <= 25, "seed $seed")
            }
        }
        assertNull(engine.hint(board(3)))
    }

    @Test fun describeUsesKeysAndOneBasedPositions() {
        val s = board(3, 4)
        val m = engine.describe(s, CellRef(1, 1))
        assertEquals(A11yText("switches_a11y_summary", listOf(3, 3, 1)), m.summary)
        assertEquals(A11yText("switches_a11y_cell_on", listOf(2, 2)), m.focus)
        assertEquals("switches_a11y_solved", engine.describe(board(3)).summary.key)
        assertNull(engine.describe(s, CellRef(5, 5)).focus)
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
}
