package app.puzzles.games.switches.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.puzzles.core.designsystem.R as DesignR

private val Plus = setOf(1, 3, 4, 5, 7)

/** A 3×3 board before and after a tap on the middle switch. Lit switches are filled and carry a dot, so colour is not the only cue. */
@Composable
internal fun SwitchesHowToDiagram() {
    val description = stringResource(R.string.switches_help_diagram)
    Row(
        Modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Grid(lit = emptySet(), tapped = 4)
        Icon(painterResource(DesignR.drawable.ic_play_arrow), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Grid(lit = Plus, tapped = null)
    }
}

@Composable
private fun Grid(lit: Set<Int>, tapped: Int?) {
    Column(Modifier.clearAndSetSemantics {}, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (row in 0 until 3) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (col in 0 until 3) {
                    val index = row * 3 + col
                    val on = index in lit
                    val colors = MaterialTheme.colorScheme
                    val ring = if (index == tapped) BorderStroke(3.dp, colors.primary) else BorderStroke(1.dp, colors.outline)
                    Box(
                        Modifier.size(40.dp)
                            .background(if (on) colors.primary else colors.surfaceContainerHigh, RoundedCornerShape(8.dp))
                            .border(ring, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (on) Box(Modifier.padding(2.dp).size(10.dp).background(colors.onPrimary, CircleShape))
                    }
                }
            }
        }
    }
}
