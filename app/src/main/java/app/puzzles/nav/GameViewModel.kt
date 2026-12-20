package app.puzzles.nav

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.puzzles.core.engine.code.PuzzleCode
import app.puzzles.core.engine.game.GameEngine
import app.puzzles.core.engine.game.GameEvent
import app.puzzles.core.engine.game.History
import app.puzzles.core.engine.game.Reduction
import app.puzzles.core.engine.random.dailySeed
import app.puzzles.data.DailyMark
import app.puzzles.data.HubEntry
import app.puzzles.data.HubStore
import app.puzzles.data.SaveStore
import app.puzzles.data.SaveWriter
import app.puzzles.data.SessionMeta
import app.puzzles.data.SessionStore
import app.puzzles.data.Thumbnail
import app.puzzles.data.stats.GameResult
import app.puzzles.data.stats.StatsRepository
import app.puzzles.data.stats.StatsSummary
import app.puzzles.data.stats.Streaks
import app.puzzles.data.ARCHIVE_DAYS
import app.puzzles.data.archiveSlot
import app.puzzles.data.dailySlot
import app.puzzles.data.moveDailyToItsSlot
import app.puzzles.data.pruneArchive
import app.puzzles.ui.ArchiveDay
import app.puzzles.ui.DailyStatus
import app.puzzles.ui.PlayCodeResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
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
    /** The board as the Hub draws it; null for none. */
    val thumbnail: (S) -> Thumbnail? = { null },
    /** True for a board in progress even with nothing to undo, so that replacing it can be taken back. */
    val isStarted: (S) -> Boolean = { false },
    /** True while the clock waits for a first move. */
    val awaitsFirstMove: (S) -> Boolean = { false },
    /** Three capital letters naming the game in puzzle codes; null for a game without codes. */
    val codeTag: String? = null,
    /** The difficulty ids a puzzle code may name. */
    val difficulties: List<String> = listOf(defaultDifficulty),
)

/** A game's save and what goes with it. */
private class Session<S : Any, A : Any>(val history: History<S, A>, val meta: SessionMeta)

/** The free game New game replaced, held until the offer to bring it back ends. */
private class Replaced<S : Any, A : Any>(val session: Session<S, A>, val fromDaily: Boolean)

