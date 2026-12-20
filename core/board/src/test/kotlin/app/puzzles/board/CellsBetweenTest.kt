package app.puzzles.board

import kotlin.test.Test
import kotlin.test.assertEquals

class CellsBetweenTest {
    @Test fun sameRowFillsTheGap() = assertEquals(listOf(3, 4, 5), cellsBetween(2, 5, 10))

    @Test fun backwardsWorks() = assertEquals(listOf(4, 3), cellsBetween(5, 3, 10))

    @Test fun columnAndStart() {
        assertEquals(listOf(10, 20), cellsBetween(0, 20, 10))
        assertEquals(listOf(7), cellsBetween(-1, 7, 10))
    }
}
