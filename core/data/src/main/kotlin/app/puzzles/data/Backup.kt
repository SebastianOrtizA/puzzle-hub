package app.puzzles.data

import app.puzzles.data.stats.GameResult
import app.puzzles.data.stats.StatsRepository
import kotlinx.coroutines.flow.first
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** One finished game as stored in a backup. Property names are part of the backup format: never rename. */
@Serializable
data class BackupResult(
    @SerialName("gameId") val gameId: String,
    @SerialName("difficulty") val difficulty: String,
    @SerialName("daily") val daily: Boolean,
    @SerialName("won") val won: Boolean,
    @SerialName("durationMs") val durationMs: Long,
    @SerialName("epochDay") val epochDay: Long,
    @SerialName("score") val score: Long? = null,
)

/**
 * The contents of a backup file: the stats history and the settings. Games in progress are not included:
 * they depend on the engine version and are cheap to lose. A backup is a zip with one entry, [ENTRY].
 * Fields may be added; [FORMAT] goes up only for a change an older app could not read.
 */
@Serializable
data class Backup(
    @SerialName("format") val format: Int = FORMAT,
    @SerialName("results") val results: List<BackupResult> = emptyList(),
    @SerialName("settings") val settings: Settings? = null,
) {
    companion object {
        const val FORMAT = 1
        const val ENTRY = "backup.json"
    }
}

/** The file is not a backup this app can read: not a zip, damaged, too big or made by a newer version. */
class BackupException(message: String, cause: Throwable? = null) : Exception(message, cause)

object BackupCodec {
    private const val MAX_BYTES = 16 * 1024 * 1024
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    fun write(out: OutputStream, backup: Backup) {
        val zip = ZipOutputStream(out)
        zip.putNextEntry(ZipEntry(Backup.ENTRY))
        zip.write(json.encodeToString(Backup.serializer(), backup).toByteArray(Charsets.UTF_8))
        zip.closeEntry()
        zip.finish()
    }

    fun read(input: InputStream): Backup {
        val text = try {
            readEntry(ZipInputStream(input))
        } catch (e: IOException) {
            throw BackupException("Not a readable backup file", e)
        }
        val backup = try {
            json.decodeFromString(Backup.serializer(), text)
        } catch (e: SerializationException) {
            throw BackupException("Damaged backup file", e)
        } catch (e: IllegalArgumentException) {
            throw BackupException("Damaged backup file", e)
        }
        if (backup.format > Backup.FORMAT) throw BackupException("Backup made by a newer version of the app")
        return backup
    }

    private fun readEntry(zip: ZipInputStream): String {
        while (true) {
            val entry = zip.nextEntry ?: throw BackupException("No ${Backup.ENTRY} in the file")
            if (entry.name != Backup.ENTRY) continue
            val bytes = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (true) {
                val n = zip.read(buffer)
                if (n < 0) break
                if (bytes.size() + n > MAX_BYTES) throw BackupException("Backup file is too big")
                bytes.write(buffer, 0, n)
            }
            return bytes.toString(Charsets.UTF_8.name())
        }
    }
}

/** The results in [incoming] that [existing] does not already hold. Equal results count one by one, so importing twice adds nothing. */
fun missingResults(existing: List<BackupResult>, incoming: List<BackupResult>): List<BackupResult> {
    val have = existing.groupingBy { it }.eachCount().toMutableMap()
    return incoming.filter { r ->
        val left = have[r] ?: 0
        if (left > 0) {
            have[r] = left - 1
            false
        } else {
            true
        }
    }
}

/** What an import did. */
data class ImportReport(val resultsAdded: Int, val settingsRestored: Boolean)

/** Export and import of the stats and settings. Import merges stats into what is there and replaces the settings. */
class BackupService(private val stats: StatsRepository, private val settings: SettingsRepository) {
    suspend fun export(out: OutputStream) {
        val results = stats.allResults().map { BackupResult(it.gameId, it.difficulty, it.daily, it.won, it.durationMs, it.epochDay, it.score) }
        BackupCodec.write(out, Backup(results = results, settings = settings.settings.first()))
    }

    suspend fun import(input: InputStream): ImportReport {
        val backup = BackupCodec.read(input)
        val existing = stats.allResults().map { BackupResult(it.gameId, it.difficulty, it.daily, it.won, it.durationMs, it.epochDay, it.score) }
        val added = missingResults(existing, backup.results)
        stats.insertAll(added.map { GameResult(0, it.gameId, it.difficulty, it.daily, it.won, it.durationMs, it.epochDay, it.score) })
        backup.settings?.let { settings.restore(it) }
        return ImportReport(added.size, backup.settings != null)
    }
}
