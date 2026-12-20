package app.puzzles.nav

import androidx.lifecycle.ViewModelStore
import app.puzzles.data.DailyMark
import app.puzzles.data.HubStore
import app.puzzles.data.SaveStore
import app.puzzles.data.SaveWriter
import app.puzzles.data.SessionStore
import app.puzzles.data.stats.GameResult
import app.puzzles.data.stats.DifficultyRow
import app.puzzles.data.stats.GameResultDao
import app.puzzles.data.stats.StatsRepository
import app.puzzles.data.stats.SummaryRow
import app.puzzles.games.switches.SwitchesAction
import app.puzzles.games.switches.SwitchesConfig
import app.puzzles.games.switches.SwitchesEngine
import app.puzzles.games.switches.SwitchesState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import app.puzzles.ui.PlayCodeResult
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSystemClock
import java.time.Duration

private class FakeResults : GameResultDao {
    val rows = mutableListOf<GameResult>()

    override suspend fun insert(result: GameResult) {
        rows += result
    }

    override suspend fun insertAll(results: List<GameResult>) {
        rows += results
    }

    override suspend fun all(): List<GameResult> = rows.toList()

    override fun observeSummary(gameId: String, difficulty: String) = flowOf(SummaryRow(0, 0, null, null, null))

    override fun observeDailyWinDays(gameId: String) = flowOf(emptyList<Long>())

    override fun observeByDifficulty(gameId: String) = flowOf(emptyList<DifficultyRow>())

    override suspend fun dailyWinsOn(gameId: String, epochDay: Long) = 0

    override suspend fun clear() = rows.clear()
}

