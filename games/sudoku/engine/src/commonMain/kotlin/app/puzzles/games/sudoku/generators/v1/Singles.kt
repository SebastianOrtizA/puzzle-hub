package app.puzzles.games.sudoku.generators.v1

internal fun hiddenSingle(grid: Candidates): Step? {
    // Boxes first: they are where people look first.
    for (unit in Grid.boxes + Grid.rows + Grid.columns) {
        for (digit in 1..Grid.SIDE) {
            var spot = -1
            var spots = 0
            for (cell in unit) {
                if (grid.has(cell, digit)) {
                    spot = cell
                    spots++
                }
            }
            if (spots == 1) return Step(Technique.HIDDEN_SINGLE, unit, spot, digit)
        }
    }
    return null
}

internal fun nakedSingle(grid: Candidates): Step? {
    val cell = grid.masks.indexOfFirst { it.countOneBits() == 1 }
    return if (cell < 0) null else Step(Technique.NAKED_SINGLE, listOf(cell), cell, grid.masks[cell].countTrailingZeroBits() + 1)
}
