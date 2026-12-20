package app.puzzles.games.sudoku.ui

import androidx.compose.foundation.layout.Box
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
import app.puzzles.board.cellPulse
import app.puzzles.board.solvedWave
import app.puzzles.core.designsystem.R as DesignR
import app.puzzles.core.engine.game.GameEvent
import app.puzzles.core.engine.game.History
import app.puzzles.games.sudoku.Difficulty
import app.puzzles.games.sudoku.SudokuAction
import app.puzzles.games.sudoku.SudokuEngine
import app.puzzles.games.sudoku.SudokuState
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

/** Hints come in steps: name the technique, then show the cells, then fill. */
private const val HINT_NAMED = 1
private const val HINT_SHOWN = 2

private val TIPS = listOf(
    R.string.sudoku_tip_1,
    R.string.sudoku_tip_2,
    R.string.sudoku_tip_3,
    R.string.sudoku_tip_4,
    R.string.sudoku_tip_5,
    R.string.sudoku_tip_6,
)

/**
 * Stateless apart from the selection, notes mode and hint step. The caller owns the [History] (and
 * persists it); every change goes out through [onHistoryChange].
 */
@Composable
fun SudokuGameScreen(
    history: History<SudokuState, SudokuAction>,
    onHistoryChange: (History<SudokuState, SudokuAction>) -> Unit,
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
    // The hint step only counts for the board it was asked on.
    var hintedState by remember { mutableStateOf<SudokuState?>(null) }
    var hintStep by remember { mutableIntStateOf(0) }
    val step = if (hintedState == state) hintStep else 0
    val hint = remember(state, step > 0) { if (step > 0) SudokuEngine.hint(state) else null }
    val solved = SudokuEngine.isSolved(state)
    val left = IntArray(10) { if (it == 0) 0 else (9 - state.values.count { v -> v == it }).coerceAtLeast(0) }
    // Share of the empty cells that have been filled, not counting the givens.
    val givens = remember(history.initial) { history.initial.values.count { it != 0 } }
    val progress = (state.values.count { it != 0 } - givens).toFloat() / (state.values.size - givens).coerceAtLeast(1)

    fun play(action: SudokuAction) {
        val (next, reduction) = history.apply(SudokuEngine, action)
        if (!reduction.isRejected) onHistoryChange(next)
        onEvents(reduction.events)
    }

    fun fill(cell: Int, digit: Int) {
        // Entering the digit that is already there takes it out.
        val value = if (state.values[cell] == digit) 0 else digit
        play(if (notesMode && digit != 0) SudokuAction.ToggleNote(cell, digit) else SudokuAction.Set(cell, value))
    }

    fun onDigit(digit: Int) {
        if (locked != null) {
            locked = if (locked == digit) null else digit
        } else {
            selected?.let { fill(it, digit) }
        }
    }

    fun onCell(cell: Int) {
        selected = cell
        locked?.let { fill(cell, it) }
    }

    fun onHint() {
        if (step < HINT_SHOWN) {
            hintedState = state
            hintStep = step + 1
        } else {
            hint?.let { play(it.action) }
        }
    }

    GameScaffold(
        title = stringResource(R.string.sudoku_name),
        level = stringResource(state.difficulty.nameRes),
        chrome = chrome,
        newGame = Difficulty.entries.map { NewGameOption(stringResource(it.nameRes)) { onNewGame(it) } },
        actions = listOf(
            undoAction(history.canUndo) { onHistoryChange(history.undo(SudokuEngine)) },
            redoAction(history.canRedo) { onHistoryChange(history.redo(SudokuEngine)) },
            GameAction(stringResource(R.string.sudoku_notes), DesignR.drawable.ic_edit, checked = notesMode) { notesMode = !notesMode },
        ),
        modifier = modifier,
        howTo = HowToPlay(
            listOf(
                stringResource(R.string.sudoku_help_1),
                stringResource(R.string.sudoku_help_2),
                stringResource(R.string.sudoku_help_3),
                stringResource(R.string.sudoku_help_4),
                stringResource(R.string.sudoku_help_5),
            ),
        ),
        hint = hintAction(!solved) { onHint() },
        progress = progress,
        tips = TIPS.map { stringResource(it) },
        tipSeed = history.initial.givens.hashCode(),
        over = solved,
        status = {
            val conflicts = SudokuEngine.conflicts(state).size
            // The strip is a live region: a new conflict is announced, even when the screen reader focus is on the pad.
            StatusStrip(listOfNotNull(filledChip(state.values.count { it != 0 }, state.values.size), if (conflicts > 0) conflictsChip(conflicts) else null))
        },
        message = {
            if (hint != null) Text(stringResource(hintRes(hint.reasonKey)))
            if (solved) Text(stringResource(R.string.sudoku_solved_message))
        },
        controls = {
            SudokuPad(
                enabled = !solved,
                left = left,
                locked = locked,
                onDigit = { onDigit(it) },
                onLock = { locked = if (locked == it) null else it },
            )
        },
    ) {
        SudokuBoardView(
            state = state,
            selected = selected,
            hint = if (step >= HINT_SHOWN) hint?.cells.orEmpty().map { it.row * 9 + it.col }.toSet() else emptySet(),
            hintTarget = if (step >= HINT_SHOWN) hint?.cells?.lastOrNull()?.let { it.row * 9 + it.col } else null,
            onTap = { onCell(it) },
            modifier = Modifier.solvedWave(solved).cellPulse(state.values, 9, 9),
        )
    }
}
