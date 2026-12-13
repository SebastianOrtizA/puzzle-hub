package app.puzzles.data

import app.puzzles.core.engine.game.History
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SaveWriterTest {
    private lateinit var root: File
    private lateinit var store: SaveStore
    private val scope = CoroutineScope(SupervisorJob())

    @BeforeTest fun setUp() {
        root = File.createTempFile("savewriter", "").also {
            it.delete()
            it.mkdirs()
        }
        store = SaveStore(root)
    }

    @AfterTest fun tearDown() {
        scope.cancel()
        root.deleteRecursively()
    }

    private fun history(moves: Int): History<Count, Inc> {
        var h = History.start<Count, Inc>(Count(0))
        repeat(moves) { h = h.apply(CountEngine, Inc).first }
        return h
    }

    @Test fun flushWritesLatestSubmission() = runBlocking {
        val writer = SaveWriter(scope, store, Dispatchers.IO)
        for (n in 1..200) writer.submit(CountEngine, history(n))
        writer.flush()
        assertEquals(Count(200), assertNotNull(store.load(CountEngine)).history.current)
        assertNull(writer.lastError)
    }

    @Test fun backgroundLoopWritesWithoutFlush() = runBlocking {
        val writer = SaveWriter(scope, store, Dispatchers.IO)
        writer.submit(CountEngine, history(3))
        repeat(100) {
            if (File(root, "saves/count.json").exists()) return@repeat
            kotlinx.coroutines.delay(20)
        }
        assertEquals(Count(3), assertNotNull(store.load(CountEngine)).history.current)
    }

    @Test fun ioFailureIsRecordedAndLaterWritesStillWork() = runBlocking {
        val writer = SaveWriter(scope, store, Dispatchers.IO)
        File(root, "saves").writeText("a file where the directory should be")
        writer.submit(CountEngine, history(1))
        writer.flush()
        assertNotNull(writer.lastError)
        File(root, "saves").delete()
        writer.submit(CountEngine, history(2))
        writer.flush()
        assertNull(writer.lastError)
        assertEquals(Count(2), assertNotNull(store.load(CountEngine)).history.current)
    }
}
