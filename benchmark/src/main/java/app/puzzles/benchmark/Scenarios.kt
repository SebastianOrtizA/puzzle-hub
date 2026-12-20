package app.puzzles.benchmark

import android.graphics.Point
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until

const val TARGET_PACKAGE = "com.sebastianortiz.puzzlehub"

private const val WAIT_MS = 5_000L
private const val BOARD_WAIT_MS = 20_000L
private const val SETTLE_MS = 700L
private const val DEAL_WAIT_MS = 60_000L
/** A tile counts as reachable when its centre is above this share of the screen height, clear of the gesture bar. */
private const val TILE_REACH = 0.8f
private const val SWIPES = 40
private const val SWIPE_STEPS = 10
private const val MERGE_SIZE = 4
private const val SUDOKU_TAPS = 40
private const val SWITCHES_SIZE = 5
private const val SWITCHES_TAPS = 60

/** Brings the Hub to the front from wherever the app was left, opens [game] and waits until its board is on screen. */
fun UiDevice.openGame(game: String, boardMarker: androidx.test.uiautomator.BySelector) {
    var backs = 0
    while (!hasObject(By.text("All games")) && backs++ < 3) {
        pressBack()
        waitForIdle()
    }
    // The tile may be below the fold: scroll the Hub until it shows.
    var scrolls = 0
    while ((findObject(By.text(game))?.visibleCenter?.y ?: Int.MAX_VALUE) > displayHeight * TILE_REACH && scrolls++ < 4) {
        swipe(displayWidth / 2, displayHeight * 3 / 4, displayWidth / 2, displayHeight / 4, SWIPE_STEPS * 2)
        waitForIdle()
    }
    // Let a fling settle: a tap during it can miss the tile.
    Thread.sleep(SETTLE_MS)
    (findObject(By.text(game)) ?: error("$game tile not found on the Hub")).click()
    // The first visit opens the how-to sheet over the board.
    val deadline = System.currentTimeMillis() + BOARD_WAIT_MS
    while (!hasObject(boardMarker)) {
        findObject(By.text("Got it"))?.click()
        check(System.currentTimeMillis() < deadline) {
            "$game board did not appear; on screen: " + findObjects(By.pkg(TARGET_PACKAGE)).take(25).joinToString { it.text ?: it.contentDescription.orEmpty() }
        }
        waitForIdle()
    }
}

/** Starts a new game from the menu, so every iteration plays a fresh board (a lost or stuck one would hide the animation). */
private fun UiDevice.startNewGame(label: String) {
    (wait(Until.findObject(By.desc("More options")), WAIT_MS) ?: error("Menu button not found")).click()
    wait(Until.hasObject(By.text("New game")), WAIT_MS)
    // The level also shows in the top bar behind the sheet, so take the last match.
    (findObjects(By.text(label)).lastOrNull() ?: error("New game entry $label not found")).click()
    waitForIdle()
}

/** The biggest board: 16 by 30. */
fun UiDevice.openMines() {
    openGame("Mines", By.descStartsWith("Minefield"))
    startNewGame("Expert")
}

fun UiDevice.openMerge() {
    openGame("Merge", By.descStartsWith("Row 1, column 1,"))
    startNewGame("4\u00d74")
}

/** Starts the game with a tap, then pinches in, pans and pinches out three times. Run after [openMines]. */
fun UiDevice.minesGestures() {
    val board = wait(Until.findObject(By.descStartsWith("Minefield")), WAIT_MS) ?: error("Mines board not found")
    // A real, started board: the first tap generates it and opens an area.
    board.click()
    waitForIdle()
    // Zooming in makes the cells bigger. (Counting cells is no use: some devices keep off-screen cells in the tree.)
    fun cellWidth() = findObjects(By.descStartsWith("Row ")).mapNotNull { runCatching { it.visibleBounds.width() }.getOrNull() }.maxOrNull() ?: 0
    val before = cellWidth()
    repeat(3) {
        board.pinchOpen(0.6f, 800)
        if (it == 0) {
            waitForIdle()
            Thread.sleep(500)
            val after = cellWidth()
            check(after > before) { "Pinch did not zoom the board (cell width $before px -> $after px)" }
        }
        board.drag(Point(board.visibleCenter.x - 200, board.visibleCenter.y), 400)
        board.pinchClose(0.6f, 800)
    }
}

/** Swipes the Merge board left, up, right, down in turn, with a short pause so each 100 ms slide finishes. Run after [openMerge]. */
fun UiDevice.mergeSwipes() {
    val first = wait(Until.findObject(By.descStartsWith("Row 1, column 1,")), WAIT_MS) ?: error("Merge board not found")
    val cell = first.visibleBounds
    val size = cell.height()
    val left = cell.left
    val top = cell.top
    val span = size * MERGE_SIZE
    val centre = Point(left + span / 2, top + span / 2)
    val reach = span / 3
    fun board() = (1..MERGE_SIZE).joinToString { r -> (1..MERGE_SIZE).joinToString { c -> findObject(By.descStartsWith("Row $r, column $c,"))?.contentDescription.orEmpty() } }
    val before = board()
    repeat(SWIPES) {
        val (dx, dy) = when (it % 4) {
            0 -> -reach to 0
            1 -> 0 to -reach
            2 -> reach to 0
            else -> 0 to reach
        }
        swipe(centre.x - dx, centre.y - dy, centre.x + dx, centre.y + dy, SWIPE_STEPS)
        Thread.sleep(150)
    }
    // A silent mis-swipe would otherwise produce a "passing" benchmark with no slides in it.
    check(board() != before) { "No swipe changed the Merge board" }
}

