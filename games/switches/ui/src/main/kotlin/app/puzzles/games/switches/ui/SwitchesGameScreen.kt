package app.puzzles.games.switches.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.puzzles.core.engine.game.GameEvent
import app.puzzles.core.engine.game.History
import app.puzzles.games.switches.SwitchesAction
import app.puzzles.games.switches.SwitchesEngine
import app.puzzles.games.switches.SwitchesState

/**
 * Stateless Switches screen. The caller owns the [History] (and persists it); every change goes out
 * through [onHistoryChange]. The hint highlight lasts until the board changes.
 */
@Composable
@OptIn(ExperimentalLayoutApi::class)
fun SwitchesGameScreen(
    history: History<SwitchesState, SwitchesAction>,
    onHistoryChange: (History<SwitchesState, SwitchesAction>) -> Unit,
    onNewGame: () -> Unit,
    onDaily: () -> Unit,
    daily: Boolean,
    modifier: Modifier = Modifier,
    onEvents: (List<GameEvent>) -> Unit = {},
) {
    val state = history.current
    var hintedState by remember { mutableStateOf<SwitchesState?>(null) }
    val hint = if (hintedState == state) SwitchesEngine.hint(state) else null
    val solved = SwitchesEngine.isSolved(state)

    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SwitchesBoardView(
            state = state,
            hintCell = hint?.cells?.firstOrNull()?.let { it.row * state.size + it.col },
            onTap = { cell ->
                val (next, reduction) = history.apply(SwitchesEngine, SwitchesAction.Tap(cell))
                onHistoryChange(next)
                onEvents(reduction.events)
            },
        )
        Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
            Text(SwitchesEngine.describe(state).summary.resolve())
            if (hint != null) Text(resolveKey(hint.reasonKey))
            if (daily) Text(stringResource(R.string.switches_daily_label))
            if (solved) Text(stringResource(R.string.switches_solved_message))
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { onHistoryChange(history.undo(SwitchesEngine)) }, enabled = history.canUndo) {
                Text(stringResource(R.string.switches_undo))
            }
            Button(onClick = { onHistoryChange(history.redo(SwitchesEngine)) }, enabled = history.canRedo) {
                Text(stringResource(R.string.switches_redo))
            }
            Button(onClick = { hintedState = state }, enabled = !solved) { Text(stringResource(R.string.switches_hint)) }
            Button(onClick = onNewGame) { Text(stringResource(R.string.switches_new_game)) }
            Button(onClick = onDaily) { Text(stringResource(R.string.switches_daily)) }
        }
    }
}
