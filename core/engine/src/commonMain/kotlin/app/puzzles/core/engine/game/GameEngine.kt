package app.puzzles.core.engine.game

import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.JsonElement

@kotlin.jvm.JvmInline
value class GameId(val value: String) {
    init {
        require(value.isNotEmpty()) { "GameId must not be empty" }
    }
}

/** Facts about a reduction. The UI maps them to haptics, animation, announcements and stats. */
sealed interface GameEvent {
    data object Moved : GameEvent

    /** The action was illegal. [reason] is a string-resource key, never user-visible text. */
    data class Rejected(val reason: String) : GameEvent

    data class Merged(val count: Int) : GameEvent

    /** A flag was put on a cell ([on]) or taken off it. */
    data class Flagged(val on: Boolean) : GameEvent
    data object Won : GameEvent
    data object Lost : GameEvent
    data class Stat(val key: String, val value: Long) : GameEvent
}

class Reduction<out S : Any>(val state: S, val events: List<GameEvent> = emptyList()) {
    /** A rejected reduction leaves the state unchanged and is never logged in the history. */
    val isRejected: Boolean get() = events.any { it is GameEvent.Rejected }

    operator fun component1(): S = state
    operator fun component2(): List<GameEvent> = events
}

/**
 * Pure game rules. [reduce] must be synchronous, deterministic and under 1 ms: [History] replays
 * actions through it to undo. Any randomness must come from an RNG stored inside the state.
 */
interface GameEngine<S : Any, A : Any, C : Any> {
    val id: GameId
    val generatorVersion: Int
    val saveVersion: Int

    fun newGame(config: C, seed: Long, isActive: () -> Boolean = { true }): S
    fun reduce(state: S, action: A): Reduction<S>
    fun isSolved(state: S): Boolean

    /** A move that makes progress, or null if there is none (or the game has no hints). Pure. */
    fun hint(state: S): Hint<A>? = null

    /** Accessibility description as string keys, never text. [focus] is the cell TalkBack is on, if any. Pure. */
    fun describe(state: S, focus: CellRef? = null): A11yModel

    val stateSerializer: KSerializer<S>
    val actionSerializer: KSerializer<A>

    /**
     * Migrates a save payload ([SavedHistory] as JSON) from version [from] to [from] + 1. Pure.
     * Called repeatedly until the payload reaches [saveVersion]. Serial names of actions and
     * state fields are part of the save format: never rename without a migration.
     */
    fun migrate(from: Int, json: JsonElement): JsonElement
}
