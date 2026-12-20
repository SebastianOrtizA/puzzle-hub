package app.puzzles.data

/** Save slot of a game's daily puzzle; free play uses the game id. */
fun dailySlot(gameId: String) = "$gameId.daily"

/**
 * Before the daily had its own slot, a daily in progress was saved as the only game, marked daily in its
 * meta. Moves it over. Safe to run again if it was interrupted.
 */
fun moveDailyToItsSlot(store: SaveStore, sessions: SessionStore, gameId: String) {
    val meta = sessions.read(gameId)
    if (!meta.daily) return
    sessions.write(dailySlot(gameId), meta)
    store.move(gameId, dailySlot(gameId))
    sessions.setDailyActive(gameId, true)
    sessions.delete(gameId)
}

/** How many past days the archive offers, not counting today. Older archive saves are deleted. */
const val ARCHIVE_DAYS = 30

/** Save slot of the daily of a past day. */
fun archiveSlot(gameId: String, epochDay: Long) = "$gameId.archive.$epochDay"

/** Deletes the archive saves that are no longer on offer (and any of a future day, as when the clock was set back). */
fun pruneArchive(store: SaveStore, sessions: SessionStore, gameId: String, today: Long) {
    for (day in store.slots("$gameId.archive.")) {
        val epochDay = day.substringAfterLast('.').toLongOrNull()
        if (epochDay == null || epochDay >= today || epochDay < today - ARCHIVE_DAYS) {
            store.delete(day)
            sessions.delete(day)
        }
    }
}
