package app.puzzles.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException

/**
 * A small picture of a board for the Hub: one char per cell, row-major, [width] cells to a row. The codes are
 * drawn by the Hub and are the same for every game: `.` empty, `c` covered, `#` lit, `o` given, `x` entered,
 * `f` flag, `1`-`9` a tile of that rank. [block] > 0 draws a heavy line every [block] cells.
 */
@Serializable
data class Thumbnail(
    @SerialName("width") val width: Int,
    @SerialName("cells") val cells: String,
    @SerialName("block") val block: Int = 0,
)

/** What the Continue card needs for one game with a save in progress. */
@Serializable
data class HubEntry(
    @SerialName("gameId") val gameId: String,
    @SerialName("difficulty") val difficulty: String,
    @SerialName("updatedAtMs") val updatedAtMs: Long,
    @SerialName("daily") val daily: Boolean = false,
    @SerialName("elapsedMs") val elapsedMs: Long = 0,
    @SerialName("thumbnail") val thumbnail: Thumbnail? = null,
)

/** How far a game's daily puzzle of one local day has got. A day with no mark has not been played. */
@Serializable
data class DailyMark(
    @SerialName("gameId") val gameId: String,
    @SerialName("epochDay") val epochDay: Long,
    @SerialName("done") val done: Boolean,
    /** Time the daily took, set once it is done. */
    @SerialName("elapsedMs") val elapsedMs: Long? = null,
)

@Serializable
data class HubSnapshot(
    @SerialName("version") val version: Int = VERSION,
    @SerialName("entries") val entries: List<HubEntry> = emptyList(),
    @SerialName("dailies") val dailies: List<DailyMark> = emptyList(),
) {
    /** The entry the Continue card shows: the most recently played. */
    val latest: HubEntry? get() = entries.maxByOrNull { it.updatedAtMs }

    fun with(entry: HubEntry) = copy(entries = entries.filterNot { it.gameId == entry.gameId } + entry)

    fun without(gameId: String) = copy(entries = entries.filterNot { it.gameId == gameId })

    /** A daily once done stays done for that day, however it is replayed. */
    fun mark(mark: DailyMark): HubSnapshot {
        val old = dailies.firstOrNull { it.gameId == mark.gameId }
        if (old != null && old.epochDay == mark.epochDay && old.done) return this
        return copy(dailies = dailies.filterNot { it.gameId == mark.gameId } + mark)
    }

    companion object {
        const val VERSION = 1
    }
}

/**
 * `hub.json` (about 1 KB): read at cold start so the Hub shows Continue without opening Room or parsing
 * saves. It is only a cache: if missing, unreadable or from another version it reads as empty and is
 * rebuilt as games are played.
 */
class HubStore(root: File) {
    private val file = File(root, "hub.json")
    private val json = Json { ignoreUnknownKeys = true }
    private val revision = MutableStateFlow(0)

    /** Changes after every write, so that a screen already showing can read again. */
    val changes: StateFlow<Int> = revision.asStateFlow()

    fun read(): HubSnapshot = try {
        if (!file.isFile) {
            HubSnapshot()
        } else {
            json.decodeFromString(HubSnapshot.serializer(), file.readText(Charsets.UTF_8))
                .takeIf { it.version == HubSnapshot.VERSION } ?: HubSnapshot()
        }
    } catch (e: IOException) {
        HubSnapshot()
    } catch (e: IllegalArgumentException) {
        // Includes SerializationException: a corrupt cache starts empty and is rebuilt.
        HubSnapshot()
    }

    @Synchronized
    fun update(transform: (HubSnapshot) -> HubSnapshot) {
        writeAtomically(file, json.encodeToString(HubSnapshot.serializer(), transform(read())))
        revision.update { it + 1 }
    }
}
