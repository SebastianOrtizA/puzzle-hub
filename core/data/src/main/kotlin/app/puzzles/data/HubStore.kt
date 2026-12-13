package app.puzzles.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException

/** What the Continue card needs for one game with a save in progress. */
@Serializable
data class HubEntry(
    @SerialName("gameId") val gameId: String,
    @SerialName("difficulty") val difficulty: String,
    @SerialName("updatedAtMs") val updatedAtMs: Long,
)

@Serializable
data class HubSnapshot(
    @SerialName("version") val version: Int = VERSION,
    @SerialName("entries") val entries: List<HubEntry> = emptyList(),
) {
    /** The entry the Continue card shows: the most recently played. */
    val latest: HubEntry? get() = entries.maxByOrNull { it.updatedAtMs }

    fun with(entry: HubEntry) = copy(entries = entries.filterNot { it.gameId == entry.gameId } + entry)

    fun without(gameId: String) = copy(entries = entries.filterNot { it.gameId == gameId })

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

    fun update(transform: (HubSnapshot) -> HubSnapshot) {
        writeAtomically(file, json.encodeToString(HubSnapshot.serializer(), transform(read())))
    }
}
