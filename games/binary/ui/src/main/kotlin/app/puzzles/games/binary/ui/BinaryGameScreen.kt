package app.puzzles.games.binary.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.puzzles.board.cellPulse
import app.puzzles.board.solvedWave
import app.puzzles.core.engine.game.GameEvent
import app.puzzles.core.engine.game.History
import app.puzzles.games.binary.BinaryAction
import app.puzzles.games.binary.BinaryEngine
import app.puzzles.games.binary.BinaryState
import app.puzzles.games.binary.Difficulty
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

/** The values a tap steps through: empty, then "0", then "1", then empty again. */
private const val VALUES = 3

private val TIPS = listOf(
    R.string.binary_tip_1,
    R.string.binary_tip_2,
    R.string.binary_tip_3,
    R.string.binary_tip_4,
    R.string.binary_tip_5,
    R.string.binary_tip_6,
)

/**
 * Stateless apart from the hint highlight, which lasts until the board changes. The caller owns the [History]
 * (and persists it); every change goes out through [onHistoryChange].
 */
@Composable
fun BinaryGameScreen(
    history: History<BinaryState, BinaryAction>,
    onHistoryChange: (History<BinaryState, BinaryAction>) -> Unit,
    onNewGame: (Difficulty) -> Unit,
    modifier: Modifier = Modifier,
    chrome: GameChrome = GameChrome(),
    onEvents: (List<GameEvent>) -> Unit = {},
) {
    val state = history.current
    var hintedState by remember { mutableStateOf<BinaryState?>(null) }
    val hint = if (hintedState == state) BinaryEngine.hint(state) else null
    val solved = BinaryEngine.isSolved(state)
    // Share of the empty cells that have been filled, not counting the givens.
    val givens = remember(history.initial) { history.initial.values.count { it != 0 } }
    val progress = (state.values.count { it != 0 } - givens).toFloat() / (state.values.size - givens).coerceAtLeast(1)

    fun play(action: BinaryAction) {
        val (next, reduction) = history.apply(BinaryEngine, action)
        if (!reduction.isRejected) onHistoryChange(next)
        onEvents(reduction.events)
    }

    GameScaffold(
        title = stringResource(R.string.binary_name),
        level = stringResource(state.difficulty.nameRes),
        chrome = chrome,
        newGame = Difficulty.entries.map { NewGameOption(stringResource(it.nameRes)) { onNewGame(it) } },
        actions = listOf(
            undoAction(history.canUndo) { onHistoryChange(history.undo(BinaryEngine)) },
            redoAction(history.canRedo) { onHistoryChange(history.redo(BinaryEngine)) },
        ),
        modifier = modifier,
        howTo = HowToPlay(
            listOf(
                stringResource(R.string.binary_help_1),
                stringResource(R.string.binary_help_2),
                stringResource(R.string.binary_help_3),
                stringResource(R.string.binary_help_4),
                stringResource(R.string.binary_help_5),
            ),
            diagram = { BinaryHowToDiagram() },
        ),
        hint = hintAction(!solved) {
            if (hint == null) {
                hintedState = state
            } else {
                // Second press plays the move.
                play(hint.action)
            }
        },
        progress = progress,
        tips = TIPS.map { stringResource(it) },
        tipSeed = history.initial.givens.hashCode(),
        over = solved,
        status = {
            val conflicts = BinaryEngine.conflicts(state).size
            StatusStrip(listOfNotNull(filledChip(state.values.count { it != 0 }, state.values.size), if (conflicts > 0) conflictsChip(conflicts) else null))
        },
        message = {
            if (hint != null) Text(stringResource(hintRes(hint.reasonKey)))
            if (solved) Text(stringResource(R.string.binary_solved_message))
        },
    ) {
        val n = state.size
        BinaryBoardView(
            state = state,
            hint = hint?.cells.orEmpty().map { it.row * n + it.col }.toSet(),
            hintTarget = hint?.cells?.lastOrNull()?.let { it.row * n + it.col },
            onTap = { cell -> if (!solved) play(BinaryAction.Set(cell, (state.values[cell] + 1) % VALUES)) },
            modifier = Modifier.solvedWave(solved).cellPulse(state.values, n, n),
        )
    }
}
