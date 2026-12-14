package app.puzzles.nav

import app.puzzles.core.engine.game.GameEvent
import app.puzzles.data.HubStore
import app.puzzles.data.SaveStore
import app.puzzles.data.SaveWriter
import app.puzzles.data.SessionStore
import app.puzzles.data.stats.StatsRepository
import app.puzzles.games.merge.MergeAction
import app.puzzles.games.merge.MergeConfig
import app.puzzles.games.merge.MergeEngine
import app.puzzles.games.merge.MergeState
import app.puzzles.games.mines.MinesAction
import app.puzzles.games.mines.MinesConfig
import app.puzzles.games.mines.MinesEngine
import app.puzzles.games.mines.MinesState
import app.puzzles.games.mines.Difficulty as MinesDifficulty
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
    thumbnail = ::switchesThumbnail,
)

private val Difficulty.id get() = name.lowercase()

private val sudokuSpec = GameSpec(
    engine = SudokuEngine,
    difficultyOf = { state: SudokuState -> state.difficulty.id },
    configFor = { id -> SudokuConfig(Difficulty.entries.first { it.id == id }) },
    defaultDifficulty = Difficulty.EASY.id,
    dailyDifficulty = Difficulty.MEDIUM.id,
    thumbnail = ::sudokuThumbnail,
)

private val MinesDifficulty.id get() = name.lowercase()

private val minesSpec = GameSpec(
    engine = MinesEngine,
    difficultyOf = { state: MinesState -> state.difficulty.id },
    configFor = { id -> MinesConfig(MinesDifficulty.entries.first { it.id == id }) },
    defaultDifficulty = MinesDifficulty.EASY.id,
    dailyDifficulty = MinesDifficulty.MEDIUM.id,
    // The daily opens in the middle, so that everyone gets the same board.
    prepare = { board, daily, isActive ->
        if (daily) MinesEngine.start(board, board.height / 2 * board.width + board.width / 2, isActive).state else board
    },
    isLost = { it.isLost },
    isStarted = { it.isStarted },
    awaitsFirstMove = { !it.isStarted },
    thumbnail = ::minesThumbnail,
)

@HiltViewModel
class MinesViewModel @Inject constructor(
    store: SaveStore,
    writer: SaveWriter,
    hubStore: HubStore,
    sessions: SessionStore,
    stats: StatsRepository,
) : GameViewModel<MinesState, MinesAction, MinesConfig>(minesSpec, store, writer, hubStore, sessions, stats) {
    fun onNewGame(difficulty: MinesDifficulty) = onNewGame(difficulty.id)

    fun onFirstTap(cell: Int, onEvents: (List<GameEvent>) -> Unit) =
        onOpeningMove({ board, isActive -> MinesEngine.start(board, cell, isActive) }, onEvents)
}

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

private val Int.mergeId get() = "${this}x$this"

private val mergeSpec = GameSpec(
    engine = MergeEngine,
    difficultyOf = { state: MergeState -> state.size.mergeId },
    configFor = { id -> MergeConfig(id.substringBefore('x').toInt()) },
    defaultDifficulty = MergeConfig().size.mergeId,
    isLost = { MergeEngine.isOver(it) },
    // Play goes on after the 2048 tile, so the result waits for the game to end or be left.
    winEndsGame = false,
    score = { it.score },
    thumbnail = ::mergeThumbnail,
)

@HiltViewModel
class MergeViewModel @Inject constructor(
    store: SaveStore,
    writer: SaveWriter,
    hubStore: HubStore,
    sessions: SessionStore,
    stats: StatsRepository,
) : GameViewModel<MergeState, MergeAction, MergeConfig>(mergeSpec, store, writer, hubStore, sessions, stats) {
    fun onNewSize(size: Int) = onNewGame(size.mergeId)
}
