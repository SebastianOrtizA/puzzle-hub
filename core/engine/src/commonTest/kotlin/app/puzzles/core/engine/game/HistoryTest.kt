package app.puzzles.core.engine.game

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class HistoryTest {
    private fun run(n: Int, interval: Int = 4): History<Toy, ToyAction> {
        var h = History.start<Toy, ToyAction>(ToyEngine.newGame(Unit, 42), interval)
        repeat(n) { h = h.apply(ToyEngine, ToyAction.Spawn).first }
        return h
    }

    @Test fun undoRestoresEveryPreviousState() {
        val states = mutableListOf<Toy>()
        var h = History.start<Toy, ToyAction>(ToyEngine.newGame(Unit, 42), 4)
        states += h.current
        repeat(20) {
            h = h.apply(ToyEngine, ToyAction.Spawn).first
            states += h.current
        }
        for (i in 19 downTo 0) {
            h = h.undo(ToyEngine)
            assertEquals(states[i], h.current)
        }
        assertFalse(h.canUndo)
    }

    @Test fun redoReplaysSameSpawnsAfterUndo() {
        var h = run(10)
        val end = h.current
        repeat(10) { h = h.undo(ToyEngine) }
        repeat(10) { h = h.redo(ToyEngine) }
        assertEquals(end, h.current)
        assertFalse(h.canRedo)
    }

    @Test fun newActionClearsRedoStack() {
        var h = run(5).undo(ToyEngine).undo(ToyEngine)
        assertTrue(h.canRedo)
        h = h.apply(ToyEngine, ToyAction.Spawn).first
        assertFalse(h.canRedo)
        assertEquals(4, h.actions.size)
    }

    @Test fun rejectedActionIsNotLogged() {
        val h = run(3)
        val (h2, r) = h.apply(ToyEngine, ToyAction.Illegal)
        assertTrue(r.isRejected)
        assertSame(h, h2)
    }

    @Test fun restoreMatchesLiveHistory() {
        val live = run(37).undo(ToyEngine).undo(ToyEngine)
        val restored = History.restore(ToyEngine, live.initial, live.actions, live.cursor, 4)
        assertEquals(live.current, restored.current)
        assertEquals(live.actions, restored.actions)
        assertEquals(live.undo(ToyEngine).current, restored.undo(ToyEngine).current)
    }

    @Test fun snapshotCapStillUndoesCorrectly() {
        var h = History.start<Toy, ToyAction>(ToyEngine.newGame(Unit, 7), snapshotInterval = 2, maxSnapshots = 3)
        val states = mutableListOf(h.current)
        repeat(30) {
            h = h.apply(ToyEngine, ToyAction.Spawn).first
            states += h.current
        }
        for (i in 29 downTo 0) {
            h = h.undo(ToyEngine)
            assertEquals(states[i], h.current)
        }
    }
}
