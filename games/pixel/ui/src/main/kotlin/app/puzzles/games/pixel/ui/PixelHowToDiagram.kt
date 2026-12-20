package app.puzzles.games.pixel.ui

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

private val Picture = listOf("##..", ".###", "..#.", "#..#")
private val RowClues = listOf("2", "3", "1", "1 1")
private val ColClues = listOf("1\n1", "2", "2", "1\n1")

/** A solved 4×4 picture with its clues. The filled cells are solid squares, so colour is not the only cue. */
@Composable
internal fun PixelHowToDiagram() {
    val description = stringResource(R.string.pixel_help_diagram)
    val colors = MaterialTheme.colorScheme
    Column(Modifier.semantics { contentDescription = description }.clearAndSetSemantics {}, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Box(Modifier.size(width = 44.dp, height = 40.dp))
            for (clue in ColClues) {
                Box(Modifier.size(width = 36.dp, height = 40.dp), contentAlignment = Alignment.BottomCenter) {
                    Text(clue, style = MaterialTheme.typography.labelLarge, color = colors.onSurface)
                }
            }
        }
        for ((r, line) in Picture.withIndex()) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(width = 44.dp, height = 36.dp), contentAlignment = Alignment.CenterEnd) {
                    Text(RowClues[r], style = MaterialTheme.typography.labelLarge, color = colors.onSurface)
                }
                for (ch in line) {
                    Box(Modifier.size(36.dp).border(1.dp, colors.outline).background(colors.surfaceContainerHigh), contentAlignment = Alignment.Center) {
                        if (ch == '#') Box(Modifier.size(28.dp).background(colors.primary))
                    }
                }
            }
        }
    }
}
