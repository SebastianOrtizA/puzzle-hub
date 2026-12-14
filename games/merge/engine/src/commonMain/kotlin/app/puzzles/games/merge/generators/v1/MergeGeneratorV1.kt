package app.puzzles.games.merge.generators.v1

import app.puzzles.core.engine.random.Pcg32
import app.puzzles.games.merge.Direction
import app.puzzles.games.merge.MergeState
import app.puzzles.games.merge.TileMove

/** Starting board, sliding and spawning. Saves replay through all three, so a released version never changes. */
internal object MergeGeneratorV1 {
    private const val STREAM = 0x4D45524745L
    private const val START_TILES = 2

    /** One spawn in this many is a 4; the rest are 2s. */
    private const val FOUR_ODDS = 10

    class Slid(val cells: List<Int>, val moves: List<TileMove>, val gained: Long, val merges: Int)

    fun generate(size: Int, seed: Long): MergeState {
        val rng = Pcg32(seed, STREAM)
        var cells = List(size * size) { 0 }
        repeat(START_TILES) { cells = spawn(cells, rng) }
        return MergeState(size, cells, 0, rng.state, rng.inc)
    }

    /** Puts one tile on a uniformly chosen empty cell. [cells] must have an empty cell. */
    fun spawn(cells: List<Int>, rng: Pcg32): List<Int> {
        val empty = cells.indices.filter { cells[it] == 0 }
        val cell = empty[rng.nextInt(empty.size)]
        val exponent = if (rng.nextInt(FOUR_ODDS) == 0) 2 else 1
        return cells.toMutableList().also { it[cell] = exponent }
    }

    /**
     * Moves every tile as far as it goes towards [direction]. Equal neighbours merge once per slide,
     * the pair nearest the destination wall first.
     */
    fun slide(cells: List<Int>, size: Int, direction: Direction): Slid {
        val out = MutableList(cells.size) { 0 }
        val moves = ArrayList<TileMove>()
        var gained = 0L
        var merges = 0
        for (line in 0 until size) {
            var filled = 0
            var open = false // whether the last placed tile can still absorb one
            var lastFrom = -1
            for (step in 0 until size) {
                val from = index(size, direction, line, step)
                val value = cells[from]
                if (value == 0) continue
                val last = if (filled > 0) index(size, direction, line, filled - 1) else -1
                if (open && out[last] == value) {
                    out[last] = value + 1
                    gained += 1L shl (value + 1)
                    merges++
                    open = false
                    val first = moves.indexOfLast { it.from == lastFrom }
                    moves[first] = moves[first].copy(merged = true)
                    moves.add(TileMove(from, last, true))
                } else {
                    val to = index(size, direction, line, filled++)
                    out[to] = value
                    open = true
                    lastFrom = from
                    moves.add(TileMove(from, to, false))
                }
            }
        }
        return Slid(out, moves, gained, merges)
    }

    /** Cell [step] places away from the destination wall on row or column [line]. */
    private fun index(size: Int, direction: Direction, line: Int, step: Int): Int = when (direction) {
        Direction.LEFT -> line * size + step
        Direction.RIGHT -> line * size + (size - 1 - step)
        Direction.UP -> step * size + line
        Direction.DOWN -> (size - 1 - step) * size + line
    }
}
