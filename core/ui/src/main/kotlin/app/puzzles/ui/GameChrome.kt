package app.puzzles.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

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
    /** The past days on offer, read when the list opens; null where the game has no archive. */
    val archive: (() -> List<ArchiveDay>)? = null,
    val onArchive: (epochDay: Long) -> Unit = {},
    /** The day of the past daily being played (days since 1970-01-01), or null. */
    val archiveDay: Long? = null,
    /** The code of the puzzle on screen, to tell someone; null where it has none. */
    val puzzleCode: (() -> String?)? = null,
    /** Starts the puzzle of a code typed in; null where the game takes no codes. */
    val onPlayCode: ((String) -> PlayCodeResult)? = null,
    /** Show a technique tip above the board where there is room (Settings > Show tips). */
    val showTips: Boolean = true,
    val onSettings: () -> Unit = {},
    val onStats: () -> Unit = {},
    /** Shown in the menu. */
    val stats: @Composable () -> Unit = {},
    val snackbars: @Composable () -> Unit = {},
    /** The colour of the thin bar under the top bar; unspecified uses the theme's primary. */
    val accent: Color = Color.Unspecified,
)

/** Today's daily as far as it has got; [elapsedMs] is null where the game keeps no time. */
class DailyStatus(val done: Boolean, val elapsedMs: Long? = null)

/** A past day in the archive; a null [status] means it was not played. */
class ArchiveDay(val epochDay: Long, val status: DailyStatus?)

/** One thing New game can start, such as a difficulty. A blank label means the game has only one. */
class NewGameOption(val label: String, val start: () -> Unit)

/** What happened to a puzzle code the player typed. */
enum class PlayCodeResult { Started, Invalid, OtherGame, Unsupported }
