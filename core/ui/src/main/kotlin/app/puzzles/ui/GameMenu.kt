package app.puzzles.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.puzzles.core.designsystem.R as DesignR
import app.puzzles.core.ui.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun GameMenuSheet(
    chrome: GameChrome,
    newGame: List<NewGameOption>,
    level: String,
    onHowTo: (() -> Unit)?,
    onArchive: (() -> Unit)?,
    onCode: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        GameMenu(chrome, newGame, level, onHowTo, onDone = onDismiss, onArchive = onArchive, onCode = onCode)
    }
}

/** What the menu holds; [onDone] runs before a choice, to close the sheet. [level] marks the option now being played. */
@Composable
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
internal fun GameMenu(
    chrome: GameChrome,
    newGame: List<NewGameOption>,
    level: String,
    onHowTo: (() -> Unit)?,
    onDone: () -> Unit,
    onArchive: (() -> Unit)? = null,
    onCode: (() -> Unit)? = null,
) {
    fun choose(choice: () -> Unit) {
        onDone()
        choice()
    }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val single = newGame.singleOrNull()
            if (single != null) {
                Button(onClick = { choose(single.start) }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.game_new)) }
            } else {
                Text(stringResource(R.string.game_new), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (option in newGame) {
                        FilterChip(
                            // A daily is its own difficulty: nothing in the list is the one being played then.
                            selected = !chrome.daily && option.label == level,
                            onClick = { choose(option.start) },
                            label = { Text(option.label) },
                        )
                    }
                }
            }
        }
        // The Daily row leads to the daily; while it is shown, the row goes back to the free game.
        val status = chrome.dailyStatus
        val statusText = if (chrome.canResume) null else dailyText(status)
        MenuRow(
            headline = stringResource(if (chrome.canResume) R.string.game_my_game else R.string.game_daily),
            supporting = statusText,
            icon = null,
            onClick = { choose(chrome.onDaily) },
        )
        if (onArchive != null) MenuRow(stringResource(R.string.game_archive), null, null) { choose(onArchive) }
        if (onCode != null) MenuRow(stringResource(R.string.game_puzzle_code), null, null) { choose(onCode) }
        Column(Modifier.padding(horizontal = 16.dp)) { chrome.stats() }
        if (onHowTo != null) MenuRow(stringResource(R.string.game_how_to_play), null, DesignR.drawable.ic_help) { choose(onHowTo) }
        MenuRow(stringResource(R.string.game_stats), null, DesignR.drawable.ic_bar_chart) { choose(chrome.onStats) }
        MenuRow(stringResource(R.string.game_settings), null, DesignR.drawable.ic_settings) { choose(chrome.onSettings) }
    }
}

@Composable
private fun dailyText(status: DailyStatus?): String {
    val state = stringResource(
        when {
            status == null -> R.string.game_daily_not_played
            status.done -> R.string.game_daily_done
            else -> R.string.game_daily_in_progress
        },
    )
    val time = status?.elapsedMs?.takeIf { it > 0 }?.let { formatDuration(it) }
    return if (time == null) state else stringResource(R.string.game_daily_status, state, time)
}

/** The past days, newest first; choosing one opens its daily. */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun ArchiveSheet(days: List<ArchiveDay>, onChoose: (Long) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            Text(
                stringResource(R.string.game_archive),
                Modifier.padding(horizontal = 24.dp, vertical = 8.dp).semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
            )
            for (day in days) {
                MenuRow(archiveDayLabel(day.epochDay), dailyText(day.status), null) {
                    onDismiss()
                    onChoose(day.epochDay)
                }
            }
        }
    }
}

private fun archiveDayLabel(epochDay: Long): String =
    LocalDate.ofEpochDay(epochDay).format(DateTimeFormatter.ofPattern("EEEE d MMM", Locale.getDefault()))

/** One tappable row of the menu. */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun MenuRow(headline: String, supporting: String?, icon: Int?, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(headline) },
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick),
        supportingContent = supporting?.let { { Text(it) } },
        leadingContent = icon?.let { { Icon(painterResource(it), contentDescription = null) } },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    )
}
