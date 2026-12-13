package app.puzzles.nav

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import app.puzzles.feature.hub.HubRoute
import app.puzzles.games.switches.ui.SwitchesGameScreen
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
data object HubKey : NavKey

@Serializable
data class GameKey(val gameId: String) : NavKey

@Composable
fun AppNavigation() {
    val backStack = rememberNavBackStack(HubKey)
    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<HubKey> { HubRoute(onOpenGame = { backStack.add(GameKey(it)) }) }
            entry<GameKey> { SwitchesRoute() } // one game so far; dispatch on key.gameId when the next one lands
        },
    )
}

@Composable
private fun SwitchesRoute(viewModel: SwitchesViewModel = hiltViewModel()) {
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) scope.launch { viewModel.flush() }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    Surface(Modifier.fillMaxSize()) {
        SwitchesGameScreen(
            history = viewModel.history,
            onHistoryChange = viewModel::onHistoryChange,
            onNewGame = viewModel::onNewGame,
            modifier = Modifier.safeDrawingPadding().padding(16.dp),
        )
    }
}
