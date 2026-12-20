package app.puzzles.ui

import android.content.Context
import android.content.Intent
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.puzzles.core.ui.R
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** What the results sheet shows about the game that has just ended. Null fields are left out. */
data class ResultFacts(
    val timeMs: Long? = null,
    val score: Long? = null,
    val bestMs: Long? = null,
    val bestScore: Long? = null,
    /** Days in a row with a daily won; only for the daily. */
    val streak: Int? = null,
    /** Set for the daily: the day it is for (days since 1970-01-01). */
    val dailyEpochDay: Long? = null,
    /** With [dailyEpochDay]: it is a past day played from the archive, so no next daily is announced. */
    val archived: Boolean = false,
)

/** What the results sheet offers. [onUndo] is only given where the end can be taken back (a Mines loss). */
internal class ResultActions(val onNext: () -> Unit, val onBack: () -> Unit, val onUndo: (() -> Unit)?)

/** Names the game in the shared text; [level] is blank where there is nothing to name. */
internal class ShareContext(val game: String, val level: String)

@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun ResultSheet(won: Boolean, facts: ResultFacts, share: ShareContext, actions: ResultActions, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        ResultContent(won, facts, share, actions, nextDailyIn = facts.dailyEpochDay?.takeIf { !facts.archived }?.let { untilNextDay() }, onDone = onDismiss)
    }
}

/** Time left in the local day, when the next daily comes up. */
private fun untilNextDay(): Duration {
    val now = LocalDateTime.now()
    return Duration.between(now, now.toLocalDate().plusDays(1).atStartOfDay())
}

private fun dayLabel(epochDay: Long): String =
    LocalDate.ofEpochDay(epochDay).format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))

/** A spoiler-free line to send to a friend: no board, only the game, the day and how it went. */
@Composable
internal fun shareText(won: Boolean, facts: ResultFacts, share: ShareContext): String {
    val header = when {
        facts.dailyEpochDay != null -> stringResource(R.string.share_header_daily, share.game, dayLabel(facts.dailyEpochDay))
        share.level.isNotBlank() -> stringResource(R.string.share_header_level, share.game, share.level)
        else -> stringResource(R.string.share_header, share.game)
    }
    val score = stringResource(R.string.result_score)
    val parts = listOfNotNull(
        facts.score?.let { "$score $it" },
        facts.timeMs?.takeIf { won }?.let { "⏱ ${formatDuration(it)}" },
        facts.streak?.takeIf { won && it > 0 }?.let { "🔥 $it" },
    )
    return if (parts.isEmpty()) header else header + "\n" + parts.joinToString(" · ")
}

@Composable
internal fun ResultContent(
    won: Boolean,
    facts: ResultFacts,
    share: ShareContext,
    actions: ResultActions,
    nextDailyIn: Duration?,
    onDone: () -> Unit,
) {
    fun choose(choice: () -> Unit) {
        onDone()
        choice()
    }
    val context = LocalContext.current
    val text = shareText(won, facts, share)
    val chooser = stringResource(R.string.result_share_chooser)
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
        facts.dailyEpochDay?.let { Text(stringResource(R.string.result_daily_on, dayLabel(it)), style = MaterialTheme.typography.titleMedium) }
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
        nextDailyIn?.let { left ->
            val minutes = left.toMinutes()
            Text(
                if (minutes < 1) stringResource(R.string.result_next_daily_soon) else stringResource(R.string.result_next_daily, minutes / 60, minutes % 60),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        actions.onUndo?.let { undo ->
            Button(onClick = { choose(undo) }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.game_undo)) }
        }
        val next = stringResource(if (facts.dailyEpochDay != null) R.string.result_play_free else R.string.result_next)
        if (actions.onUndo == null) {
            Button(onClick = { choose(actions.onNext) }, Modifier.fillMaxWidth()) { Text(next) }
        } else {
            OutlinedButton(onClick = { choose(actions.onNext) }, Modifier.fillMaxWidth()) { Text(next) }
        }
        if (won || facts.score != null) {
            OutlinedButton(onClick = { shareAsText(context, text, chooser) }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.result_share)) }
        }
        OutlinedButton(onClick = { choose(actions.onBack) }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.result_back)) }
    }
}

/** The system share sheet; the app needs no permission for it. */
private fun shareAsText(context: Context, text: String, chooserTitle: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

@Composable
private fun Fact(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"))
    }
}
