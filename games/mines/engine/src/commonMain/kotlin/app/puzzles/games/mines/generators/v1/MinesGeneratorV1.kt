package app.puzzles.games.mines.generators.v1

import app.puzzles.core.engine.random.Pcg32
import app.puzzles.core.engine.random.SplitMix64
import kotlin.coroutines.cancellation.CancellationException

/** What to generate: the board, its mine count, the first tap and whether logic alone must finish it. */
data class Deal(val width: Int, val height: Int, val mines: Int, val first: Int, val noGuess: Boolean = true)

/**
 * Places mines at random outside the 3x3 block around the first tap. In no-guess mode the board is
 * then played by [Deducer]; wherever it gets stuck, mines are moved between the stuck spot and the
 * rest of the hidden board (the approach of Simon Tatham's `mines.c`, reimplemented). A layout is
 * returned only after a clean replay solves it with no moves. Everything in this package shapes the
 * output: once released, never edit it.
 */
object MinesGeneratorV1 {
    private const val STREAM = 1L
    private const val MOVES_PER_LAYOUT = 200

    /** Returns the mine cells, in ascending order. */
    fun generate(deal: Deal, seed: Long, isActive: () -> Boolean = { true }): Set<Int> {
        val grid = Grid(deal.width, deal.height)
        val zone = grid.neighbours[deal.first] + deal.first
        require(deal.mines in 1..grid.cells - zone.size) { "cannot place ${deal.mines} mines" }
        val rng = Pcg32(SplitMix64(seed).nextLong(), STREAM)
        val candidates = (0 until grid.cells).filter { it !in zone }.toIntArray()
        while (true) {
            if (!isActive()) throw CancellationException("generation cancelled")
            val order = candidates.copyOf()
            rng.shuffle(order)
            val layout = BooleanArray(grid.cells)
            for (i in 0 until deal.mines) layout[order[i]] = true
            if (!deal.noGuess || repair(Play(grid, layout, deal.mines, deal.first), rng, isActive)) {
                return (0 until grid.cells).filterTo(LinkedHashSet()) { layout[it] }
            }
        }
    }

    /** Moves mines until the board is solvable from scratch; false to give up on this layout. */
    private fun repair(start: Play, rng: Pcg32, isActive: () -> Boolean): Boolean {
        var play = start
        var moves = 0
        var movedSinceReplay = false
        var solved = false
        var stuck = false
        while (!solved && !stuck) {
            if (!isActive()) throw CancellationException("generation cancelled")
            if (!play.solve()) {
                stuck = moves++ >= MOVES_PER_LAYOUT || !play.moveMines(rng)
                movedSinceReplay = true
            } else if (movedSinceReplay) {
                // Moving a mine changes numbers that earlier deductions relied on, so check again.
                play = play.replay()
                movedSinceReplay = false
            } else {
                solved = true
            }
        }
        return solved
    }

    /** One game played by the solver on [layout], which [moveMines] edits in place. */
    private class Play(private val grid: Grid, private val layout: BooleanArray, private val mineCount: Int, private val first: Int) {
        private val numbers = IntArray(grid.cells) { Deducer.HIDDEN }
        private val knownMines = BooleanArray(grid.cells)
        private val deducer = Deducer(grid, mineCount)
        private var revealed = 0

        init {
            reveal(first)
        }

        fun replay() = Play(grid, layout, mineCount, first)

        fun solve(): Boolean {
            while (revealed < grid.cells - mineCount) {
                val found = deducer.deduce(numbers, knownMines)
                if (found.isEmpty) return false
                for (cell in found.mines) knownMines[cell] = true
                for (cell in found.safe) reveal(cell)
            }
            return true
        }

        private fun reveal(cell: Int) {
            if (numbers[cell] != Deducer.HIDDEN) return
            numbers[cell] = count(cell)
            revealed++
            if (numbers[cell] == 0) for (next in grid.neighbours[cell]) reveal(next)
        }

        private fun count(cell: Int) = grid.neighbours[cell].count { layout[it] }

        private fun isUnknown(cell: Int) = numbers[cell] == Deducer.HIDDEN && !knownMines[cell]

        /**
         * Picks a number the solver is stuck on and either empties or fills its unknown neighbours,
         * trading mines with hidden cells elsewhere (preferably ones no number touches). Cells already
         * revealed or proven are never touched, so what the solver knows stays true.
         */
        fun moveMines(rng: Pcg32): Boolean {
            val stuck = (0 until grid.cells).filter { cell ->
                numbers[cell] != Deducer.HIDDEN && grid.neighbours[cell].any(::isUnknown)
            }
            val target = if (stuck.isEmpty()) {
                // Walled off by proven mines: no number reaches the rest of the board.
                val unknown = (0 until grid.cells).filter(::isUnknown)
                listOf(unknown[rng.nextInt(unknown.size)])
            } else {
                grid.neighbours[stuck[rng.nextInt(stuck.size)]].filter(::isUnknown)
            }
            val outside = (0 until grid.cells).filter { isUnknown(it) && it !in target }
            val far = outside.filter { cell -> grid.neighbours[cell].none { numbers[it] != Deducer.HIDDEN } }

            val mined = target.filter { layout[it] }
            val empty = target.filter { !layout[it] }
            val moved = if (rng.nextBoolean()) {
                trade(mined, outside, far, wantMine = false, rng) || trade(empty, outside, far, wantMine = true, rng)
            } else {
                trade(empty, outside, far, wantMine = true, rng) || trade(mined, outside, far, wantMine = false, rng)
            }
            if (moved) refresh()
            return moved
        }

        /** Swaps every cell of [from] with a partner holding [wantMine], or does nothing if there are too few. */
        private fun trade(from: List<Int>, outside: List<Int>, far: List<Int>, wantMine: Boolean, rng: Pcg32): Boolean {
            val preferred = far.filter { layout[it] == wantMine }
            val partners = if (preferred.size >= from.size) preferred else outside.filter { layout[it] == wantMine }
            if (from.isEmpty() || partners.size < from.size) return false
            val pool = partners.toMutableList()
            rng.shuffle(pool)
            from.forEachIndexed { i, cell ->
                layout[cell] = wantMine
                layout[pool[i]] = !wantMine
            }
            return true
        }

        private fun refresh() {
            for (cell in 0 until grid.cells) if (numbers[cell] != Deducer.HIDDEN) numbers[cell] = count(cell)
        }
    }
}
