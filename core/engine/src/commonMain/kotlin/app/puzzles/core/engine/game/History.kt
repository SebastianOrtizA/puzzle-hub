package app.puzzles.core.engine.game

/**
 * Event-sourced undo/redo, immutable. Persisted form is [initial] + [actions] + [cursor];
 * [snapshots] (state every [snapshotInterval] actions) only bound the replay cost of an undo.
 * Actions after [cursor] are the redo stack.
 */
class History<S : Any, A : Any> private constructor(
    val initial: S,
    val actions: List<A>,
    val cursor: Int,
    val current: S,
    private val snapshots: Map<Int, S>,
    private val snapshotInterval: Int,
    private val maxSnapshots: Int,
) {
    val canUndo: Boolean get() = cursor > 0
    val canRedo: Boolean get() = cursor < actions.size

    /** Applies [action]. A rejected action is not logged and the history is returned unchanged. */
    fun apply(engine: GameEngine<S, A, *>, action: A): Pair<History<S, A>, Reduction<S>> {
        val reduction = engine.reduce(current, action)
        if (reduction.isRejected) return this to reduction
        val newActions = actions.subList(0, cursor) + action
        val newCursor = cursor + 1
        val kept = snapshots.filterKeys { it <= cursor }
        val newSnaps = if (newCursor % snapshotInterval == 0) trim(kept + (newCursor to reduction.state)) else kept
        return History(initial, newActions, newCursor, reduction.state, newSnaps, snapshotInterval, maxSnapshots) to reduction
    }

    fun undo(engine: GameEngine<S, A, *>): History<S, A> = if (canUndo) moveTo(engine, cursor - 1) else this

    fun redo(engine: GameEngine<S, A, *>): History<S, A> = if (canRedo) moveTo(engine, cursor + 1) else this

    private fun moveTo(engine: GameEngine<S, A, *>, target: Int): History<S, A> {
        val base = snapshots.keys.filter { it <= target }.maxOrNull() ?: 0
        var state = snapshots[base] ?: initial
        for (i in base until target) state = engine.reduce(state, actions[i]).state
        return History(initial, actions, target, state, snapshots, snapshotInterval, maxSnapshots)
    }

    /** Drops the oldest snapshots beyond [maxSnapshots]; replay then just starts earlier. */
    private fun trim(s: Map<Int, S>): Map<Int, S> =
        if (s.size <= maxSnapshots) s else s.keys.sorted().takeLast(maxSnapshots).associateWith { s.getValue(it) }

    companion object {
        fun <S : Any, A : Any> start(initial: S, snapshotInterval: Int = 16, maxSnapshots: Int = 64): History<S, A> {
            require(snapshotInterval > 0 && maxSnapshots > 0)
            return History(initial, emptyList(), 0, initial, emptyMap(), snapshotInterval, maxSnapshots)
        }

        /** Rebuilds from a save by replaying [actions] up to [cursor]; the whole log is kept for redo. */
        fun <S : Any, A : Any> restore(
            engine: GameEngine<S, A, *>,
            initial: S,
            actions: List<A>,
            cursor: Int,
            snapshotInterval: Int = 16,
            maxSnapshots: Int = 64,
        ): History<S, A> {
            require(cursor in 0..actions.size) { "cursor $cursor outside 0..${actions.size}" }
            require(snapshotInterval > 0 && maxSnapshots > 0)
            var state = initial
            val snaps = LinkedHashMap<Int, S>()
            for (i in 0 until cursor) {
                state = engine.reduce(state, actions[i]).state
                if ((i + 1) % snapshotInterval == 0) snaps[i + 1] = state
            }
            val bounded = if (snaps.size <=
                maxSnapshots
            ) {
                snaps
            } else {
                snaps.entries.toList().takeLast(maxSnapshots).associate { it.key to it.value }
            }
            return History(initial, actions.toList(), cursor, state, bounded, snapshotInterval, maxSnapshots)
        }
    }
}
