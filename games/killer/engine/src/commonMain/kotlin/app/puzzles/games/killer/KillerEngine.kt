@file:Suppress("ReturnCount", "TooManyFunctions")

package app.puzzles.games.killer

import app.puzzles.core.engine.game.A11yModel
import app.puzzles.core.engine.game.A11yText
import app.puzzles.core.engine.game.CellRef
import app.puzzles.core.engine.game.GameEngine
import app.puzzles.core.engine.game.GameEvent
import app.puzzles.core.engine.game.GameId
import app.puzzles.core.engine.game.Hint
import app.puzzles.core.engine.game.Reduction
import app.puzzles.games.killer.generators.v1.KillerGeneratorV1
import app.puzzles.games.killer.generators.v1.KillerGrid
import app.puzzles.games.killer.generators.v1.KillerSolver
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.JsonElement

/**
 * Sudoku whose cages carry sums. Wrong digits are allowed (the UI marks [conflicts]); the game is won when the grid is
 * full, no digit repeats in a row, column, box or cage, and every cage adds up to its sum.
 */
object KillerEngine : GameEngine<KillerState, KillerAction, KillerConfig> {
    const val HINT_WRONG = "killer_hint_wrong"
    const val HINT_SINGLE = "killer_hint_single"
    const val HINT_NEXT = "killer_hint_next"
    private const val SOLVE_NODES = 1_000_000

    override val id = GameId("killer")
    override val generatorVersion = 1
    override val saveVersion = 1
    override val stateSerializer: KSerializer<KillerState> = KillerState.serializer()
    override val actionSerializer: KSerializer<KillerAction> = KillerAction.serializer()

    override fun newGame(config: KillerConfig, seed: Long, isActive: () -> Boolean): KillerState {
        val puzzle = KillerGeneratorV1.generate(config.difficulty.level, seed, isActive)
        val solution = KillerSolver(puzzle.cageOf, puzzle.sums).search(1, SOLVE_NODES).solutions.first()
        val size = IntArray(puzzle.sums.size).also { for (g in puzzle.cageOf) it[g]++ }
        val givens = List(KillerGrid.CELLS) { if (size[puzzle.cageOf[it]] == 1) solution[it] else 0 }
        return KillerState(config.difficulty, puzzle.cageOf.toList(), puzzle.sums.toList(), givens, givens, List(KillerGrid.CELLS) { 0 })
    }

    override fun reduce(state: KillerState, action: KillerAction): Reduction<KillerState> = when (action) {
        is KillerAction.Set -> set(state, action.cell, action.digit)
        is KillerAction.ToggleNote -> toggleNote(state, action.cell, action.digit)
    }

    private fun set(state: KillerState, cell: Int, digit: Int): Reduction<KillerState> {
        val error = when {
            cell !in 0 until KillerGrid.CELLS || digit !in 0..KillerGrid.SIDE -> "killer_error_out_of_range"
            state.givens[cell] != 0 -> "killer_error_given"
            state.values[cell] == digit && (digit != 0 || state.notes[cell] == 0) -> "killer_error_no_change"
            else -> null
        }
        if (error != null) return rejected(state, error)
        val values = state.values.toMutableList().also { it[cell] = digit }
        val notes = state.notes.toMutableList().also { it[cell] = 0 }
        // A placed digit is no longer a candidate for its peers or the rest of its cage.
        if (digit != 0) {
            val cage = state.cages.indices.filter { state.cages[it] == state.cages[cell] }
            for (other in KillerGrid.peers[cell] + cage) notes[other] = notes[other] and KillerGrid.bit(digit).inv()
        }
        val next = state.copy(values = values, notes = notes)
        return Reduction(next, if (isSolved(next)) listOf(GameEvent.Moved, GameEvent.Won) else listOf(GameEvent.Moved))
    }

    private fun toggleNote(state: KillerState, cell: Int, digit: Int): Reduction<KillerState> {
        val error = when {
            cell !in 0 until KillerGrid.CELLS || digit !in 1..KillerGrid.SIDE -> "killer_error_out_of_range"
            state.values[cell] != 0 -> "killer_error_filled"
            else -> null
        }
        if (error != null) return rejected(state, error)
        val notes = state.notes.toMutableList().also { it[cell] = it[cell] xor KillerGrid.bit(digit) }
        return Reduction(state.copy(notes = notes), listOf(GameEvent.Moved))
    }

    private fun rejected(state: KillerState, reason: String) = Reduction(state, listOf(GameEvent.Rejected(reason)))

    /** The cells of each cage id. */
    fun cells(state: KillerState): List<List<Int>> = List(state.sums.size) { g -> state.cages.indices.filter { state.cages[it] == g } }

