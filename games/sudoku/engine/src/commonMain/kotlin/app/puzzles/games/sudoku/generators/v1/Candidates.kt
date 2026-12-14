package app.puzzles.games.sudoku.generators.v1

/** Working grid of the logical solver: placed [values] (0 = empty) and the digits still possible in each empty cell. */
class Candidates(givens: List<Int>) {
    val values = IntArray(Grid.CELLS)
    val masks = IntArray(Grid.CELLS) { Grid.ALL_DIGITS }
    var empty = Grid.CELLS
        private set

    init {
        require(givens.size == Grid.CELLS) { "a grid has 81 cells" }
        givens.forEachIndexed { cell, digit -> if (digit != 0) place(cell, digit) }
    }

    fun place(cell: Int, digit: Int) {
        values[cell] = digit
        masks[cell] = 0
        empty--
        for (peer in Grid.peers[cell]) masks[peer] = masks[peer] and Grid.bit(digit).inv()
    }

    fun has(cell: Int, digit: Int): Boolean = masks[cell] and Grid.bit(digit) != 0

    /** Removes [mask] from [cells]; true if anything changed. */
    fun eliminate(cells: List<Int>, mask: Int): Boolean {
        var changed = false
        for (cell in cells) {
            if (masks[cell] and mask != 0) {
                masks[cell] = masks[cell] and mask.inv()
                changed = true
            }
        }
        return changed
    }
}
