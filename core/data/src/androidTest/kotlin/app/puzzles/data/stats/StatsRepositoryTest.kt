package app.puzzles.data.stats

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class StatsRepositoryTest {
    private lateinit var db: StatsDatabase
    private lateinit var repo: StatsRepository

    @Before fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, StatsDatabase::class.java).build()
        repo = StatsRepository(db.results())
    }

    @After fun tearDown() = db.close()

    private fun result(won: Boolean, ms: Long, day: Long = 100, daily: Boolean = false, difficulty: String = "easy", game: String = "switches") =
        GameResult(gameId = game, difficulty = difficulty, daily = daily, won = won, durationMs = ms, epochDay = day)

    @Test fun emptySummary() = runBlocking {
        assertEquals(StatsSummary(0, 0, null, null), repo.summary("switches", "easy").first())
    }

    @Test fun summaryCountsPlayedWonBestAndAverageOverWinsOnly() = runBlocking {
        repo.record(result(won = true, ms = 30_000))
        repo.record(result(won = true, ms = 10_000))
        repo.record(result(won = false, ms = 5_000))
        repo.record(result(won = true, ms = 1_000, difficulty = "hard"))
        repo.record(result(won = true, ms = 1_000, game = "mines"))
        assertEquals(StatsSummary(3, 2, 10_000, 20_000), repo.summary("switches", "easy").first())
    }

    @Test fun streaksUseOnlyDailyWinsOfThatGame() = runBlocking {
        for (day in 98L..99L) repo.record(result(won = true, ms = 1, day = day, daily = true))
        repo.record(result(won = true, ms = 1, day = 100, daily = false))
        repo.record(result(won = false, ms = 1, day = 100, daily = true))
        repo.record(result(won = true, ms = 1, day = 100, daily = true, game = "mines"))
        assertEquals(Streaks(2, 2), repo.streaks("switches") { 100 }.first())
    }

    @Test fun hasDailyWinOnlyForThatDayGameAndWins() = runBlocking {
        repo.record(result(won = false, ms = 1, day = 100, daily = true))
        repo.record(result(won = true, ms = 1, day = 100, daily = false))
        assertEquals(false, repo.hasDailyWin("switches", 100))
        repo.record(result(won = true, ms = 1, day = 100, daily = true))
        assertEquals(true, repo.hasDailyWin("switches", 100))
        assertEquals(false, repo.hasDailyWin("switches", 101))
        assertEquals(false, repo.hasDailyWin("mines", 100))
    }
}
