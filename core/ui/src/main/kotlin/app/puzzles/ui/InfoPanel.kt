package app.puzzles.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.puzzles.core.designsystem.R as DesignR
import app.puzzles.core.ui.R
import kotlinx.coroutines.delay

private const val MIN_PACE_PROGRESS = 0.1f
private const val PACE_TICK_MS = 1_000L
private val TIP_ICON = 20.dp
private val PROGRESS_HEIGHT = 6.dp

/**
 * The middle of a game screen: [board] and [controls] sit at the bottom of the [viewportHeight], within thumb reach, and
 * whatever height is left above them is filled by the [message] (right above the board), the [records] (hanging from the top,
 * under the status chips) and the [tip] (centred in the space between the two). A section that does not fit is left out (the
 * message then goes under the board instead), so on a short screen or with large text the layout is the plain column it always
 * was, taller than the viewport and scrolled by the caller.
 */
@Composable
internal fun BoardWithBand(
    viewportHeight: Dp,
    spacing: Dp,
    message: @Composable ColumnScope.() -> Unit,
    records: @Composable () -> Unit,
    tip: @Composable () -> Unit,
    controls: @Composable ColumnScope.() -> Unit,
    board: @Composable ColumnScope.() -> Unit,
) {
    Layout(
        content = {
            Column(content = board)
            Column(content = controls)
            Column(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, content = message)
            Box { records() }
            Box { tip() }
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val loose = Constraints(minWidth = width, maxWidth = width)
        val gap = spacing.roundToPx()
        val viewport = viewportHeight.roundToPx()
        val (board, controls, message, records, tip) = measurables.map { it.measure(loose) }
        // What is below the board always counts. Above it, a section is placed only while its height still fits in the viewport.
        var used = board.height + if (controls.height > 0) gap + controls.height else 0
        var messageAbove = false
        if (message.height > 0) {
            if (viewport - used >= gap + message.height) messageAbove = true else used += gap + message.height
        }
        if (messageAbove) used += gap + message.height
        // The records hang from the top, under the status chips; the tip floats in the space between them and the board.
        var free = viewport - used
        val showRecords = records.height > 0 && free >= gap + records.height
        if (showRecords) free -= gap + records.height
        val showTip = tip.height > 0 && free >= gap + tip.height
        val total = maxOf(viewport, used)
        layout(width, total) {
            var y = total - used
            fun put(p: Placeable) {
                p.placeRelative(0, y)
                y += p.height + gap
            }
            val bandStart = if (showRecords) records.height + gap else 0
            if (showRecords) records.placeRelative(0, 0)
            if (showTip) tip.placeRelative(0, bandStart + (y - bandStart - tip.height) / 2)
            if (messageAbove) put(message)
            put(board)
            if (controls.height > 0) put(controls)
            if (message.height > 0 && !messageAbove) put(message)
        }
    }
}

/** The tip for a puzzle: the same one every time that puzzle is shown (so screenshots are stable), another one for the next puzzle. */
internal fun pickTip(tips: List<String>, seed: Int): String? = tips.getOrNull(Math.floorMod(seed, tips.size.coerceAtLeast(1)))

@Composable
internal fun TipCard(text: String) {
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.medium).padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            painterResource(DesignR.drawable.ic_lightbulb),
            contentDescription = null,
            Modifier.padding(top = 2.dp).size(TIP_ICON),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column {
            Text(stringResource(R.string.game_tip_label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/**
 * A progress bar for the game and, for a timed game, the best time on this level and the daily streak.
 * Draws nothing when it has nothing to say.
 */
@Composable
internal fun RecordsPanel(progress: Float?, chrome: GameChrome) {
    val facts = chrome.facts
    // Timed and not in zen mode: only then are records about time meaningful.
    val best = facts.bestMs?.takeIf { facts.timeMs != null }
    val streak = facts.streak?.takeIf { it > 0 }
    if (progress == null && best == null && streak == null) return
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (progress != null) {
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                Modifier.fillMaxWidth().height(PROGRESS_HEIGHT),
                color = chrome.accent.takeIf { it != Color.Unspecified } ?: MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
        }
        val parts = listOfNotNull(
            best?.let { "${stringResource(R.string.result_best)} ${formatDuration(it)}" },
            streak?.let { "${stringResource(R.string.result_streak)} $it" },
        )
        val pace = best != null && progress != null && onPace(progress, best, chrome.elapsed)
        if (parts.isNotEmpty() || pace) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                if (parts.isNotEmpty()) {
                    Text(
                        parts.joinToString(" · "),
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (pace) Text(stringResource(R.string.game_pace_ahead), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

/** True while the time so far, spread over the progress made, would finish faster than [bestMs]. Reads the clock once a second. */
@Composable
private fun onPace(progress: Float, bestMs: Long, elapsed: (() -> Long)?): Boolean {
    if (elapsed == null) return false
    var ms by remember { mutableLongStateOf(elapsed()) }
    LaunchedEffect(elapsed) {
        while (true) {
            ms = elapsed()
            delay(PACE_TICK_MS)
        }
    }
    return progress >= MIN_PACE_PROGRESS && ms / progress < bestMs
}
