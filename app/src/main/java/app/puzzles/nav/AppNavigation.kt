package app.puzzles.nav

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarDuration
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import app.puzzles.core.engine.game.GameEvent
import app.puzzles.core.engine.game.History
import app.puzzles.feature.hub.GameStatsLine
import app.puzzles.feature.hub.HubRoute
import app.puzzles.feature.hub.R as HubR
import app.puzzles.feature.settings.AboutRoute
import app.puzzles.feature.stats.StatsRoute
import app.puzzles.feature.settings.SettingsRoute
import app.puzzles.games.binary.ui.BinaryGameScreen
import app.puzzles.games.solitaire.ui.SolitaireGameScreen
import app.puzzles.games.freecell.ui.FreecellGameScreen
import app.puzzles.games.stars.ui.StarsGameScreen
import app.puzzles.games.codebreaker.ui.CodeBreakerGameScreen
import app.puzzles.games.killer.ui.KillerGameScreen
import app.puzzles.games.pixel.ui.PixelGameScreen
import app.puzzles.games.merge.ui.MergeGameScreen
import app.puzzles.games.mines.ui.MinesGameScreen
import app.puzzles.games.sudoku.ui.SudokuGameScreen
import app.puzzles.games.switches.ui.SwitchesGameScreen
import app.puzzles.ui.ArchiveDay
import app.puzzles.ui.DailyStatus
import app.puzzles.ui.GameChrome
import app.puzzles.ui.ResultFacts
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
data object HubKey : NavKey

@Serializable
data class GameKey(val gameId: String, val daily: Boolean = false, val code: String? = null) : NavKey

@Serializable
data object SettingsKey : NavKey

@Serializable
data object AboutKey : NavKey

@Serializable
data class StatsKey(val gameId: String? = null) : NavKey

@Composable
fun AppNavigation(launch: app.puzzles.LaunchRequest?, onLaunchHandled: () -> Unit, haptics: Boolean, sounds: Boolean, flagWarnings: Boolean, largeCells: Boolean, showTimer: Boolean, showTips: Boolean, zen: Boolean, leftHanded: Boolean, helpSeen: Set<String>, onHelpSeen: (String) -> Unit) {
    // Nav entries are remembered, so they must read the setting through state to see a change.
    val warnFlags by rememberUpdatedState(flagWarnings)
    val bigCells by rememberUpdatedState(largeCells)
    val lefty by rememberUpdatedState(leftHanded)
    val timer by rememberUpdatedState(showTimer)
    val tips by rememberUpdatedState(showTips)
    val zenMode by rememberUpdatedState(zen)
    val seen by rememberUpdatedState(helpSeen)
    val markSeen by rememberUpdatedState(onHelpSeen)
    val feedback = rememberFeedback(haptics, sounds)
    val backStack = rememberNavBackStack(HubKey)
    // A launcher shortcut opens its game straight over the Hub.
    LaunchedEffect(launch) {
        launch?.let {
            while (backStack.size > 1) backStack.removeLastOrNull()
            backStack.add(GameKey(it.gameId, it.daily, it.code))
            onLaunchHandled()
        }
    }
    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<HubKey> {
                HubRoute(
                    showTimer = timer,
                    onOpenGame = { backStack.add(GameKey(it)) },
                    onOpenDaily = { backStack.add(GameKey(it, daily = true)) },
                    onOpenStats = { backStack.add(StatsKey()) },
                    onOpenSettings = { backStack.add(SettingsKey) },
                )
            }
            entry<SettingsKey> { SettingsRoute(onBack = { backStack.removeLastOrNull() }, onAbout = { backStack.add(AboutKey) }) }
            entry<AboutKey> { AboutRoute(onBack = { backStack.removeLastOrNull() }) }
            entry<StatsKey> { key -> StatsRoute(onBack = { backStack.removeLastOrNull() }, initialGame = key.gameId) }
            entry<GameKey> { key ->
                val frame = FrameOptions(
                    showTimer = timer,
                    showTips = tips,
                    zen = zenMode,
                    helpSeen = seen,
                    onHelpSeen = { markSeen(it) },
                    onBack = { backStack.removeLastOrNull() },
                    onSettings = { backStack.add(SettingsKey) },
                    onStats = { backStack.add(StatsKey(key.gameId)) },
                    openDaily = key.daily,
                    openCode = key.code,
                )
                when (key.gameId) {
                    "sudoku" -> SudokuRoute(feedback, frame)
                    "mines" -> MinesRoute(feedback, warnFlags, bigCells, lefty, frame)
                    "merge" -> MergeRoute(feedback, frame)
                    "binary" -> BinaryRoute(feedback, frame)
                    "pixel" -> PixelRoute(feedback, frame)
                    "solitaire" -> SolitaireRoute(feedback, frame)
                    "stars" -> StarsRoute(feedback, frame)
                    "freecell" -> FreecellRoute(feedback, frame)
                    "codebreaker" -> CodeBreakerRoute(feedback, frame)
                    "killer" -> KillerRoute(feedback, frame)
                    else -> SwitchesRoute(feedback, frame)
                }
            }
        },
    )
}

