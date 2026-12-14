package app.puzzles.games.merge

import app.puzzles.core.engine.game.A11yModel
import app.puzzles.core.engine.game.A11yText
import app.puzzles.core.engine.game.CellRef
import app.puzzles.core.engine.game.GameEngine
import app.puzzles.core.engine.game.GameEvent
import app.puzzles.core.engine.game.GameId
import app.puzzles.core.engine.game.Reduction
import app.puzzles.core.engine.random.Pcg32
import app.puzzles.games.merge.generators.v1.MergeGeneratorV1
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.JsonElement

/**
 * Slide all tiles one way; equal tiles merge. Reaching the [GOAL] tile wins and play may continue;
 * the game is lost when no slide changes the board.
 */
object MergeEngine : GameEngine<MergeState, MergeAction, MergeConfig> {
    /** Exponent of the winning tile. */
    const val GOAL = 11

    val SIZES = 4..6

    override val id = GameId("merge")
    override val generatorVersion = 1
    override val saveVersion = 1
    override val stateSerializer: KSerializer<MergeState> = MergeState.serializer()
    override val actionSerializer: KSerializer<MergeAction> = MergeAction.serializer()

    override fun newGame(config: MergeConfig, seed: Long, isActive: () -> Boolean): MergeState {
        require(config.size in SIZES) { "size ${config.size} outside $SIZES" }
        return MergeGeneratorV1.generate(config.size, seed)
    }

    override fun reduce(state: MergeState, action: MergeAction): Reduction<MergeState> = when (action) {
        is MergeAction.Slide -> slide(state, action.direction)
    }

    private fun slide(state: MergeState, direction: Direction): Reduction<MergeState> {
        val slid = MergeGeneratorV1.slide(state.cells, state.size, direction)
        if (slid.cells == state.cells) return Reduction(state, listOf(GameEvent.Rejected("merge_error_no_move")))
        val rng = Pcg32.restore(state.rngState, state.rngInc)
        val cells = MergeGeneratorV1.spawn(slid.cells, rng)
        val next = state.copy(cells = cells, score = state.score + slid.gained, rngState = rng.state)
        val events = buildList {
            add(GameEvent.Moved)
            if (slid.merges > 0) add(GameEvent.Merged(slid.merges))
            if (!isSolved(state) && isSolved(next)) add(GameEvent.Won)
            if (isOver(next)) add(GameEvent.Lost)
        }
        return Reduction(next, events)
    }

    /** The tile movements a slide would make, for animation. The spawned tile is not included. */
    fun moves(state: MergeState, direction: Direction): List<TileMove> = MergeGeneratorV1.slide(state.cells, state.size, direction).moves

    override fun isSolved(state: MergeState) = state.cells.any { it >= GOAL }

    /** No slide changes the board: it is full and no two neighbours are equal. */
    fun isOver(state: MergeState): Boolean {
        val n = state.size
        return state.cells.indices.all { i ->
            val v = state.cells[i]
            v != 0 && (i % n == n - 1 || state.cells[i + 1] != v) && (i / n == n - 1 || state.cells[i + n] != v)
        }
    }

    override fun describe(state: MergeState, focus: CellRef?): A11yModel {
        val n = state.size
        val largest = state.cells.max()
        val key = if (isOver(state)) "merge_a11y_over" else "merge_a11y_summary"
        val score = state.score.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val summary = A11yText(key, listOf(n, n, score, tileValue(largest)))
        val focusText = focus?.takeIf { it.row in 0 until n && it.col in 0 until n }?.let {
            val exponent = state.cells[it.row * n + it.col]
            val position = listOf(it.row + 1, it.col + 1)
            if (exponent == 0) {
                A11yText("merge_a11y_cell_empty", position)
            } else {
                A11yText("merge_a11y_cell_tile", position + tileValue(exponent))
            }
        }
        return A11yModel(summary, focusText)
    }

    /** The number shown on a tile; 0 for an empty cell. */
    fun tileValue(exponent: Int): Int = if (exponent == 0) 0 else 1 shl exponent

    override fun migrate(from: Int, json: JsonElement): JsonElement = error("no migrations from $from")
}
