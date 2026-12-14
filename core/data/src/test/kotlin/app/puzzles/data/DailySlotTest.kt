package app.puzzles.data

import app.puzzles.core.engine.game.History
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DailySlotTest {
    private lateinit var root: File
    private lateinit var store: SaveStore
    private lateinit var sessions: SessionStore

    @BeforeTest fun setUp() {
        root = File.createTempFile("dailyslot", "").also {
            it.delete()
            it.mkdirs()
        }
        store = SaveStore(root)
        sessions = SessionStore(root)
    }

    @AfterTest fun tearDown() {
        root.deleteRecursively()
    }

    private fun legacySave(meta: String) {
        var history = History.start<Count, Inc>(Count(0))
        history = history.apply(CountEngine, Inc).first
        store.save(CountEngine, history)
        File(root, "saves/count.meta.json").writeText(meta)
    }

    @Test fun legacyDailyMovesToItsSlot() {
        legacySave("""{"daily":true,"epochDay":20800,"elapsedMs":1500}""")
        moveDailyToItsSlot(store, sessions, "count")

        assertNull(store.load(CountEngine))
        assertEquals(Count(1), assertNotNull(store.load(CountEngine, dailySlot("count"))).history.current)
        assertEquals(SessionMeta(daily = true, epochDay = 20800, elapsedMs = 1500), sessions.read(dailySlot("count")))
        assertEquals(SessionMeta(), sessions.read("count"))
        assertTrue(sessions.isDailyActive("count"))
    }

    @Test fun legacyFreeGameStaysWhereItIs() {
        legacySave("""{"epochDay":20800,"elapsedMs":1500}""")
        moveDailyToItsSlot(store, sessions, "count")

        assertNotNull(store.load(CountEngine))
        assertFalse(store.exists(dailySlot("count")))
        assertFalse(sessions.isDailyActive("count"))
    }

    @Test fun finishesAMoveInterruptedAfterTheRename() {
        legacySave("""{"daily":true,"epochDay":20800}""")
        sessions.write(dailySlot("count"), sessions.read("count"))
        store.move("count", dailySlot("count"))
        moveDailyToItsSlot(store, sessions, "count")

        assertNotNull(store.load(CountEngine, dailySlot("count")))
        assertEquals(SessionMeta(), sessions.read("count"))
        assertTrue(sessions.isDailyActive("count"))
    }
}
