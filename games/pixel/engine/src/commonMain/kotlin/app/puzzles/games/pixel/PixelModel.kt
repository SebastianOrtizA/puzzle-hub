package app.puzzles.games.pixel

import app.puzzles.games.pixel.generators.v1.Level
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class Difficulty(val level: Int) {
    @SerialName("easy")
    EASY(Level.EASY),

    @SerialName("medium")
    MEDIUM(Level.MEDIUM),

    @SerialName("hard")
    HARD(Level.HARD),
    ;

    val size: Int get() = Level.SIZES[level]
}

/**
 * A grid of `difficulty.size` squared cells, row-major, with the block lengths of each row and column. [values]
 * holds [EMPTY] (not decided), [FILLED] or [CROSSED] (the player says it is blank).
 */
@Serializable
data class PixelState(
    @SerialName("difficulty") val difficulty: Difficulty,
    @SerialName("rows") val rowClues: List<List<Int>>,
    @SerialName("cols") val colClues: List<List<Int>>,
    @SerialName("values") val values: List<Int>,
) {
    val size: Int get() = difficulty.size

    companion object {
        const val EMPTY = 0
        const val FILLED = 1
        const val CROSSED = 2
    }
}

@Serializable
data class PixelConfig(val difficulty: Difficulty = Difficulty.EASY)

@Serializable
sealed interface PixelAction {
    /** Puts [value] (0 not decided, 1 filled, 2 crossed) in [cell]. */
    @Serializable
    @SerialName("set")
    data class Set(@SerialName("cell") val cell: Int, @SerialName("value") val value: Int) : PixelAction

    /** Puts [value] in every one of [cells]: one drag across the board, undone in one step. */
    @Serializable
    @SerialName("paint")
    data class Paint(@SerialName("cells") val cells: List<Int>, @SerialName("value") val value: Int) : PixelAction
}
