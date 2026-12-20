package app.puzzles.games.stars.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.puzzles.design.LocalPuzzleColors

private val Regions = listOf("AABB", "ABBB", "CCDD", "CDDD")
private val Stars = setOf(1, 7, 8, 14)

/** A solved 4×4 board with one star per row, column and region: stars are glyphs, so colour is not the only cue. */
@Composable
internal fun StarsHowToDiagram() {
    val description = stringResource(R.string.stars_help_diagram)
    val colors = LocalPuzzleColors.current
    Column(Modifier.semantics { contentDescription = description }.clearAndSetSemantics {}, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        for (r in 0 until 4) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                for (c in 0 until 4) {
                    Box(
                        Modifier.size(40.dp).border(1.dp, colors.boardLineMajor).background(regionTint(colors, Regions[r][c] - 'A')),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (r * 4 + c in Stars) Text("★", style = MaterialTheme.typography.titleLarge, color = colors.cellGiven)
                    }
                }
            }
        }
    }
}
