package app.puzzles.games.binary

import app.puzzles.games.binary.generators.v1.Level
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
 * A grid of `difficulty.size` squared cells, row-major. [givens] and [values] hold 0 for empty, [ZERO] and [ONE]
 * for the two symbols shown as "0" and "1" ([values] includes the givens).
 */
@Serializable
data class BinaryState(
    @SerialName("difficulty") val difficulty: Difficulty,
    @SerialName("givens") val givens: List<Int>,
    @SerialName("values") val values: List<Int>,
) {
    val size: Int get() = difficulty.size

    companion object {
        const val ZERO = 1
        const val ONE = 2
    }
}

@Serializable
data class BinaryConfig(val difficulty: Difficulty = Difficulty.EASY)

@Serializable
sealed interface BinaryAction {
    /** Puts [value] (0 empty, 1 the symbol "0", 2 the symbol "1") in [cell]. */
    @Serializable
    @SerialName("set")
    data class Set(@SerialName("cell") val cell: Int, @SerialName("value") val value: Int) : BinaryAction
}
