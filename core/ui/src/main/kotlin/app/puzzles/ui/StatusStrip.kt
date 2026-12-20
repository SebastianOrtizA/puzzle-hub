package app.puzzles.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.puzzles.core.ui.R

/** One figure of the status strip, such as "Score 120". */
class StatusChip(val label: String, val value: String)

/** The figures a game shows above its board. Values use tabular figures so they do not jitter as they change. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatusStrip(chips: List<StatusChip>, modifier: Modifier = Modifier) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (chip in chips) {
            Column(
                Modifier
                    .background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.medium)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .semantics(mergeDescendants = true) { contentDescription = "${chip.label} ${chip.value}" },
            ) {
                Text(chip.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(chip.value, style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"))
            }
        }
    }
}

@Composable
fun minesChip(left: Int) = StatusChip(stringResource(R.string.status_mines), left.toString())

@Composable
fun movesChip(moves: Int) = StatusChip(stringResource(R.string.status_moves), moves.toString())

@Composable
fun parChip(par: Int) = StatusChip(stringResource(R.string.status_par), par.toString())

@Composable
fun filledChip(filled: Int, total: Int) = StatusChip(stringResource(R.string.status_filled), "$filled/$total")

@Composable
fun scoreChip(score: Long) = StatusChip(stringResource(R.string.result_score), score.toString())

@Composable
fun bestChip(best: Long) = StatusChip(stringResource(R.string.result_best), best.toString())

@Composable
fun conflictsChip(count: Int) = StatusChip(stringResource(R.string.status_conflicts), count.toString())
