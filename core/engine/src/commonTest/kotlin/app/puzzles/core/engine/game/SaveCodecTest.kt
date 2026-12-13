@file:Suppress("StringShouldBeRawString") // escaped JSON snippets are clearer than raw strings ending in a quote

package app.puzzles.core.engine.game

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/**
 * Fixtures are kept forever: never edit or delete [V1_FIXTURE] / [V2_FIXTURE]; add a new one per
 * save version. Both must keep loading with the current engine.
 */
private const val V1_FIXTURE = """{"format":1,"gameId":"toy","saveVersion":1,"generatorVersion":1,"payload":
    {"initial":{"sum":0,"rngState":1,"rngInc":3},"actions":[{"type":"spawn"},{"type":"spawn"}],"cursor":1}}"""
private const val V2_FIXTURE = """{"format":1,"gameId":"toy","saveVersion":2,"generatorVersion":1,"payload":
    {"initial":{"total":0,"rngState":1,"rngInc":3},"actions":[{"type":"spawn"},{"type":"spawn"}],"cursor":1}}"""

class SaveCodecTest {
    private fun live(): History<Toy, ToyAction> {
        var h = History.start<Toy, ToyAction>(ToyEngine.newGame(Unit, 99))
        repeat(40) { h = h.apply(ToyEngine, ToyAction.Spawn).first }
        return h.undo(ToyEngine).undo(ToyEngine)
    }

    @Test fun roundTripKeepsStateLogAndCursor() {
        val h = live()
        val r = assertIs<LoadResult.Loaded<Toy, ToyAction>>(SaveCodec.decode(ToyEngine, SaveCodec.encode(ToyEngine, h)))
        assertEquals(h.current, r.history.current)
        assertEquals(h.actions, r.history.actions)
        assertEquals(h.cursor, r.history.cursor)
        assertNull(r.migratedFrom)
        assertEquals(h.redo(ToyEngine).current, r.history.redo(ToyEngine).current)
    }

    @Test fun v2FixtureLoads() {
        val r = assertIs<LoadResult.Loaded<Toy, ToyAction>>(SaveCodec.decode(ToyEngine, V2_FIXTURE))
        assertEquals(1, r.history.cursor)
        assertEquals(2, r.history.actions.size)
    }

    @Test fun v1FixtureMigratesAndMatchesV2() {
        val old = assertIs<LoadResult.Loaded<Toy, ToyAction>>(SaveCodec.decode(ToyEngine, V1_FIXTURE))
        val cur = assertIs<LoadResult.Loaded<Toy, ToyAction>>(SaveCodec.decode(ToyEngine, V2_FIXTURE))
        assertEquals(1, old.migratedFrom)
        assertEquals(cur.history.current, old.history.current)
        assertEquals(cur.history.actions, old.history.actions)
    }

    @Test fun badInputIsBroken() {
        val bad = listOf(
            "not json",
            V2_FIXTURE.replace("\"format\":1", "\"format\":9"),
            V2_FIXTURE.replace("\"gameId\":\"toy\"", "\"gameId\":\"other\""),
            V2_FIXTURE.replace("\"saveVersion\":2", "\"saveVersion\":3"),
            V2_FIXTURE.replace("\"cursor\":1", "\"cursor\":5"),
            V2_FIXTURE.replace("\"spawn\"},{\"type\":\"spawn\"", "\"nope\"},{\"type\":\"spawn\""),
        )
        for (text in bad) assertIs<LoadResult.Broken>(SaveCodec.decode(ToyEngine, text), text)
    }
}
