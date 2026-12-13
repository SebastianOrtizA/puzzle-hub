package app.puzzles.core.engine.game

/** Zero-based board position. */
data class CellRef(val row: Int, val col: Int)

/** User-facing text as a string-resource [key] plus positional [args]. Never raw text: the UI resolves it per locale. */
data class A11yText(val key: String, val args: List<Int> = emptyList())

/** What TalkBack needs for a state: a board [summary] and, when a cell has focus, its [focus] description. */
data class A11yModel(val summary: A11yText, val focus: A11yText? = null)

/** A suggested move. [reasonKey] is a string-resource key; [cells] are the board cells to highlight. */
data class Hint<out A : Any>(val action: A, val reasonKey: String, val cells: List<CellRef> = emptyList())