private typealias SwitchesModel = GameViewModel<SwitchesState, SwitchesAction, SwitchesConfig>

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GameViewModelTest {
    @get:Rule val folder = TemporaryFolder()

    private val results = FakeResults()
    private val screens = ViewModelStore()
    private lateinit var store: SaveStore
    private lateinit var writer: SaveWriter
    private var opened = 0

    @Before fun setUp() {
        store = SaveStore(folder.root)
        writer = SaveWriter(CoroutineScope(SupervisorJob()), store, Dispatchers.Unconfined)
    }

    private fun open(): SwitchesModel {
        val spec = GameSpec(
            engine = SwitchesEngine,
            difficultyOf = { _: SwitchesState -> "5x5" },
            configFor = { SwitchesConfig(5) },
            defaultDifficulty = "5x5",
            codeTag = "SWI",
        )
        val model = object : SwitchesModel(
            spec,
            store,
            writer,
            HubStore(folder.root),
            SessionStore(folder.root),
            StatsRepository(results),
            Dispatchers.Unconfined,
            Dispatchers.Unconfined,
        ) {}
        screens.put("screen${opened++}", model)
        return model
    }

    private val SwitchesModel.board get() = history!!.current

    private fun SwitchesModel.tap(cell: Int = 0) = onHistoryChange(history!!.apply(SwitchesEngine, SwitchesAction.Tap(cell)).first)

    private fun SwitchesModel.newGame() = onNewGame("5x5")

    @Test fun newGameCanBeTakenBack() {
        val model = open()
        model.tap()
        val before = model.board
        model.newGame()
        assertNotNull(model.undoOffer)

        model.undoNewGame()

        assertEquals(before, model.board)
        assertTrue(model.history!!.canUndo)
        assertNull(model.undoOffer)
        assertEquals(emptyList<GameResult>(), results.rows)
    }

    @Test fun theReplacedGameIsALossOnceTheOfferEnds() {
        val model = open()
        model.tap()
        model.newGame()
        assertEquals(emptyList<GameResult>(), results.rows)

        model.commitNewGame()

        assertEquals(listOf(false), results.rows.map { it.won })
    }

    @Test fun zenModeRecordsNothing() {
        val model = open()
        model.recordStats = false
        model.tap()
        model.newGame()
        model.commitNewGame()

        assertEquals(emptyList<GameResult>(), results.rows)
    }

    @Test fun anUnreadableSaveIsSetAsideAndReported() {
        val saves = java.io.File(folder.root, "saves").apply { mkdirs() }
        java.io.File(saves, "switches.json").writeText("not a save")

        val model = open()

        assertTrue(model.brokenSave)
        model.brokenSaveShown()
        assertEquals(false, model.brokenSave)
        assertTrue(java.io.File(saves, "broken").listFiles()!!.isNotEmpty())
    }

    @Test fun showDailyOpensTheDailyAndNeverLeavesIt() {
        val model = open()
        assertEquals(false, model.daily)

        model.showDaily()
        assertEquals(true, model.daily)
        model.tap()
        val played = model.board

        model.showDaily()

        assertEquals(true, model.daily)
        assertEquals(played, model.board)
    }

    @Test fun aPastDailyIsPlayedApartFromTheOthersAndCountsNowhere() {
        val model = open()
        model.tap()
        val hub = HubStore(folder.root)
        val day = java.time.LocalDate.now().toEpochDay() - 3

        model.onArchive(day)

        assertEquals(day, model.archiveDay)
        assertEquals(false, model.daily)
        assertEquals(null, model.archiveDays().first { it.epochDay == day }.status)
        model.tap()
        assertEquals(false, model.archiveDays().first { it.epochDay == day }.status!!.done)
        while (!SwitchesEngine.isSolved(model.board)) {
            val cell = SwitchesEngine.hint(model.board)!!.cells.first()
            model.tap(cell.row * 5 + cell.col)
        }
        assertEquals(emptyList<GameResult>(), results.rows)
        assertEquals(null, hub.read().latest?.takeIf { it.daily })
        assertEquals(true, model.archiveDays().first { it.epochDay == day }.status!!.done)

        model.onNewGame("5x5")
        assertEquals(null, model.archiveDay)
        model.onArchive(day)
        assertEquals(true, SwitchesEngine.isSolved(model.board))
        // Only the free game that New game replaced counts (as a loss); the archive added nothing.
        assertEquals(listOf(false), results.rows.map { it.won })
    }

    @Test fun theArchiveOffersNothingOlderOrNewer() {
        val model = open()
        val today = java.time.LocalDate.now().toEpochDay()
        model.onArchive(today)
        model.onArchive(today - 31)
        assertEquals(null, model.archiveDay)
        assertEquals(today - 1, model.archiveDays().first().epochDay)
    }

    @Test fun aPuzzleCodeBringsBackTheSamePuzzle() {
        val model = open()
        val code = model.puzzleCode()!!
        val board = model.board
        model.tap()
        model.newGame()
        assertTrue(model.board != board)

        assertEquals(PlayCodeResult.Started, model.playCode(code.lowercase()))

        assertEquals(board, model.board)
        assertEquals(code, model.puzzleCode())
    }

    @Test fun badCodesAreToldApart() {
        val model = open()
        val code = model.puzzleCode()!!
        assertEquals(PlayCodeResult.Invalid, model.playCode("hello"))
        assertEquals(PlayCodeResult.Invalid, model.playCode(code.dropLast(1) + (if (code.last() == '0') '1' else '0')))
        val other = app.puzzles.core.engine.code.PuzzleCode("SUD", 1, "EASY", 5).encode()
        assertEquals(PlayCodeResult.OtherGame, model.playCode(other))
        val future = app.puzzles.core.engine.code.PuzzleCode("SWI", 2, "5X5", 5).encode()
        assertEquals(PlayCodeResult.Unsupported, model.playCode(future))
    }

    @Test fun theHubLearnsHowFarTodaysDailyHasGot() {
        val model = open()
        val hub = HubStore(folder.root)
        model.onDaily()
        assertEquals(emptyList<DailyMark>(), hub.read().dailies)

        model.tap()
        assertEquals(listOf(false), hub.read().dailies.map { it.done })
        assertEquals(true, hub.read().latest?.daily)

        while (!SwitchesEngine.isSolved(model.board)) {
            val cell = SwitchesEngine.hint(model.board)!!.cells.first()
            model.tap(cell.row * 5 + cell.col)
        }
        assertEquals(listOf(true), hub.read().dailies.map { it.done })
        assertNull(hub.read().latest)
    }

    @Test fun timeRunsOnlyWhileShownAndStopsWhenSolved() {
        val model = open()
        model.onVisible(true)
        ShadowSystemClock.advanceBy(Duration.ofSeconds(5))
        assertEquals(5_000L, model.elapsedMs())

        while (!SwitchesEngine.isSolved(model.board)) {
            val cell = SwitchesEngine.hint(model.board)!!.cells.first()
            model.tap(cell.row * 5 + cell.col)
        }
        ShadowSystemClock.advanceBy(Duration.ofSeconds(5))

        assertEquals(5_000L, model.elapsedMs())
        assertEquals(listOf(5_000L), results.rows.map { it.durationMs })
    }

    @Test fun leavingTheScreenEndsTheOffer() {
        val model = open()
        model.tap()
        model.newGame()

        screens.clear()

        assertEquals(1, results.rows.size)
    }

    @Test fun goingToTheBackgroundEndsTheOffer() {
        val model = open()
        model.onVisible(true)
        model.tap()
        model.newGame()

        model.onVisible(false)

        assertNull(model.undoOffer)
        assertEquals(1, results.rows.size)
    }

    @Test fun anUntouchedBoardNeitherCountsNorEndsTheEarlierOffer() {
        val model = open()
        model.newGame()
        assertNull(model.undoOffer)

        model.tap()
        val before = model.board
        model.newGame()
        model.newGame()
        model.undoNewGame()

        assertEquals(before, model.board)
        assertEquals(emptyList<GameResult>(), results.rows)
    }

    @Test fun dailyAndFreeGameResumeWhereTheyWereLeft() {
        val model = open()
        model.tap()
        val free = model.board

        model.onDaily()
        assertTrue(model.daily)
        assertTrue(model.canResume)
        model.tap(1)
        val daily = model.board

        model.onDaily()
        assertFalse(model.daily)
        assertEquals(free, model.board)

        model.onDaily()
        assertEquals(daily, model.board)
        assertTrue(model.history!!.canUndo)
        assertNull(model.undoOffer)
        assertEquals(emptyList<GameResult>(), results.rows)
    }

    @Test fun reopeningShowsTheDailyAndKeepsTheFreeGame() {
        val first = open()
        first.tap()
        val free = first.board
        first.onDaily()
        first.tap(1)
        val daily = first.board
        screens.clear()

        val second = open()
        assertTrue(second.daily)
        assertEquals(daily, second.board)

        second.onDaily()
        assertEquals(free, second.board)
    }

    @Test fun undoingANewGameStartedFromTheDailyReturnsToTheDaily() {
        val model = open()
        model.tap()
        val free = model.board
        model.onDaily()
        val daily = model.board
        model.newGame()
        assertFalse(model.daily)

        model.undoNewGame()

        assertTrue(model.daily)
        assertEquals(daily, model.board)
        model.onDaily()
        assertEquals(free, model.board)
    }
}
