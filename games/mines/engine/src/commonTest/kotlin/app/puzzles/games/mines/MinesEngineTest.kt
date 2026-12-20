package app.puzzles.games.mines

import app.puzzles.core.engine.game.CellRef
import app.puzzles.core.engine.game.GameEvent
import app.puzzles.core.engine.game.History
import app.puzzles.core.engine.game.LoadResult
import app.puzzles.core.engine.game.SaveCodec
import app.puzzles.core.engine.random.Pcg32
import app.puzzles.games.mines.generators.v1.Grid
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MinesEngineTest {
    private fun started(difficulty: Difficulty, seed: Long, cell: Int) =
        MinesEngine.start(MinesEngine.newGame(MinesConfig(difficulty), seed), cell).state

    /** 9x9 board with the whole top row and the last cell mined, nothing revealed. */
    private val topRow = MinesState(Difficulty.EASY, noGuess = false, seed = 0, mines = (0..8).toSet() + 80)

    @Test
    fun generatedBoardsOpenOnTheTapAndNeedNoGuess() {
        val rng = Pcg32(7, 1)
        for ((difficulty, count) in listOf(Difficulty.EASY to 150, Difficulty.MEDIUM to 60, Difficulty.EXPERT to 30)) {
            for (seed in 0L until count) {
                val cell = rng.nextInt(difficulty.width * difficulty.height)
                val state = started(difficulty, seed, cell)
                val zone = Grid(state.width, state.height).neighbours[cell] + cell
                assertEquals(difficulty.mines, state.mines.size)
                assertTrue(state.mines.none { it in zone }, "mine next to the first tap, $difficulty seed $seed")
                assertTrue(cell in state.revealed)
                assertTrue(
                    solvableWithoutGuessing(state.width, state.height, state.mines, state.revealed),
                    "needs a guess, $difficulty seed $seed cell $cell",
                )
            }
        }
    }

    @Test
    fun independentSolverRejectsAGuess() {
        // Two hidden cells, one mine, and every number sees both or neither.
        assertFalse(solvableWithoutGuessing(3, 2, setOf(2), setOf(0, 1, 3, 4)))
    }

    @Test
    fun sameSeedAndTapSameBoard() {
        assertEquals(started(Difficulty.EXPERT, 5, 100), started(Difficulty.EXPERT, 5, 100))
        assertTrue(started(Difficulty.EXPERT, 5, 100).mines != started(Difficulty.EXPERT, 6, 100).mines)
    }

    @Test
    fun generationStopsWhenCancelled() {
        val state = MinesEngine.newGame(MinesConfig(Difficulty.EXPERT), 1)
        assertFailsWith<CancellationException> { MinesEngine.start(state, 0) { false } }
    }

    @Test
    fun actionsBeforeTheFirstTapAreRejected() {
        val state = MinesEngine.newGame(MinesConfig(Difficulty.EASY), 1)
        assertTrue(MinesEngine.reduce(state, MinesAction.Flag(0)).isRejected)
        assertTrue(MinesEngine.start(state, 81).isRejected)
        assertTrue(MinesEngine.start(started(Difficulty.EASY, 1, 0), 0).isRejected)
        assertNull(MinesEngine.hint(state))
    }

    @Test
    fun revealingAnEmptyCellSpreadsButNotOntoFlags() {
        val flagged = MinesEngine.reduce(topRow, MinesAction.Flag(40)).state
        val opened = MinesEngine.reduce(flagged, MinesAction.Reveal(36)).state
        assertFalse(40 in opened.revealed)
        assertEquals(81 - topRow.mines.size - 1, opened.revealed.size)
        assertTrue(MinesEngine.reduce(opened, MinesAction.Reveal(40)).isRejected)
    }

    @Test
    fun revealingTheLastSafeCellWinsAndFlagsTheMines() {
        val result = MinesEngine.reduce(topRow, MinesAction.Reveal(40))
        assertEquals(listOf(GameEvent.Moved, GameEvent.Won), result.events)
        assertTrue(MinesEngine.isSolved(result.state))
        assertEquals(topRow.mines, result.state.flags)
        assertTrue(MinesEngine.reduce(result.state, MinesAction.Flag(0)).isRejected)
    }

    @Test
    fun flaggingAndUnflaggingSayWhichWay() {
        val on = MinesEngine.reduce(topRow, MinesAction.Flag(40))
        assertEquals(listOf(GameEvent.Moved, GameEvent.Flagged(true)), on.events)
        assertEquals(listOf(GameEvent.Moved, GameEvent.Flagged(false)), MinesEngine.reduce(on.state, MinesAction.Flag(40)).events)
    }

    @Test
    fun revealingAMineLosesAndEndsTheGame() {
        val result = MinesEngine.reduce(topRow, MinesAction.Reveal(3))
        assertEquals(listOf(GameEvent.Moved, GameEvent.Lost), result.events)
        assertEquals(3, result.state.exploded)
        assertFalse(MinesEngine.isSolved(result.state))
        assertTrue(MinesEngine.reduce(result.state, MinesAction.Reveal(40)).isRejected)
    }

    @Test
    fun chordNeedsAsManyFlagsAsTheNumberAndCanLose() {
        // Cell 13 (row 1, col 4) touches the three mines 3, 4 and 5; its other hidden neighbours are safe.
        var state = topRow.copy(revealed = setOf(13))
        assertTrue(MinesEngine.reduce(state, MinesAction.Chord(13)).isRejected)
        for (cell in listOf(3, 4, 12)) state = MinesEngine.reduce(state, MinesAction.Flag(cell)).state
        assertEquals(5, MinesEngine.reduce(state, MinesAction.Chord(13)).state.exploded)

        state = MinesEngine.reduce(MinesEngine.reduce(state, MinesAction.Flag(12)).state, MinesAction.Flag(5)).state
        val chorded = MinesEngine.reduce(state, MinesAction.Chord(13))
        assertFalse(chorded.state.isLost)
        assertTrue(chorded.state.revealed.containsAll(listOf(12, 14, 22)))
    }

    @Test
    fun onlyOpenedNumbersWithSpareFlagsHaveTooManyFlags() {
        // Cell 13 touches three mines and cell 22 none.
        var state = topRow.copy(revealed = setOf(13, 22), flags = setOf(3, 4, 5))
        assertFalse(state.hasTooManyFlags(13))
        state = state.copy(flags = state.flags + 12)
        assertTrue(state.hasTooManyFlags(13))
        assertTrue(state.hasTooManyFlags(22))
        assertFalse(state.hasTooManyFlags(21), "a hidden cell shows no number")
    }

    @Test
    fun followingHintsSolvesEveryDifficultyWithoutEverLosing() {
        for (difficulty in Difficulty.entries) {
            var state = started(difficulty, 3, difficulty.width + 1)
            var moves = 0
            while (!MinesEngine.isSolved(state)) {
                val hint = MinesEngine.hint(state) ?: error("no hint on a no-guess board, $difficulty")
                state = MinesEngine.reduce(state, hint.action).state
                assertFalse(state.isLost)
                assertTrue(++moves <= state.cellCount)
            }
        }
    }

    @Test
    fun hintPointsAtAWrongFlagFirst() {
        val hint = MinesEngine.hint(topRow.copy(revealed = setOf(13), flags = setOf(12)))!!
        assertEquals(MinesAction.Flag(12), hint.action)
        assertEquals("mines_hint_wrong_flag", hint.reasonKey)
        assertEquals(listOf(CellRef(1, 3)), hint.cells)
    }

    @Test
    fun describesCellsWithoutGivingMinesAway() {
        val state = topRow.copy(revealed = setOf(13), flags = setOf(12))
        fun key(cell: Int, board: MinesState = state) = MinesEngine.describe(board, CellRef(cell / 9, cell % 9)).focus!!.key
        assertEquals("mines_a11y_cell_number", key(13))
        assertEquals("mines_a11y_cell_hidden", key(3))
        assertEquals("mines_a11y_cell_flagged", key(12))
        val lost = state.copy(exploded = 3)
        assertEquals("mines_a11y_cell_exploded", key(3, lost))
        assertEquals("mines_a11y_cell_mine", key(4, lost))
        assertEquals("mines_a11y_cell_wrong_flag", key(12, lost))
        assertEquals(listOf(9, 9, 9), MinesEngine.describe(state).summary.args)
    }

    @Test
    fun undoAndSaveRoundTrip() {
        val initial = started(Difficulty.MEDIUM, 11, 0)
        var history = History.start<MinesState, MinesAction>(initial)
        repeat(5) { history = history.apply(MinesEngine, MinesEngine.hint(history.current)!!.action).first }
        val loaded = SaveCodec.decode(MinesEngine, SaveCodec.encode(MinesEngine, history)) as LoadResult.Loaded
        assertEquals(history.current, loaded.history.current)
        repeat(5) { history = history.undo(MinesEngine) }
        assertEquals(initial, history.current)
        assertFalse(history.canUndo)
    }
}
