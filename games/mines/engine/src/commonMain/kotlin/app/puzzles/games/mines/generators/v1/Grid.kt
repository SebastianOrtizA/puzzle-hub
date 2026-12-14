package app.puzzles.games.mines.generators.v1

/** Neighbour lists of a [width] x [height] board, cells row-major. */
class Grid(width: Int, height: Int) {
    val cells = width * height

    val neighbours: Array<List<Int>> = Array(cells) { cell ->
        val row = cell / width
        val col = cell % width
        buildList {
            for (r in row - 1..row + 1) {
                for (c in col - 1..col + 1) {
                    val onBoard = r in 0 until height && c in 0 until width
                    if (onBoard && r * width + c != cell) add(r * width + c)
                }
            }
        }
    }
}
