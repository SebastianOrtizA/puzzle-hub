package app.puzzles.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException

/**
 * What a save in progress needs besides the move log: whether it is the daily puzzle (and for which local
 * day), time played, and whether its result is already in the stats (so undo after a win cannot count twice).
 */
@Serializable
data class SessionMeta(
    @SerialName("daily") val daily: Boolean = false,
    @SerialName("epochDay") val epochDay: Long = 0,
    @SerialName("elapsedMs") val elapsedMs: Long = 0,
    @SerialName("recorded") val recorded: Boolean = false,
    /** Days since 1970-01-01 of a past daily played from the archive; 0 for any other game. */
    @SerialName("archiveDay") val archiveDay: Long = 0,
    /** Seed and generator version the board was made from, for its puzzle code; null for saves from before codes. */
    @SerialName("seed") val seed: Long? = null,
    @SerialName("generator") val generator: Int = 0,
)

/**
 * `saves/<slot>.meta.json` next to the save. Missing or unreadable reads as a fresh, non-daily session.
 * An empty `saves/<gameId>.daily-active` marks that the game was last showing its daily puzzle.
 */
class SessionStore(root: File) {
    private val dir = File(root, "saves")
    private val json = Json { ignoreUnknownKeys = true }

    private fun fileFor(slot: String) = File(dir, "$slot.meta.json")

    private fun dailyMarker(gameId: String) = File(dir, "$gameId.daily-active")

    fun read(slot: String): SessionMeta = try {
        val f = fileFor(slot)
        if (f.isFile) json.decodeFromString(SessionMeta.serializer(), f.readText(Charsets.UTF_8)) else SessionMeta()
    } catch (e: IOException) {
        SessionMeta()
    } catch (e: IllegalArgumentException) {
        SessionMeta()
    }

    fun write(slot: String, meta: SessionMeta) {
        writeAtomically(fileFor(slot), json.encodeToString(SessionMeta.serializer(), meta))
    }

    fun delete(slot: String) {
        fileFor(slot).delete()
    }

    fun isDailyActive(gameId: String) = dailyMarker(gameId).isFile

    fun setDailyActive(gameId: String, active: Boolean) {
        if (!active) {
            dailyMarker(gameId).delete()
        } else if (!dailyMarker(gameId).isFile) {
            writeAtomically(dailyMarker(gameId), "")
        }
    }
}
