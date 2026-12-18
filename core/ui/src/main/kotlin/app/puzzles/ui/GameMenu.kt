package app.puzzles.ui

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
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.puzzles.core.designsystem.R as DesignR
import app.puzzles.core.ui.R

@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun GameMenuSheet(chrome: GameChrome, newGame: List<NewGameOption>, onHowTo: (() -> Unit)?, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        GameMenu(chrome, newGame, onHowTo, onDone = onDismiss)
    }
}

/** What the menu holds; [onDone] runs before a choice, to close the sheet. */
@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun GameMenu(chrome: GameChrome, newGame: List<NewGameOption>, onHowTo: (() -> Unit)?, onDone: () -> Unit) {
    fun choose(choice: () -> Unit) {
        onDone()
        choice()
    }
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val single = newGame.singleOrNull()
        if (single != null) {
            Button(onClick = { choose(single.start) }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.game_new)) }
        } else {
            Text(stringResource(R.string.game_new), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (option in newGame) OutlinedButton(onClick = { choose(option.start) }) { Text(option.label) }
            }
        }
        FilledTonalButton(onClick = { choose(chrome.onDaily) }, Modifier.fillMaxWidth()) {
            Text(stringResource(if (chrome.canResume) R.string.game_my_game else R.string.game_daily))
        }
        chrome.stats()
        if (onHowTo != null) {
            TextButton(onClick = { choose(onHowTo) }) {
                Icon(painterResource(DesignR.drawable.ic_help), contentDescription = null, Modifier.padding(end = 8.dp))
                Text(stringResource(R.string.game_how_to_play))
            }
        }
        TextButton(onClick = { choose(chrome.onSettings) }) {
            Icon(painterResource(DesignR.drawable.ic_settings), contentDescription = null, Modifier.padding(end = 8.dp))
            Text(stringResource(R.string.game_settings))
        }
    }
}
