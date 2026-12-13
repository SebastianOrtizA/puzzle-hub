package app.puzzles.data.stats

import kotlin.test.Test
import kotlin.test.assertEquals

class StreaksTest {
    @Test fun noWins() = assertEquals(Streaks(0, 0), computeStreaks(emptyList(), 100))

    @Test fun wonTodayCountsBackwards() = assertEquals(Streaks(3, 3), computeStreaks(listOf(98, 99, 100), 100))

    @Test fun streakSurvivesUntilTodayIsPlayed() = assertEquals(Streaks(2, 2), computeStreaks(listOf(98, 99), 100))

    @Test fun streakBrokenAfterAMissedDay() = assertEquals(Streaks(0, 2), computeStreaks(listOf(97, 98), 100))

    @Test fun bestStreakKeptAfterBreak() = assertEquals(Streaks(2, 4), computeStreaks(listOf(10, 11, 12, 13, 99, 100), 100))

    @Test fun duplicatesAndOrderDoNotMatter() = assertEquals(Streaks(2, 2), computeStreaks(listOf(100, 99, 100, 99), 100))
}
