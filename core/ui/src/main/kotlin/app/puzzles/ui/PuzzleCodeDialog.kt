package app.puzzles.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import app.puzzles.core.ui.R

/** Shows the code of the puzzle on screen, to share, and takes one to play. */
@Composable
internal fun PuzzleCodeDialog(game: String, code: String?, onPlay: ((String) -> PlayCodeResult)?, onDismiss: () -> Unit) {
    var typed by rememberSaveable { mutableStateOf("") }
    var problem by rememberSaveable { mutableStateOf<PlayCodeResult?>(null) }
    val context = LocalContext.current
    val shareTitle = stringResource(R.string.code_share)
    val shareText = code?.let { stringResource(R.string.code_share_text, game, it) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.game_puzzle_code)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (code != null && shareText != null) {
                    Text(stringResource(R.string.code_this_puzzle), style = MaterialTheme.typography.labelLarge)
                    SelectionContainer { Text(code, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.titleMedium) }
                    OutlinedButton(onClick = { share(context, shareText, shareTitle) }) { Text(shareTitle) }
                }
                if (onPlay != null) {
                    Text(stringResource(R.string.code_enter), style = MaterialTheme.typography.labelLarge)
                    OutlinedTextField(
                        value = typed,
                        onValueChange = {
                            typed = it
                            problem = null
                        },
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.code_hint)) },
                        isError = problem != null,
                        supportingText = problem?.let { { Text(stringResource(it.message())) } },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    )
                }
            }
        },
        confirmButton = {
            if (onPlay != null) {
                TextButton(
                    onClick = {
                        val result = onPlay(typed)
                        if (result == PlayCodeResult.Started) onDismiss() else problem = result
                    },
                    enabled = typed.isNotBlank(),
                ) { Text(stringResource(R.string.code_play)) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.code_close)) } },
    )
}

private fun PlayCodeResult.message() = when (this) {
    PlayCodeResult.OtherGame -> R.string.code_other_game
    PlayCodeResult.Unsupported -> R.string.code_unsupported
    else -> R.string.code_invalid
}

/** The system share sheet; the app needs no permission for it. */
private fun share(context: Context, text: String, chooserTitle: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
