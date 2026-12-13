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
)

/** `saves/<gameId>.meta.json` next to the save. Missing or unreadable reads as a fresh, non-daily session. */
class SessionStore(root: File) {
    private val dir = File(root, "saves")
    private val json = Json { ignoreUnknownKeys = true }

    private fun fileFor(gameId: String) = File(dir, "$gameId.meta.json")

    fun read(gameId: String): SessionMeta = try {
        val f = fileFor(gameId)
        if (f.isFile) json.decodeFromString(SessionMeta.serializer(), f.readText(Charsets.UTF_8)) else SessionMeta()
    } catch (e: IOException) {
        SessionMeta()
    } catch (e: IllegalArgumentException) {
        SessionMeta()
    }

    fun write(gameId: String, meta: SessionMeta) {
        writeAtomically(fileFor(gameId), json.encodeToString(SessionMeta.serializer(), meta))
    }
}
