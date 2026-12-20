package app.puzzles.games.pixel.ui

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
import app.puzzles.games.pixel.Difficulty
import app.puzzles.games.pixel.PixelAction
import app.puzzles.games.pixel.PixelEngine
import app.puzzles.games.pixel.PixelState
import app.puzzles.ui.GameChrome
import app.puzzles.ui.GameScaffold
import app.puzzles.ui.HowToPlay
import app.puzzles.ui.NewGameOption
import app.puzzles.ui.StatusStrip
import app.puzzles.ui.filledChip
import app.puzzles.ui.hintAction
import app.puzzles.ui.redoAction
import app.puzzles.ui.undoAction

/**
 * Stateless apart from the hint highlight, which lasts until the board changes. The caller owns the [History]
 * (and persists it); every change goes out through [onHistoryChange]. Tap fills (or clears), long press crosses.
 */
@Composable
fun PixelGameScreen(
    history: History<PixelState, PixelAction>,
    onHistoryChange: (History<PixelState, PixelAction>) -> Unit,
    onNewGame: (Difficulty) -> Unit,
    modifier: Modifier = Modifier,
    chrome: GameChrome = GameChrome(),
    onEvents: (List<GameEvent>) -> Unit = {},
) {
    val state = history.current
    var hintedState by remember { mutableStateOf<PixelState?>(null) }
    val hint = if (hintedState == state) PixelEngine.hint(state) else null
    val solved = PixelEngine.isSolved(state)

    // Strokes can touch several cells before the caller hands a new history back, so keep the latest one here.
    var working by remember(history) { mutableStateOf(history) }
    var stroke by remember { mutableStateOf(PixelState.FILLED) }

    fun play(action: PixelAction) {
        val (next, reduction) = working.apply(PixelEngine, action)
        if (!reduction.isRejected) {
            working = next
            onHistoryChange(next)
        }
        onEvents(reduction.events)
    }

    fun mark(cell: Int, value: Int) {
        if (solved) return
        play(PixelAction.Set(cell, if (working.current.values[cell] == value) PixelState.EMPTY else value))
    }

    /** A drag paints what its first cell becomes: filling an unfilled cell, or clearing a filled one. */
    fun paint(cell: Int, value: Int) {
        if (!solved) play(PixelAction.Set(cell, value))
    }

    GameScaffold(
        title = stringResource(R.string.pixel_name),
        level = stringResource(state.difficulty.nameRes),
        chrome = chrome,
        newGame = Difficulty.entries.map { NewGameOption(stringResource(it.nameRes)) { onNewGame(it) } },
        actions = listOf(
            undoAction(history.canUndo) { onHistoryChange(history.undo(PixelEngine)) },
            redoAction(history.canRedo) { onHistoryChange(history.redo(PixelEngine)) },
        ),
        modifier = modifier,
        howTo = HowToPlay(
            listOf(
                stringResource(R.string.pixel_help_1),
                stringResource(R.string.pixel_help_2),
                stringResource(R.string.pixel_help_3),
                stringResource(R.string.pixel_help_4),
            ),
        ),
        hint = hintAction(!solved) {
            if (hint == null) {
                hintedState = state
            } else {
                // Second press plays the move.
                play(hint.action)
            }
        },
        over = solved,
        status = {
            val filled = state.values.count { it == PixelState.FILLED }
            val total = state.rowClues.sumOf { it.sum() }
            StatusStrip(listOf(filledChip(filled, total)))
        },
        message = {
            if (hint != null) Text(stringResource(hintRes(hint.reasonKey)))
            if (solved) Text(stringResource(R.string.pixel_solved_message))
        },
    ) {
        val n = state.size
        PixelBoardView(
            state = state,
            hint = hint?.cells.orEmpty().map { it.row * n + it.col }.toSet(),
            onTap = { mark(it, PixelState.FILLED) },
            onLongPress = { mark(it, PixelState.CROSSED) },
            onDragStart = {
                stroke = if (working.current.values[it] == PixelState.FILLED) PixelState.EMPTY else PixelState.FILLED
                paint(it, stroke)
            },
            onDragCell = { paint(it, stroke) },
            modifier = Modifier.solvedWave(solved).cellPulse(state.values, n, n),
        )
    }
}
