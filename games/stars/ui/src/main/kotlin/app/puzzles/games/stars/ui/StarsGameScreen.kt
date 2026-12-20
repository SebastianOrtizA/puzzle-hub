package app.puzzles.games.stars.ui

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
import app.puzzles.games.stars.Difficulty
import app.puzzles.games.stars.StarsAction
import app.puzzles.games.stars.StarsEngine
import app.puzzles.games.stars.StarsState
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

/** The marks a tap steps through: empty, then a cross, then a star, then empty again. */
private const val MARKS = 3

private val TIPS = listOf(
    R.string.stars_tip_1,
    R.string.stars_tip_2,
    R.string.stars_tip_3,
    R.string.stars_tip_4,
    R.string.stars_tip_5,
)

/**
 * Stateless apart from the hint highlight, which lasts until the board changes. The caller owns the [History]
 * (and persists it); every change goes out through [onHistoryChange].
 */
@Composable
fun StarsGameScreen(
    history: History<StarsState, StarsAction>,
    onHistoryChange: (History<StarsState, StarsAction>) -> Unit,
    onNewGame: (Difficulty) -> Unit,
    modifier: Modifier = Modifier,
    chrome: GameChrome = GameChrome(),
    onEvents: (List<GameEvent>) -> Unit = {},
) {
    val state = history.current
    var hintedState by remember { mutableStateOf<StarsState?>(null) }
    val hint = if (hintedState == state) StarsEngine.hint(state) else null
    val solved = StarsEngine.isSolved(state)
    val n = state.size
    val total = n * state.difficulty.stars
    val placed = state.marks.count { it == StarsState.STAR }

    fun play(action: StarsAction) {
        val (next, reduction) = history.apply(StarsEngine, action)
        if (!reduction.isRejected) onHistoryChange(next)
        onEvents(reduction.events)
    }

    GameScaffold(
        title = stringResource(R.string.stars_name),
        level = stringResource(state.difficulty.nameRes),
        chrome = chrome,
        newGame = Difficulty.entries.map { NewGameOption(stringResource(it.nameRes)) { onNewGame(it) } },
        actions = listOf(
            undoAction(history.canUndo) { onHistoryChange(history.undo(StarsEngine)) },
            redoAction(history.canRedo) { onHistoryChange(history.redo(StarsEngine)) },
        ),
        modifier = modifier,
        howTo = HowToPlay(
            listOf(
                stringResource(R.string.stars_help_1, state.difficulty.stars),
                stringResource(R.string.stars_help_2),
                stringResource(R.string.stars_help_3),
                stringResource(R.string.stars_help_4),
            ),
            diagram = { StarsHowToDiagram() },
        ),
        hint = hintAction(!solved) {
            if (hint == null) {
                hintedState = state
            } else {
                // Second press plays the move.
                play(hint.action)
            }
        },
        progress = placed.toFloat() / total,
        tips = TIPS.map { stringResource(it) },
        tipSeed = history.initial.regions.hashCode(),
        over = solved,
        status = {
            val conflicts = StarsEngine.conflicts(state).size
            StatusStrip(listOfNotNull(filledChip(placed, total), if (conflicts > 0) conflictsChip(conflicts) else null))
        },
        message = {
            if (hint != null) Text(stringResource(hintRes(hint.reasonKey)))
            if (solved) Text(stringResource(R.string.stars_solved_message))
        },
    ) {
        StarsBoardView(
            state = state,
            hint = hint?.cells.orEmpty().map { it.row * n + it.col }.toSet(),
            hintTarget = hint?.cells?.lastOrNull()?.let { it.row * n + it.col },
            onTap = { cell -> if (!solved) play(StarsAction.Set(cell, (state.marks[cell] + 1) % MARKS)) },
            modifier = Modifier.solvedWave(solved).cellPulse(state.marks, n, n),
        )
    }
}
