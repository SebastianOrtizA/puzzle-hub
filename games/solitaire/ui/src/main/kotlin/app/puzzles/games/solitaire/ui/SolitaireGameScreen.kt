package app.puzzles.games.solitaire.ui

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
import app.puzzles.games.solitaire.Card
import app.puzzles.games.solitaire.Draw
import app.puzzles.games.solitaire.SolitaireAction
import app.puzzles.games.solitaire.SolitaireEngine
import app.puzzles.games.solitaire.SolitaireRules
import app.puzzles.games.solitaire.SolitaireState
import app.puzzles.games.solitaire.Spot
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
    R.string.solitaire_tip_1,
    R.string.solitaire_tip_2,
    R.string.solitaire_tip_3,
    R.string.solitaire_tip_4,
    R.string.solitaire_tip_5,
)

/** The hint for one board; [hint] is null when none was found. A result belongs to [state] only. */
private class HintResult(val state: SolitaireState, val hint: Hint<SolitaireAction>?)

/**
 * Stateless apart from the picked-up cards and the hint, which last until the board changes. The caller owns the
 * [History] (and persists it); every change goes out through [onHistoryChange].
 */
@Composable
fun SolitaireGameScreen(
    history: History<SolitaireState, SolitaireAction>,
    onHistoryChange: (History<SolitaireState, SolitaireAction>) -> Unit,
    onNewGame: (Draw) -> Unit,
    modifier: Modifier = Modifier,
    chrome: GameChrome = GameChrome(),
    onEvents: (List<GameEvent>) -> Unit = {},
) {
    val state = history.current
    var selection by remember(state) { mutableStateOf<Selection?>(null) }
    var hinted by remember { mutableStateOf<SolitaireState?>(null) }
    var result by remember { mutableStateOf<HintResult?>(null) }
    // Finding a hint searches the game tree, so it runs off the main thread.
    LaunchedEffect(hinted) {
        val board = hinted
        if (board != null && result?.state != board) {
            result = HintResult(board, withContext(Dispatchers.Default) { SolitaireEngine.hint(board) })
        }
    }
    val shown = result?.takeIf { it.state == state && hinted == state }
    val hint = shown?.hint
    val solved = SolitaireEngine.isSolved(state)
    val onFoundations = state.foundation.sum()

    fun play(action: SolitaireAction) {
        val (next, reduction) = history.apply(SolitaireEngine, action)
        if (!reduction.isRejected) onHistoryChange(next)
        onEvents(reduction.events)
    }

    fun autoFinish() {
        var h = history
        val events = LinkedHashSet<GameEvent>()
        while (true) {
            val move = SolitaireRules.toFoundation(h.current) ?: break
            val (next, reduction) = h.apply(SolitaireEngine, move)
            h = next
            events += reduction.events
        }
        onHistoryChange(h)
        onEvents(events.toList())
    }

    fun tap(spot: Int, count: Int) {
        val picked = selection
        when {
            spot == Spot.STOCK -> {
                selection = null
                if (!solved) play(SolitaireAction.DrawCards)
            }
            solved -> Unit
            picked == null -> if (SolitaireRules.take(state, spot, count) != null) selection = Selection(spot, count)
            picked.spot == spot && picked.count == count -> {
                // Tapping the picked-up card again sends it to its foundation if it can go there.
                selection = null
                val card = SolitaireRules.take(state, spot, count)?.singleOrNull()
                if (card != null && !Spot.isFoundation(spot)) play(SolitaireAction.Move(spot, Spot.foundation(Card.suit(card)), 1))
            }
            else -> {
                val move = SolitaireAction.Move(picked.spot, spot, picked.count)
                if (SolitaireRules.apply(state, move) != null) {
                    selection = null
                    play(move)
                } else {
                    selection = if (SolitaireRules.take(state, spot, count) != null) Selection(spot, count) else null
                }
            }
        }
    }

    GameScaffold(
        title = stringResource(R.string.solitaire_name),
        level = stringResource(state.draw.nameRes),
        chrome = chrome,
        newGame = Draw.entries.map { NewGameOption(stringResource(it.nameRes)) { onNewGame(it) } },
        actions = listOf(
            undoAction(history.canUndo) { onHistoryChange(history.undo(SolitaireEngine)) },
            redoAction(history.canRedo) { onHistoryChange(history.redo(SolitaireEngine)) },
            GameAction(
                stringResource(R.string.solitaire_auto_finish),
                DesignR.drawable.ic_play_arrow,
                enabled = SolitaireRules.canAutoFinish(state),
            ) { autoFinish() },
        ),
        modifier = modifier,
        howTo = HowToPlay(
            listOf(
                stringResource(R.string.solitaire_help_1),
                stringResource(R.string.solitaire_help_2),
                stringResource(R.string.solitaire_help_3),
                stringResource(R.string.solitaire_help_4),
                stringResource(R.string.solitaire_help_5),
            ),
            diagram = { SolitaireHowToDiagram() },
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
            StatusStrip(listOf(StatusChip(stringResource(R.string.solitaire_status_foundations), "$onFoundations/${Card.DECK}")))
        },
        message = {
            when {
                hint != null -> Text(stringResource(hintRes(hint.reasonKey)))
                shown != null -> Text(stringResource(R.string.solitaire_hint_none))
            }
            if (solved) Text(stringResource(R.string.solitaire_solved_message))
        },
    ) {
        SolitaireBoardView(
            state = state,
            selection = selection,
            hint = hint?.action,
            onTap = { spot, count -> tap(spot, count) },
            onDrop = { from, count, to ->
                selection = null
                val move = SolitaireAction.Move(from, to, count)
                if (!solved && SolitaireRules.apply(state, move) != null) play(move)
            },
            modifier = Modifier.solvedWave(solved),
        )
    }
}
