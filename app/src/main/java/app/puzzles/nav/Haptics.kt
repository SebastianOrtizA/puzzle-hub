package app.puzzles.nav

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import app.puzzles.core.engine.game.GameEvent

/** The haptic vocabulary (docs/design.md). Newer Android constants fall back to older ones. */
enum class Haptic { CONFIRM, REJECT, MERGE, FLAG_ON, FLAG_OFF, TICK }

/** At most one haptic per input: a win, a loss or a rejection outranks a merge, a flag and the plain tick. */
fun hapticFor(events: List<GameEvent>): Haptic? = when {
    GameEvent.Won in events -> Haptic.CONFIRM
    GameEvent.Lost in events || events.any { it is GameEvent.Rejected } -> Haptic.REJECT
    events.any { it is GameEvent.Merged } -> Haptic.MERGE
    GameEvent.Flagged(true) in events -> Haptic.FLAG_ON
    GameEvent.Flagged(false) in events -> Haptic.FLAG_OFF
    GameEvent.Moved in events -> Haptic.TICK
    else -> null
}

private fun Haptic.constant(sdk: Int): Int = when (this) {
    Haptic.CONFIRM -> if (sdk >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS
    Haptic.REJECT -> if (sdk >= Build.VERSION_CODES.R) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS
    Haptic.MERGE -> when {
        sdk >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE
        else -> HapticFeedbackConstants.CONTEXT_CLICK
    }
    Haptic.FLAG_ON -> HapticFeedbackConstants.CONTEXT_CLICK
    Haptic.FLAG_OFF -> if (sdk >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) HapticFeedbackConstants.SEGMENT_TICK else HapticFeedbackConstants.CLOCK_TICK
    Haptic.TICK -> HapticFeedbackConstants.VIRTUAL_KEY
}

fun View.performHaptic(events: List<GameEvent>) {
    val haptic = hapticFor(events) ?: return
    performHapticFeedback(haptic.constant(Build.VERSION.SDK_INT))
}
