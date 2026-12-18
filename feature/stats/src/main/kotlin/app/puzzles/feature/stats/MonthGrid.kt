package app.puzzles.feature.stats

import java.time.DayOfWeek
import java.time.YearMonth

/**
 * The days of [month] laid out in weeks that start on [firstDayOfWeek]. Each week has seven slots;
 * a slot outside the month is null.
 */
fun monthGrid(month: YearMonth, firstDayOfWeek: DayOfWeek): List<List<Int?>> {
    val lead = (month.atDay(1).dayOfWeek.value - firstDayOfWeek.value + DAYS_IN_WEEK) % DAYS_IN_WEEK
    val slots = List(lead) { null } + (1..month.lengthOfMonth()).toList()
    return slots.chunked(DAYS_IN_WEEK).map { week -> week + List(DAYS_IN_WEEK - week.size) { null } }
}

private const val DAYS_IN_WEEK = 7
