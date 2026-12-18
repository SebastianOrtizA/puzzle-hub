package app.puzzles.data.stats

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One finished game (won or abandoned). [epochDay] is the local date it ended on; it is what streaks use.
 * Column names are part of the database schema: changing them needs a Room migration.
 * [score] is set only by games that keep one.
 */
@Entity(tableName = "game_result", indices = [Index("gameId", "difficulty"), Index("gameId", "daily", "epochDay")])
data class GameResult(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val gameId: String,
    val difficulty: String,
    val daily: Boolean,
    val won: Boolean,
    val durationMs: Long,
    val epochDay: Long,
    val score: Long? = null,
)

/** Aggregates for one game and difficulty. [bestMs] and [averageMs] are over wins only; null if no wins. */
data class StatsSummary(val played: Int, val won: Int, val bestMs: Long?, val averageMs: Long?, val bestScore: Long? = null)
data class DifficultySummary(val difficulty: String, val summary: StatsSummary)
