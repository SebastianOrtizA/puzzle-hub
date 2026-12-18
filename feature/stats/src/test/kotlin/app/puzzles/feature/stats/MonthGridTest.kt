package app.puzzles.feature.stats

import java.time.DayOfWeek
import java.time.YearMonth
import kotlin.test.Test
import kotlin.test.assertEquals

class MonthGridTest {
    @Test fun weeksStartOnTheGivenDayAndPadWithNulls() {
        // 1 February 2026 is a Sunday.
        val grid = monthGrid(YearMonth.of(2026, 2), DayOfWeek.MONDAY)

        assertEquals(listOf(null, null, null, null, null, null, 1), grid.first())
        assertEquals(listOf(23, 24, 25, 26, 27, 28, null), grid.last())
        assertEquals(5, grid.size)
    }

    @Test fun aSundayStartPutsTheFirstOnTheFirstSlot() {
        val grid = monthGrid(YearMonth.of(2026, 2), DayOfWeek.SUNDAY)

        assertEquals(1, grid.first().first())
        assertEquals(4, grid.size)
    }

    @Test fun everyDayAppearsOnceInOrder() {
        val days = monthGrid(YearMonth.of(2028, 2), DayOfWeek.MONDAY).flatten().filterNotNull()

        assertEquals((1..29).toList(), days)
    }
}
