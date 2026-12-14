package app.puzzles.feature.hub

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.puzzles.data.stats.StatsSummary
import app.puzzles.data.stats.Streaks
import java.util.Locale

/** One-line stats for a game: played, won, best score (or time if the game keeps none), daily streak. Nothing is shown until a game has been played. */
@Composable
fun GameStatsLine(summary: StatsSummary?, streaks: Streaks?, modifier: Modifier = Modifier) {
    if (summary == null || summary.played == 0) return
    val score = summary.bestScore
    if (score != null) {
        Text(
            stringResource(R.string.stats_score_line, summary.played, summary.won, score, streaks?.current ?: 0),
            style = MaterialTheme.typography.bodyMedium,
            modifier = modifier,
        )
        return
    }
    val best = summary.bestMs?.let { formatDuration(it) } ?: stringResource(R.string.stats_none)
    Text(
        stringResource(R.string.stats_line, summary.played, summary.won, best, streaks?.current ?: 0),
        style = MaterialTheme.typography.bodyMedium,
        modifier = modifier,
    )
}

internal fun formatDuration(ms: Long): String {
    val total = ms / 1000
    return String.format(Locale.getDefault(), "%d:%02d", total / 60, total % 60)
}
