package app.puzzles.feature.stats

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.puzzles.data.stats.DifficultySummary
import app.puzzles.feature.hub.HubGame
import app.puzzles.ui.formatDuration
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import app.puzzles.core.designsystem.R as DesignR

@Composable
fun StatsRoute(onBack: () -> Unit, modifier: Modifier = Modifier, initialGame: String? = null, viewModel: StatsViewModel = hiltViewModel()) {
    // Only the first time: choosing another game afterwards must stick.
    var applied by rememberSaveable { mutableStateOf(false) }
    if (!applied) {
        initialGame?.let(viewModel::select)
        applied = true
    }
    val selected by viewModel.selected.collectAsStateWithLifecycle()
    val data by viewModel.data.collectAsStateWithLifecycle()
    StatsScreen(viewModel.games, selected, data, LocalDate.now(), viewModel::select, onBack, modifier)
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
fun StatsScreen(
    games: List<HubGame>,
    selected: String,
    data: GameStats?,
    today: LocalDate,
    onSelect: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(
            Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconButton(onClick = onBack) { Icon(painterResource(DesignR.drawable.ic_arrow_back), stringResource(R.string.stats_back)) }
            Text(stringResource(R.string.stats_title), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (game in games) {
                    FilterChip(selected = game.id == selected, onClick = { onSelect(game.id) }, label = { Text(stringResource(game.nameRes)) })
                }
            }
            val game = games.firstOrNull { it.id == selected }
            if (game != null && data != null) {
                Streaks(data)
                DailyCalendar(data.dailyWins, today)
                Levels(game, data)
            }
        }
    }
}

/** Plain numbers: a streak that ended is not something to be told off about. */
@Composable
private fun Streaks(data: GameStats) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Figure(stringResource(R.string.stats_streak_current), data.streaks.current.toString(), Modifier.weight(1f))
        Figure(stringResource(R.string.stats_streak_best), data.streaks.best.toString(), Modifier.weight(1f))
    }
}

@Composable
private fun Figure(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.padding(12.dp).fillMaxWidth().semantics(mergeDescendants = true) {}) {
            Text(value, style = MaterialTheme.typography.headlineMedium)
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun DailyCalendar(wins: Set<Long>, today: LocalDate) {
    var shown by rememberSaveable { mutableStateOf(YearMonth.from(today).toString()) }
    val month = YearMonth.parse(shown)
    val locale = LocalConfiguration.current.locales[0]
    val firstDay = WeekFields.of(locale).firstDayOfWeek
    Text(stringResource(R.string.stats_daily_title), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { shown = month.minusMonths(1).toString() }) {
            Icon(painterResource(DesignR.drawable.ic_chevron_left), stringResource(R.string.stats_prev_month))
        }
        Text(
            month.atDay(1).format(DateTimeFormatter.ofPattern("LLLL yyyy", locale)),
            Modifier.weight(1f),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium,
        )
        IconButton(onClick = { shown = month.plusMonths(1).toString() }, enabled = month < YearMonth.from(today)) {
            Icon(painterResource(DesignR.drawable.ic_chevron_right), stringResource(R.string.stats_next_month))
        }
    }
    Row(Modifier.fillMaxWidth()) {
        for (i in 0 until WEEK) {
            Text(
                firstDay.plus(i.toLong()).getDisplayName(TextStyle.NARROW, locale),
                Modifier.weight(1f).clearAndSetSemantics {},
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    for (week in monthGrid(month, firstDay)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (day in week) {
                DayCell(day?.let { month.atDay(it) }, wins, today, Modifier.weight(1f))
            }
        }
    }
}

/** A won day is a filled disc with bold text; today is ringed. Neither is told by colour alone. */
@Composable
private fun DayCell(date: LocalDate?, wins: Set<Long>, today: LocalDate, modifier: Modifier) {
    if (date == null) {
        Box(modifier.aspectRatio(1f))
        return
    }
    val won = date.toEpochDay() in wins
    val label = date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG))
    val description = if (won) stringResource(R.string.stats_day_won, label) else label
    val scheme = MaterialTheme.colorScheme
    var cell = modifier.aspectRatio(1f).semantics { contentDescription = description }
    if (won) cell = cell.background(scheme.primary, CircleShape)
    if (date == today) cell = cell.border(BorderStroke(2.dp, scheme.onSurface), CircleShape)
    Box(cell, contentAlignment = Alignment.Center) {
        Text(
            date.dayOfMonth.toString(),
            Modifier.clearAndSetSemantics {},
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (won) FontWeight.Bold else FontWeight.Normal,
            color = if (won) scheme.onPrimary else scheme.onSurface,
        )
    }
}

@Composable
private fun Levels(game: HubGame, data: GameStats) {
    Text(stringResource(R.string.stats_by_level), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
    if (data.levels.isEmpty()) {
        Text(stringResource(R.string.stats_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    for (level in data.levels) LevelCard(game, level)
}

@Composable
private fun LevelCard(game: HubGame, level: DifficultySummary) {
    val s = level.summary
    val name = game.difficultyNames[level.difficulty]?.let { stringResource(it) } ?: level.difficulty
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp).semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (name.isNotEmpty()) Text(name, style = MaterialTheme.typography.titleSmall)
            Text(stringResource(R.string.stats_played_won, s.played, s.won))
            s.bestMs?.let { Text(stringResource(R.string.stats_best_time, formatDuration(it))) }
            s.averageMs?.let { Text(stringResource(R.string.stats_average_time, formatDuration(it))) }
            s.bestScore?.let { Text(stringResource(R.string.stats_best_score, it)) }
        }
    }
}

private const val WEEK = 7
