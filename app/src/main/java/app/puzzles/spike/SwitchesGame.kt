package app.puzzles.spike

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.launch
import app.puzzles.data.SaveWriter
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.puzzles.R
import app.puzzles.core.engine.game.History
import app.puzzles.data.SaveStore
import app.puzzles.design.PuzzleColors
import app.puzzles.games.switches.SwitchesAction
import app.puzzles.games.switches.SwitchesConfig
import app.puzzles.games.switches.SwitchesEngine
import app.puzzles.games.switches.SwitchesState

/** Real Switches on the spike board: engine + [History] undo/redo + [SaveStore] write after every move. */
@Composable
fun SwitchesGame(colors: PuzzleColors, modifier: Modifier = Modifier) {
    val filesDir = LocalContext.current.filesDir
    val store = remember { SaveStore(filesDir) }
    val scope = rememberCoroutineScope()
    val writer = remember { SaveWriter(scope, store) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) scope.launch { writer.flush() }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    var history by remember { mutableStateOf(loadOrStart(store)) }

    fun update(next: History<SwitchesState, SwitchesAction>) {
        history = next
        writer.submit(SwitchesEngine, next)
    }

    val state = history.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SwitchesBoard(
            lit = state.lit.toBooleanArray(),
            colors = colors,
            onCellTap = { cell -> update(history.apply(SwitchesEngine, SwitchesAction.Tap(cell)).first) },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { update(history.undo(SwitchesEngine)) }, enabled = history.canUndo) {
                Text(stringResource(R.string.spike_undo))
            }
            Button(onClick = { update(history.redo(SwitchesEngine)) }, enabled = history.canRedo) {
                Text(stringResource(R.string.spike_redo))
            }
            Button(onClick = { update(newGame(System.nanoTime())) }) { Text(stringResource(R.string.spike_new_game)) }
        }
        if (SwitchesEngine.isSolved(state)) Text(stringResource(R.string.spike_switches_solved))
    }
}

private fun newGame(seed: Long) =
    History.start<SwitchesState, SwitchesAction>(SwitchesEngine.newGame(SwitchesConfig(SWITCHES_SIZE), seed))

private fun loadOrStart(store: SaveStore) = store.load(SwitchesEngine)?.history ?: newGame(System.nanoTime())
