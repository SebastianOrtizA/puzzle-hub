package app.puzzles.nav

import app.puzzles.data.Thumbnail
import app.puzzles.games.binary.BinaryState
import app.puzzles.games.stars.StarsState
import app.puzzles.games.codebreaker.CodeBreakerState
import app.puzzles.games.killer.KillerState
import app.puzzles.games.freecell.FreecellState
import app.puzzles.games.merge.MergeState
import app.puzzles.games.mines.MinesState
import app.puzzles.games.pixel.PixelState
import app.puzzles.games.solitaire.SolitaireState
import app.puzzles.games.sudoku.SudokuState
import app.puzzles.games.switches.SwitchesState

private const val SUDOKU_SIDE = 9
private const val SUDOKU_BOX = 3
private const val TOP_RANK = 9

/*
 * The boards as the Hub draws them; see [Thumbnail] for the codes. Only what the player can see goes in.
 */

internal fun switchesThumbnail(state: SwitchesState) =
    Thumbnail(state.size, state.lit.joinToString("") { if (it) "#" else "." })

internal fun sudokuThumbnail(state: SudokuState): Thumbnail {
    val cells = CharArray(state.values.size) {
        when {
            state.givens[it] != 0 -> 'o'
            state.values[it] != 0 -> 'x'
            else -> '.'
        }
    }
    return Thumbnail(SUDOKU_SIDE, String(cells), block = SUDOKU_BOX)
}

/** Opened numbers are marks and opened blanks are empty. */
internal fun minesThumbnail(state: MinesState): Thumbnail {
    val cells = CharArray(state.cellCount) {
        when {
            it in state.flags -> 'f'
            it !in state.revealed -> 'c'
            state.number(it) > 0 -> 'x'
            else -> '.'
        }
    }
    return Thumbnail(state.width, String(cells))
}

/** A tile's rank is its power of two, capped at 9. */
internal fun mergeThumbnail(state: MergeState) =
    Thumbnail(state.size, state.cells.joinToString("") { if (it == 0) "." else it.coerceAtMost(TOP_RANK).toString() })

/** Givens are marks, entries are lighter marks. */
internal fun binaryThumbnail(state: BinaryState) = Thumbnail(
    state.size,
    state.values.indices.joinToString("") { if (state.givens[it] != 0) "o" else if (state.values[it] != 0) "x" else "." },
)

/** Filled cells are marks; crosses and undecided cells are blank. */
internal fun pixelThumbnail(state: PixelState) =
    Thumbnail(state.size, state.values.joinToString("") { if (it == PixelState.FILLED) "o" else "." })

/** One column per pile, top of the pile last: covered cards and open cards. */
internal fun solitaireThumbnail(state: SolitaireState): Thumbnail {
    val rows = state.tableau.maxOf { it.size }.coerceAtLeast(1)
    val cells = StringBuilder()
    for (row in 0 until rows) {
        for (pile in state.tableau.indices) {
            cells.append(
                when {
                    row >= state.tableau[pile].size -> '.'
                    row < state.down[pile] -> 'c'
                    else -> 'x'
                },
            )
        }
    }
    return Thumbnail(state.tableau.size, cells.toString())
}

/** Stars are marks; everything else is blank. */
internal fun starsThumbnail(state: StarsState) =
    Thumbnail(state.size, state.marks.joinToString("") { if (it == StarsState.STAR) "o" else "." })

/** One column per pile (the last one is the top): cards in the piles; the free cells and foundations are left out. */
internal fun freecellThumbnail(state: FreecellState): Thumbnail {
    val rows = state.tableau.maxOf { it.size }.coerceAtLeast(1)
    val cells = StringBuilder()
    for (row in 0 until rows) {
        for (pile in state.tableau.indices) cells.append(if (row < state.tableau[pile].size) 'x' else '.')
    }
    return Thumbnail(state.tableau.size, cells.toString())
}

/** The hidden code on the first row, then one row of pegs per guess. */
internal fun codeBreakerThumbnail(state: CodeBreakerState): Thumbnail {
    val pegs = state.difficulty.pegs
    val cells = StringBuilder("c".repeat(pegs))
    for (row in 0 until state.difficulty.maxGuesses) cells.append((if (row < state.guesses.size) "x" else ".").repeat(pegs))
    return Thumbnail(pegs, cells.toString())
}

/** Givens (cages of one cell) are marks, entries are lighter marks. */
internal fun killerThumbnail(state: KillerState): Thumbnail {
    val cells = CharArray(state.values.size) {
        when {
            state.givens[it] != 0 -> 'o'
            state.values[it] != 0 -> 'x'
            else -> '.'
        }
    }
    return Thumbnail(SUDOKU_SIDE, String(cells), block = SUDOKU_BOX)
}
