package app.puzzles.games.codebreaker.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.puzzles.board.solvedWave
import app.puzzles.core.designsystem.R as DesignR
import app.puzzles.core.engine.game.GameEvent
import app.puzzles.core.engine.game.History
import app.puzzles.games.codebreaker.CodeBreakerAction
import app.puzzles.games.codebreaker.CodeBreakerEngine
import app.puzzles.games.codebreaker.CodeBreakerState
import app.puzzles.games.codebreaker.Difficulty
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

private const val EMPTY = -1
private const val DISABLED_ALPHA = 0.35f

private val TIPS = listOf(
    R.string.codebreaker_tip_1,
    R.string.codebreaker_tip_2,
    R.string.codebreaker_tip_3,
    R.string.codebreaker_tip_4,
    R.string.codebreaker_tip_5,
)

/**
 * Stateless apart from the row being typed and the hint note. The caller owns the [History] (and persists it);
 * every change goes out through [onHistoryChange]. A guess is one action, so undo takes back the last guess.
 */
@Composable
@Suppress("LongMethod")
fun CodeBreakerGameScreen(
    history: History<CodeBreakerState, CodeBreakerAction>,
    onHistoryChange: (History<CodeBreakerState, CodeBreakerAction>) -> Unit,
    onNewGame: (Difficulty) -> Unit,
    modifier: Modifier = Modifier,
    chrome: GameChrome = GameChrome(),
    onEvents: (List<GameEvent>) -> Unit = {},
) {
    val state = history.current
    val d = state.difficulty
    val solved = state.isCracked
    val over = solved || state.isLost
    var draft by rememberSaveable(history.initial.secret, stateSaver = listSaver<List<Int>, Int>(save = { it }, restore = { it })) {
        mutableStateOf(List(d.pegs) { EMPTY })
    }
    var hintedAt by rememberSaveable(history.initial.secret) { mutableStateOf(-1) }
    val full = draft.none { it == EMPTY } && (d.repeats || draft.toSet().size == draft.size)

    fun play(action: CodeBreakerAction) {
        val (next, reduction) = history.apply(CodeBreakerEngine, action)
        if (!reduction.isRejected) onHistoryChange(next)
        onEvents(reduction.events)
    }

    GameScaffold(
        title = stringResource(R.string.codebreaker_name),
        level = stringResource(d.nameRes),
        chrome = chrome,
        newGame = Difficulty.entries.map { NewGameOption(stringResource(it.nameRes)) { onNewGame(it) } },
        actions = listOf(
            undoAction(history.canUndo) { onHistoryChange(history.undo(CodeBreakerEngine)) },
            redoAction(history.canRedo) { onHistoryChange(history.redo(CodeBreakerEngine)) },
            GameAction(stringResource(R.string.codebreaker_clear), DesignR.drawable.ic_backspace, enabled = !over && draft.any { it != EMPTY }) {
                draft = List(d.pegs) { EMPTY }
            },
        ),
        modifier = modifier,
        howTo = HowToPlay(
            listOf(
                stringResource(R.string.codebreaker_help_1, d.pegs, d.colours),
                stringResource(if (d.repeats) R.string.codebreaker_help_repeat else R.string.codebreaker_help_norepeat),
                stringResource(R.string.codebreaker_help_3),
                stringResource(R.string.codebreaker_help_4, d.maxGuesses),
            ),
            diagram = { CodeBreakerHowToDiagram() },
        ),
        hint = hintAction(!over) {
            CodeBreakerEngine.hint(state)?.let { hint ->
                draft = (hint.action as CodeBreakerAction.Guess).pegs
                hintedAt = state.guesses.size
            }
        },
        progress = state.guesses.size.toFloat() / d.maxGuesses,
        tips = TIPS.map { stringResource(it) },
        tipSeed = history.initial.secret.hashCode(),
        over = over,
        lost = state.isLost,
        onUndoEnd = { onHistoryChange(history.undo(CodeBreakerEngine)) },
        status = {
            StatusStrip(listOf(StatusChip(stringResource(R.string.codebreaker_guesses), "${state.guesses.size}/${d.maxGuesses}")))
        },
        message = {
            if (hintedAt == state.guesses.size && !over) Text(stringResource(hintRes(CodeBreakerEngine.HINT)))
            if (solved) Text(stringResource(R.string.codebreaker_solved_message, state.guesses.size))
            if (state.isLost) Text(stringResource(R.string.codebreaker_lost_message))
        },
        controls = {
            if (!over) {
                Palette(d, draft) { colour ->
                    val slot = draft.indexOf(EMPTY)
                    if (slot >= 0 && (d.repeats || colour !in draft)) draft = draft.toMutableList().also { it[slot] = colour }
                }
                Button(
                    onClick = {
                        play(CodeBreakerAction.Guess(draft))
                        draft = List(d.pegs) { EMPTY }
                    },
                    enabled = full,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                ) { Text(stringResource(R.string.codebreaker_submit)) }
            }
        },
    ) {
        CodeBreakerBoardView(
            state = state,
            draft = draft,
            onSlot = { slot -> draft = draft.toMutableList().also { it[slot] = EMPTY } },
            modifier = Modifier.solvedWave(solved).align(Alignment.CenterHorizontally),
        )
    }
}

/** The colours to pick from; with no repeats a colour already in the row is dimmed. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.Palette(d: Difficulty, draft: List<Int>, onPick: (Int) -> Unit) {
    FlowRow(
        Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (colour in 0 until d.colours) {
            val used = !d.repeats && colour in draft
            val name = stringResource(colourNameRes(colour))
            Box(
                Modifier
                    .size(48.dp)
                    .alpha(if (used) DISABLED_ALPHA else 1f)
                    .semantics(mergeDescendants = true) {
                        role = Role.Button
                        contentDescription = name
                    }
                    .clickable(enabled = !used) { onPick(colour) },
                contentAlignment = Alignment.Center,
            ) { Peg(colour, PEG_SIZE) }
        }
    }
}
