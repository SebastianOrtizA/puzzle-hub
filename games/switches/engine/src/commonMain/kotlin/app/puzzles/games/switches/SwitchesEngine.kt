package app.puzzles.games.switches

import app.puzzles.core.engine.game.A11yModel
import app.puzzles.core.engine.game.A11yText
import app.puzzles.core.engine.game.CellRef
import app.puzzles.core.engine.game.GameEngine
import app.puzzles.core.engine.game.GameEvent
import app.puzzles.core.engine.game.GameId
import app.puzzles.core.engine.game.Hint
import app.puzzles.core.engine.game.Reduction
import app.puzzles.games.switches.generators.v1.SwitchesGeneratorV1
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/** Board of [size] x [size] switches, row-major. A tap toggles the cell and its orthogonal neighbours; solved = all off. */
@Serializable
data class SwitchesState(@SerialName("size") val size: Int, @SerialName("lit") val lit: List<Boolean>)

@Serializable
data class SwitchesConfig(val size: Int = 5)

@Serializable
sealed interface SwitchesAction {
    @Serializable
    @SerialName("tap")
    data class Tap(@SerialName("cell") val cell: Int) : SwitchesAction
}

object SwitchesEngine : GameEngine<SwitchesState, SwitchesAction, SwitchesConfig> {
    override val id = GameId("switches")
    override val generatorVersion = 1
    override val saveVersion = 1
    override val stateSerializer: KSerializer<SwitchesState> = SwitchesState.serializer()
    override val actionSerializer: KSerializer<SwitchesAction> = SwitchesAction.serializer()

    override fun newGame(config: SwitchesConfig, seed: Long, isActive: () -> Boolean): SwitchesState =
        SwitchesGeneratorV1.generate(config.size, seed)

    override fun reduce(state: SwitchesState, action: SwitchesAction): Reduction<SwitchesState> = when (action) {
        is SwitchesAction.Tap -> {
            val n = state.size
            if (action.cell !in state.lit.indices) {
                Reduction(state, listOf(GameEvent.Rejected("switches_error_out_of_range")))
            } else {
                val next = toggle(state.lit, n, action.cell)
                val events = buildList {
                    add(GameEvent.Moved)
                    if (next.none { it }) add(GameEvent.Won)
                }
                Reduction(SwitchesState(n, next), events)
            }
        }
    }

    override fun isSolved(state: SwitchesState) = state.lit.none { it }

    override fun hint(state: SwitchesState): Hint<SwitchesAction>? {
        val cell = solveTaps(state)?.indexOfFirst { it } ?: -1
        val n = state.size
        return if (cell < 0) null else Hint(SwitchesAction.Tap(cell), "switches_hint_tap", listOf(CellRef(cell / n, cell % n)))
    }

    override fun describe(state: SwitchesState, focus: CellRef?): A11yModel {
        val n = state.size
        val on = state.lit.count { it }
        val summary = A11yText(if (on == 0) "switches_a11y_solved" else "switches_a11y_summary", listOf(n, n, on))
        val focusText = focus?.takeIf { it.row in 0 until n && it.col in 0 until n }?.let {
            A11yText(
                if (state.lit[it.row * n + it.col]) "switches_a11y_cell_on" else "switches_a11y_cell_off",
                listOf(it.row + 1, it.col + 1),
            )
        }
        return A11yModel(summary, focusText)
    }

    /** The fewest taps that turn [state] all off, or null if it is unsolvable. */
    fun par(state: SwitchesState): Int? = solveTaps(state)?.count { it }

    /**
     * A smallest set of taps (index = cell) that turns [state] all off, found by Gaussian elimination over GF(2)
     * and then trying every value of the free variables (at most 2^8 up to 9x9). Null if the board is unsolvable.
     */
    internal fun solveTaps(state: SwitchesState): BooleanArray? {
        val n = state.size
        val m = n * n
        val blank = List(m) { false }
        // Row i: which taps affect cell i, plus the augmented column.
        val rows = Array(m) { i -> BooleanArray(m + 1) { j -> if (j == m) state.lit[i] else toggle(blank, n, j)[i] } }
        val pivotCol = IntArray(m) { -1 }
        var rank = 0
        for (col in 0 until m) {
            val pivot = (rank until m).firstOrNull { rows[it][col] } ?: continue
            rows[pivot] = rows[rank].also { rows[rank] = rows[pivot] }
            for (r in 0 until m) if (r != rank && rows[r][col]) for (k in col..m) rows[r][k] = rows[r][k] xor rows[rank][k]
            pivotCol[rank++] = col
        }
        if ((rank until m).any { rows[it][m] }) return null
        val pivots = pivotCol.take(rank)
        val free = (0 until m).filter { it !in pivots }
        return (0 until (1 shl free.size))
            .map { choice ->
                val taps = BooleanArray(m)
                free.forEachIndexed { bit, col -> taps[col] = choice and (1 shl bit) != 0 }
                for (r in 0 until rank) taps[pivotCol[r]] = free.fold(rows[r][m]) { on, col -> on xor (rows[r][col] && taps[col]) }
                taps
            }.minBy { taps -> taps.count { it } }
    }

    override fun migrate(from: Int, json: JsonElement): JsonElement = error("no migrations from $from")

    /** Toggles [cell] and its orthogonal neighbours; shared with the generator (frozen behaviour). */
    internal fun toggle(lit: List<Boolean>, n: Int, cell: Int): List<Boolean> {
        val r = cell / n
        val c = cell % n
        return List(lit.size) { i ->
            val ir = i / n
            val ic = i % n
            val hit = i == cell || (ir == r && (ic == c - 1 || ic == c + 1)) || (ic == c && (ir == r - 1 || ir == r + 1))
            if (hit) !lit[i] else lit[i]
        }
    }
}
