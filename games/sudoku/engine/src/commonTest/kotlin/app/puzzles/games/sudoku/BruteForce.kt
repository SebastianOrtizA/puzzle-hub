package app.puzzles.games.sudoku

import app.puzzles.games.sudoku.generators.v1.Grid

/** Independent backtracking oracle for the tests: it shares no solving logic with the generator. */
fun countSolutions(givens: List<Int>, limit: Int = 2): Int = search(givens.toIntArray(), limit, mutableListOf())

fun solve(givens: List<Int>): List<Int> {
    val found = mutableListOf<List<Int>>()
    search(givens.toIntArray(), 1, found)
    return found.single()
}

private fun search(grid: IntArray, limit: Int, found: MutableList<List<Int>>): Int {
    var best = -1
    var options = emptyList<Int>()
    for (cell in 0 until Grid.CELLS) {
        if (grid[cell] != 0) continue
        val free = (1..Grid.SIDE).filter { d -> Grid.peers[cell].none { grid[it] == d } }
        if (best < 0 || free.size < options.size) {
            best = cell
            options = free
        }
    }
    if (best < 0) {
        found += grid.toList()
        return 1
    }
    var count = 0
    for (digit in options) {
        grid[best] = digit
        count += search(grid, limit - count, found)
        grid[best] = 0
        if (count >= limit) break
    }
    return count
}
