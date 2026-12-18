package app.puzzles.ui

import androidx.compose.runtime.Composable

/** What every game screen gets from the app around its board; the defaults suit previews and tests. */
class GameChrome(
    val daily: Boolean = false,
    /** The daily is shown and there is a free game to go back to: the Daily entry leads there. */
    val canResume: Boolean = false,
    /** How today's daily stands, whichever board is shown; null while it has not been played. */
    val dailyStatus: DailyStatus? = null,
    /** A board is being generated: the one shown cannot be played. */
    val busy: Boolean = false,
    /** Time played, read again as it passes; null shows no timer. */
    val elapsed: (() -> Long)? = null,
    /** What the results sheet shows when the game ends. */
    val facts: ResultFacts = ResultFacts(),
    /** The How to play sheet has been shown once; false opens it by itself. */
    val helpSeen: Boolean = true,
    val onHelpSeen: () -> Unit = {},
    val onBack: () -> Unit = {},
    val onDaily: () -> Unit = {},
    val onSettings: () -> Unit = {},
    val onStats: () -> Unit = {},
    /** Shown in the menu. */
    val stats: @Composable () -> Unit = {},
    val snackbars: @Composable () -> Unit = {},
)

/** Today's daily as far as it has got; [elapsedMs] is null where the game keeps no time. */
class DailyStatus(val done: Boolean, val elapsedMs: Long? = null)

/** One thing New game can start, such as a difficulty. A blank label means the game has only one. */
class NewGameOption(val label: String, val start: () -> Unit)
