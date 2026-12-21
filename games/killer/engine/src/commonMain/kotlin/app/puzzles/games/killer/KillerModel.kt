package app.puzzles.games.killer

import app.puzzles.games.killer.generators.v1.Level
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
}

/**
 * 81 cells, row-major. [cages] gives the cage id of every cell and [sums] the total of each cage. A cage of one cell is a
 * given: its digit is in [givens] (0 = not a given) and in [values] from the start. [values] holds digits with 0 = empty,
 * [notes] pencil marks as bit masks, bit `d - 1` for digit `d`.
 */
@Serializable
data class KillerState(
    @SerialName("difficulty") val difficulty: Difficulty,
    @SerialName("cages") val cages: List<Int>,
    @SerialName("sums") val sums: List<Int>,
    @SerialName("givens") val givens: List<Int>,
    @SerialName("values") val values: List<Int>,
    @SerialName("notes") val notes: List<Int>,
)

@Serializable
data class KillerConfig(val difficulty: Difficulty = Difficulty.EASY)

@Serializable
sealed interface KillerAction {
    /** Writes [digit] in [cell]; 0 erases the cell and its notes. */
    @Serializable
    @SerialName("set")
    data class Set(@SerialName("cell") val cell: Int, @SerialName("digit") val digit: Int) : KillerAction

    @Serializable
    @SerialName("note")
    data class ToggleNote(@SerialName("cell") val cell: Int, @SerialName("digit") val digit: Int) : KillerAction
}
