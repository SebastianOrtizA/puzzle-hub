package app.puzzles.data.stats

data class Streaks(val current: Int, val best: Int)

/**
 * Daily-win streaks from the distinct local dates (as epoch days) on which the daily was won.
 * The current streak stays alive through [today] if today's daily has not been played yet: it
 * counts back from today when won today, otherwise from yesterday.
 */
fun computeStreaks(winDays: Collection<Long>, today: Long): Streaks {
    val days = winDays.toSortedSet()
    var best = 0
    var run = 0
    var prev: Long? = null
    for (d in days) {
        run = if (prev != null && d == prev + 1) run + 1 else 1
        if (run > best) best = run
        prev = d
    }
    var cursor = if (today in days) today else today - 1
    var current = 0
    while (cursor in days) {
        current++
        cursor--
    }
    return Streaks(current, best)
}
