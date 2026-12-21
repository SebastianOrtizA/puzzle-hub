package app.puzzles.games.killer.generators.v1

/** Levels of generator v1: how big the cages tend to be (relative weights of sizes 1 to 5). */
object Level {
    const val EASY = 0
    const val MEDIUM = 1
    const val HARD = 2

    val WEIGHTS = listOf(intArrayOf(1, 5, 4, 0, 0), intArrayOf(0, 3, 4, 3, 0), intArrayOf(0, 2, 4, 3, 1))
}

/** Geometry of the 9 x 9 grid: cells are row-major 0..80, digit sets are bit masks with bit `d - 1` for digit `d`. */
object KillerGrid {
    const val SIDE = 9
    const val BOX = 3
    const val CELLS = SIDE * SIDE
    const val ALL_DIGITS = (1 shl SIDE) - 1
    const val MAX_SUM = 45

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

    /** The cells above, below, left and right of each cell. */
    val neighbours: List<List<Int>> = List(CELLS) { cell ->
        listOfNotNull(
            (cell - SIDE).takeIf { it >= 0 },
            (cell + SIDE).takeIf { it < CELLS },
            (cell - 1).takeIf { cell % SIDE > 0 },
            (cell + 1).takeIf { cell % SIDE < SIDE - 1 },
        )
    }

    fun box(cell: Int): Int = cell / SIDE / BOX * BOX + cell % SIDE / BOX

    fun bit(digit: Int): Int = 1 shl (digit - 1)

    fun digits(mask: Int): List<Int> = (1..SIDE).filter { mask and bit(it) != 0 }

    /** `UNION[k][s]`: digits that appear in some set of [k] different digits adding up to [s]. */
    val UNION: Array<IntArray> = Array(SIDE + 1) { IntArray(MAX_SUM + 1) }.also { table ->
        for (set in 1..ALL_DIGITS) {
            val digits = digits(set)
            table[digits.size][digits.sum()] = table[digits.size][digits.sum()] or set
        }
    }
}
