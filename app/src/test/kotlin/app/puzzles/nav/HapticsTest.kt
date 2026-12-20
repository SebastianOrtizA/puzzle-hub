package app.puzzles.nav

import app.puzzles.core.engine.game.GameEvent
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull

class HapticsTest {
    @Test
    fun oneHapticPerInputByPriority() {
        assertEquals(Haptic.CONFIRM, hapticFor(listOf(GameEvent.Moved, GameEvent.Won)))
        assertEquals(Haptic.REJECT, hapticFor(listOf(GameEvent.Moved, GameEvent.Lost)))
        assertEquals(Haptic.REJECT, hapticFor(listOf(GameEvent.Rejected("x"))))
        assertEquals(Haptic.MERGE, hapticFor(listOf(GameEvent.Moved, GameEvent.Merged(2))))
        assertEquals(Haptic.FLAG_ON, hapticFor(listOf(GameEvent.Moved, GameEvent.Flagged(true))))
        assertEquals(Haptic.FLAG_OFF, hapticFor(listOf(GameEvent.Moved, GameEvent.Flagged(false))))
        assertEquals(Haptic.TICK, hapticFor(listOf(GameEvent.Moved)))
        assertNull(hapticFor(emptyList()))
    }
}
