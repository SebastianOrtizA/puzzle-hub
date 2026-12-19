package app.puzzles.data.stats

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Raw row of the summary query; mapped to [StatsSummary]. */
data class SummaryRow(val played: Int, val won: Int?, val bestMs: Long?, val averageMs: Double?, val bestScore: Long?)

/** One difficulty of a game, for the Statistics screen. */
data class DifficultyRow(
    val difficulty: String,
    val played: Int,
    val won: Int?,
    val bestMs: Long?,
    val averageMs: Double?,
    val bestScore: Long?,
)

@Dao
interface GameResultDao {
    @Insert
    suspend fun insert(result: GameResult)

    @Insert
    suspend fun insertAll(results: List<GameResult>)

    @Query("SELECT * FROM game_result ORDER BY id")
    suspend fun all(): List<GameResult>

    @Query(
        "SELECT COUNT(*) AS played, SUM(won) AS won, MIN(CASE WHEN won THEN durationMs END) AS bestMs, " +
            "AVG(CASE WHEN won THEN durationMs END) AS averageMs, MAX(score) AS bestScore FROM game_result WHERE gameId = :gameId AND difficulty = :difficulty",
    )
    fun observeSummary(gameId: String, difficulty: String): Flow<SummaryRow>

    @Query(
        "SELECT difficulty, COUNT(*) AS played, SUM(won) AS won, MIN(CASE WHEN won THEN durationMs END) AS bestMs, " +
            "AVG(CASE WHEN won THEN durationMs END) AS averageMs, MAX(score) AS bestScore FROM game_result " +
            "WHERE gameId = :gameId GROUP BY difficulty ORDER BY difficulty",
    )
    fun observeByDifficulty(gameId: String): Flow<List<DifficultyRow>>

    @Query("SELECT DISTINCT epochDay FROM game_result WHERE gameId = :gameId AND daily = 1 AND won = 1 ORDER BY epochDay")
    fun observeDailyWinDays(gameId: String): Flow<List<Long>>

    @Query("SELECT COUNT(*) FROM game_result WHERE gameId = :gameId AND daily = 1 AND won = 1 AND epochDay = :epochDay")
    suspend fun dailyWinsOn(gameId: String, epochDay: Long): Int

    @Query("DELETE FROM game_result")
    suspend fun clear()
}
