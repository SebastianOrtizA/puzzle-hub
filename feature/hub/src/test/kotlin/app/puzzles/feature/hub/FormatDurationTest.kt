package app.puzzles.feature.hub

import kotlin.test.Test
import kotlin.test.assertEquals

class FormatDurationTest {
    @Test fun formatsMinutesAndSeconds() {
        assertEquals("0:05", formatDuration(5_400))
        assertEquals("12:04", formatDuration(724_000))
    }
}
