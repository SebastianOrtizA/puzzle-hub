package app.puzzles.games.stars

import app.puzzles.games.stars.generators.v1.Level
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

    /** Stars every row, column and region must hold. */
    val stars: Int get() = Level.STARS[level]
}

/**
 * A grid of `difficulty.size` squared cells, row-major. [regions] gives the region id (0 until size) of every
 * cell; [marks] holds [EMPTY], [CROSS] (a note: no star here) or [STAR].
 */
@Serializable
data class StarsState(
    @SerialName("difficulty") val difficulty: Difficulty,
    @SerialName("regions") val regions: List<Int>,
    @SerialName("marks") val marks: List<Int>,
) {
    val size: Int get() = difficulty.size

    companion object {
        const val EMPTY = 0
        const val CROSS = 1
        const val STAR = 2
    }
}

@Serializable
data class StarsConfig(val difficulty: Difficulty = Difficulty.EASY)

@Serializable
sealed interface StarsAction {
    /** Puts [mark] ([StarsState.EMPTY], [StarsState.CROSS] or [StarsState.STAR]) in [cell]. */
    @Serializable
    @SerialName("set")
    data class Set(@SerialName("cell") val cell: Int, @SerialName("mark") val mark: Int) : StarsAction
}
