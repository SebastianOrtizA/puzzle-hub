package app.puzzles.games.merge

import app.puzzles.core.engine.game.GameEvent
import app.puzzles.core.engine.game.History
import app.puzzles.core.engine.random.Pcg32
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MergeEngineTest {
    /** A 4x4 board whose top row is [row], everything else empty. */
    private fun board(vararg row: Int) = MergeState(4, row.toList() + List(16 - row.size) { 0 }, 0, 1L, 3L)

    private fun slide(state: MergeState, direction: Direction) = MergeEngine.reduce(state, MergeAction.Slide(direction))

    /** The top row after sliding left, before the spawn. */
    private fun slidRow(vararg row: Int): List<Int> {
        val to = MergeEngine.moves(board(*row), Direction.LEFT)
        val out = IntArray(4)
        for (m in to) out[m.to] = if (m.merged) row[m.from] + 1 else row[m.from]
        return out.toList()
    }

    @Test fun eachTileMergesOncePerSlide() {
        assertEquals(listOf(2, 2, 0, 0), slidRow(1, 1, 1, 1))
        assertEquals(listOf(2, 1, 0, 0), slidRow(1, 1, 1, 0))
        assertEquals(listOf(2, 2, 0, 0), slidRow(2, 0, 1, 1))
        assertEquals(listOf(3, 0, 0, 0), slidRow(0, 2, 0, 2))
    }

    @Test fun mergingScoresTheNewTilesAndReportsTheCount() {
        val (next, events) = slide(board(1, 1, 2, 2), Direction.LEFT)
        assertEquals(12L, next.score)
        assertTrue(GameEvent.Merged(2) in events)
        assertEquals(listOf(2, 3), next.cells.take(2))
    }

    @Test fun slideThatChangesNothingIsRejected() {
        val state = board(1, 2)
        val reduction = slide(state, Direction.LEFT)
        assertTrue(reduction.isRejected)
        assertEquals(state, reduction.state)
    }

    @Test fun winIsReportedOnceWhenTheGoalTileAppears() {
        val first = slide(board(10, 10), Direction.LEFT)
        assertTrue(GameEvent.Won in first.events)
        assertFalse(GameEvent.Won in slide(first.state, Direction.DOWN).events)
    }

    @Test fun fullBoardWithoutEqualNeighboursIsOver() {
        val stuck = List(16) { 1 + (it / 4 + it % 4) % 2 }
        assertTrue(MergeEngine.isOver(MergeState(4, stuck, 0, 1L, 3L)))
        assertFalse(MergeEngine.isOver(MergeState(4, listOf(2) + stuck.drop(1), 0, 1L, 3L)))
    }

    @Test fun newGameHasTwoTilesAndRepeatsForTheSameSeed() {
        for (size in MergeEngine.SIZES) {
            val state = MergeEngine.newGame(MergeConfig(size), 42)
            assertEquals(size * size, state.cells.size)
            assertEquals(2, state.cells.count { it != 0 })
            assertEquals(state, MergeEngine.newGame(MergeConfig(size), 42))
        }
    }

    /** Random full games: tile sum grows only by spawns, directions mirror, every game ends, undo cannot re-roll. */
    @Test fun randomGamesKeepTheInvariants() {
        for (seed in 0 until 100L) {
            val rng = Pcg32(seed, 99)
            var history = History.start<MergeState, MergeAction>(MergeEngine.newGame(MergeConfig(), seed))
            var moves = 0
            while (!MergeEngine.isOver(history.current)) {
                val before = history.current
                val action = MergeAction.Slide(Direction.entries[rng.nextInt(4)])
                val (next, reduction) = history.apply(MergeEngine, action)
                if (reduction.isRejected) continue
                moves++
                val spawned = sum(reduction.state) - sum(before)
                assertTrue(spawned == 2L || spawned == 4L, "seed $seed move $moves")
                assertEquals(MergeEngine.isOver(reduction.state), GameEvent.Lost in reduction.events)
                assertEquals(next.current, next.undo(MergeEngine).apply(MergeEngine, action).first.current)
                history = next
            }
            assertTrue(moves > 10)
            val restored = History.restore(MergeEngine, history.initial, history.actions, history.cursor)
            assertEquals(history.current, restored.current)
        }
    }

    @Test fun leftAndRightMirrorEachOther() {
        val rng = Pcg32(5, 5)
        repeat(500) {
            val cells = List(16) { rng.nextInt(4) }
            fun mirror(c: List<Int>) = c.chunked(4).flatMap { row -> row.reversed() }
            val left = slide(MergeState(4, cells, 0, 1L, 3L), Direction.LEFT)
            val right = slide(MergeState(4, mirror(cells), 0, 1L, 3L), Direction.RIGHT)
            assertEquals(left.isRejected, right.isRejected)
            assertEquals(left.state.score, right.state.score)
        }
    }

    @Test fun stateAndActionSurviveSerialization() {
        val state = MergeEngine.newGame(MergeConfig(5), 7)
        assertEquals(state, Json.decodeFromString(MergeEngine.stateSerializer, Json.encodeToString(MergeEngine.stateSerializer, state)))
        val action: MergeAction = MergeAction.Slide(Direction.UP)
        assertEquals("""{"type":"slide","direction":"up"}""", Json.encodeToString(MergeEngine.actionSerializer, action))
    }

    private fun sum(state: MergeState) = state.cells.sumOf { MergeEngine.tileValue(it).toLong() }
}
