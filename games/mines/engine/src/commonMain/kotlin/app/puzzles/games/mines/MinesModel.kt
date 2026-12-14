package app.puzzles.games.mines

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Board presets. Expert is taller than wide so it fits a phone held upright. */
@Suppress("MagicNumber")
@Serializable
enum class Difficulty(val width: Int, val height: Int, val mines: Int) {
    @SerialName("easy")
    EASY(9, 9, 10),

    @SerialName("medium")
    MEDIUM(16, 16, 40),

    @SerialName("expert")
    EXPERT(16, 30, 99),
}

@Serializable
data class MinesConfig(
    @SerialName("difficulty") val difficulty: Difficulty,
    /** The board can be finished by logic alone from the first tap. */
    @SerialName("noGuess") val noGuess: Boolean = true,
)

/**
 * Cells are row-major indices. [mines] stays empty until the first tap ([MinesEngine.start]) places them.
 * [exploded] is the mine that was revealed, or -1.
 */
@Serializable
data class MinesState(
    @SerialName("difficulty") val difficulty: Difficulty,
    @SerialName("noGuess") val noGuess: Boolean,
    @SerialName("seed") val seed: Long,
    @SerialName("mines") val mines: Set<Int> = emptySet(),
    @SerialName("revealed") val revealed: Set<Int> = emptySet(),
    @SerialName("flags") val flags: Set<Int> = emptySet(),
    @SerialName("exploded") val exploded: Int = -1,
) {
    val width: Int get() = difficulty.width
    val height: Int get() = difficulty.height
    val cellCount: Int get() = width * height
    val isStarted: Boolean get() = mines.isNotEmpty()
    val isLost: Boolean get() = exploded >= 0

    /** What the counter shows; negative when the player has placed too many flags. */
    val minesLeft: Int get() = difficulty.mines - flags.size
}

@Serializable
sealed interface MinesAction {
    @Serializable
    @SerialName("reveal")
    data class Reveal(@SerialName("cell") val cell: Int) : MinesAction

    /** Places or removes a flag. */
    @Serializable
    @SerialName("flag")
    data class Flag(@SerialName("cell") val cell: Int) : MinesAction

    /** On a revealed number with that many flags around it, reveals the other neighbours. */
    @Serializable
    @SerialName("chord")
    data class Chord(@SerialName("cell") val cell: Int) : MinesAction
}