/** What the game screens take from the app around them. */
private class FrameOptions(
    val showTimer: Boolean,
    val showTips: Boolean,
    val zen: Boolean,
    val helpSeen: Set<String>,
    val onHelpSeen: (String) -> Unit,
    val onBack: () -> Unit,
    val onSettings: () -> Unit,
    val onStats: () -> Unit,
    /** The Hub asked for today's daily rather than the game as it was left. */
    val openDaily: Boolean = false,
    val openCode: String? = null,
)

@Composable
private fun SwitchesRoute(feedback: (List<GameEvent>) -> Unit, frame: FrameOptions, viewModel: SwitchesViewModel = hiltViewModel()) {
    GameFrame(viewModel, frame) { history, chrome ->
        SwitchesGameScreen(
            history = history,
            onHistoryChange = viewModel::onHistoryChange,
            onNewGame = viewModel::onNewGame,
            chrome = chrome,
            onEvents = feedback,
        )
    }
}

@Composable
private fun FreecellRoute(feedback: (List<GameEvent>) -> Unit, frame: FrameOptions, viewModel: FreecellViewModel = hiltViewModel()) {
    GameFrame(viewModel, frame) { history, chrome ->
        FreecellGameScreen(
            history = history,
            onHistoryChange = viewModel::onHistoryChange,
            onNewGame = viewModel::onNewGame,
            chrome = chrome,
            onEvents = feedback,
        )
    }
}

@Composable
private fun StarsRoute(feedback: (List<GameEvent>) -> Unit, frame: FrameOptions, viewModel: StarsViewModel = hiltViewModel()) {
    GameFrame(viewModel, frame) { history, chrome ->
        StarsGameScreen(
            history = history,
            onHistoryChange = viewModel::onHistoryChange,
            onNewGame = viewModel::onNewGame,
            chrome = chrome,
            onEvents = feedback,
        )
    }
}

@Composable
private fun SolitaireRoute(feedback: (List<GameEvent>) -> Unit, frame: FrameOptions, viewModel: SolitaireViewModel = hiltViewModel()) {
    GameFrame(viewModel, frame) { history, chrome ->
        SolitaireGameScreen(
            history = history,
            onHistoryChange = viewModel::onHistoryChange,
            onNewGame = viewModel::onNewGame,
            chrome = chrome,
            onEvents = feedback,
        )
    }
}

@Composable
private fun BinaryRoute(feedback: (List<GameEvent>) -> Unit, frame: FrameOptions, viewModel: BinaryViewModel = hiltViewModel()) {
    GameFrame(viewModel, frame) { history, chrome ->
        BinaryGameScreen(
            history = history,
            onHistoryChange = viewModel::onHistoryChange,
            onNewGame = viewModel::onNewGame,
            chrome = chrome,
            onEvents = feedback,
        )
    }
}

@Composable
private fun SudokuRoute(feedback: (List<GameEvent>) -> Unit, frame: FrameOptions, viewModel: SudokuViewModel = hiltViewModel()) {
    GameFrame(viewModel, frame) { history, chrome ->
        SudokuGameScreen(
            history = history,
            onHistoryChange = viewModel::onHistoryChange,
            onNewGame = viewModel::onNewGame,
            chrome = chrome,
            onEvents = feedback,
        )
    }
}

