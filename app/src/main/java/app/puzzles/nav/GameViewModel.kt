package app.puzzles.nav

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.puzzles.core.engine.game.GameEngine
import app.puzzles.core.engine.game.GameEvent
import app.puzzles.core.engine.game.History
import app.puzzles.core.engine.game.Reduction
import app.puzzles.core.engine.random.dailySeed
import app.puzzles.data.HubEntry
import app.puzzles.data.HubStore
import app.puzzles.data.SaveStore
import app.puzzles.data.SaveWriter
import app.puzzles.data.SessionMeta
import app.puzzles.data.SessionStore
import app.puzzles.data.stats.GameResult
import app.puzzles.data.stats.StatsRepository
import app.puzzles.data.stats.StatsSummary
import app.puzzles.data.stats.Streaks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** What [GameViewModel] needs to know about a game beyond its engine. */
class GameSpec<S : Any, A : Any, C : Any>(
    val engine: GameEngine<S, A, C>,
    /** Stats and Hub id of the difficulty of a board. */
    val difficultyOf: (S) -> String,
    val configFor: (difficulty: String) -> C,
    val defaultDifficulty: String,
    val dailyDifficulty: String = defaultDifficulty,
    /** Last step of generating a board, off the main thread. */
    val prepare: (board: S, daily: Boolean, isActive: () -> Boolean) -> S = { board, _, _ -> board },
    val isLost: (S) -> Boolean = { false },
    /** False if play goes on after solving: the result is then recorded when the game is lost or left. */
    val winEndsGame: Boolean = true,
    /** For games ranked by points; null otherwise. */
    val score: (S) -> Long? = { null },
)

