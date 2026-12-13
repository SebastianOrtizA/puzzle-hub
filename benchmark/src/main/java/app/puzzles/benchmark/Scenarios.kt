package app.puzzles.benchmark

import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiDevice

const val TARGET_PACKAGE = "app.puzzles"

/** Pinch in/out and pan across the mock Mines board (the screen shown at launch). */
fun UiDevice.minesGestures() {
    val board = wait(androidx.test.uiautomator.Until.findObject(By.descStartsWith("Mines board")), 5_000)
        ?: error("Mines board not found")
    repeat(3) {
        board.pinchOpen(0.6f, 800)
        board.drag(android.graphics.Point(board.visibleCenter.x - 200, board.visibleCenter.y), 400)
        board.pinchClose(0.6f, 800)
    }
}

/** Open the Slide tab and slide bottom-row tiles left then right, 150 ms apart (slide itself is 100 ms). */
fun UiDevice.slideTiles() {
    wait(androidx.test.uiautomator.Until.findObject(By.text("Slide")), 5_000)?.click() ?: error("Slide tab not found")
    val b = wait(androidx.test.uiautomator.Until.findObject(By.descStartsWith("Slide board")), 5_000)
        ?.visibleBounds ?: error("Slide board not found")
    fun moves() = findObject(By.descStartsWith("Slide board"))?.contentDescription
        ?.substringAfter("by 4, ")?.substringBefore(" moves")?.toIntOrNull()
    val before = moves() ?: 0
    val cell = b.width() / 4
    fun tap(col: Int) {
        click(b.left + col * cell + cell / 2, b.top + 3 * cell + cell / 2)
        Thread.sleep(150)
    }
    // Blank starts at column 3 of the bottom row. Tapping the cell next to it slides that tile in.
    repeat(4) {
        for (c in 2 downTo 0) tap(c)   // blank walks left
        for (c in 1..3) tap(c)         // blank walks back right
    }
    // Self-check: a silent mis-tap would otherwise produce a "passing" benchmark with no slides in it.
    val done = (moves() ?: 0) - before
    check(done >= 24) { "Expected >= 24 slides, board recorded $done" }
}
