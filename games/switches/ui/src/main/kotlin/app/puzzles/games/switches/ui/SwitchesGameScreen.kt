package app.puzzles.games.switches.ui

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
import app.puzzles.games.switches.SwitchesAction
import app.puzzles.games.switches.SwitchesEngine
import app.puzzles.games.switches.SwitchesState
import app.puzzles.ui.GameChrome
import app.puzzles.ui.GameScaffold
import app.puzzles.ui.HowToPlay
import app.puzzles.ui.NewGameOption
import app.puzzles.ui.StatusStrip
import app.puzzles.ui.hintAction
import app.puzzles.ui.movesChip
import app.puzzles.ui.parChip
import app.puzzles.ui.redoAction
import app.puzzles.ui.undoAction

private val TIPS = listOf(
    R.string.switches_tip_1,
    R.string.switches_tip_2,
    R.string.switches_tip_3,
    R.string.switches_tip_4,
    R.string.switches_tip_5,
    R.string.switches_tip_6,
)

/**
 * Stateless Switches screen. The caller owns the [History] (and persists it); every change goes out
 * through [onHistoryChange]. The hint highlight lasts until the board changes.
 */
@Composable
fun SwitchesGameScreen(
    history: History<SwitchesState, SwitchesAction>,
    onHistoryChange: (History<SwitchesState, SwitchesAction>) -> Unit,
    onNewGame: () -> Unit,
    modifier: Modifier = Modifier,
    chrome: GameChrome = GameChrome(),
    onEvents: (List<GameEvent>) -> Unit = {},
) {
    val state = history.current
    var hintedState by remember { mutableStateOf<SwitchesState?>(null) }
    val hint = if (hintedState == state) SwitchesEngine.hint(state) else null
    val solved = SwitchesEngine.isSolved(state)
    val par = remember(history.initial) { SwitchesEngine.par(history.initial) }
    // Share of the switches that were lit at the start and are now off.
    val litAtStart = remember(history.initial) { history.initial.lit.count { it } }
    val progress = if (litAtStart > 0) 1f - state.lit.count { it }.toFloat() / litAtStart else 0f

    GameScaffold(
        title = stringResource(R.string.switches_name),
        level = "${state.size}×${state.size}",
        chrome = chrome,
        newGame = listOf(NewGameOption("${state.size}×${state.size}", onNewGame)),
        actions = listOf(
            undoAction(history.canUndo) { onHistoryChange(history.undo(SwitchesEngine)) },
            redoAction(history.canRedo) { onHistoryChange(history.redo(SwitchesEngine)) },
        ),
        modifier = modifier,
        howTo = HowToPlay(
            listOf(
                stringResource(R.string.switches_help_1),
                stringResource(R.string.switches_help_2),
                stringResource(R.string.switches_help_3),
            ),
            diagram = { SwitchesHowToDiagram() },
        ),
        hint = hintAction(!solved) { hintedState = state },
        progress = progress,
        tips = TIPS.map { stringResource(it) },
        tipSeed = history.initial.lit.hashCode(),
        over = solved,
        status = {
            StatusStrip(listOfNotNull(movesChip(history.cursor), par?.let { parChip(it) }))
        },
        message = {
            if (hint != null) Text(resolveKey(hint.reasonKey))
            if (solved) Text(stringResource(R.string.switches_solved_message))
        },
    ) {
        SwitchesBoardView(
            state = state,
            hintCell = hint?.cells?.firstOrNull()?.let { it.row * state.size + it.col },
            modifier = Modifier.solvedWave(solved).cellPulse(state.lit, state.size, state.size),
            onTap = { cell ->
                val (next, reduction) = history.apply(SwitchesEngine, SwitchesAction.Tap(cell))
                onHistoryChange(next)
                onEvents(reduction.events)
            },
        )
    }
}
