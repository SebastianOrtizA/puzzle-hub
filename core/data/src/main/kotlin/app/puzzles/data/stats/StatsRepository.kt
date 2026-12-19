package app.puzzles.data.stats

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class StatsRepository(private val dao: GameResultDao) {
    suspend fun record(result: GameResult) = dao.insert(result)

    suspend fun allResults(): List<GameResult> = dao.all()

    suspend fun insertAll(results: List<GameResult>) = dao.insertAll(results)

    suspend fun hasDailyWin(gameId: String, epochDay: Long): Boolean = dao.dailyWinsOn(gameId, epochDay) > 0

    fun summary(gameId: String, difficulty: String): Flow<StatsSummary> =
        dao.observeSummary(gameId, difficulty).map { StatsSummary(it.played, it.won ?: 0, it.bestMs, it.averageMs?.toLong(), it.bestScore) }

    /** Every difficulty of [gameId] that has been played, with its totals. */
    fun byDifficulty(gameId: String): Flow<List<DifficultySummary>> = dao.observeByDifficulty(gameId).map { rows ->
        rows.map { DifficultySummary(it.difficulty, StatsSummary(it.played, it.won ?: 0, it.bestMs, it.averageMs?.toLong(), it.bestScore)) }
    }

    /** The local days (epoch days) on which the daily of [gameId] was won, oldest first. */
    fun dailyWinDays(gameId: String): Flow<List<Long>> = dao.observeDailyWinDays(gameId)

    fun streaks(gameId: String, today: () -> Long): Flow<Streaks> =
        dao.observeDailyWinDays(gameId).map { computeStreaks(it, today()) }
}
