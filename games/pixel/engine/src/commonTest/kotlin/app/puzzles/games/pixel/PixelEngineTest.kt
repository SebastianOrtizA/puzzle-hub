package app.puzzles.games.pixel

import app.puzzles.core.engine.game.GameEvent
import app.puzzles.games.pixel.generators.v1.Cell
import app.puzzles.games.pixel.generators.v1.Lines
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class PixelEngineTest {
    private fun line(vararg c: Int) = intArrayOf(*c)

    @Test fun clueReadsBlocks() {
        assertEquals(listOf(2, 1), Lines.clue(line(1, 1, 2, 1, 2)))
        assertEquals(emptyList(), Lines.clue(line(2, 2, 2)))
    }

    @Test fun lineLogicFindsOverlap() {
        val l = IntArray(5)
        assertTrue(Lines.solve(l, listOf(4)))
        assertContentEquals(line(0, 1, 1, 1, 0), l)
    }

    @Test fun fullClueFixesWholeLine() {
        val l = IntArray(5)
        Lines.solve(l, listOf(1, 1, 1))
        assertContentEquals(line(1, 2, 1, 2, 1), l)
    }

    @Test fun contradictionIsReported() {
        assertFalse(Lines.solve(line(1, 1, 1, 0, 0), listOf(2)))
    }

    @Test fun generatedPicturesAreSolvedByLineLogicAlone() {
        for (difficulty in Difficulty.entries) {
            for (seed in 0L until 30L) {
                val state = PixelEngine.newGame(PixelConfig(difficulty), seed)
                val grid = IntArray(state.size * state.size)
                assertTrue(Lines.solveGrid(state.size, state.rowClues, state.colClues, grid))
                assertTrue(grid.none { it == Cell.UNKNOWN }, "$difficulty seed $seed")
            }
        }
    }

    @Test fun solvingByHintsWinsAndNeverNeedsUndo() {
        for (difficulty in Difficulty.entries) {
            var state = PixelEngine.newGame(PixelConfig(difficulty), 7)
            var moves = 0
            while (!PixelEngine.isSolved(state)) {
                val hint = assertNotNull(PixelEngine.hint(state))
                val reduction = PixelEngine.reduce(state, hint.action)
                assertFalse(reduction.isRejected)
                state = reduction.state
                assertTrue(++moves < 1000)
            }
        }
    }

    @Test fun hintFixesAWrongMarkFirst() {
        val state = PixelEngine.newGame(PixelConfig(Difficulty.EASY), 3)
        val solution = IntArray(25).also { Lines.solveGrid(5, state.rowClues, state.colClues, it) }
        val blank = solution.indexOfFirst { it == Cell.EMPTY }
        val wrong = state.copy(values = state.values.toMutableList().also { it[blank] = PixelState.FILLED })
        val hint = assertNotNull(PixelEngine.hint(wrong))
        assertEquals(PixelEngine.WRONG, hint.reasonKey)
        assertEquals(PixelAction.Set(blank, PixelState.EMPTY), hint.action)
    }

    @Test fun noChangeIsRejectedAndWinEmitsEvent() {
        var state = PixelEngine.newGame(PixelConfig(Difficulty.EASY), 1)
        assertTrue(PixelEngine.reduce(state, PixelAction.Set(0, PixelState.EMPTY)).isRejected)
        assertTrue(PixelEngine.reduce(state, PixelAction.Set(99, 1)).isRejected)
        val solution = IntArray(25).also { Lines.solveGrid(5, state.rowClues, state.colClues, it) }
        var events = emptyList<GameEvent>()
        for (i in solution.indices) {
            if (solution[i] != Cell.FILLED) continue
            val r = PixelEngine.reduce(state, PixelAction.Set(i, PixelState.FILLED))
            state = r.state
            events = r.events
        }
        assertTrue(PixelEngine.isSolved(state))
        assertTrue(GameEvent.Won in events)
    }

    @Test fun rowsAndColumnsReportDone() {
        val state = PixelEngine.newGame(PixelConfig(Difficulty.EASY), 1)
        assertFalse((0 until 5).all { PixelEngine.rowDone(state, it) })
    }
}

class PixelPaintTest {
    @Test fun aStrokeIsOneUndoStep() {
        val start = PixelEngine.newGame(PixelConfig(Difficulty.EASY), 1)
        var history = app.puzzles.core.engine.game.History.start<PixelState, PixelAction>(start)
        history = history.apply(PixelEngine, PixelAction.Paint(listOf(0, 1, 2), PixelState.FILLED)).first
        assertEquals(3, history.current.values.count { it == PixelState.FILLED })
        assertEquals(start, history.undo(PixelEngine).current)
    }

    @Test fun paintingNothingNewIsRejected() {
        val state = PixelEngine.newGame(PixelConfig(Difficulty.EASY), 1)
        assertTrue(PixelEngine.reduce(state, PixelAction.Paint(listOf(0, 1), PixelState.EMPTY)).isRejected)
        assertTrue(PixelEngine.reduce(state, PixelAction.Paint(listOf(99), PixelState.FILLED)).isRejected)
    }
}
