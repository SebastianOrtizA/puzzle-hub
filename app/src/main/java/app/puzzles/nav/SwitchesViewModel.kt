package app.puzzles.nav

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.puzzles.core.engine.game.History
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
import app.puzzles.games.switches.SwitchesAction
import app.puzzles.games.switches.SwitchesConfig
import app.puzzles.games.switches.SwitchesEngine
import app.puzzles.games.switches.SwitchesState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/**
 * Owns the Switches [History] and its session ([SessionMeta]): saves on every change, keeps `hub.json` current,
 * tracks time played while the screen is visible, and records the result in the stats when a game is won
 * (or abandoned by starting another one).
 */
@HiltViewModel
class SwitchesViewModel @Inject constructor(
    store: SaveStore,
    private val writer: SaveWriter,
    private val hubStore: HubStore,
    private val sessions: SessionStore,
    private val stats: StatsRepository,
) : ViewModel() {
    private var meta = sessions.read(ID)
    private var visibleSince: Long? = null
    private val metaWrites = Channel<SessionMeta>(Channel.CONFLATED)

    init {
        viewModelScope.launch(Dispatchers.IO) { for (m in metaWrites) sessions.write(ID, m) }
    }

    var history by mutableStateOf(store.load(SwitchesEngine)?.history ?: newGame())
        private set
    var daily by mutableStateOf(meta.daily)
        private set

    val summary: StateFlow<StatsSummary?> = stats.summary(ID, DIFFICULTY).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val streaks: StateFlow<Streaks?> =
        stats.streaks(ID) { today() }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun onHistoryChange(next: History<SwitchesState, SwitchesAction>) {
        val wasSolved = SwitchesEngine.isSolved(history.current)
        history = next
        writer.submit(SwitchesEngine, next)
        val solved = SwitchesEngine.isSolved(next.current)
        if (solved && !wasSolved && !meta.recorded) recordWin()
        persistMeta()
        viewModelScope.launch(Dispatchers.IO) {
            hubStore.update {
                if (solved) it.without(ID) else it.with(HubEntry(ID, DIFFICULTY, System.currentTimeMillis()))
            }
        }
    }

    fun onNewGame() = start(daily = false)

    fun onDaily() = start(daily = true)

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

    suspend fun flush() = writer.flush()

    private fun elapsedMs() = meta.elapsedMs + (visibleSince?.let { SystemClock.elapsedRealtime() - it } ?: 0L)

    private fun start(daily: Boolean) {
        val unfinished = !SwitchesEngine.isSolved(history.current) && history.canUndo
        if (unfinished && !meta.daily) recordLoss()
        val seed = if (daily) dailySeed(ID, SwitchesEngine.generatorVersion, LocalDate.now().toString()) else System.nanoTime()
        this.daily = daily
        meta = SessionMeta(daily = daily, epochDay = today())
        visibleSince = visibleSince?.let { SystemClock.elapsedRealtime() }
        onHistoryChange(newGame(seed))
    }

    private fun recordWin() {
        val m = meta.copy(elapsedMs = elapsedMs(), recorded = true)
        meta = m
        viewModelScope.launch(Dispatchers.IO) {
            // Only the first daily win of a day counts, so replaying the daily cannot pad the stats.
            if (m.daily && stats.hasDailyWin(ID, m.epochDay)) return@launch
            stats.record(GameResult(gameId = ID, difficulty = DIFFICULTY, daily = m.daily, won = true, durationMs = m.elapsedMs, epochDay = m.epochDay))
        }
    }

    private fun recordLoss() {
        val m = meta.copy(elapsedMs = elapsedMs())
        viewModelScope.launch(Dispatchers.IO) {
            stats.record(GameResult(gameId = ID, difficulty = DIFFICULTY, daily = false, won = false, durationMs = m.elapsedMs, epochDay = today()))
        }
    }

    private fun persistMeta() {
        val m = meta.copy(elapsedMs = elapsedMs())
        metaWrites.trySend(m)
    }

    private fun today() = LocalDate.now().toEpochDay()

    private fun newGame(seed: Long = System.nanoTime()) =
        History.start<SwitchesState, SwitchesAction>(SwitchesEngine.newGame(SwitchesConfig(SIZE), seed))

    private companion object {
        const val ID = "switches"
        const val SIZE = 5
        const val DIFFICULTY = "5x5"
    }
}
