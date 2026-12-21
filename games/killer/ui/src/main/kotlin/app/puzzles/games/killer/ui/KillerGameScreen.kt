package app.puzzles.games.killer.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.puzzles.board.cellPulse
import app.puzzles.board.solvedWave
import app.puzzles.core.designsystem.R as DesignR
import app.puzzles.core.engine.game.GameEvent
import app.puzzles.core.engine.game.History
import app.puzzles.games.killer.Difficulty
import app.puzzles.games.killer.KillerAction
import app.puzzles.games.killer.KillerEngine
import app.puzzles.games.killer.KillerState
import app.puzzles.ui.GameAction
import app.puzzles.ui.GameChrome
import app.puzzles.ui.GameScaffold
import app.puzzles.ui.HowToPlay
import app.puzzles.ui.NewGameOption
import app.puzzles.ui.StatusStrip
import app.puzzles.ui.conflictsChip
import app.puzzles.ui.filledChip
import app.puzzles.ui.hintAction
import app.puzzles.ui.redoAction
import app.puzzles.ui.undoAction

private const val SIDE = 9

private val TIPS = listOf(
    R.string.killer_tip_1,
    R.string.killer_tip_2,
    R.string.killer_tip_3,
    R.string.killer_tip_4,
    R.string.killer_tip_5,
)

/**
 * Stateless apart from the selection, notes mode, digit lock and hint. The caller owns the [History] (and persists it);
 * every change goes out through [onHistoryChange].
 */
@Composable
@Suppress("LongMethod")
fun KillerGameScreen(
    history: History<KillerState, KillerAction>,
    onHistoryChange: (History<KillerState, KillerAction>) -> Unit,
    onNewGame: (Difficulty) -> Unit,
    modifier: Modifier = Modifier,
    chrome: GameChrome = GameChrome(),
    onEvents: (List<GameEvent>) -> Unit = {},
    initialSelection: Int? = null,
) {
    val state = history.current
    var selected by rememberSaveable { mutableStateOf(initialSelection) }
    var notesMode by rememberSaveable { mutableStateOf(false) }
    var locked by rememberSaveable { mutableStateOf<Int?>(null) }
    // The hint is shown until the board changes.
    var hintedState by remember { mutableStateOf<KillerState?>(null) }
    val hint = remember(state, hintedState == state) { if (hintedState == state) KillerEngine.hint(state) else null }
    val solved = KillerEngine.isSolved(state)
    val left = IntArray(SIDE + 1) { if (it == 0) 0 else (SIDE - state.values.count { v -> v == it }).coerceAtLeast(0) }
    val givens = remember(history.initial) { history.initial.values.count { it != 0 } }
    val progress = (state.values.count { it != 0 } - givens).toFloat() / (state.values.size - givens).coerceAtLeast(1)

    fun play(action: KillerAction) {
        val (next, reduction) = history.apply(KillerEngine, action)
        if (!reduction.isRejected) onHistoryChange(next)
        onEvents(reduction.events)
    }

    fun fill(cell: Int, digit: Int) {
        // Entering the digit that is already there takes it out.
        val value = if (state.values[cell] == digit) 0 else digit
        play(if (notesMode && digit != 0) KillerAction.ToggleNote(cell, digit) else KillerAction.Set(cell, value))
    }

    GameScaffold(
        title = stringResource(R.string.killer_name),
        level = stringResource(state.difficulty.nameRes),
        chrome = chrome,
        newGame = Difficulty.entries.map { NewGameOption(stringResource(it.nameRes)) { onNewGame(it) } },
        actions = listOf(
            undoAction(history.canUndo) { onHistoryChange(history.undo(KillerEngine)) },
            redoAction(history.canRedo) { onHistoryChange(history.redo(KillerEngine)) },
            GameAction(stringResource(R.string.killer_notes), DesignR.drawable.ic_edit, checked = notesMode) { notesMode = !notesMode },
        ),
        modifier = modifier,
        howTo = HowToPlay(
            listOf(
                stringResource(R.string.killer_help_1),
                stringResource(R.string.killer_help_2),
                stringResource(R.string.killer_help_3),
                stringResource(R.string.killer_help_4),
                stringResource(R.string.killer_help_5),
            ),
            diagram = { KillerHowToDiagram() },
        ),
        hint = hintAction(!solved) {
            if (hint == null) hintedState = state else play(hint.action)
        },
        progress = progress,
        tips = TIPS.map { stringResource(it) },
        tipSeed = history.initial.cages.hashCode(),
        over = solved,
        status = {
            val conflicts = KillerEngine.conflicts(state).size
            StatusStrip(listOfNotNull(filledChip(state.values.count { it != 0 }, state.values.size), if (conflicts > 0) conflictsChip(conflicts) else null))
        },
        message = {
            if (hint != null) Text(stringResource(hintRes(hint.reasonKey)))
            if (solved) Text(stringResource(R.string.killer_solved_message))
        },
        controls = {
            KillerPad(
                enabled = !solved,
                left = left,
                locked = locked,
                onDigit = { digit ->
                    if (locked != null) locked = if (locked == digit) null else digit else selected?.let { fill(it, digit) }
                },
                onLock = { locked = if (locked == it) null else it },
            )
        },
    ) {
        KillerBoardView(
            state = state,
            selected = selected,
            hint = hint?.cells.orEmpty().map { it.row * SIDE + it.col }.toSet(),
            hintTarget = hint?.cells?.lastOrNull()?.let { it.row * SIDE + it.col },
            onTap = { cell ->
                selected = cell
                locked?.let { fill(cell, it) }
            },
            modifier = Modifier.solvedWave(solved).cellPulse(state.values, SIDE, SIDE),
        )
    }
}
