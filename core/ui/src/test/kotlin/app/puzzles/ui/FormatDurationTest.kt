package app.puzzles.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatDurationTest {
    @Test fun formatsMinutesAndSeconds() {
        assertEquals("0:05", formatDuration(5_400))
        assertEquals("12:04", formatDuration(724_000))
    }
}
