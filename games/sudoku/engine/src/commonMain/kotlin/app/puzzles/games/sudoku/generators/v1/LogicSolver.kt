package app.puzzles.games.sudoku.generators.v1

/**
 * Solves only by the deductions in [Technique], never by guessing, so a grid it completes has
 * exactly one solution. Drives generation, grading and hints.
 */
object LogicSolver {
    private const val PAIR = 2
    private const val TRIPLE = 3

    /** The easiest deduction available with techniques up to [maxLevel], already applied to [grid] if it only eliminates. */
    fun step(grid: Candidates, maxLevel: Int): Step? =
        Technique.entries.asSequence().filter { it.level <= maxLevel }.firstNotNullOfOrNull { apply(it, grid) }

    /**
     * Solves [grid] in place with techniques up to [maxLevel]. Returns the highest level actually
     * needed, or null if those techniques are not enough.
     */
    fun solve(grid: Candidates, maxLevel: Int): Int? {
        var needed = 1
        while (grid.empty > 0) {
            val step = step(grid, maxLevel) ?: return null
            needed = maxOf(needed, step.technique.level)
            step.cell?.let { grid.place(it, step.digit) }
        }
        return needed
    }

    private fun apply(technique: Technique, grid: Candidates): Step? = when (technique) {
        Technique.HIDDEN_SINGLE -> hiddenSingle(grid)
        Technique.NAKED_SINGLE -> nakedSingle(grid)
        Technique.LOCKED_CANDIDATES -> lockedCandidates(grid)
        Technique.NAKED_PAIR -> nakedSubset(grid, PAIR, technique)
        Technique.HIDDEN_PAIR -> hiddenSubset(grid, PAIR, technique)
        Technique.NAKED_TRIPLE -> nakedSubset(grid, TRIPLE, technique)
        Technique.HIDDEN_TRIPLE -> hiddenSubset(grid, TRIPLE, technique)
        Technique.X_WING -> fish(grid, PAIR, technique)
        Technique.SWORDFISH -> fish(grid, TRIPLE, technique)
        Technique.XY_WING -> xyWing(grid)
    }
}
