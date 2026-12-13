package app.puzzles.data

import app.puzzles.core.engine.game.GameEngine
import app.puzzles.core.engine.game.History
import app.puzzles.core.engine.game.LoadResult
import app.puzzles.core.engine.game.SaveCodec
import java.io.File
import java.io.FileOutputStream

/**
 * One JSON save file per game under [root]`/saves/<gameId>.json`. Writes are atomic (temp file, fsync,
 * rename), so a crash or `adb shell am kill` mid-write leaves the previous save intact. Unreadable files
 * are moved to `saves/broken/` and treated as "no save".
 */
class SaveStore(root: File) {
    private val dir = File(root, "saves")
    private val brokenDir = File(dir, "broken")

    private fun fileFor(gameId: String) = File(dir, "$gameId.json")

    fun <S : Any, A : Any> save(engine: GameEngine<S, A, *>, history: History<S, A>) {
        dir.mkdirs()
        val target = fileFor(engine.id.value)
        val tmp = File(dir, "${engine.id.value}.json.tmp")
        FileOutputStream(tmp).use { out ->
            out.write(SaveCodec.encode(engine, history).toByteArray(Charsets.UTF_8))
            out.fd.sync()
        }
        if (!tmp.renameTo(target)) {
            // Some filesystems refuse to rename over an existing file.
            target.delete()
            check(tmp.renameTo(target)) { "cannot replace ${target.name}" }
        }
    }

    /** Null when there is no save or it was broken (and quarantined). */
    fun <S : Any, A : Any> load(engine: GameEngine<S, A, *>): LoadResult.Loaded<S, A>? {
        val file = fileFor(engine.id.value)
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

    fun delete(gameId: String) {
        fileFor(gameId).delete()
    }

    private fun quarantine(file: File) {
        brokenDir.mkdirs()
        val dest = File(brokenDir, "${file.nameWithoutExtension}-${System.currentTimeMillis()}.json")
        if (!file.renameTo(dest)) file.delete()
    }
}
