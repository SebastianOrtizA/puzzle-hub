package app.puzzles.data

import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SessionStoreTest {
    private lateinit var root: File

    @BeforeTest fun setUp() {
        root = File.createTempFile("session", "").also {
            it.delete()
            it.mkdirs()
        }
    }

    @AfterTest fun tearDown() {
        root.deleteRecursively()
    }

    @Test fun missingReadsAsFresh() = assertEquals(SessionMeta(), SessionStore(root).read("switches"))

    @Test fun roundTrips() {
        val meta = SessionMeta(daily = true, epochDay = 20_000, elapsedMs = 1234, recorded = true)
        SessionStore(root).write("switches", meta)
        assertEquals(meta, SessionStore(root).read("switches"))
    }

    @Test fun corruptReadsAsFresh() {
        File(root, "saves").mkdirs()
        File(root, "saves/switches.meta.json").writeText("{nope")
        assertEquals(SessionMeta(), SessionStore(root).read("switches"))
    }
}
