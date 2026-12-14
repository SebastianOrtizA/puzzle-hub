package app.puzzles.games.sudoku.ui

import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import app.puzzles.core.designsystem.R as DesignR
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private const val PER_ROW = 5
private const val DIGITS = 9

/** 2 x 5 pad: digits 1..9, then erase (reported as 0). */
@Composable
internal fun SudokuPad(enabled: Boolean, onDigit: (Int) -> Unit, modifier: Modifier = Modifier) {
    val erase = stringResource(R.string.sudoku_erase)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (row in ((1..DIGITS) + 0).chunked(PER_ROW)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (digit in row) {
                    FilledTonalButton(
                        onClick = { onDigit(digit) },
                        enabled = enabled,
                        contentPadding = PaddingValues(0.dp),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            .semantics { if (digit == 0) contentDescription = erase },
                    ) {
                        if (digit == 0) {
                            // The button carries the description.
                            Icon(painterResource(DesignR.drawable.ic_backspace), contentDescription = null)
                        } else {
                            Text(digit.toString(), style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            }
        }
    }
}
