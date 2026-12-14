package app.puzzles.data.stats

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class StatsRepository(private val dao: GameResultDao) {
    suspend fun record(result: GameResult) = dao.insert(result)

    suspend fun hasDailyWin(gameId: String, epochDay: Long): Boolean = dao.dailyWinsOn(gameId, epochDay) > 0

    fun summary(gameId: String, difficulty: String): Flow<StatsSummary> =
        dao.observeSummary(gameId, difficulty).map { StatsSummary(it.played, it.won ?: 0, it.bestMs, it.averageMs?.toLong(), it.bestScore) }

    fun streaks(gameId: String, today: () -> Long): Flow<Streaks> =
        dao.observeDailyWinDays(gameId).map { computeStreaks(it, today()) }
}
