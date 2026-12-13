package app.puzzles.data

import app.puzzles.core.engine.game.GameEngine
import app.puzzles.core.engine.game.History
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

/**
 * Off-main-thread, conflated writer in front of [SaveStore]: [submit] after every move returns at once and
 * only the latest history per game is written, so a burst of taps costs one disk write. Call [flush]
 * from `ON_STOP` to wait until everything submitted so far is on disk.
 */
class SaveWriter(
    scope: CoroutineScope,
    private val store: SaveStore,
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val pending = ConcurrentHashMap<String, () -> Unit>()
    private val signal = Channel<Unit>(Channel.CONFLATED)
    private val lock = Mutex()

    /** The last write failure, or null if the most recent write succeeded. For a local crash log. */
    @Volatile
    var lastError: IOException? = null
        private set

    init {
        scope.launch(dispatcher) { for (ignored in signal) drain() }
    }

    fun <S : Any, A : Any> submit(engine: GameEngine<S, A, *>, history: History<S, A>) {
        pending[engine.id.value] = { store.save(engine, history) }
        signal.trySend(Unit)
    }

    /** Writes anything still pending and returns once it is on disk. Safe to call concurrently. */
    suspend fun flush() = drain()

    private suspend fun drain() = lock.withLock {
        for (gameId in pending.keys.toList()) {
            val job = pending.remove(gameId) ?: continue
            try {
                job()
                lastError = null
            } catch (e: IOException) {
                lastError = e
            }
        }
    }
}
