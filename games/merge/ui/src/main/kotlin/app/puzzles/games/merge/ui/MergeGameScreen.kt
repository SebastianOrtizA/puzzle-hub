package app.puzzles.games.merge.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.puzzles.board.solvedWave
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.unit.dp
import app.puzzles.core.engine.game.GameEvent
import app.puzzles.core.engine.game.History
import app.puzzles.design.DurationTokens
import app.puzzles.games.merge.Direction
import app.puzzles.games.merge.MergeAction
import app.puzzles.games.merge.MergeEngine
import app.puzzles.games.merge.MergeState
import app.puzzles.ui.GameChrome
import app.puzzles.ui.GameScaffold
import app.puzzles.ui.HowToPlay
import app.puzzles.ui.NewGameOption
import app.puzzles.ui.StatusStrip
import app.puzzles.ui.bestChip
import app.puzzles.ui.redoAction
import app.puzzles.ui.scoreChip
import app.puzzles.ui.undoAction
import kotlin.math.abs

private const val POP_MS = 120

/**
 * Stateless apart from the running animation. The caller owns the [History] (and persists it); every
 * change goes out through [onHistoryChange]. Moves come from swipes anywhere on the screen, arrow keys
 * and TalkBack custom actions on the board.
 */
@Composable
fun MergeGameScreen(
    history: History<MergeState, MergeAction>,
    onHistoryChange: (History<MergeState, MergeAction>) -> Unit,
    onNewGame: (size: Int) -> Unit,
    modifier: Modifier = Modifier,
    chrome: GameChrome = GameChrome(),
    onEvents: (List<GameEvent>) -> Unit = {},
) {
    val state = history.current
    // The motion is shown only while the board is the one it led to, so undo and new games do not animate.
    var moved by remember { mutableStateOf<Pair<MergeState, MergeMotion>?>(null) }
    val motion = moved?.takeIf { it.first == state }?.second
    // New for every move, so they are already at 0 when the moved board is first drawn; resetting them in
    // an effect would let one frame show the finished board before the slide.
    val slide = remember(moved) { Animatable(0f) }
    val pop = remember(moved) { Animatable(0f) }
    LaunchedEffect(moved) {
        if (moved == null) return@LaunchedEffect
        slide.animateTo(1f, tween(DurationTokens.fastMs, easing = LinearEasing))
        pop.animateTo(1f, tween(POP_MS, easing = LinearEasing))
    }

    fun play(direction: Direction) {
        val action = MergeAction.Slide(direction)
        val (next, reduction) = history.apply(MergeEngine, action)
        if (!reduction.isRejected) {
            moved = next.current to MergeMotion(state, MergeEngine.moves(state, direction))
            onHistoryChange(next)
        }
        onEvents(reduction.events)
    }

    // Gesture and key handlers outlive a composition, so they reach the current board through this.
    val latestPlay by rememberUpdatedState<(Direction) -> Unit> { play(it) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    val moves = listOf(
        Direction.UP to stringResource(R.string.merge_move_up),
        Direction.DOWN to stringResource(R.string.merge_move_down),
        Direction.LEFT to stringResource(R.string.merge_move_left),
        Direction.RIGHT to stringResource(R.string.merge_move_right),
    ).map { (direction, label) ->
        CustomAccessibilityAction(label) {
            latestPlay(direction)
            true
        }
    }

    GameScaffold(
        title = stringResource(R.string.merge_name),
        level = "${state.size}×${state.size}",
        chrome = chrome,
        howTo = HowToPlay(
            listOf(
                stringResource(R.string.merge_help_1),
                stringResource(R.string.merge_help_2),
                stringResource(R.string.merge_help_3),
                stringResource(R.string.merge_help_4),
            ),
        ),
        newGame = MergeEngine.SIZES.map { NewGameOption("$it×$it") { onNewGame(it) } },
        actions = listOf(
            undoAction(history.canUndo) { onHistoryChange(history.undo(MergeEngine)) },
            redoAction(history.canRedo) { onHistoryChange(history.redo(MergeEngine)) },
        ),
        modifier = modifier
            // Arrow keys reach this from whichever descendant has focus; the board itself takes the focus (not this whole-screen node,
            // which a screen reader would read as one item).
            .onKeyEvent { event ->
                val direction = arrowDirection(event.key)
                if (direction != null && event.type == KeyEventType.KeyDown) latestPlay(direction)
                direction != null
            }
            .pointerInput(Unit) { detectSwipes { latestPlay(it) } },
        over = MergeEngine.isOver(state),
        lost = true,
        score = state.score.toLong(),
        scrolls = false,
        status = {
            val score = state.score.toLong()
            StatusStrip(listOf(scoreChip(score), bestChip(maxOf(chrome.facts.bestScore ?: 0L, score))))
            if (MergeEngine.isOver(state)) {
                Text(stringResource(R.string.merge_over_message))
            } else if (MergeEngine.isSolved(state)) {
                Text(stringResource(R.string.merge_won_message))
            }
        },
    ) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
            MergeBoardView(state, moves, modifier = Modifier.solvedWave(MergeEngine.isSolved(state)), motion = motion, slide = { slide.value }, pop = { pop.value }, boardFocus = Modifier.focusRequester(focus).focusable())
        }
    }
}

private fun arrowDirection(key: Key): Direction? = when (key) {
    Key.DirectionUp -> Direction.UP
    Key.DirectionDown -> Direction.DOWN
    Key.DirectionLeft -> Direction.LEFT
    Key.DirectionRight -> Direction.RIGHT
    else -> null
}

/** One move per gesture, as soon as the finger has gone far enough along one axis. */
private suspend fun androidx.compose.ui.input.pointer.PointerInputScope.detectSwipes(onSwipe: (Direction) -> Unit) {
    val threshold = 24.dp.toPx()
    var total = Offset.Zero
    var done = false
    detectDragGestures(
        onDragStart = {
            total = Offset.Zero
            done = false
        },
    ) { change, amount ->
        change.consume()
        total += amount
        if (!done && maxOf(abs(total.x), abs(total.y)) >= threshold) {
            done = true
            onSwipe(
                if (abs(total.x) > abs(total.y)) {
                    if (total.x > 0) Direction.RIGHT else Direction.LEFT
                } else {
                    if (total.y > 0) Direction.DOWN else Direction.UP
                },
            )
        }
    }
}
