package app.puzzles.data

import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HubStoreTest {
    private lateinit var root: File
    private lateinit var store: HubStore

    @BeforeTest fun setUp() {
        root = File.createTempFile("hub", "").also {
            it.delete()
            it.mkdirs()
        }
        store = HubStore(root)
    }

    @AfterTest fun tearDown() {
        root.deleteRecursively()
    }

    @Test fun emptyWhenMissing() {
        assertEquals(HubSnapshot(), store.read())
        assertNull(store.read().latest)
    }

    @Test fun latestIsMostRecentlyUpdatedAndOneEntryPerGame() {
        store.update { it.with(HubEntry("switches", "easy", 100)) }
        store.update { it.with(HubEntry("mines", "hard", 200)) }
        store.update { it.with(HubEntry("switches", "hard", 300)) }
        val s = store.read()
        assertEquals(2, s.entries.size)
        assertEquals(HubEntry("switches", "hard", 300), s.latest)
    }

    @Test fun removingAGameDropsItsEntry() {
        store.update { it.with(HubEntry("switches", "easy", 100)) }
        store.update { it.without("switches") }
        assertEquals(emptyList(), store.read().entries)
    }

    @Test fun fileWrittenBeforeThumbnailsAndDailiesStillReads() {
        File(root, "hub.json").writeText("""{"version":1,"entries":[{"gameId":"mines","difficulty":"easy","updatedAtMs":5}]}""")
        assertEquals(HubSnapshot(entries = listOf(HubEntry("mines", "easy", 5))), store.read())
    }

    @Test fun aDoneDailyStaysDoneForThatDayOnly() {
        store.update { it.mark(DailyMark("mines", 10, done = false)) }
        store.update { it.mark(DailyMark("mines", 10, done = true)) }
        store.update { it.mark(DailyMark("mines", 10, done = false)) }
        assertEquals(listOf(DailyMark("mines", 10, done = true)), store.read().dailies)
        store.update { it.mark(DailyMark("mines", 11, done = false)) }
        assertEquals(listOf(DailyMark("mines", 11, done = false)), store.read().dailies)
    }

    @Test fun aDailyMarkWithoutATimeStillReadsAndKeepsTheTimeOnceDone() {
        File(root, "hub.json").writeText("""{"version":1,"dailies":[{"gameId":"mines","epochDay":10,"done":true}]}""")
        assertEquals(listOf(DailyMark("mines", 10, done = true)), store.read().dailies)
        store.update { it.mark(DailyMark("sudoku", 10, done = true, elapsedMs = 5_000)) }
        store.update { it.mark(DailyMark("sudoku", 10, done = true, elapsedMs = 9_000)) }
        assertEquals(5_000L, store.read().dailies.first { it.gameId == "sudoku" }.elapsedMs)
    }

    @Test fun corruptOrFutureVersionReadsAsEmpty() {
        File(root, "hub.json").writeText("{ nope")
        assertEquals(HubSnapshot(), store.read())
        File(root, "hub.json").writeText("""{"version":99,"entries":[{"gameId":"x","difficulty":"easy","updatedAtMs":1}]}""")
        assertEquals(HubSnapshot(), store.read())
    }
}
