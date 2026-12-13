package app.puzzles.games.switches

import app.puzzles.core.engine.game.GameEngine
import app.puzzles.core.engine.game.GameEvent
import app.puzzles.core.engine.game.GameId
import app.puzzles.core.engine.game.Reduction
import app.puzzles.games.switches.generators.v1.SwitchesGeneratorV1
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/** Board of [size] x [size] switches, row-major. A tap toggles the cell and its orthogonal neighbours; solved = all off. */
@Serializable
data class SwitchesState(@SerialName("size") val size: Int, @SerialName("lit") val lit: List<Boolean>)

@Serializable
data class SwitchesConfig(val size: Int = 5)

@Serializable
sealed interface SwitchesAction {
    @Serializable
    @SerialName("tap")
    data class Tap(@SerialName("cell") val cell: Int) : SwitchesAction
}

object SwitchesEngine : GameEngine<SwitchesState, SwitchesAction, SwitchesConfig> {
    override val id = GameId("switches")
    override val generatorVersion = 1
    override val saveVersion = 1
    override val stateSerializer: KSerializer<SwitchesState> = SwitchesState.serializer()
    override val actionSerializer: KSerializer<SwitchesAction> = SwitchesAction.serializer()

    override fun newGame(config: SwitchesConfig, seed: Long, isActive: () -> Boolean): SwitchesState =
        SwitchesGeneratorV1.generate(config.size, seed)

    override fun reduce(state: SwitchesState, action: SwitchesAction): Reduction<SwitchesState> = when (action) {
        is SwitchesAction.Tap -> {
            val n = state.size
            if (action.cell !in state.lit.indices) {
                Reduction(state, listOf(GameEvent.Rejected("switches_error_out_of_range")))
            } else {
                val next = toggle(state.lit, n, action.cell)
                val events = buildList {
                    add(GameEvent.Moved)
                    if (next.none { it }) add(GameEvent.Won)
                }
                Reduction(SwitchesState(n, next), events)
            }
        }
    }

    override fun isSolved(state: SwitchesState) = state.lit.none { it }

    override fun migrate(from: Int, json: JsonElement): JsonElement = error("no migrations from $from")

    /** Toggles [cell] and its orthogonal neighbours; shared with the generator (frozen behaviour). */
    internal fun toggle(lit: List<Boolean>, n: Int, cell: Int): List<Boolean> {
        val r = cell / n
        val c = cell % n
        return List(lit.size) { i ->
            val ir = i / n
            val ic = i % n
            val hit = i == cell || (ir == r && (ic == c - 1 || ic == c + 1)) || (ic == c && (ir == r - 1 || ir == r + 1))
            if (hit) !lit[i] else lit[i]
        }
    }
}
