package app.puzzles.games.mines.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.puzzles.board.solvedWave
import app.puzzles.core.engine.game.GameEvent
import app.puzzles.core.engine.game.History
import app.puzzles.games.mines.Difficulty
import app.puzzles.games.mines.MinesAction
import app.puzzles.games.mines.MinesEngine
import app.puzzles.games.mines.MinesState
import app.puzzles.ui.GameChrome
import app.puzzles.ui.GameScaffold
import app.puzzles.ui.HowToPlay
import app.puzzles.ui.NewGameOption
import app.puzzles.ui.StatusStrip
import app.puzzles.ui.hintAction
import app.puzzles.ui.minesChip
import app.puzzles.ui.redoAction
import app.puzzles.ui.undoAction

/**
 * Stateless apart from the Reveal/Flag toggle and the shown hint. The caller owns the [History] (and
 * persists it); every change goes out through [onHistoryChange], and the first tap of a board, which
 * places the mines, through [onFirstTap]. The board takes the height the rest leaves.
 */
@Composable
fun MinesGameScreen(
    history: History<MinesState, MinesAction>,
    onHistoryChange: (History<MinesState, MinesAction>) -> Unit,
    onFirstTap: (Int) -> Unit,
    onNewGame: (Difficulty) -> Unit,
    modifier: Modifier = Modifier,
    chrome: GameChrome = GameChrome(),
    onEvents: (List<GameEvent>) -> Unit = {},
    warnFlags: Boolean = false,
    largeCells: Boolean = false,
    leftHanded: Boolean = false,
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

    val message = when {
        state.isLost -> R.string.mines_lost_message
        MinesEngine.isSolved(state) -> R.string.mines_solved_message
        hint != null -> hintRes(hint.reasonKey)
        !state.isStarted -> R.string.mines_start
        else -> null
    }

    GameScaffold(
        title = stringResource(R.string.mines_name),
        level = stringResource(state.difficulty.nameRes),
        chrome = chrome,
        newGame = Difficulty.entries.map { NewGameOption(stringResource(it.nameRes)) { onNewGame(it) } },
        actions = listOf(
            undoAction(history.canUndo) { onHistoryChange(history.undo(MinesEngine)) },
            redoAction(history.canRedo) { onHistoryChange(history.redo(MinesEngine)) },
        ),
        modifier = modifier,
        howTo = HowToPlay(
            listOf(
                stringResource(R.string.mines_help_1),
                stringResource(R.string.mines_help_2),
                stringResource(R.string.mines_help_3),
                stringResource(R.string.mines_help_4),
                stringResource(R.string.mines_help_5),
            ),
        ),
        // The first press shows the cell and why, the second plays it.
        hint = hintAction(state.isStarted && !over) { if (hint == null) hintedState = state else play(hint.action) },
        over = over,
        lost = state.isLost,
        onUndoEnd = { onHistoryChange(history.undo(MinesEngine)) },
        scrolls = false,
        status = {
            StatusStrip(listOf(minesChip(state.minesLeft)))
            // Always there, so that a message does not resize the board.
            Text(message?.let { stringResource(it) }.orEmpty())
        },
        controls = { TapMode(flagMode, leftHanded, onFlagMode = { flagMode = it }) },
    ) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            MinesBoardView(
                state = state,
                hint = hint?.cells.orEmpty().map { it.row * state.width + it.col }.toSet(),
                // Lambdas, not ::references: references to local functions compare equal across recompositions,
                // so the board would go on calling the ones from its first composition.
                warnFlags = warnFlags,
                largeCells = largeCells,
                callbacks = MinesBoardCallbacks({ onTap(it) }, { reveal(it) }, { flag(it) }),
                modifier = Modifier.fillMaxSize().solvedWave(MinesEngine.isSolved(state)),
            )
        }
    }
}

/** What a tap on a hidden cell does. */
@Composable
private fun TapMode(flagMode: Boolean, leftHanded: Boolean, onFlagMode: (Boolean) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        val modes = listOf(false to R.string.mines_action_reveal, true to R.string.mines_flag_mode).let { if (leftHanded) it.reversed() else it }
        modes.forEachIndexed { index, (flags, label) ->
            SegmentedButton(
                selected = flagMode == flags,
                onClick = { onFlagMode(flags) },
                shape = SegmentedButtonDefaults.itemShape(index, modes.size),
            ) {
                Text(stringResource(label))
            }
        }
    }
}
