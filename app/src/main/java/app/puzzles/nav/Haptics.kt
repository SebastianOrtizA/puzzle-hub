package app.puzzles.nav

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import app.puzzles.core.engine.game.GameEvent

/** At most one haptic per input (docs/design.md): a win, a loss or a rejection outranks the plain tap. */
fun View.performHaptic(events: List<GameEvent>) {
    val modern = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
    val constant = when {
        GameEvent.Won in events -> if (modern) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS
        GameEvent.Lost in events || events.any { it is GameEvent.Rejected } -> if (modern) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS
        GameEvent.Moved in events -> HapticFeedbackConstants.VIRTUAL_KEY
        else -> return
    }
    performHapticFeedback(constant)
}
