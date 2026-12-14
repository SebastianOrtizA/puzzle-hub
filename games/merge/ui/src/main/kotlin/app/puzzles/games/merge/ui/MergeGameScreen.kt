package app.puzzles.games.merge.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.puzzles.core.engine.game.GameEvent
import app.puzzles.core.engine.game.History
import app.puzzles.design.DurationTokens
import app.puzzles.games.merge.Direction
import app.puzzles.games.merge.MergeAction
import app.puzzles.games.merge.MergeEngine
import app.puzzles.games.merge.MergeState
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
    onDaily: () -> Unit,
    daily: Boolean,
    modifier: Modifier = Modifier,
    onEvents: (List<GameEvent>) -> Unit = {},
    /** The daily is shown and there is a free game to go back to: the Daily button leads there. */
    canResume: Boolean = false,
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

    Column(
        modifier
            .focusRequester(focus)
            .onKeyEvent { event ->
                val direction = arrowDirection(event.key)
                if (direction != null && event.type == KeyEventType.KeyDown) latestPlay(direction)
                direction != null
            }
            .focusable()
            .pointerInput(Unit) { detectSwipes { latestPlay(it) } },
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
            val level = "${state.size}×${state.size}"
            Text(if (daily) stringResource(R.string.merge_daily_label, level) else level)
            Text(stringResource(R.string.merge_score, state.score), style = MaterialTheme.typography.titleLarge)
            if (MergeEngine.isOver(state)) {
                Text(stringResource(R.string.merge_over_message))
            } else if (MergeEngine.isSolved(state)) {
                Text(stringResource(R.string.merge_won_message))
            }
        }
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
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            MergeBoardView(state, moves, motion = motion, slide = { slide.value }, pop = { pop.value })
        }
        MergeActions(
            canUndo = history.canUndo,
            onUndo = { onHistoryChange(history.undo(MergeEngine)) },
            canRedo = history.canRedo,
            onRedo = { onHistoryChange(history.redo(MergeEngine)) },
            onNewGame = onNewGame,
            onDaily = onDaily,
            dailyLabel = stringResource(if (canResume) R.string.merge_my_game else R.string.merge_daily),
        )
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

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun MergeActions(
    canUndo: Boolean,
    onUndo: () -> Unit,
    canRedo: Boolean,
    onRedo: () -> Unit,
    onNewGame: (Int) -> Unit,
    onDaily: () -> Unit,
    dailyLabel: String,
) {
    var choosing by remember { mutableStateOf(false) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onUndo, enabled = canUndo) { Text(stringResource(R.string.merge_undo)) }
        Button(onClick = onRedo, enabled = canRedo) { Text(stringResource(R.string.merge_redo)) }
        Box {
            Button(onClick = { choosing = true }) { Text(stringResource(R.string.merge_new_game)) }
            DropdownMenu(expanded = choosing, onDismissRequest = { choosing = false }) {
                for (size in MergeEngine.SIZES) {
                    DropdownMenuItem(
                        text = { Text("$size×$size") },
                        onClick = {
                            choosing = false
                            onNewGame(size)
                        },
                    )
                }
            }
        }
        Button(onClick = onDaily) { Text(dailyLabel) }
    }
}
