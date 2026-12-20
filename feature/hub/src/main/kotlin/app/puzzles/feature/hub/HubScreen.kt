package app.puzzles.feature.hub

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.puzzles.data.HubEntry
import app.puzzles.design.LocalPuzzleColors
import app.puzzles.ui.formatDuration
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import app.puzzles.core.designsystem.R as DesignR

private val WIDE_AT = 600.dp

@Composable
fun HubRoute(
    showTimer: Boolean,
    onOpenGame: (String) -> Unit,
    onOpenDaily: (String) -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HubViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, viewModel) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_START) viewModel.refresh() }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    HubScreen(state, showTimer, onOpenGame, onOpenDaily, onOpenStats, onOpenSettings, modifier)
}

@Composable
fun HubScreen(
    state: HubUiState,
    showTimer: Boolean,
    onOpenGame: (String) -> Unit,
    onOpenDaily: (String) -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            // A tablet gets two large columns in the middle, not a thin row of phone tiles.
            val wide = maxWidth >= WIDE_AT
        // One scrolling grid, so that large text can push nothing out of reach.
        LazyVerticalGrid(
            columns = if (wide) GridCells.Fixed(2) else GridCells.Adaptive(minSize = 140.dp),
            modifier = Modifier.safeDrawingPadding().widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) { Header(state, onOpenStats, onOpenSettings) }
            val game = state.continueGame
            val entry = state.continueEntry
            if (game != null && entry != null) {
                item(span = { GridItemSpan(maxLineSpan) }) { ContinueCard(game, entry, showTimer, onOpenGame) }
            }
            item(span = { GridItemSpan(maxLineSpan) }) { TodayStrip(state, onOpenDaily) }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(stringResource(R.string.hub_all_games), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            }
            items(state.games, key = { it.id }) { GameTile(it, state.dailies[it.id], onOpenGame, onOpenDaily) }
        }
        }
    }
}

@Composable
private fun Header(state: HubUiState, onOpenStats: () -> Unit, onOpenSettings: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.hub_title), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
            Text(
                state.today.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onOpenStats) {
            Icon(painterResource(DesignR.drawable.ic_bar_chart), stringResource(R.string.hub_stats))
        }
        IconButton(onClick = onOpenSettings) {
            Icon(painterResource(DesignR.drawable.ic_settings), stringResource(R.string.hub_settings))
        }
    }
}

@Composable
private fun ContinueCard(game: HubGame, entry: HubEntry, showTimer: Boolean, onOpenGame: (String) -> Unit) {
    Card(onClick = { onOpenGame(game.id) }, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            entry.thumbnail?.let { BoardThumbnail(it, game.accent(LocalPuzzleColors.current), Modifier.size(88.dp)) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.hub_continue), style = MaterialTheme.typography.labelLarge)
                val name = stringResource(game.nameRes)
                val level = game.difficultyNames[entry.difficulty]?.let { stringResource(it) } ?: entry.difficulty
                Text(if (level.isEmpty()) name else "$name · $level", style = MaterialTheme.typography.titleMedium)
                val daily = if (entry.daily) stringResource(R.string.hub_daily) else null
                val time = if (showTimer && game.timed && entry.elapsedMs > 0) formatDuration(entry.elapsedMs) else null
                val details = listOfNotNull(daily, time).joinToString(" · ")
                if (details.isNotEmpty()) Text(details, style = MaterialTheme.typography.bodyMedium)
            }
            Icon(
                painterResource(DesignR.drawable.ic_play_arrow),
                stringResource(R.string.hub_resume),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun GameTile(game: HubGame, dailyDone: Boolean?, onOpenGame: (String) -> Unit, onOpenDaily: (String) -> Unit) {
    val accent = game.accent(LocalPuzzleColors.current)
    Card(onClick = { onOpenGame(game.id) }, modifier = Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(12.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BoardThumbnail(game.thumbnail, accent, Modifier.fillMaxWidth().aspectRatio(1f))
            Text(stringResource(game.nameRes), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            val status = when (dailyDone) {
                null -> R.string.hub_daily_new
                false -> R.string.hub_daily_started
                true -> R.string.hub_daily_done
            }
            // The words carry the state; the accent only draws the eye to a finished one.
            // One tap starts or resumes the daily; the tile around it opens the game as it was left.
            Surface(
                onClick = { onOpenDaily(game.id) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surface,
            ) {
                Text(
                    stringResource(status),
                    modifier = Modifier.wrapContentHeight(Alignment.CenterVertically).padding(horizontal = 8.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (dailyDone == true) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** One chip per game for today's daily: not played, in progress or done (with its time). All done is a calm message. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TodayStrip(state: HubUiState, onOpenDaily: (String) -> Unit) {
    val allDone = state.games.isNotEmpty() && state.games.all { state.dailies[it.id] == true }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.hub_today), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.games.forEach { game ->
                val time = state.dailyTimes[game.id]?.takeIf { game.timed }
                TodayChip(game, state.dailies[game.id], time) { onOpenDaily(game.id) }
            }
        }
        if (allDone) {
            Text(stringResource(R.string.hub_today_all_done), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun TodayChip(game: HubGame, done: Boolean?, timeMs: Long?, onClick: () -> Unit) {
    val accent = game.accent(LocalPuzzleColors.current)
    val name = stringResource(game.nameRes)
    val status = stringResource(
        when (done) {
            null -> R.string.hub_daily_new
            false -> R.string.hub_daily_started
            true -> R.string.hub_daily_done
        },
    )
    val spoken = stringResource(R.string.hub_today_chip, name, status) + (timeMs?.let { ", ${formatDuration(it)}" } ?: "")
    Surface(
        onClick = onClick,
        modifier = Modifier.heightIn(min = 48.dp).clearAndSetSemantics { contentDescription = spoken },
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (done == true) accent else MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // Shape tells the state apart without colour: empty ring, half-filled ring, filled disc.
            val ring = MaterialTheme.colorScheme.onSurfaceVariant
            Canvas(Modifier.size(16.dp)) {
                val stroke = 2.dp.toPx()
                val inset = stroke / 2
                val box = Size(size.width - stroke, size.height - stroke)
                when (done) {
                    true -> drawCircle(accent)
                    false -> {
                        drawArc(ring, 90f, 180f, useCenter = true, topLeft = Offset(inset, inset), size = box)
                        drawCircle(ring, radius = box.width / 2, style = Stroke(stroke))
                    }
                    null -> drawCircle(ring, radius = box.width / 2, style = Stroke(stroke))
                }
            }
            Text(name, style = MaterialTheme.typography.labelLarge)
            timeMs?.let { Text(formatDuration(it), style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}
