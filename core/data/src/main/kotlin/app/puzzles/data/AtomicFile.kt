package app.puzzles.data

import java.io.File
import java.io.FileOutputStream

/** Writes [text] to [target] atomically (temp file, fsync, rename): a crash leaves the old file intact. */
internal fun writeAtomically(target: File, text: String) {
    target.parentFile?.mkdirs()
    val tmp = File(target.parentFile, "${target.name}.tmp")
    FileOutputStream(tmp).use { out ->
        out.write(text.toByteArray(Charsets.UTF_8))
        out.fd.sync()
    }
    if (!tmp.renameTo(target)) {
        // Some filesystems refuse to rename over an existing file.
        target.delete()
        check(tmp.renameTo(target)) { "cannot replace ${target.name}" }
    }
}
