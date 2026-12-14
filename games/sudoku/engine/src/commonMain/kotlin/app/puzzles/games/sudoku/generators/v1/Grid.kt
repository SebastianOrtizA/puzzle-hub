package app.puzzles.games.sudoku.generators.v1

/** Geometry of the 9 x 9 grid: cells are row-major 0..80, digit sets are bit masks with bit `d - 1` for digit `d`. */
object Grid {
    const val SIDE = 9
    const val BOX = 3
    const val CELLS = SIDE * SIDE
    const val ALL_DIGITS = (1 shl SIDE) - 1

    val rows: List<List<Int>> = List(SIDE) { r -> List(SIDE) { c -> r * SIDE + c } }
    val columns: List<List<Int>> = List(SIDE) { c -> List(SIDE) { r -> r * SIDE + c } }
    val boxes: List<List<Int>> = List(SIDE) { b ->
        List(SIDE) { i -> (b / BOX * BOX + i / BOX) * SIDE + b % BOX * BOX + i % BOX }
    }
    val units: List<List<Int>> = rows + columns + boxes

    /** The 20 other cells sharing a row, column or box with each cell, ascending. */
    val peers: List<List<Int>> = List(CELLS) { cell ->
        units.filter { cell in it }.flatten().filter { it != cell }.distinct().sorted()
    }

    fun bit(digit: Int): Int = 1 shl (digit - 1)

    fun digits(mask: Int): List<Int> = (1..SIDE).filter { mask and bit(it) != 0 }
}
