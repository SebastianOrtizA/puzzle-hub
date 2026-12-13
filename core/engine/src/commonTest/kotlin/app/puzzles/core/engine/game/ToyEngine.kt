package app.puzzles.core.engine.game

import app.puzzles.core.engine.random.Pcg32
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/** Test engine: the action adds a random spawn drawn from an RNG stored in the state. */
@Serializable
internal data class Toy(val total: Int, val rngState: Long, val rngInc: Long)

@Serializable
internal sealed interface ToyAction {
    @Serializable
    @SerialName("spawn")
    data object Spawn : ToyAction

    @Serializable
    @SerialName("illegal")
    data object Illegal : ToyAction
}

/** Save version 2 renamed `Toy.sum` to `Toy.total`; version 1 saves are kept as fixtures. */
internal object ToyEngine : GameEngine<Toy, ToyAction, Unit> {
    override val id = GameId("toy")
    override val generatorVersion = 1
    override val saveVersion = 2
    override val stateSerializer: KSerializer<Toy> = Toy.serializer()
    override val actionSerializer: KSerializer<ToyAction> = ToyAction.serializer()

    override fun newGame(config: Unit, seed: Long, isActive: () -> Boolean): Toy {
        val r = Pcg32(seed, 1)
        return Toy(0, r.state, r.inc)
    }

    override fun reduce(state: Toy, action: ToyAction): Reduction<Toy> = when (action) {
        ToyAction.Spawn -> {
            val r = Pcg32.restore(state.rngState, state.rngInc)
            val v = r.nextInt(100)
            Reduction(Toy(state.total + v, r.state, r.inc), listOf(GameEvent.Moved))
        }
        ToyAction.Illegal -> Reduction(state, listOf(GameEvent.Rejected("illegal")))
    }

    override fun isSolved(state: Toy) = false

    override fun describe(state: Toy, focus: CellRef?) = A11yModel(A11yText("toy_total", listOf(state.total)))

    override fun migrate(from: Int, json: JsonElement): JsonElement {
        require(from == 1) { "no migration from $from" }
        val root = json as JsonObject
        val initial = root.getValue("initial") as JsonObject
        val renamed = JsonObject(initial.mapKeys { if (it.key == "sum") "total" else it.key })
        return JsonObject(root + ("initial" to renamed))
    }
}