@Composable
private fun MinesRoute(feedback: (List<GameEvent>) -> Unit, warnFlags: Boolean, largeCells: Boolean, leftHanded: Boolean, frame: FrameOptions, viewModel: MinesViewModel = hiltViewModel()) {
    val onEvents = feedback
    GameFrame(viewModel, frame) { history, chrome ->
        MinesGameScreen(
            history = history,
            onHistoryChange = viewModel::onHistoryChange,
            onFirstTap = { viewModel.onFirstTap(it, onEvents) },
            onNewGame = viewModel::onNewGame,
            chrome = chrome,
            onEvents = onEvents,
            warnFlags = warnFlags,
            largeCells = largeCells,
            leftHanded = leftHanded,
        )
    }
}

@Composable
private fun MergeRoute(feedback: (List<GameEvent>) -> Unit, frame: FrameOptions, viewModel: MergeViewModel = hiltViewModel()) {
    // Merge is ranked by score, so it shows no timer.
    GameFrame(viewModel, frame, timed = false) { history, chrome ->
        MergeGameScreen(
            history = history,
            onHistoryChange = viewModel::onHistoryChange,
            onNewGame = viewModel::onNewSize,
            chrome = chrome,
            onEvents = feedback,
        )
    }
}

/** What every game screen shares: time tracking, save flushing, the undo offer and the statistics. */
@Composable
private fun <S : Any, A : Any> GameFrame(
    viewModel: GameViewModel<S, A, *>,
    frame: FrameOptions,
    timed: Boolean = true,
    screen: @Composable (History<S, A>, GameChrome) -> Unit,
) {
    val scope = rememberCoroutineScope()
    // Zen games are not counted; the flag is read when a game ends.
    SideEffect { viewModel.recordStats = !frame.zen }
    // Once per visit: saved, so that coming back after process death does not switch games again.
    var dailyAsked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(frame.openDaily) {
        if (frame.openDaily && !dailyAsked) viewModel.showDaily()
        dailyAsked = true
    }
    var codeAsked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(frame.openCode) {
        if (frame.openCode != null && !codeAsked) viewModel.playCode(frame.openCode)
        codeAsked = true
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        fun hide() {
            viewModel.onVisible(false)
            scope.launch { viewModel.flush() }
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.onVisible(true)
                Lifecycle.Event.ON_STOP -> hide()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            // Settings on top, or back to the hub: the game is no longer seen, so its clock stops.
            viewModel.onVisible(false)
        }
    }
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val streaks by viewModel.streaks.collectAsStateWithLifecycle()
    val snackbars = remember { SnackbarHostState() }
    UndoNewGame(snackbars, viewModel)
    BrokenSave(snackbars, viewModel)
    val history = viewModel.history
    if (history == null) {
        Surface(Modifier.fillMaxSize()) {
            Box(contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        }
        return
    }
    val elapsed = remember(viewModel) { { viewModel.elapsedMs() } }
    screen(
        history,
        GameChrome(
            daily = viewModel.daily,
            canResume = viewModel.canResume,
            dailyStatus = viewModel.dailyStatus?.let { if (timed) it else DailyStatus(it.done) },
            busy = viewModel.generating,
            elapsed = elapsed.takeIf { timed && frame.showTimer && !frame.zen },
            facts = ResultFacts(
                timeMs = if (timed && !frame.zen) viewModel.elapsedMs() else null,
                bestMs = summary?.bestMs,
                bestScore = summary?.bestScore,
                streak = streaks?.current?.takeIf { viewModel.daily },
                dailyEpochDay = viewModel.archiveDay ?: java.time.LocalDate.now().toEpochDay().takeIf { viewModel.daily },
                archived = viewModel.archiveDay != null,
            ),
            accent = gameAccent(viewModel.gameId),
            showTips = frame.showTips,
            helpSeen = viewModel.gameId in frame.helpSeen,
            onHelpSeen = { frame.onHelpSeen(viewModel.gameId) },
            onBack = frame.onBack,
            onDaily = viewModel::onDaily,
            puzzleCode = { viewModel.puzzleCode() },
            onPlayCode = { text -> viewModel.playCode(text) },
            archive = { viewModel.archiveDays().map { day -> if (timed) day else ArchiveDay(day.epochDay, day.status?.let { DailyStatus(it.done) }) } },
            onArchive = { day -> viewModel.onArchive(day) },
            archiveDay = viewModel.archiveDay,
            onSettings = frame.onSettings,
            onStats = frame.onStats,
            stats = { GameStatsLine(summary, streaks) },
            snackbars = { SnackbarHost(snackbars) },
        ),
    )
}

/** A save the app could not read was set aside and a new game started: say so instead of failing silently. */
@Composable
private fun BrokenSave(snackbars: SnackbarHostState, viewModel: GameViewModel<*, *, *>) {
    val broken = viewModel.brokenSave
    val message = stringResource(HubR.string.save_broken)
    LaunchedEffect(broken) {
        if (!broken) return@LaunchedEffect
        snackbars.showSnackbar(message, withDismissAction = true, duration = SnackbarDuration.Long)
        viewModel.brokenSaveShown()
    }
}

/** New game asks nothing first; instead the game it replaced can be brought back while this shows. */
@Composable
private fun UndoNewGame(snackbars: SnackbarHostState, viewModel: GameViewModel<*, *, *>) {
    val offer = viewModel.undoOffer
    val message = stringResource(HubR.string.new_game_started)
    val undo = stringResource(HubR.string.new_game_undo)
    LaunchedEffect(offer) {
        if (offer == null) return@LaunchedEffect
        val result = snackbars.showSnackbar(message, undo, withDismissAction = true, duration = SnackbarDuration.Long)
        if (result == SnackbarResult.ActionPerformed) viewModel.undoNewGame() else viewModel.commitNewGame()
    }
}

/** The game's own colour, from the same tokens as its Hub tile. */
@Composable
private fun gameAccent(gameId: String): androidx.compose.ui.graphics.Color {
    val c = app.puzzles.design.LocalPuzzleColors.current
    return when (gameId) {
        "sudoku" -> c.gameSudoku
        "mines" -> c.gameMines
        "merge" -> c.gameMerge
        "binary" -> c.gameBinary
        "pixel" -> c.gamePixel
        "solitaire" -> c.gameSolitaire
        "stars" -> c.gameStars
        "freecell" -> c.gameFreecell
        "codebreaker" -> c.gameCodebreaker
        "killer" -> c.gameKiller
        else -> c.gameSwitches
    }
}

@Composable
private fun PixelRoute(feedback: (List<GameEvent>) -> Unit, frame: FrameOptions, viewModel: PixelViewModel = hiltViewModel()) {
    GameFrame(viewModel, frame) { history, chrome ->
        PixelGameScreen(
            history = history,
            onHistoryChange = viewModel::onHistoryChange,
            onNewGame = viewModel::onNewGame,
            chrome = chrome,
            onEvents = feedback,
        )
    }
}

@Composable
private fun CodeBreakerRoute(feedback: (List<GameEvent>) -> Unit, frame: FrameOptions, viewModel: CodeBreakerViewModel = hiltViewModel()) {
    GameFrame(viewModel, frame) { history, chrome ->
        CodeBreakerGameScreen(
            history = history,
            onHistoryChange = viewModel::onHistoryChange,
            onNewGame = viewModel::onNewGame,
            chrome = chrome,
            onEvents = feedback,
        )
    }
}

@Composable
private fun KillerRoute(feedback: (List<GameEvent>) -> Unit, frame: FrameOptions, viewModel: KillerViewModel = hiltViewModel()) {
    GameFrame(viewModel, frame) { history, chrome ->
        KillerGameScreen(
            history = history,
            onHistoryChange = viewModel::onHistoryChange,
            onNewGame = viewModel::onNewGame,
            chrome = chrome,
            onEvents = feedback,
        )
    }
}
