package app.puzzles.games.mines.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import app.puzzles.board.MinesBoardModel
import app.puzzles.board.MinesTile
import app.puzzles.board.ZoomPanGrid
import app.puzzles.board.drawMinesBoard
import app.puzzles.board.rememberCellPx
import app.puzzles.core.engine.game.CellRef
import app.puzzles.design.LocalPuzzleColors
import app.puzzles.games.mines.MinesEngine
import app.puzzles.games.mines.MinesState

private const val TEXT_CACHE = 16
private const val LONG_PRESS_MS = 350L

/** The cell size the board is drawn at; it is then scaled to the width and can be pinched. */
private val DRAWN_CELL = 48.dp

private fun tile(state: MinesState, cell: Int): MinesTile {
    val flagged = cell in state.flags
    return when {
        cell in state.revealed -> MinesTile.OPEN
        state.isLost && cell == state.exploded -> MinesTile.EXPLODED
        state.isLost && flagged && cell !in state.mines -> MinesTile.WRONG_FLAG
        flagged -> MinesTile.FLAG
        state.isLost && cell in state.mines -> MinesTile.MINE
        else -> MinesTile.HIDDEN
    }
}

/** What the board reports; [onTap] follows the Reveal/Flag toggle, the others are what they say. */
internal class MinesBoardCallbacks(
    val onTap: (Int) -> Unit,
    val onReveal: (Int) -> Unit,
    val onFlag: (Int) -> Unit,
)

/** Mines board: a pure function of its arguments to drawing, plus one TalkBack node per cell. */
@Composable
internal fun MinesBoardView(
    state: MinesState,
    hint: Set<Int>,
    warnFlags: Boolean,
    largeCells: Boolean,
    callbacks: MinesBoardCallbacks,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPuzzleColors.current
    val text = rememberTextMeasurer(TEXT_CACHE)
    val warned = remember(state, warnFlags) {
        if (warnFlags) state.revealed.filterTo(mutableSetOf()) { state.hasTooManyFlags(it) } else emptySet()
    }
    val model = remember(state, hint, warned) {
        MinesBoardModel(
            cols = state.width,
            tiles = List(state.cellCount) { tile(state, it) },
            numbers = List(state.cellCount) { if (it in state.revealed) state.number(it) else 0 },
            hint = hint,
            warned = warned,
        )
    }
    val description = MinesEngine.describe(state).summary.resolve()
    val hinted = stringResource(R.string.mines_a11y_hinted)
    val tooManyFlags = stringResource(R.string.mines_a11y_too_many_flags)
    val flag = stringResource(R.string.mines_action_flag)
    val unflag = stringResource(R.string.mines_action_unflag)
    val reveal = stringResource(R.string.mines_action_reveal)
    val chord = stringResource(R.string.mines_action_chord)

    val platform = LocalViewConfiguration.current
    val quickLongPress = remember(platform) {
        object : ViewConfiguration by platform {
            override val longPressTimeoutMillis = LONG_PRESS_MS
        }
    }
    CompositionLocalProvider(LocalViewConfiguration provides quickLongPress) {
        // A new size starts again from the fitted zoom.
        key(state.width, state.height, largeCells) {
            ZoomPanGrid(
                cols = state.width,
                rows = state.height,
                cellPx = rememberCellPx(DRAWN_CELL),
                startScale = if (largeCells) 1f else 0f,
                description = description,
                modifier = modifier,
                onTap = callbacks.onTap,
                onLongPress = callbacks.onFlag,
                cellSemantics = { i ->
                    val label = MinesEngine.describe(state, CellRef(i / state.width, i % state.width)).focus?.resolve().orEmpty()
                    val actions = when {
                        i in state.revealed -> listOf(chord to callbacks.onReveal)
                        i in state.flags -> listOf(unflag to callbacks.onFlag)
                        else -> listOf(reveal to callbacks.onReveal, flag to callbacks.onFlag)
                    }
                    Box(
                        Modifier.fillMaxSize().semantics {
                            contentDescription = label
                            role = Role.Button
                            val notes = listOfNotNull(hinted.takeIf { i in hint }, tooManyFlags.takeIf { i in warned })
                            if (notes.isNotEmpty()) stateDescription = notes.joinToString()
                            onClick { callbacks.onTap(i); true }
                            customActions = actions.map { (name, run) -> CustomAccessibilityAction(name) { run(i); true } }
                        },
                    )
                },
                draw = { drawMinesBoard(model, colors, text) },
            )
        }
    }
}
