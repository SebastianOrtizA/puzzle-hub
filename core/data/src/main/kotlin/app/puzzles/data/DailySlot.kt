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
