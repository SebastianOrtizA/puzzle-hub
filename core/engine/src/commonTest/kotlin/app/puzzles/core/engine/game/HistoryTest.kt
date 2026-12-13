package app.puzzles.core.engine.game

import app.puzzles.core.engine.random.Pcg32
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** Toy engine: the action adds a random spawn drawn from an RNG stored in the state. */
private data class Toy(val sum: Int, val rngState: Long, val rngInc: Long)

private sealed interface ToyAction {
    data object Spawn : ToyAction
    data object Illegal : ToyAction
}

private object ToyEngine : GameEngine<Toy, ToyAction, Unit> {
    override val id = GameId("toy")
    override val generatorVersion = 1
    override val saveVersion = 1
    override fun newGame(config: Unit, seed: Long, isActive: () -> Boolean): Toy {
        val r = Pcg32(seed, 1)
        return Toy(0, r.state, r.inc)
    }
    override fun reduce(state: Toy, action: ToyAction): Reduction<Toy> = when (action) {
        ToyAction.Spawn -> {
            val r = Pcg32.restore(state.rngState, state.rngInc)
            val v = r.nextInt(100)
            Reduction(Toy(state.sum + v, r.state, r.inc), listOf(GameEvent.Moved))
        }
        ToyAction.Illegal -> Reduction(state, listOf(GameEvent.Rejected("illegal")))
    }
    override fun isSolved(state: Toy) = false
}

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
        repeat(20) { h = h.apply(ToyEngine, ToyAction.Spawn).first; states += h.current }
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
        repeat(30) { h = h.apply(ToyEngine, ToyAction.Spawn).first; states += h.current }
        for (i in 29 downTo 0) { h = h.undo(ToyEngine); assertEquals(states[i], h.current) }
    }
}
