package app.puzzles.games.freecell.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.puzzles.board.solvedWave
import app.puzzles.core.designsystem.R as DesignR
import app.puzzles.core.engine.game.GameEvent
import app.puzzles.core.engine.game.Hint
import app.puzzles.core.engine.game.History
import app.puzzles.games.freecell.Cells
import app.puzzles.games.freecell.FreecellAction
import app.puzzles.games.freecell.FreecellEngine
import app.puzzles.games.freecell.FreecellRules
import app.puzzles.games.freecell.FreecellState
import app.puzzles.games.freecell.Spot
import app.puzzles.games.solitaire.Card
import app.puzzles.ui.GameAction
import app.puzzles.ui.GameChrome
import app.puzzles.ui.GameScaffold
import app.puzzles.ui.HowToPlay
import app.puzzles.ui.NewGameOption
import app.puzzles.ui.StatusChip
import app.puzzles.ui.StatusStrip
import app.puzzles.ui.hintAction
import app.puzzles.ui.redoAction
import app.puzzles.ui.undoAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val TIPS = listOf(
    R.string.freecell_tip_1,
    R.string.freecell_tip_2,
    R.string.freecell_tip_3,
    R.string.freecell_tip_4,
    R.string.freecell_tip_5,
)

/** The hint for one board; [hint] is null when none was found. A result belongs to [state] only. */
private class HintResult(val state: FreecellState, val hint: Hint<FreecellAction>?)

/**
 * Stateless apart from the picked-up cards and the hint, which last until the board changes. The caller owns the
 * [History] (and persists it); every change goes out through [onHistoryChange].
 */
@Composable
fun FreecellGameScreen(
    history: History<FreecellState, FreecellAction>,
    onHistoryChange: (History<FreecellState, FreecellAction>) -> Unit,
    onNewGame: (Cells) -> Unit,
    modifier: Modifier = Modifier,
    chrome: GameChrome = GameChrome(),
    onEvents: (List<GameEvent>) -> Unit = {},
) {
    val state = history.current
    var selection by remember(state) { mutableStateOf<Selection?>(null) }
    var hinted by remember { mutableStateOf<FreecellState?>(null) }
    var result by remember { mutableStateOf<HintResult?>(null) }
    // Finding a hint searches the game tree, so it runs off the main thread.
    LaunchedEffect(hinted) {
        val board = hinted
        if (board != null && result?.state != board) {
            result = HintResult(board, withContext(Dispatchers.Default) { FreecellEngine.hint(board) })
        }
    }
    val shown = result?.takeIf { it.state == state && hinted == state }
    val hint = shown?.hint
    val solved = FreecellEngine.isSolved(state)
    val onFoundations = state.foundation.sum()

    fun play(action: FreecellAction) {
        val (next, reduction) = history.apply(FreecellEngine, action)
        if (!reduction.isRejected) onHistoryChange(next)
        onEvents(reduction.events)
    }

    fun autoFinish() {
        var h = history
        val events = LinkedHashSet<GameEvent>()
        while (true) {
            val move = FreecellRules.toFoundation(h.current) ?: break
            val (next, reduction) = h.apply(FreecellEngine, move)
            h = next
            events += reduction.events
        }
        onHistoryChange(h)
        onEvents(events.toList())
    }

    fun tap(spot: Int, count: Int) {
        val picked = selection
        when {
            solved -> Unit
            picked == null -> if (!Spot.isFoundation(spot) && FreecellRules.take(state, spot, count) != null) selection = Selection(spot, count)
            picked.spot == spot && picked.count == count -> {
                // Tapping the picked-up card again sends it to its foundation if it can go there.
                selection = null
                val card = FreecellRules.take(state, spot, count)?.singleOrNull()
                if (card != null) play(FreecellAction.Move(spot, Spot.foundation(Card.suit(card)), 1))
            }
            else -> {
                val move = FreecellAction.Move(picked.spot, spot, picked.count)
                if (FreecellRules.apply(state, move) != null) {
                    selection = null
                    play(move)
                } else {
                    selection = if (!Spot.isFoundation(spot) && FreecellRules.take(state, spot, count) != null) Selection(spot, count) else null
                }
            }
        }
    }

    GameScaffold(
        title = stringResource(R.string.freecell_name),
        level = stringResource(state.mode.nameRes),
        chrome = chrome,
        newGame = Cells.entries.map { NewGameOption(stringResource(it.nameRes)) { onNewGame(it) } },
        actions = listOf(
            undoAction(history.canUndo) { onHistoryChange(history.undo(FreecellEngine)) },
            redoAction(history.canRedo) { onHistoryChange(history.redo(FreecellEngine)) },
            GameAction(
                stringResource(R.string.freecell_auto_finish),
                DesignR.drawable.ic_play_arrow,
                enabled = FreecellRules.canAutoFinish(state),
            ) { autoFinish() },
        ),
        modifier = modifier,
        howTo = HowToPlay(
            listOf(
                stringResource(R.string.freecell_help_1),
                stringResource(R.string.freecell_help_2),
                stringResource(R.string.freecell_help_3),
                stringResource(R.string.freecell_help_4),
                stringResource(R.string.freecell_help_5),
            ),
            diagram = { FreecellHowToDiagram() },
        ),
        hint = hintAction(!solved) {
            if (hint == null) {
                hinted = state
            } else {
                // Second press plays the move.
                selection = null
                play(hint.action)
            }
        },
        progress = onFoundations.toFloat() / Card.DECK,
        tips = TIPS.map { stringResource(it) },
        tipSeed = history.initial.tableau.hashCode(),
        over = solved,
        status = {
            StatusStrip(
                listOf(
                    StatusChip(stringResource(R.string.freecell_status_foundations), "$onFoundations/${Card.DECK}"),
                    StatusChip(stringResource(R.string.freecell_status_cells), "${state.cells.count { it == FreecellState.EMPTY }}/${state.cells.size}"),
                ),
            )
        },
        message = {
            when {
                hint != null -> Text(stringResource(hintRes(hint.reasonKey)))
                shown != null -> Text(stringResource(R.string.freecell_hint_none))
            }
            if (solved) Text(stringResource(R.string.freecell_solved_message))
        },
    ) {
        FreecellBoardView(
            state = state,
            selection = selection,
            hint = hint?.action,
            onTap = { spot, count -> tap(spot, count) },
            onDrop = { from, count, to ->
                selection = null
                val move = FreecellAction.Move(from, to, count)
                if (!solved && FreecellRules.apply(state, move) != null) play(move)
            },
            modifier = Modifier.solvedWave(solved),
        )
    }
}
