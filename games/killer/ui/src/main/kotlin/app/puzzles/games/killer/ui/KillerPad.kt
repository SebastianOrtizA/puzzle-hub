package app.puzzles.games.killer.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import app.puzzles.core.designsystem.R as DesignR

private const val PER_ROW = 5
private const val DIGITS = 9
private const val DONE_ALPHA = 0.5f
private const val BADGE_ALPHA = 0.85f
private val BADGE_TEXT = 12.dp
private val BADGE_ROOM = 10.dp

/**
 * 2 x 5 pad: digits 1..9, then erase (reported as 0). Each digit shows how many are still to place
 * ([left], indexed by digit). A long press locks a digit ([locked], 0 = erase), then tapping cells places it.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun KillerPad(
    enabled: Boolean,
    left: IntArray,
    locked: Int?,
    onDigit: (Int) -> Unit,
    onLock: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val erase = stringResource(R.string.killer_erase)
    val lockLabel = stringResource(R.string.killer_lock_digit)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (row in ((1..DIGITS) + 0).chunked(PER_ROW)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (digit in row) {
                    val isLocked = locked == digit
                    val remaining = if (digit == 0) 0 else left[digit]
                    val description = when {
                        digit == 0 -> erase
                        isLocked -> stringResource(R.string.killer_a11y_digit_locked, digit, remaining)
                        else -> stringResource(R.string.killer_a11y_digit, digit, remaining)
                    }
                    Surface(
                        color = if (isLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = if (isLocked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp)
                            .alpha(if (!enabled || (digit != 0 && remaining == 0 && !isLocked)) DONE_ALPHA else 1f)
                            .combinedClickable(
                                enabled = enabled,
                                role = Role.Button,
                                onLongClickLabel = lockLabel,
                                onLongClick = { onLock(digit) },
                                onClick = { onDigit(digit) },
                            )
                            .clearAndSetSemantics {
                                contentDescription = description
                                selected = isLocked
                            },
                    ) {
                        Box(Modifier.fillMaxWidth().heightIn(min = 52.dp), contentAlignment = Alignment.Center) {
                            if (digit == 0) {
                                Icon(painterResource(DesignR.drawable.ic_backspace), contentDescription = null)
                            } else {
                                // Room for the badge, so a large digit never runs into the count.
                                Text(digit.toString(), Modifier.padding(end = BADGE_ROOM), style = MaterialTheme.typography.titleLarge)
                                CountBadge(remaining, Modifier.align(Alignment.TopEnd).padding(top = 3.dp, end = 3.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** How many of a digit are still to place. Its size ignores the text scale, so it stays a badge at 200%. */
@Composable
private fun CountBadge(remaining: Int, modifier: Modifier = Modifier) {
    val size = with(LocalDensity.current) { BADGE_TEXT.toSp() }
    Text(
        remaining.toString(),
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface.copy(alpha = BADGE_ALPHA), CircleShape)
            .padding(horizontal = 4.dp),
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = size,
            fontFeatureSettings = "tnum",
            // Crossed out once none are left.
            textDecoration = if (remaining == 0) TextDecoration.LineThrough else null,
        ),
        color = MaterialTheme.colorScheme.onSurface,
    )
}
