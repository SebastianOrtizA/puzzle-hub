package app.puzzles.games.sudoku

import app.puzzles.games.sudoku.generators.v1.Level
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

    @SerialName("expert")
    EXPERT(Level.EXPERT),
}

/**
 * 81 cells, row-major. [givens] and [values] hold digits with 0 = empty ([values] includes the givens).
 * [notes] holds pencil marks as bit masks, bit `d - 1` for digit `d`.
 */
@Serializable
data class SudokuState(
    @SerialName("difficulty") val difficulty: Difficulty,
    @SerialName("givens") val givens: List<Int>,
    @SerialName("values") val values: List<Int>,
    @SerialName("notes") val notes: List<Int>,
)

@Serializable
data class SudokuConfig(val difficulty: Difficulty = Difficulty.EASY)

@Serializable
sealed interface SudokuAction {
    /** Writes [digit] in [cell]; 0 erases the cell and its notes. */
    @Serializable
    @SerialName("set")
    data class Set(@SerialName("cell") val cell: Int, @SerialName("digit") val digit: Int) : SudokuAction

    @Serializable
    @SerialName("note")
    data class ToggleNote(@SerialName("cell") val cell: Int, @SerialName("digit") val digit: Int) : SudokuAction
}
