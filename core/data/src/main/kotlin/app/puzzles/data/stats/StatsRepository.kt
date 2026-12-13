package app.puzzles.data.stats

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class StatsRepository(private val dao: GameResultDao) {
    suspend fun record(result: GameResult) = dao.insert(result)

    fun summary(gameId: String, difficulty: String): Flow<StatsSummary> =
        dao.observeSummary(gameId, difficulty).map { StatsSummary(it.played, it.won ?: 0, it.bestMs, it.averageMs?.toLong()) }

    fun streaks(gameId: String, today: () -> Long): Flow<Streaks> =
        dao.observeDailyWinDays(gameId).map { computeStreaks(it, today()) }
}