/**
 * Owns a game's [History] and its session ([SessionMeta]): saves on every change, keeps `hub.json` current,
 * tracks time played while the screen is visible, and records the result in the stats when a game is won
 * or lost (or abandoned by starting another one); see [GameSpec.winEndsGame]. Only the first result counts, so undoing a loss cannot
 * turn it into a win. Puzzles are generated off the main thread.
 */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class GameViewModel<S : Any, A : Any, C : Any>(
    private val spec: GameSpec<S, A, C>,
    store: SaveStore,
    private val writer: SaveWriter,
    private val hubStore: HubStore,
    private val sessions: SessionStore,
    private val stats: StatsRepository,
) : ViewModel() {
    private val engine = spec.engine
    private val id = engine.id.value
    private var meta = sessions.read(id)
    private var visibleSince: Long? = null
    private val metaWrites = Channel<SessionMeta>(Channel.CONFLATED)
    private var generation: Job? = null

    /** Null only until the first puzzle of a fresh install has been generated. */
    var history by mutableStateOf(store.load(engine)?.history)
        private set
    var daily by mutableStateOf(meta.daily)
        private set
    var generating by mutableStateOf(false)
        private set

    private val difficulty = MutableStateFlow(history?.let { spec.difficultyOf(it.current) } ?: spec.defaultDifficulty)

    val summary: StateFlow<StatsSummary?> =
        difficulty.flatMapLatest { stats.summary(id, it) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val streaks: StateFlow<Streaks?> =
        stats.streaks(id) { today() }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        viewModelScope.launch(Dispatchers.IO) { for (m in metaWrites) sessions.write(id, m) }
        if (history == null) start(daily = false, difficulty = spec.defaultDifficulty)
    }

    fun onHistoryChange(next: History<S, A>) {
        val wasSolved = history?.let { engine.isSolved(it.current) } ?: false
        publish(next, wasSolved)
    }

    fun onNewGame(difficulty: String) = start(daily = false, difficulty = difficulty)

    fun onDaily() = start(daily = true, difficulty = spec.dailyDifficulty)

    /** Call from ON_START / ON_STOP: time only counts while the screen is visible. */
    fun onVisible(visible: Boolean) {
        if (visible && visibleSince == null) {
            visibleSince = SystemClock.elapsedRealtime()
        } else if (!visible && visibleSince != null) {
            meta = meta.copy(elapsedMs = elapsedMs())
            visibleSince = null
            persistMeta()
        }
    }

    /**
     * A first move too slow to be an action (Mines places its mines on it): [move] runs off the main thread
     * and the history, and the clock, start from its result. Ignored while a board is being generated.
     */
    fun onOpeningMove(move: (S, isActive: () -> Boolean) -> Reduction<S>, onEvents: (List<GameEvent>) -> Unit) {
        val current = history?.current ?: return
        if (generation?.isActive == true) return
        generation = viewModelScope.launch {
            val reduction = withContext(Dispatchers.Default) { move(current) { isActive } }
            ensureActive()
            if (!reduction.isRejected) {
                meta = meta.copy(elapsedMs = 0)
                visibleSince = visibleSince?.let { SystemClock.elapsedRealtime() }
                publish(History.start(reduction.state), wasSolved = false)
            }
            onEvents(reduction.events)
        }
    }

    suspend fun flush() = writer.flush()

    private fun publish(next: History<S, A>, wasSolved: Boolean) {
        history = next
        writer.submit(engine, next)
        val solved = engine.isSolved(next.current)
        val level = spec.difficultyOf(next.current)
        val lost = spec.isLost(next.current)
        val won = solved && !wasSolved && spec.winEndsGame
        if (won && !meta.recorded) recordWin(next.current)
        if (lost && !meta.recorded) recordEnd(next.current)
        persistMeta()
        viewModelScope.launch(Dispatchers.IO) {
            hubStore.update {
                if (lost || (solved && spec.winEndsGame)) it.without(id) else it.with(HubEntry(id, level, System.currentTimeMillis()))
            }
        }
    }

    private fun elapsedMs() = meta.elapsedMs + (visibleSince?.let { SystemClock.elapsedRealtime() - it } ?: 0L)

    private fun start(daily: Boolean, difficulty: String) {
        generation?.cancel()
        generating = true
        val seed = if (daily) dailySeed(id, engine.generatorVersion, LocalDate.now().toString()) else System.nanoTime()
        generation = viewModelScope.launch {
            val board = withContext(Dispatchers.Default) {
                spec.prepare(engine.newGame(spec.configFor(difficulty), seed) { isActive }, daily) { isActive }
            }
            ensureActive()
            val old = history
            if (old != null && old.canUndo && !meta.recorded) abandon(old.current)
            this@GameViewModel.daily = daily
            this@GameViewModel.difficulty.value = difficulty
            meta = SessionMeta(daily = daily, epochDay = today())
            visibleSince = visibleSince?.let { SystemClock.elapsedRealtime() }
            generating = false
            publish(History.start(board), wasSolved = false)
        }
    }

    /** A daily that can be resumed is not a loss; a game that keeps a score records what it reached. */
    private fun abandon(board: S) {
        if (!spec.winEndsGame) {
            recordEnd(board)
        } else if (!engine.isSolved(board) && !meta.daily) {
            recordLoss(board, epochDay = today())
        }
    }

    /** The game is over for the stats, won or not. */
    private fun recordEnd(board: S) {
        if (!spec.winEndsGame && engine.isSolved(board)) {
            recordWin(board)
        } else {
            recordLoss(board, meta.epochDay)
        }
    }

    private fun recordWin(board: S) {
        val m = meta.copy(elapsedMs = elapsedMs(), recorded = true)
        meta = m
        val result = result(board, m, won = true, epochDay = m.epochDay)
        viewModelScope.launch(Dispatchers.IO) {
            // Only the first daily win of a day counts, so replaying the daily cannot pad the stats.
            if (m.daily && stats.hasDailyWin(id, m.epochDay)) return@launch
            stats.record(result)
        }
    }

    private fun recordLoss(board: S, epochDay: Long) {
        meta = meta.copy(recorded = true)
        val result = result(board, meta.copy(elapsedMs = elapsedMs()), won = false, epochDay = epochDay)
        viewModelScope.launch(Dispatchers.IO) { stats.record(result) }
    }

    private fun result(board: S, m: SessionMeta, won: Boolean, epochDay: Long) = GameResult(
        gameId = id,
        difficulty = spec.difficultyOf(board),
        daily = m.daily,
        won = won,
        durationMs = m.elapsedMs,
        epochDay = epochDay,
        score = spec.score(board),
    )

    private fun persistMeta() {
        val m = meta.copy(elapsedMs = elapsedMs())
        metaWrites.trySend(m)
    }

    private fun today() = LocalDate.now().toEpochDay()
}
