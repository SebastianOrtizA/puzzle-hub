package app.puzzles.feature.hub

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.res.painterResource
import app.puzzles.core.designsystem.R as DesignR
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun HubRoute(onOpenGame: (String) -> Unit, onOpenSettings: () -> Unit, modifier: Modifier = Modifier, viewModel: HubViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, viewModel) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_START) viewModel.refresh() }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    HubScreen(state, onOpenGame, onOpenSettings, modifier)
}

@Composable
fun HubScreen(state: HubUiState, onOpenGame: (String) -> Unit, onOpenSettings: () -> Unit, modifier: Modifier = Modifier) {
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.safeDrawingPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.hub_title), Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = onOpenSettings) {
                    Icon(painterResource(DesignR.drawable.ic_settings), stringResource(R.string.hub_settings))
                }
            }
            val game = state.continueGame
            if (game != null) ContinueCard(game, state.continueEntry?.difficulty.orEmpty(), onOpenGame)
            Text(stringResource(R.string.hub_all_games), style = MaterialTheme.typography.titleMedium)
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 140.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(state.games, key = { it.id }) { GameTile(it, onOpenGame) }
            }
        }
    }
}

@Composable
private fun ContinueCard(game: HubGame, difficulty: String, onOpenGame: (String) -> Unit) {
    val name = stringResource(game.nameRes)
    val resume = stringResource(R.string.hub_resume)
    Card(Modifier.fillMaxWidth().heightIn(min = 72.dp).clickable { onOpenGame(game.id) }) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.hub_continue), style = MaterialTheme.typography.labelLarge)
            val label = game.difficultyNames[difficulty]?.let { stringResource(it) } ?: difficulty
            Text(
                if (label.isEmpty()) name else "$name · $label",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(resume, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun GameTile(game: HubGame, onOpenGame: (String) -> Unit) {
    Card(Modifier.fillMaxWidth().heightIn(min = 96.dp).clickable { onOpenGame(game.id) }) {
        Column(Modifier.padding(16.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(game.nameRes), style = MaterialTheme.typography.titleMedium)
        }
    }
}