/**
 * Owns a game's [History] and its session ([SessionMeta]): saves on every change, keeps `hub.json` current,
 * tracks time played while the screen is visible, and records the result in the stats when a game is won
 * or lost (or abandoned by starting another one); see [GameSpec.winEndsGame]. Only the first result counts, so undoing a loss cannot
 * turn it into a win. Puzzles are generated off the main thread.
 *
 * The daily and free play each keep their own save ([dailySlot]), so neither replaces the other. A free game
 * replaced by New game counts as abandoned only once it can no longer be brought back ([undoNewGame]).
 */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class GameViewModel<S : Any, A : Any, C : Any>(
    private val spec: GameSpec<S, A, C>,
    private val store: SaveStore,
    private val writer: SaveWriter,
    private val hubStore: HubStore,
    private val sessions: SessionStore,
    private val stats: StatsRepository,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val compute: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {
    private val engine = spec.engine
    private val id = engine.id.value
    val gameId: String get() = id
    private var meta = SessionMeta()
    private var visibleSince: Long? = null

    /** The game on screen is over or has not begun, so its time does not run. */
    private var stopped = false
    private val diskWrites = Channel<() -> Unit>(Channel.UNLIMITED)
    private var generation: Job? = null

    /** The save not on screen, once it has been: newer than the disk may be. Keyed by "is daily". */
    private val parked = mutableMapOf<Boolean, Session<S, A>>()
    private var replaced: Replaced<S, A>? = null
    private var offers = 0

    /** Null only until the first puzzle of a fresh install has been generated. */
    var history by mutableStateOf<History<S, A>?>(null)
        private set
    var daily by mutableStateOf(false)
        private set
    /** False in zen mode: a finished game writes nothing to the statistics. */
    var recordStats = true

    var generating by mutableStateOf(false)
        private set

    /** The day of the past daily on screen (days since 1970-01-01), or null. It has its own save and counts nowhere. */
    var archiveDay by mutableStateOf<Long?>(null)
        private set

    /** How today's daily stands, whichever board is shown; null while it has not been played. */
    var dailyStatus by mutableStateOf<DailyStatus?>(null)
        private set

    /** Today's daily is shown and there is a free game to go back to. */
    var canResume by mutableStateOf(false)
        private set

    /** Non-null while New game can be taken back; a new value for every offer. */
    var undoOffer by mutableStateOf<Int?>(null)
        private set

    /** A save could not be read and was set aside; true until the screen has said so. */
    var brokenSave by mutableStateOf(false)
        private set

    private val difficulty = MutableStateFlow(spec.defaultDifficulty)

    val summary: StateFlow<StatsSummary?> =
        difficulty.flatMapLatest { stats.summary(id, it) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val streaks: StateFlow<Streaks?> =
        stats.streaks(id) { today() }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        // Not cancellable: what is queued when the screen closes still has to reach the disk.
        viewModelScope.launch(NonCancellable + io) { for (write in diskWrites) write() }
        moveDailyToItsSlot(store, sessions, id)
        val todayAtStart = today()
        diskWrites.trySend { pruneArchive(store, sessions, id, todayAtStart) }
        val wasDaily = sessions.isDailyActive(id)
        val saved = load(wasDaily) ?: if (wasDaily) load(false) else null
        if (saved != null) {
            daily = saved.meta.daily
            meta = saved.meta
            history = saved.history
            stopped = isClockStopped(saved.history.current)
            difficulty.value = spec.difficultyOf(saved.history.current)
            if (!saved.meta.daily) dailyStatus = savedDailyStatus()
            updateCanResume()
        } else {
            start(daily = false, difficulty = spec.defaultDifficulty)
        }
    }

    fun onHistoryChange(next: History<S, A>) {
        val wasSolved = history?.let { engine.isSolved(it.current) } ?: false
        publish(next, wasSolved)
    }

    fun onNewGame(difficulty: String) = start(daily = false, difficulty = difficulty)

    /** Today's daily is resumed if there is one; while it is shown, this goes back to the free game. */
    fun onDaily() {
        val saved = session(daily = true)
        if (saved == null || saved.meta.epochDay != today()) {
            start(daily = true, difficulty = spec.dailyDifficulty)
            return
        }
        cancelGeneration()
        if (!daily) {
            show(saved)
        } else {
            session(daily = false)?.let(::show)
        }
    }

    /** Opens today's daily, resuming it if it is already there; unlike [onDaily] it never goes back to the free game. */
    fun showDaily() {
        if (!daily || session(daily = true)?.meta?.epochDay != today()) onDaily()
    }

    /** Opens the daily of a past day, resuming it if it was started. Nothing played there counts in the stats. */
    fun onArchive(epochDay: Long) {
        if (epochDay >= today() || epochDay < today() - ARCHIVE_DAYS || epochDay == archiveDay) return
        cancelGeneration()
        val slot = archiveSlot(id, epochDay)
        val loaded = if (store.exists(slot)) store.load(engine, slot) else null
        if (loaded == null) {
            start(daily = false, difficulty = spec.dailyDifficulty, archiveDay = epochDay)
        } else {
            show(Session(loaded.history, sessions.read(slot).copy(daily = false, archiveDay = epochDay)))
        }
    }

    /** The past days on offer, newest first, with how each stands. Reads the disk. */
    fun archiveDays(): List<ArchiveDay> = (1..ARCHIVE_DAYS).map { back ->
        val day = today() - back
        val slot = archiveSlot(id, day)
        // A day that was only opened, with no move made, still reads as not played.
        val started = store.exists(slot) && store.load(engine, slot)?.history?.let { it.canUndo || spec.isStarted(it.current) } == true
        val status = if (!started) null else sessions.read(slot).let { DailyStatus(it.recorded, it.elapsedMs) }
        ArchiveDay(day, status)
    }

    /** The code that names the puzzle on screen, or null for a game without codes or a save from before them. */
    fun puzzleCode(): String? {
        val tag = spec.codeTag ?: return null
        val board = history?.current ?: return null
        val seed = meta.seed ?: return null
        return PuzzleCode(tag, meta.generator, spec.difficultyOf(board).uppercase(), seed).encode()
    }

    /** Starts a new free game from a code, like New game (the game it replaces can be brought back). */
    fun playCode(text: String): PlayCodeResult {
        val tag = spec.codeTag
        val code = PuzzleCode.decode(text)
        val difficulty = code?.params?.lowercase()
        return when {
            tag == null || code == null -> PlayCodeResult.Invalid
            code.game != tag -> PlayCodeResult.OtherGame
            code.generatorVersion != engine.generatorVersion || difficulty !in spec.difficulties -> PlayCodeResult.Unsupported
            else -> {
                start(daily = false, difficulty = difficulty!!, fixedSeed = code.seed)
                PlayCodeResult.Started
            }
        }
    }

    /** Puts back the free game that New game replaced, and the daily on screen if it was started from there. */
    fun undoNewGame() {
        val old = replaced ?: return
        clearOffer()
        cancelGeneration()
        show(old.session)
        if (old.fromDaily) session(daily = true)?.let(::show)
    }

    /** The offer to undo is over: the replaced game now counts as abandoned. */
    fun commitNewGame() {
        val old = replaced ?: return
        clearOffer()
        abandon(old.session)
    }

    override fun onCleared() {
        commitNewGame()
        diskWrites.close()
    }

    /** Call from ON_START / ON_STOP: time only counts while the screen is visible. */
    fun onVisible(visible: Boolean) {
        if (visible && visibleSince == null) {
            visibleSince = SystemClock.elapsedRealtime()
        } else if (!visible && visibleSince != null) {
            meta = meta.copy(elapsedMs = elapsedMs())
            visibleSince = null
            persistMeta()
            updateHub()
            commitNewGame()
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
            val reduction = withContext(compute) { move(current) { isActive } }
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
        writer.submit(engine, next, currentSlot())
        val solved = engine.isSolved(next.current)
        val lost = spec.isLost(next.current)
        val won = solved && !wasSolved && spec.winEndsGame
        if (won && !meta.recorded) takeResult().let { if (archiveDay == null) recordWin(next.current, it) }
        if (lost && !meta.recorded) takeResult().let { if (archiveDay == null) recordEnd(next.current, it) }
        stopClock(isClockStopped(next.current))
        persistMeta()
        updateHub()
    }

    /** Keeps the Hub's Continue card and daily state in step with the game on screen. */
    private fun updateHub() {
        if (archiveDay != null) return
        val current = history ?: return
        val board = current.current
        val solved = engine.isSolved(board)
        val lost = spec.isLost(board)
        val entry = HubEntry(
            gameId = id,
            difficulty = spec.difficultyOf(board),
            updatedAtMs = System.currentTimeMillis(),
            daily = daily,
            elapsedMs = elapsedMs(),
            thumbnail = spec.thumbnail(board),
        )
        val over = isOver(board)
        // A game that goes on after solving has done its daily when it gets there, or when it can go no further.
        val done = solved || (!spec.winEndsGame && lost)
        val mark = if (daily && (done || current.canUndo)) DailyMark(id, meta.epochDay, done, elapsedMs().takeIf { done }) else null
        if (mark != null) dailyStatus = DailyStatus(done, elapsedMs())
        diskWrites.trySend {
            hubStore.update {
                val next = if (over) it.without(id) else it.with(entry)
                if (mark == null) next else next.mark(mark)
            }
        }
    }

    /** From what the Hub knows, for a daily that is not on screen when the game opens. */
    private fun savedDailyStatus(): DailyStatus? {
        val mark = hubStore.read().dailies.firstOrNull { it.gameId == id && it.epochDay == today() } ?: return null
        return DailyStatus(mark.done, sessions.read(dailySlot(id)).elapsedMs)
    }

    /** Time played on the game on screen. */
    fun elapsedMs() = meta.elapsedMs + (visibleSince?.takeUnless { stopped }?.let { SystemClock.elapsedRealtime() - it } ?: 0L)

    private fun isOver(board: S) = spec.isLost(board) || (spec.winEndsGame && engine.isSolved(board))

    private fun isClockStopped(board: S) = spec.awaitsFirstMove(board) || isOver(board)

    /** Banks the time so far; undoing a loss starts the clock again from there. */
    private fun stopClock(stop: Boolean) {
        if (stop == stopped) return
        meta = meta.copy(elapsedMs = elapsedMs())
        visibleSince = visibleSince?.let { SystemClock.elapsedRealtime() }
        stopped = stop
    }

    private fun slot(daily: Boolean) = if (daily) dailySlot(id) else id

    private fun currentSlot() = archiveDay?.let { archiveSlot(id, it) } ?: slot(daily)

    private fun load(daily: Boolean): Session<S, A>? {
        val existed = store.exists(slot(daily))
        val loaded = store.load(engine, slot(daily))
        // A save that was there but did not load has been moved to saves/broken.
        if (existed && loaded == null) brokenSave = true
        return loaded?.let { Session(it.history, sessions.read(slot(daily)).copy(daily = daily)) }
    }

    /** The screen has told the player about a broken save. */
    fun brokenSaveShown() {
        brokenSave = false
    }

    private fun current(): Session<S, A>? = history?.let { Session(it, meta.copy(elapsedMs = elapsedMs())) }

    private fun session(daily: Boolean): Session<S, A>? = if (daily == this.daily && archiveDay == null) current() else parked[daily] ?: load(daily)

    /** Puts [session] on screen, keeping the other save for later. */
    private fun show(session: Session<S, A>) {
        val to = session.meta.daily
        val toArchive = session.meta.archiveDay.takeIf { it != 0L }
        if (to != daily || toArchive != archiveDay) {
            // Leaving the board the offer was made on ends it.
            commitNewGame()
            if (daily && archiveDay == null) dailyStatus?.let { dailyStatus = DailyStatus(it.done, elapsedMs()) }
            current()?.let {
                persistMeta()
                // A past daily is saved on its own; it is read again when it is opened.
                if (archiveDay == null) parked[daily] = it
            }
        }
        if (toArchive == null) parked.remove(to)
        daily = to
        archiveDay = toArchive
        diskWrites.trySend { sessions.setDailyActive(id, to) }
        meta = session.meta
        visibleSince = visibleSince?.let { SystemClock.elapsedRealtime() }
        difficulty.value = spec.difficultyOf(session.history.current)
        updateCanResume()
        publish(session.history, wasSolved = engine.isSolved(session.history.current))
    }

    private fun updateCanResume() {
        canResume = daily && meta.epochDay == today() && (false in parked || store.exists(slot(false)))
    }

    private fun cancelGeneration() {
        generation?.cancel()
        generating = false
    }

    private fun start(daily: Boolean, difficulty: String, archiveDay: Long? = null, fixedSeed: Long? = null) {
        cancelGeneration()
        generating = true
        val seed = when {
            fixedSeed != null -> fixedSeed
            archiveDay != null -> dailySeed(id, engine.generatorVersion, LocalDate.ofEpochDay(archiveDay).toString())
            daily -> dailySeed(id, engine.generatorVersion, LocalDate.now().toString())
            else -> System.nanoTime()
        }
        generation = viewModelScope.launch {
            val board = withContext(compute) {
                spec.prepare(engine.newGame(spec.configFor(difficulty), seed) { isActive }, daily || archiveDay != null) { isActive }
            }
            ensureActive()
            if (archiveDay != null) {
                generating = false
                show(Session(History.start(board), SessionMeta(epochDay = archiveDay, archiveDay = archiveDay, seed = seed, generator = engine.generatorVersion)))
                return@launch
            }
            val fromDaily = this@GameViewModel.daily
            val old = session(daily)
            generating = false
            show(Session(History.start(board), SessionMeta(daily = daily, epochDay = today(), seed = seed, generator = engine.generatorVersion)))
            if (old != null) replace(old, fromDaily)
        }
    }

    /** Deals with the game a new board has just replaced. Only a free game can be brought back. */
    private fun replace(old: Session<S, A>, fromDaily: Boolean) {
        val board = old.history.current
        val worthKeeping = !isOver(board) && !old.meta.recorded && (old.history.canUndo || spec.isStarted(board))
        when {
            old.meta.daily -> abandon(old)
            worthKeeping -> {
                commitNewGame()
                replaced = Replaced(old, fromDaily)
                undoOffer = ++offers
            }
            // Replacing an untouched board leaves the earlier offer standing.
            replaced != null -> undoOffer = ++offers
        }
    }

    private fun clearOffer() {
        replaced = null
        undoOffer = null
    }

    /** A daily that can be resumed is not a loss; a game that keeps a score records what it reached. */
    private fun abandon(session: Session<S, A>) {
        val board = session.history.current
        if (session.meta.recorded || !session.history.canUndo) return
        if (!spec.winEndsGame) {
            recordEnd(board, session.meta)
        } else if (!engine.isSolved(board) && !session.meta.daily) {
            recordLoss(board, session.meta, epochDay = today())
        }
    }

    /** Marks the game on screen as counted and returns what to record it with. */
    private fun takeResult(): SessionMeta {
        meta = meta.copy(recorded = true)
        return meta.copy(elapsedMs = elapsedMs())
    }

    /** The game is over for the stats, won or not. */
    private fun recordEnd(board: S, m: SessionMeta) {
        if (!spec.winEndsGame && engine.isSolved(board)) {
            recordWin(board, m)
        } else {
            recordLoss(board, m, m.epochDay)
        }
    }

    private fun recordWin(board: S, m: SessionMeta) {
        val result = result(board, m, won = true, epochDay = m.epochDay)
        record {
            // Only the first daily win of a day counts, so replaying the daily cannot pad the stats.
            if (!m.daily || !stats.hasDailyWin(id, m.epochDay)) stats.record(result)
        }
    }

    private fun recordLoss(board: S, m: SessionMeta, epochDay: Long) {
        val result = result(board, m, won = false, epochDay = epochDay)
        record { stats.record(result) }
    }

    /** Not cancellable: the last offer to undo ends when the screen is closed, after this scope. */
    private fun record(write: suspend () -> Unit) {
        if (!recordStats) return
        viewModelScope.launch(NonCancellable + io) { write() }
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
        val slot = currentSlot()
        diskWrites.trySend { sessions.write(slot, m) }
    }

    private fun today() = LocalDate.now().toEpochDay()
}
