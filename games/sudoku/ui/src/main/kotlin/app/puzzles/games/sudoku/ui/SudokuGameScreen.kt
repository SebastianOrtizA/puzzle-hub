package app.puzzles.games.sudoku.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import app.puzzles.games.sudoku.Difficulty
import app.puzzles.games.sudoku.SudokuAction
import app.puzzles.games.sudoku.SudokuEngine
import app.puzzles.games.sudoku.SudokuState

/** Hints come in steps: name the technique, then show the cells, then fill. */
private const val HINT_NAMED = 1
private const val HINT_SHOWN = 2

/**
 * Stateless apart from the selection, notes mode and hint step. The caller owns the [History] (and
 * persists it); every change goes out through [onHistoryChange].
 */
@Composable
fun SudokuGameScreen(
    history: History<SudokuState, SudokuAction>,
    onHistoryChange: (History<SudokuState, SudokuAction>) -> Unit,
    onNewGame: (Difficulty) -> Unit,
    onDaily: () -> Unit,
    daily: Boolean,
    modifier: Modifier = Modifier,
    onEvents: (List<GameEvent>) -> Unit = {},
    /** The daily is shown and there is a free game to go back to: the Daily button leads there. */
    canResume: Boolean = false,
    initialSelection: Int? = null,
) {
    val state = history.current
    var selected by rememberSaveable { mutableStateOf(initialSelection) }
    var notesMode by rememberSaveable { mutableStateOf(false) }
    // The hint step only counts for the board it was asked on.
    var hintedState by remember { mutableStateOf<SudokuState?>(null) }
    var hintStep by remember { mutableIntStateOf(0) }
    val step = if (hintedState == state) hintStep else 0
    val hint = remember(state, step > 0) { if (step > 0) SudokuEngine.hint(state) else null }
    val solved = SudokuEngine.isSolved(state)

    fun play(action: SudokuAction) {
        val (next, reduction) = history.apply(SudokuEngine, action)
        if (!reduction.isRejected) onHistoryChange(next)
        onEvents(reduction.events)
    }

    fun onDigit(digit: Int) {
        val cell = selected ?: return
        // Entering the digit that is already there takes it out.
        val value = if (state.values[cell] == digit) 0 else digit
        play(if (notesMode && digit != 0) SudokuAction.ToggleNote(cell, digit) else SudokuAction.Set(cell, value))
    }

    fun onHint() {
        if (step < HINT_SHOWN) {
            hintedState = state
            hintStep = step + 1
        } else {
            hint?.let { play(it.action) }
        }
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SudokuBoardView(
            state = state,
            selected = selected,
            hint = if (step >= HINT_SHOWN) hint?.cells.orEmpty().map { it.row * 9 + it.col }.toSet() else emptySet(),
            onTap = { selected = it },
        )
        Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
            val level = stringResource(state.difficulty.nameRes)
            Text(if (daily) stringResource(R.string.sudoku_daily_label, level) else level)
            if (hint != null) Text(stringResource(hintRes(hint.reasonKey)))
            if (solved) Text(stringResource(R.string.sudoku_solved_message))
        }
        SudokuPad(enabled = selected != null && !solved, onDigit = ::onDigit)
        SudokuActions(
            notesMode = notesMode,
            onNotes = { notesMode = !notesMode },
            canUndo = history.canUndo,
            onUndo = { onHistoryChange(history.undo(SudokuEngine)) },
            canRedo = history.canRedo,
            onRedo = { onHistoryChange(history.redo(SudokuEngine)) },
            canHint = !solved,
            onHint = ::onHint,
            onNewGame = onNewGame,
            onDaily = onDaily,
            dailyLabel = stringResource(if (canResume) R.string.sudoku_my_game else R.string.sudoku_daily),
        )
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
@Suppress("LongParameterList")
private fun SudokuActions(
    notesMode: Boolean,
    onNotes: () -> Unit,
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
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = notesMode, onClick = onNotes, label = { Text(stringResource(R.string.sudoku_notes)) })
        Button(onClick = onUndo, enabled = canUndo) { Text(stringResource(R.string.sudoku_undo)) }
        Button(onClick = onRedo, enabled = canRedo) { Text(stringResource(R.string.sudoku_redo)) }
        Button(onClick = onHint, enabled = canHint) { Text(stringResource(R.string.sudoku_hint)) }
        Box {
            Button(onClick = { choosing = true }) { Text(stringResource(R.string.sudoku_new_game)) }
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
