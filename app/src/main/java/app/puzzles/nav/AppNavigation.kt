package app.puzzles.nav

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarDuration
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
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
import app.puzzles.feature.settings.SettingsRoute
import app.puzzles.games.merge.ui.MergeGameScreen
import app.puzzles.games.mines.ui.MinesGameScreen
import app.puzzles.games.sudoku.ui.SudokuGameScreen
import app.puzzles.games.switches.ui.SwitchesGameScreen
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
data object HubKey : NavKey

@Serializable
data class GameKey(val gameId: String) : NavKey

@Serializable
data object SettingsKey : NavKey

@Composable
fun AppNavigation(haptics: Boolean, flagWarnings: Boolean) {
    // Nav entries are remembered, so they must read the setting through state to see a change.
    val warnFlags by rememberUpdatedState(flagWarnings)
    val backStack = rememberNavBackStack(HubKey)
    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<HubKey> {
                HubRoute(onOpenGame = { backStack.add(GameKey(it)) }, onOpenSettings = { backStack.add(SettingsKey) })
            }
            entry<SettingsKey> { SettingsRoute(onBack = { backStack.removeLastOrNull() }) }
            entry<GameKey> { key ->
                when (key.gameId) {
                    "sudoku" -> SudokuRoute(haptics)
                    "mines" -> MinesRoute(haptics, warnFlags)
                    "merge" -> MergeRoute(haptics)
                    else -> SwitchesRoute(haptics)
                }
            }
        },
    )
}

@Composable
private fun SwitchesRoute(haptics: Boolean, viewModel: SwitchesViewModel = hiltViewModel()) {
    val view = LocalView.current
    GameFrame(viewModel) { history, _ ->
        SwitchesGameScreen(
            history = history,
            onHistoryChange = viewModel::onHistoryChange,
            onNewGame = viewModel::onNewGame,
            onDaily = viewModel::onDaily,
            daily = viewModel.daily,
            canResume = viewModel.canResume,
            onEvents = { if (haptics) view.performHaptic(it) },
        )
    }
}

@Composable
private fun SudokuRoute(haptics: Boolean, viewModel: SudokuViewModel = hiltViewModel()) {
    val view = LocalView.current
    GameFrame(viewModel) { history, _ ->
        SudokuGameScreen(
            history = history,
            onHistoryChange = viewModel::onHistoryChange,
            onNewGame = viewModel::onNewGame,
            onDaily = viewModel::onDaily,
            daily = viewModel.daily,
            canResume = viewModel.canResume,
            onEvents = { if (haptics) view.performHaptic(it) },
        )
    }
}

@Composable
private fun MinesRoute(haptics: Boolean, warnFlags: Boolean, viewModel: MinesViewModel = hiltViewModel()) {
    val view = LocalView.current
    val onEvents = { events: List<GameEvent> -> if (haptics) view.performHaptic(events) }
    GameFrame(viewModel, scrolls = false) { history, modifier ->
        MinesGameScreen(
            history = history,
            onHistoryChange = viewModel::onHistoryChange,
            onFirstTap = { viewModel.onFirstTap(it, onEvents) },
            onNewGame = viewModel::onNewGame,
            onDaily = viewModel::onDaily,
            daily = viewModel.daily,
            canResume = viewModel.canResume,
            modifier = modifier,
            onEvents = onEvents,
            warnFlags = warnFlags,
        )
    }
}

@Composable
private fun MergeRoute(haptics: Boolean, viewModel: MergeViewModel = hiltViewModel()) {
    val view = LocalView.current
    GameFrame(viewModel, scrolls = false) { history, modifier ->
        MergeGameScreen(
            history = history,
            onHistoryChange = viewModel::onHistoryChange,
            onNewGame = viewModel::onNewSize,
            onDaily = viewModel::onDaily,
            daily = viewModel.daily,
            canResume = viewModel.canResume,
            modifier = modifier,
            onEvents = { if (haptics) view.performHaptic(it) },
        )
    }
}

/** What every game screen shares: time tracking, save flushing, the busy indicator and the stats line.
 * A board that pans by itself turns [scrolls] off and takes the height the rest leaves, given in its modifier.
 */
@Composable
private fun <S : Any, A : Any> GameFrame(
    viewModel: GameViewModel<S, A, *>,
    scrolls: Boolean = true,
    board: @Composable (History<S, A>, Modifier) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.onVisible(true)
                Lifecycle.Event.ON_STOP -> {
                    viewModel.onVisible(false)
                    scope.launch { viewModel.flush() }
                }
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val streaks by viewModel.streaks.collectAsStateWithLifecycle()
    val snackbars = remember { SnackbarHostState() }
    UndoNewGame(snackbars, viewModel)
    Surface(Modifier.fillMaxSize()) {
        val scroll = if (scrolls) Modifier.verticalScroll(rememberScrollState()) else Modifier
        Column(Modifier.safeDrawingPadding().then(scroll).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val history = viewModel.history
            if (viewModel.generating || history == null) {
                CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
            } else {
                board(history, if (scrolls) Modifier else Modifier.weight(1f))
                GameStatsLine(summary, streaks)
            }
        }
        Box(Modifier.safeDrawingPadding(), contentAlignment = Alignment.BottomCenter) { SnackbarHost(snackbars) }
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
