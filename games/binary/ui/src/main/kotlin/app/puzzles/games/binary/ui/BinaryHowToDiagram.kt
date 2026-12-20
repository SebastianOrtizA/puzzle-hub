package app.puzzles.games.binary.ui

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

private val Solved = listOf("0110", "1001", "0011", "1100")

/** A solved 4×4 board: digits are text, so colour is not the only cue. */
@Composable
internal fun BinaryHowToDiagram() {
    val description = stringResource(R.string.binary_help_diagram)
    val colors = MaterialTheme.colorScheme
    Column(Modifier.semantics { contentDescription = description }.clearAndSetSemantics {}, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        for (line in Solved) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                for (ch in line) {
                    Box(
                        Modifier.size(40.dp).border(1.dp, colors.outline).background(colors.surfaceContainerHigh),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(ch.toString(), style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                    }
                }
            }
        }
    }
}
