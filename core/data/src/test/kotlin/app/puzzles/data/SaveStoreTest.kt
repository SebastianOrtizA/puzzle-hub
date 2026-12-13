package app.puzzles.data

import app.puzzles.core.engine.game.A11yModel
import app.puzzles.core.engine.game.A11yText
import app.puzzles.core.engine.game.CellRef
import app.puzzles.core.engine.game.GameEngine
import app.puzzles.core.engine.game.GameEvent
import app.puzzles.core.engine.game.GameId
import app.puzzles.core.engine.game.History
import app.puzzles.core.engine.game.Reduction
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@Serializable
internal data class Count(val n: Int)

@Serializable
internal data object Inc

internal object CountEngine : GameEngine<Count, Inc, Unit> {
    override val id = GameId("count")
    override val generatorVersion = 1
    override val saveVersion = 1
    override val stateSerializer: KSerializer<Count> = Count.serializer()
    override val actionSerializer: KSerializer<Inc> = Inc.serializer()
    override fun newGame(config: Unit, seed: Long, isActive: () -> Boolean) = Count(0)
    override fun reduce(state: Count, action: Inc) = Reduction(Count(state.n + 1), listOf(GameEvent.Moved))
    override fun isSolved(state: Count) = false
    override fun describe(state: Count, focus: CellRef?) = A11yModel(A11yText("count", listOf(state.n)))
    override fun migrate(from: Int, json: JsonElement): JsonElement = error("no migrations")
}

class SaveStoreTest {
    private lateinit var root: File
    private lateinit var store: SaveStore

    @BeforeTest fun setUp() {
        root = File.createTempFile("savestore", "").also {
            it.delete()
            it.mkdirs()
        }
        store = SaveStore(root)
    }

    @AfterTest fun tearDown() {
        root.deleteRecursively()
    }

    private fun history(moves: Int): History<Count, Inc> {
        var h = History.start<Count, Inc>(Count(0))
        repeat(moves) { h = h.apply(CountEngine, Inc).first }
        return h
    }

    @Test fun noSaveLoadsNull() {
        assertNull(store.load(CountEngine))
    }

    @Test fun saveThenLoadRoundTripsAndOverwrites() {
        store.save(CountEngine, history(3))
        store.save(CountEngine, history(5))
        val loaded = assertNotNull(store.load(CountEngine))
        assertEquals(Count(5), loaded.history.current)
        assertFalse(File(root, "saves/count.json.tmp").exists())
    }

    @Test fun brokenFileIsQuarantinedAndTreatedAsNoSave() {
        store.save(CountEngine, history(2))
        File(root, "saves/count.json").writeText("{ not json")
        assertNull(store.load(CountEngine))
        assertFalse(File(root, "saves/count.json").exists())
        assertEquals(1, File(root, "saves/broken").listFiles()?.size)
        assertNull(store.load(CountEngine))
    }

    @Test fun deleteRemovesSave() {
        store.save(CountEngine, history(1))
        store.delete("count")
        assertTrue(store.load(CountEngine) == null)
    }
}
