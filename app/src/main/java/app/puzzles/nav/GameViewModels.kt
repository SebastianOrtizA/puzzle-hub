package app.puzzles.nav

import app.puzzles.data.HubStore
import app.puzzles.data.SaveStore
import app.puzzles.data.SaveWriter
import app.puzzles.data.SessionStore
import app.puzzles.data.stats.StatsRepository
import app.puzzles.games.switches.SwitchesAction
import app.puzzles.games.switches.SwitchesConfig
import app.puzzles.games.switches.SwitchesEngine
import app.puzzles.games.switches.SwitchesState
import app.puzzles.games.sudoku.Difficulty
import app.puzzles.games.sudoku.SudokuAction
import app.puzzles.games.sudoku.SudokuConfig
import app.puzzles.games.sudoku.SudokuEngine
import app.puzzles.games.sudoku.SudokuState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

private const val SWITCHES_SIZE = 5
private const val SWITCHES_DIFFICULTY = "5x5"

private val switchesSpec = GameSpec(
    engine = SwitchesEngine,
    difficultyOf = { _: SwitchesState -> SWITCHES_DIFFICULTY },
    configFor = { SwitchesConfig(SWITCHES_SIZE) },
    defaultDifficulty = SWITCHES_DIFFICULTY,
)

private val Difficulty.id get() = name.lowercase()

private val sudokuSpec = GameSpec(
    engine = SudokuEngine,
    difficultyOf = { state: SudokuState -> state.difficulty.id },
    configFor = { id -> SudokuConfig(Difficulty.entries.first { it.id == id }) },
    defaultDifficulty = Difficulty.EASY.id,
    dailyDifficulty = Difficulty.MEDIUM.id,
)

@HiltViewModel
class SwitchesViewModel @Inject constructor(
    store: SaveStore,
    writer: SaveWriter,
    hubStore: HubStore,
    sessions: SessionStore,
    stats: StatsRepository,
) : GameViewModel<SwitchesState, SwitchesAction, SwitchesConfig>(switchesSpec, store, writer, hubStore, sessions, stats) {
    fun onNewGame() = onNewGame(SWITCHES_DIFFICULTY)
}

@HiltViewModel
class SudokuViewModel @Inject constructor(
    store: SaveStore,
    writer: SaveWriter,
    hubStore: HubStore,
    sessions: SessionStore,
    stats: StatsRepository,
) : GameViewModel<SudokuState, SudokuAction, SudokuConfig>(sudokuSpec, store, writer, hubStore, sessions, stats) {
    fun onNewGame(difficulty: Difficulty) = onNewGame(difficulty.id)
}
