package app.puzzles.board

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import app.puzzles.design.LocalPuzzleColors

/** How long the wave takes to cross the board. */
const val SOLVED_WAVE_MS = 600

private const val BAND = 0.5f
private const val PEAK_ALPHA = 0.35f

/** True when the person turned system animations off; every motion of ours then stays still. */
@Composable
fun rememberReducedMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember(resolver) {
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/**
 * A soft band sweeping over the board once, left to right, when [solved] turns true while the board is
 * on screen. A board that opens already solved stays still, and so does everything with reduced motion.
 */
@Composable
fun Modifier.solvedWave(solved: Boolean): Modifier {
    val reduced = rememberReducedMotion()
    val color = LocalPuzzleColors.current.primary
    val progress = remember { Animatable(0f) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(solved, reduced) {
        if (solved && !first && !reduced) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(SOLVED_WAVE_MS, easing = LinearEasing))
        }
        first = false
    }
    return drawWithContent {
        drawContent()
        val p = progress.value
        if (p > 0f && p < 1f) {
            val band = size.width * BAND
            val x = -band + p * (size.width + band)
            drawRect(
                Brush.horizontalGradient(
                    0f to Color.Transparent,
                    0.5f to color.copy(alpha = PEAK_ALPHA),
                    1f to Color.Transparent,
                    startX = x,
                    endX = x + band,
                ),
            )
        }
    }
}
