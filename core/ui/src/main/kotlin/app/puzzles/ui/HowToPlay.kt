package app.puzzles.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.puzzles.core.ui.R

/** A game's rules for the How to play sheet: a few short [steps], and an optional picture above them. */
class HowToPlay(val steps: List<String>, val diagram: (@Composable () -> Unit)? = null)

@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun HowToPlaySheet(title: String, howTo: HowToPlay, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        HowToPlayContent(title, howTo, onDone = onDismiss)
    }
}

@Composable
internal fun HowToPlayContent(title: String, howTo: HowToPlay, onDone: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            stringResource(R.string.help_title, title),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineSmall,
        )
        howTo.diagram?.let { diagram ->
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { diagram() }
        }
        howTo.steps.forEachIndexed { index, step ->
            Row(Modifier.semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier.size(28.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text((index + 1).toString(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
                Text(step, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            }
        }
        Button(onClick = onDone, Modifier.fillMaxWidth()) { Text(stringResource(R.string.help_got_it)) }
    }
}
