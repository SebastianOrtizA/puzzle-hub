package app.puzzles.games.switches.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import app.puzzles.board.ZoomPanGrid
import app.puzzles.board.drawSwitchesBoard
import app.puzzles.core.engine.game.CellRef
import app.puzzles.design.LocalPuzzleColors
import app.puzzles.games.switches.SwitchesEngine
import app.puzzles.games.switches.SwitchesState

/**
 * Switches board: a pure function of [state] and [hintCell] to drawing, plus one TalkBack node per
 * cell whose text comes from [SwitchesEngine.describe]. Fixed zoom: 5x5..9x9 boards always fit.
 */
@Composable
fun SwitchesBoardView(state: SwitchesState, hintCell: Int?, onTap: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalPuzzleColors.current
    val n = state.size
    val lit = state.lit.toBooleanArray()
    val description = SwitchesEngine.describe(state).summary.resolve()
    BoxWithConstraints(modifier.fillMaxWidth()) {
        ZoomPanGrid(
            cols = n,
            rows = n,
            cellPx = constraints.maxWidth.toFloat() / n,
            description = description,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            maxZoom = 1f,
            onTap = onTap,
            cellSemantics = { i ->
                val cellLabel = SwitchesEngine.describe(state, CellRef(i / n, i % n)).focus?.resolve().orEmpty()
                val label = if (i == hintCell) stringResource(R.string.switches_a11y_hint_cell, cellLabel) else cellLabel
                Box(
                    Modifier.fillMaxSize().semantics {
                        contentDescription = label
                        role = Role.Button
                        onClick { onTap(i); true }
                    },
                )
            },
            draw = { drawSwitchesBoard(lit, n, colors, hintCell) },
        )
    }
}
