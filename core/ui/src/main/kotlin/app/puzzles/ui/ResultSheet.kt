package app.puzzles.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.puzzles.core.ui.R

/** What the results sheet shows about the game that has just ended. Null fields are left out. */
data class ResultFacts(
    val timeMs: Long? = null,
    val score: Long? = null,
    val bestMs: Long? = null,
    val bestScore: Long? = null,
    /** Days in a row with a daily won; only for the daily. */
    val streak: Int? = null,
)

/** What the results sheet offers. [onUndo] is only given where the end can be taken back (a Mines loss). */
internal class ResultActions(val onNext: () -> Unit, val onBack: () -> Unit, val onUndo: (() -> Unit)?)

@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun ResultSheet(won: Boolean, facts: ResultFacts, actions: ResultActions, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        ResultContent(won, facts, actions, onDone = onDismiss)
    }
}

@Composable
internal fun ResultContent(won: Boolean, facts: ResultFacts, actions: ResultActions, onDone: () -> Unit) {
    fun choose(choice: () -> Unit) {
        onDone()
        choice()
    }
    val title = stringResource(if (won) R.string.result_solved else R.string.result_game_over)
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            title,
            Modifier.semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
            },
            style = MaterialTheme.typography.headlineSmall,
        )
        val newBest = won && facts.score == null && facts.timeMs != null && facts.timeMs == facts.bestMs ||
            facts.score != null && facts.score == facts.bestScore
        if (newBest) Text(stringResource(R.string.result_new_best), color = MaterialTheme.colorScheme.primary)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            facts.score?.let { Fact(stringResource(R.string.result_score), it.toString()) }
            facts.timeMs?.let { Fact(stringResource(R.string.result_time), formatDuration(it)) }
            val best = facts.bestScore?.toString() ?: facts.bestMs?.let { formatDuration(it) }
            best?.let { Fact(stringResource(R.string.result_best), it) }
            facts.streak?.let { Fact(stringResource(R.string.result_streak), it.toString()) }
        }
        actions.onUndo?.let { undo ->
            Button(onClick = { choose(undo) }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.game_undo)) }
        }
        if (actions.onUndo == null) {
            Button(onClick = { choose(actions.onNext) }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.result_next)) }
        } else {
            OutlinedButton(onClick = { choose(actions.onNext) }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.result_next)) }
        }
        OutlinedButton(onClick = { choose(actions.onBack) }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.result_back)) }
    }
}

@Composable
private fun Fact(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"))
    }
}
