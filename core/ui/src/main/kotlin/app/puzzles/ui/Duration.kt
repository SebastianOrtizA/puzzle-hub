package app.puzzles.ui

import java.util.Locale

/** Minutes and seconds, such as 12:04. */
fun formatDuration(ms: Long): String {
    val total = ms / 1000
    return String.format(Locale.getDefault(), "%d:%02d", total / 60, total % 60)
}
