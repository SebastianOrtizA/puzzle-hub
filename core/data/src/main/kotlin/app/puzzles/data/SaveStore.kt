package app.puzzles.data

import app.puzzles.core.engine.game.GameEngine
import app.puzzles.core.engine.game.History
import app.puzzles.core.engine.game.LoadResult
import app.puzzles.core.engine.game.SaveCodec
import java.io.File

/**
 * One JSON save file per game under [root]`/saves/<gameId>.json`. Writes are atomic (temp file, fsync,
 * rename), so a crash or `adb shell am kill` mid-write leaves the previous save intact. Unreadable files
 * are moved to `saves/broken/` and treated as "no save".
 *
 * A game can keep more than one save: `slot` is the file name, the game id unless given (see [dailySlot]).
 */
class SaveStore(root: File) {
    private val dir = File(root, "saves")
    private val brokenDir = File(dir, "broken")

    private fun fileFor(gameId: String) = File(dir, "$gameId.json")

    fun <S : Any, A : Any> save(engine: GameEngine<S, A, *>, history: History<S, A>, slot: String = engine.id.value) {
        writeAtomically(fileFor(slot), SaveCodec.encode(engine, history))
    }

    /** Null when there is no save or it was broken (and quarantined). */
    fun <S : Any, A : Any> load(engine: GameEngine<S, A, *>, slot: String = engine.id.value): LoadResult.Loaded<S, A>? {
        val file = fileFor(slot)
        if (!file.isFile) return null
        val result = try {
            SaveCodec.decode(engine, file.readText(Charsets.UTF_8))
        } catch (@Suppress("TooGenericExceptionCaught") e: java.io.IOException) {
            LoadResult.Broken(e.message ?: "io error")
        }
        return when (result) {
            is LoadResult.Loaded -> result
            is LoadResult.Broken -> {
                quarantine(file)
                null
            }
        }
    }

    fun delete(slot: String) {
        fileFor(slot).delete()
    }

    fun exists(slot: String) = fileFor(slot).isFile

    /** Slots whose name starts with [prefix]. */
    fun slots(prefix: String): List<String> =
        dir.listFiles { f -> f.isFile && f.name.startsWith(prefix) && f.name.endsWith(".json") && !f.name.endsWith(".meta.json") }
            .orEmpty().map { it.name.removeSuffix(".json") }

    /** Renames a save over another one. Does nothing if there is none to move. */
    fun move(from: String, to: String) {
        val source = fileFor(from)
        if (!source.isFile) return
        fileFor(to).delete()
        if (!source.renameTo(fileFor(to))) source.delete()
    }

    private fun quarantine(file: File) {
        brokenDir.mkdirs()
        val dest = File(brokenDir, "${file.nameWithoutExtension}-${System.currentTimeMillis()}.json")
        if (!file.renameTo(dest)) file.delete()
    }
}
