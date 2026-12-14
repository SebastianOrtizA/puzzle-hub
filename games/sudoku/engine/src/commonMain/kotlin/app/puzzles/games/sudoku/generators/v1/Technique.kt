package app.puzzles.games.sudoku.generators.v1

/** Difficulty levels: the hardest kind of [Technique] a puzzle may require. */
object Level {
    const val EASY = 1
    const val MEDIUM = 2
    const val HARD = 3
    const val EXPERT = 4
}

/** Human solving techniques, easiest first. [level] is the lowest [Level] that may require it. */
enum class Technique(val level: Int) {
    HIDDEN_SINGLE(Level.EASY),
    NAKED_SINGLE(Level.EASY),
    LOCKED_CANDIDATES(Level.MEDIUM),
    NAKED_PAIR(Level.MEDIUM),
    HIDDEN_PAIR(Level.HARD),
    NAKED_TRIPLE(Level.HARD),
    HIDDEN_TRIPLE(Level.HARD),
    X_WING(Level.HARD),
    SWORDFISH(Level.EXPERT),
    XY_WING(Level.EXPERT),
}

/**
 * One deduction: it either places [digit] in [cell], or (when [cell] is null) has already removed
 * candidates from the grid. [pattern] is the cells that justify it.
 */
data class Step(val technique: Technique, val pattern: List<Int>, val cell: Int? = null, val digit: Int = 0)