    /**
     * Filled cells that repeat a digit within their row, column, box or cage, and every filled cell of a cage whose
     * digits already pass its sum or, once the cage is full, miss it.
     */
    fun conflicts(state: KillerState): Set<Int> {
        val out = mutableSetOf<Int>()
        for (cell in 0 until KillerGrid.CELLS) {
            val digit = state.values[cell]
            if (digit == 0) continue
            if (KillerGrid.peers[cell].any { state.values[it] == digit }) out += cell
        }
        for ((g, cage) in cells(state).withIndex()) {
            val filled = cage.filter { state.values[it] != 0 }
            val digits = filled.map { state.values[it] }
            if (digits.size != digits.toSet().size) out += filled.filter { c -> filled.count { state.values[it] == state.values[c] } > 1 }
            val total = digits.sum()
            if (total > state.sums[g] || (filled.size == cage.size && total != state.sums[g])) out += filled
        }
        return out
    }

    override fun isSolved(state: KillerState) = state.values.none { it == 0 } && conflicts(state).isEmpty()

    /** Digits that fit [cell] by its row, column, box and cage (what is already placed and what the cage still needs). */
    fun candidates(state: KillerState, cell: Int): Int {
        val g = state.cages[cell]
        val cage = cells(state)[g]
        val left = state.sums[g] - cage.sumOf { state.values[it] }
        val empty = cage.count { state.values[it] == 0 }
        if (state.values[cell] != 0 || left <= 0 || left > KillerGrid.MAX_SUM) return 0
        var used = 0
        for (other in KillerGrid.peers[cell] + cage) if (state.values[other] != 0) used = used or KillerGrid.bit(state.values[other])
        return KillerGrid.ALL_DIGITS and used.inv() and KillerGrid.UNION[empty][left]
    }

    private fun solution(state: KillerState): List<Int>? =
        KillerSolver(state.cages.toIntArray(), state.sums.toIntArray()).search(1, SOLVE_NODES).solutions.firstOrNull()?.toList()

    /** First a wrong digit (to be taken out), then the empty cell with the fewest candidates, filled with its solution digit. */
    override fun hint(state: KillerState): Hint<KillerAction>? {
        val solution = solution(state) ?: return null
        val wrong = (0 until KillerGrid.CELLS).firstOrNull { state.values[it] != 0 && state.values[it] != solution[it] }
        if (wrong != null) return Hint(KillerAction.Set(wrong, 0), HINT_WRONG, listOf(ref(wrong)))
        val target =
            (0 until KillerGrid.CELLS).filter { state.values[it] == 0 }.minByOrNull { candidates(state, it).countOneBits() } ?: return null
        val key = if (candidates(state, target).countOneBits() == 1) HINT_SINGLE else HINT_NEXT
        val cage = cells(state)[state.cages[target]]
        return Hint(KillerAction.Set(target, solution[target]), key, (cage - target + target).map(::ref))
    }

    private fun ref(cell: Int) = CellRef(cell / KillerGrid.SIDE, cell % KillerGrid.SIDE)

    /** Cell args are row and column (from 1), then the digit (or the cage sum for an empty cell), then the cage sum / notes. */
    override fun describe(state: KillerState, focus: CellRef?): A11yModel {
        val summary = if (isSolved(state)) {
            A11yText("killer_a11y_solved")
        } else {
            A11yText("killer_a11y_summary", listOf(state.values.count { it != 0 }, KillerGrid.CELLS, conflicts(state).size))
        }
        val at = focus?.takeIf { it.row in 0 until KillerGrid.SIDE && it.col in 0 until KillerGrid.SIDE }
        return A11yModel(summary, at?.let { describeCell(state, it) })
    }

    private fun describeCell(state: KillerState, at: CellRef): A11yText {
        val cell = at.row * KillerGrid.SIDE + at.col
        val position = listOf(at.row + 1, at.col + 1)
        val value = state.values[cell]
        val sum = state.sums[state.cages[cell]]
        return when {
            state.givens[cell] != 0 -> A11yText("killer_a11y_cell_given", position + value)
            value != 0 && cell in conflicts(state) -> A11yText("killer_a11y_cell_conflict", position + value + sum)
            value != 0 -> A11yText("killer_a11y_cell_filled", position + value + sum)
            state.notes[cell] != 0 -> A11yText("killer_a11y_cell_notes", position + sum + KillerGrid.digits(state.notes[cell]))
            else -> A11yText("killer_a11y_cell_empty", position + sum)
        }
    }

    override fun migrate(from: Int, json: JsonElement): JsonElement = error("no migrations from $from")
}