fun UiDevice.openSudoku() {
    openGame("Sudoku", By.descStartsWith("Row 1, column 1,"))
    startNewGame("Medium")
}

/** Taps an empty cell, then a digit, over and over: selection, placement, conflict marking and the digit counts redraw each time. Run after [openSudoku]. */
fun UiDevice.sudokuTaps() {
    wait(Until.hasObject(By.descStartsWith("Row 1, column 1,")), WAIT_MS) ?: error("Sudoku board not found")
    fun summary() = findObjects(By.descStartsWith("Row ")).joinToString { it.contentDescription.orEmpty() }
    val before = summary()
    var placed = 0
    repeat(SUDOKU_TAPS) {
        val cell = findObjects(By.descContains(", empty")).firstOrNull() ?: return@repeat
        val clicked = runCatching { cell.click() }.isSuccess
        waitForIdle()
        val digits = findObjects(By.descContains(" left"))
        val digit = digits.getOrNull(it % digits.size.coerceAtLeast(1))
        if (clicked && digit != null && runCatching { digit.click() }.isSuccess) placed++
        waitForIdle()
    }
    check(placed > 0 && summary() != before) { "No digit was placed on the Sudoku board" }
}

fun UiDevice.openSwitches() {
    openGame("Switches", By.descStartsWith("Row 1, column 1,"))
    // One difficulty only, so the menu holds a single "New game" button.
    startNewGame("New game")
}

/** Taps the cells of the 5 by 5 board in turn, so every tap flips a switch and its neighbours. Run after [openSwitches]. */
fun UiDevice.switchesTaps() {
    wait(Until.hasObject(By.descStartsWith("Row 1, column 1,")), WAIT_MS) ?: error("Switches board not found")
    fun board() = (1..SWITCHES_SIZE).joinToString { r ->
        (1..SWITCHES_SIZE).joinToString { c -> findObject(By.descStartsWith("Row $r, column $c,"))?.contentDescription.orEmpty() }
    }
    val before = board()
    repeat(SWITCHES_TAPS) {
        val r = it / SWITCHES_SIZE % SWITCHES_SIZE + 1
        val c = it % SWITCHES_SIZE + 1
        runCatching { findObject(By.descStartsWith("Row $r, column $c,"))?.click() }
        waitForIdle()
    }
    check(board() != before) { "No tap changed the Switches board" }
}

/** Not 25: drawing through 24 cards and the recycle brings the stock back to where it started, which would hide whether anything happened. */
private const val SOLITAIRE_ROUNDS = 30
private const val PILES = 7
private const val DRAG_SPEED = 600

fun UiDevice.openSolitaire() {
    openGame("Solitaire", By.descStartsWith("Stock"))
    startNewGame("Draw 1")
    // Dealing takes seconds and taps are ignored meanwhile: draw once and wait until that has an effect.
    val deadline = System.currentTimeMillis() + DEAL_WAIT_MS
    fun stock() = findObject(By.descStartsWith("Stock"))?.contentDescription.orEmpty()
    while (true) {
        val before = stock()
        findObject(By.descStartsWith("Stock"))?.let { click(it.visibleCenter.x, it.visibleCenter.y) }
        waitForIdle()
        if (stock() != before) break
        check(System.currentTimeMillis() < deadline) { "The Solitaire deal did not finish" }
        Thread.sleep(SETTLE_MS)
    }
}

/**
 * Draws from the stock and drags the top card of one pile over the next one, round after round, so the board redraws for
 * taps, for a card following the finger and for drops (a drop onto a pile that does not take the card just snaps back,
 * which is the same drawing work). Run after [openSolitaire].
 */
fun UiDevice.solitaireMoves() {
    wait(Until.hasObject(By.descStartsWith("Stock")), WAIT_MS) ?: error("Solitaire board not found")
    fun board() = findObjects(By.descStartsWith("Pile ")).joinToString { it.contentDescription.orEmpty() } +
        findObjects(By.descStartsWith("Waste")).joinToString { it.contentDescription.orEmpty() }
    val before = board()
    repeat(SOLITAIRE_ROUNDS) {
        findObject(By.descStartsWith("Stock"))?.let { stock ->
            click(stock.visibleCenter.x, stock.visibleCenter.y)
        }
        waitForIdle()
        val from = findObjects(By.descStartsWith("Pile ${it % PILES + 1},")).lastOrNull()
        val to = findObjects(By.descStartsWith("Pile ${(it + 1) % PILES + 1},")).lastOrNull() ?: findObject(By.descStartsWith("Pile ${(it + 1) % PILES + 1}"))
        if (from != null && to != null) runCatching { from.drag(to.visibleCenter, DRAG_SPEED) }
        waitForIdle()
    }
    check(board() != before) { "No move changed the Solitaire board: " + findObjects(By.pkg(TARGET_PACKAGE)).take(30).joinToString { it.text ?: it.contentDescription.orEmpty() } }
}
