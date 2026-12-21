package app.puzzles.games.codebreaker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp


private val Code = listOf(0, 1, 2, 3)
private val Tries = listOf(listOf(0, 4, 5, 1), listOf(0, 1, 2, 3))

/** Two guesses at a four-peg code: the first scores one right place and one wrong place, the second cracks it. */
@Composable
internal fun CodeBreakerHowToDiagram() {
    val description = stringResource(R.string.codebreaker_help_diagram)
    Column(Modifier.semantics { contentDescription = description }.clearAndSetSemantics {}, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (guess in Tries) {
            val score = app.puzzles.games.codebreaker.CodeBreakerEngine.feedback(Code, guess, 6)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { for (id in guess) Peg(id, PEG_SIZE) }
                Spacer(Modifier.width(8.dp))
                Pins(score, guess.size)
            }
        }
    }
}
