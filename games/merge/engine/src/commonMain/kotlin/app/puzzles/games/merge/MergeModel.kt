package app.puzzles.games.merge

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * [size] x [size] board, row-major. A cell holds the exponent of its tile (1 = 2, 2 = 4, ...), 0 = empty.
 * The spawn RNG is part of the state, so undo cannot re-roll a spawn.
 */
@Serializable
data class MergeState(
    @SerialName("size") val size: Int,
    @SerialName("cells") val cells: List<Int>,
    @SerialName("score") val score: Long,
    @SerialName("rng_state") val rngState: Long,
    @SerialName("rng_inc") val rngInc: Long,
)

@Serializable
data class MergeConfig(val size: Int = 4)

@Serializable
enum class Direction {
    @SerialName("up")
    UP,

    @SerialName("down")
    DOWN,

    @SerialName("left")
    LEFT,

    @SerialName("right")
    RIGHT,
}

@Serializable
sealed interface MergeAction {
    @Serializable
    @SerialName("slide")
    data class Slide(@SerialName("direction") val direction: Direction) : MergeAction
}

/** Where one tile went in a slide. [merged] is true for both tiles that combine into [to]. */
data class TileMove(val from: Int, val to: Int, val merged: Boolean)
