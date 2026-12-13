package app.puzzles.nav

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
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
import app.puzzles.feature.hub.GameStatsLine
import app.puzzles.feature.hub.HubRoute
import app.puzzles.feature.settings.SettingsRoute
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
fun AppNavigation(haptics: Boolean) {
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
            entry<GameKey> { SwitchesRoute(haptics) } // one game so far; dispatch on key.gameId when the next one lands
        },
    )
}

@Composable
private fun SwitchesRoute(haptics: Boolean, viewModel: SwitchesViewModel = hiltViewModel()) {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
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
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SwitchesGameScreen(
                history = viewModel.history,
                onHistoryChange = viewModel::onHistoryChange,
                onNewGame = viewModel::onNewGame,
                onDaily = viewModel::onDaily,
                daily = viewModel.daily,
                onEvents = { if (haptics) view.performHaptic(it) },
            )
            GameStatsLine(summary, streaks)
        }
    }
}
