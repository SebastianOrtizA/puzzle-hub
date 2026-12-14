package app.puzzles.games.mines.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.puzzles.core.engine.game.GameEvent
import app.puzzles.core.engine.game.History
import app.puzzles.games.mines.Difficulty
import app.puzzles.games.mines.MinesAction
import app.puzzles.games.mines.MinesEngine
import app.puzzles.games.mines.MinesState

/**
 * Stateless apart from the Reveal/Flag toggle and the shown hint. The caller owns the [History] (and
 * persists it); every change goes out through [onHistoryChange], and the first tap of a board, which
 * places the mines, through [onFirstTap]. Needs a bounded height: the board takes what is left.
 */
@Composable
fun MinesGameScreen(
    history: History<MinesState, MinesAction>,
    onHistoryChange: (History<MinesState, MinesAction>) -> Unit,
    onFirstTap: (Int) -> Unit,
    onNewGame: (Difficulty) -> Unit,
    onDaily: () -> Unit,
    daily: Boolean,
    modifier: Modifier = Modifier,
    onEvents: (List<GameEvent>) -> Unit = {},
    /** The daily is shown and there is a free game to go back to: the Daily button leads there. */
    canResume: Boolean = false,
    warnFlags: Boolean = false,
) {
    val state = history.current
    var flagMode by rememberSaveable { mutableStateOf(false) }
    // The hint only counts for the board it was asked on.
    var hintedState by remember { mutableStateOf<MinesState?>(null) }
    val hint = remember(state, hintedState) { if (hintedState == state) MinesEngine.hint(state) else null }
    val over = state.isLost || MinesEngine.isSolved(state)

    fun play(action: MinesAction) {
        val (next, reduction) = history.apply(MinesEngine, action)
        if (!reduction.isRejected) onHistoryChange(next)
        onEvents(reduction.events)
    }

    // A tap on a number reveals around it; on an empty opened cell it does nothing.
    fun reveal(cell: Int) {
        when {
            !state.isStarted -> onFirstTap(cell)
            over -> Unit
            cell !in state.revealed -> play(MinesAction.Reveal(cell))
            state.number(cell) > 0 -> play(MinesAction.Chord(cell))
        }
    }

    fun flag(cell: Int) {
        if (state.isStarted && !over && cell !in state.revealed) play(MinesAction.Flag(cell))
    }

    fun onTap(cell: Int) = if (flagMode && state.isStarted && cell !in state.revealed) flag(cell) else reveal(cell)

    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
            val level = stringResource(state.difficulty.nameRes)
            Text(if (daily) stringResource(R.string.mines_daily_label, level) else level)
            Text(stringResource(R.string.mines_left, state.minesLeft))
            if (!state.isStarted) Text(stringResource(R.string.mines_start))
            if (hint != null) Text(stringResource(hintRes(hint.reasonKey)))
            if (state.isLost) Text(stringResource(R.string.mines_lost_message))
            if (MinesEngine.isSolved(state)) Text(stringResource(R.string.mines_solved_message))
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            MinesBoardView(
                state = state,
                hint = hint?.cells.orEmpty().map { it.row * state.width + it.col }.toSet(),
                // Lambdas, not ::references: references to local functions compare equal across recompositions,
                // so the board would go on calling the ones from its first composition.
                warnFlags = warnFlags,
                callbacks = MinesBoardCallbacks({ onTap(it) }, { reveal(it) }, { flag(it) }),
                modifier = Modifier.fillMaxSize(),
            )
        }
        MinesActions(
            flagMode = flagMode,
            onFlagMode = { flagMode = !flagMode },
            canUndo = history.canUndo,
            onUndo = { onHistoryChange(history.undo(MinesEngine)) },
            canRedo = history.canRedo,
            onRedo = { onHistoryChange(history.redo(MinesEngine)) },
            canHint = state.isStarted && !over,
            // The first press shows the cell and why, the second plays it.
            onHint = { if (hint == null) hintedState = state else play(hint.action) },
            onNewGame = onNewGame,
            onDaily = onDaily,
            dailyLabel = stringResource(if (canResume) R.string.mines_my_game else R.string.mines_daily),
        )
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
@Suppress("LongParameterList")
private fun MinesActions(
    flagMode: Boolean,
    onFlagMode: () -> Unit,
    canUndo: Boolean,
    onUndo: () -> Unit,
    canRedo: Boolean,
    onRedo: () -> Unit,
    canHint: Boolean,
    onHint: () -> Unit,
    onNewGame: (Difficulty) -> Unit,
    onDaily: () -> Unit,
    dailyLabel: String,
) {
    var choosing by remember { mutableStateOf(false) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = flagMode, onClick = onFlagMode, label = { Text(stringResource(R.string.mines_flag_mode)) })
        Button(onClick = onUndo, enabled = canUndo) { Text(stringResource(R.string.mines_undo)) }
        Button(onClick = onRedo, enabled = canRedo) { Text(stringResource(R.string.mines_redo)) }
        Button(onClick = onHint, enabled = canHint) { Text(stringResource(R.string.mines_hint)) }
        Box {
            Button(onClick = { choosing = true }) { Text(stringResource(R.string.mines_new_game)) }
            DropdownMenu(expanded = choosing, onDismissRequest = { choosing = false }) {
                for (difficulty in Difficulty.entries) {
                    DropdownMenuItem(
                        text = { Text(stringResource(difficulty.nameRes)) },
                        onClick = {
                            choosing = false
                            onNewGame(difficulty)
                        },
                    )
                }
            }
        }
        Button(onClick = onDaily) { Text(dailyLabel) }
    }
}
