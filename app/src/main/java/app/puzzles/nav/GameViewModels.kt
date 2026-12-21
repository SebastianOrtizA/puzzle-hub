package app.puzzles.nav

import app.puzzles.core.engine.game.GameEvent
import app.puzzles.data.HubStore
import app.puzzles.data.SaveStore
import app.puzzles.data.SaveWriter
import app.puzzles.data.SessionStore
import app.puzzles.data.stats.StatsRepository
import app.puzzles.games.binary.BinaryAction
import app.puzzles.games.binary.BinaryConfig
import app.puzzles.games.binary.BinaryEngine
import app.puzzles.games.binary.BinaryState
import app.puzzles.games.binary.Difficulty as BinaryDifficulty
import app.puzzles.games.pixel.Difficulty as PixelDifficulty
import app.puzzles.games.pixel.PixelAction
import app.puzzles.games.pixel.PixelConfig
import app.puzzles.games.pixel.PixelEngine
import app.puzzles.games.pixel.PixelState
import app.puzzles.games.solitaire.Draw as SolitaireDraw
import app.puzzles.games.solitaire.SolitaireAction
import app.puzzles.games.solitaire.SolitaireConfig
import app.puzzles.games.solitaire.SolitaireEngine
import app.puzzles.games.solitaire.SolitaireState
import app.puzzles.games.codebreaker.CodeBreakerAction
import app.puzzles.games.codebreaker.CodeBreakerConfig
import app.puzzles.games.codebreaker.CodeBreakerEngine
import app.puzzles.games.codebreaker.CodeBreakerState
import app.puzzles.games.codebreaker.Difficulty as CodeBreakerDifficulty
import app.puzzles.games.killer.Difficulty as KillerDifficulty
import app.puzzles.games.killer.KillerAction
import app.puzzles.games.killer.KillerConfig
import app.puzzles.games.killer.KillerEngine
import app.puzzles.games.killer.KillerState
import app.puzzles.games.stars.Difficulty as StarsDifficulty
import app.puzzles.games.stars.StarsAction
import app.puzzles.games.stars.StarsConfig
import app.puzzles.games.stars.StarsEngine
import app.puzzles.games.stars.StarsState
import app.puzzles.games.freecell.Cells as FreecellCells
import app.puzzles.games.freecell.FreecellAction
import app.puzzles.games.freecell.FreecellConfig
import app.puzzles.games.freecell.FreecellEngine
import app.puzzles.games.freecell.FreecellState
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

/** The three letters that name each game in puzzle codes. Never change one: codes are shared outside the app. */
object GameTags {
    const val SWITCHES = "SWI"
    const val SUDOKU = "SUD"
    const val MINES = "MIN"
    const val MERGE = "MRG"
    const val BINARY = "BIN"
    const val PIXEL = "PXL"
    const val SOLITAIRE = "SOL"
    const val STARS = "STR"
    const val FREECELL = "FRC"
    const val CODEBREAKER = "CBR"
    const val KILLER = "KIL"

    /** The game id a tag names, or null. */
    fun gameOf(tag: String): String? = when (tag) {
        SWITCHES -> "switches"
        SUDOKU -> "sudoku"
        MINES -> "mines"
        MERGE -> "merge"
        BINARY -> "binary"
        PIXEL -> "pixel"
        SOLITAIRE -> "solitaire"
        STARS -> "stars"
        FREECELL -> "freecell"
        CODEBREAKER -> "codebreaker"
        KILLER -> "killer"
        else -> null
    }
}

private const val SWITCHES_SIZE = 5
private const val SWITCHES_DIFFICULTY = "5x5"

private val switchesSpec = GameSpec(
    engine = SwitchesEngine,
    difficultyOf = { _: SwitchesState -> SWITCHES_DIFFICULTY },
    configFor = { SwitchesConfig(SWITCHES_SIZE) },
    defaultDifficulty = SWITCHES_DIFFICULTY,
    codeTag = GameTags.SWITCHES,
    thumbnail = ::switchesThumbnail,
)

private val Difficulty.id get() = name.lowercase()

private val sudokuSpec = GameSpec(
    engine = SudokuEngine,
    difficultyOf = { state: SudokuState -> state.difficulty.id },
    configFor = { id -> SudokuConfig(Difficulty.entries.first { it.id == id }) },
    defaultDifficulty = Difficulty.EASY.id,
    dailyDifficulty = Difficulty.MEDIUM.id,
    codeTag = GameTags.SUDOKU,
    difficulties = Difficulty.entries.map { it.id },
    thumbnail = ::sudokuThumbnail,
)

private val MinesDifficulty.id get() = name.lowercase()

private val minesSpec = GameSpec(
    engine = MinesEngine,
    difficultyOf = { state: MinesState -> state.difficulty.id },
    configFor = { id -> MinesConfig(MinesDifficulty.entries.first { it.id == id }) },
    defaultDifficulty = MinesDifficulty.EASY.id,
    dailyDifficulty = MinesDifficulty.MEDIUM.id,
    codeTag = GameTags.MINES,
    difficulties = MinesDifficulty.entries.map { it.id },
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

private val BinaryDifficulty.id get() = name.lowercase()

private val binarySpec = GameSpec(
    engine = BinaryEngine,
    difficultyOf = { state: BinaryState -> state.difficulty.id },
    configFor = { id -> BinaryConfig(BinaryDifficulty.entries.first { it.id == id }) },
    defaultDifficulty = BinaryDifficulty.EASY.id,
    dailyDifficulty = BinaryDifficulty.MEDIUM.id,
    codeTag = GameTags.BINARY,
    difficulties = BinaryDifficulty.entries.map { it.id },
    thumbnail = ::binaryThumbnail,
)

@HiltViewModel
class BinaryViewModel @Inject constructor(
    store: SaveStore,
    writer: SaveWriter,
    hubStore: HubStore,
    sessions: SessionStore,
    stats: StatsRepository,
) : GameViewModel<BinaryState, BinaryAction, BinaryConfig>(binarySpec, store, writer, hubStore, sessions, stats) {
    fun onNewGame(difficulty: BinaryDifficulty) = onNewGame(difficulty.id)
}

private val Int.mergeId get() = "${this}x$this"

private val mergeSpec = GameSpec(
    engine = MergeEngine,
    difficultyOf = { state: MergeState -> state.size.mergeId },
    configFor = { id -> MergeConfig(id.substringBefore('x').toInt()) },
    defaultDifficulty = MergeConfig().size.mergeId,
    codeTag = GameTags.MERGE,
    difficulties = MergeEngine.SIZES.map { it.mergeId },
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

private val PixelDifficulty.id get() = name.lowercase()

private val pixelSpec = GameSpec(
    engine = PixelEngine,
    difficultyOf = { state: PixelState -> state.difficulty.id },
    configFor = { id -> PixelConfig(PixelDifficulty.entries.first { it.id == id }) },
    defaultDifficulty = PixelDifficulty.EASY.id,
    dailyDifficulty = PixelDifficulty.MEDIUM.id,
    codeTag = GameTags.PIXEL,
    difficulties = PixelDifficulty.entries.map { it.id },
    thumbnail = ::pixelThumbnail,
)

@HiltViewModel
class PixelViewModel @Inject constructor(
    store: SaveStore,
    writer: SaveWriter,
    hubStore: HubStore,
    sessions: SessionStore,
    stats: StatsRepository,
) : GameViewModel<PixelState, PixelAction, PixelConfig>(pixelSpec, store, writer, hubStore, sessions, stats) {
    fun onNewGame(difficulty: PixelDifficulty) = onNewGame(difficulty.id)
}

private val SolitaireDraw.id get() = name.lowercase()

private val solitaireSpec = GameSpec(
    engine = SolitaireEngine,
    difficultyOf = { state: SolitaireState -> state.draw.id },
    configFor = { id -> SolitaireConfig(SolitaireDraw.entries.first { it.id == id }) },
    defaultDifficulty = SolitaireDraw.ONE.id,
    dailyDifficulty = SolitaireDraw.ONE.id,
    codeTag = GameTags.SOLITAIRE,
    difficulties = SolitaireDraw.entries.map { it.id },
    thumbnail = ::solitaireThumbnail,
)

@HiltViewModel
class SolitaireViewModel @Inject constructor(
    store: SaveStore,
    writer: SaveWriter,
    hubStore: HubStore,
    sessions: SessionStore,
    stats: StatsRepository,
) : GameViewModel<SolitaireState, SolitaireAction, SolitaireConfig>(solitaireSpec, store, writer, hubStore, sessions, stats) {
    fun onNewGame(draw: SolitaireDraw) = onNewGame(draw.id)
}

private val StarsDifficulty.id get() = name.lowercase()

private val starsSpec = GameSpec(
    engine = StarsEngine,
    difficultyOf = { state: StarsState -> state.difficulty.id },
    configFor = { id -> StarsConfig(StarsDifficulty.entries.first { it.id == id }) },
    defaultDifficulty = StarsDifficulty.EASY.id,
    dailyDifficulty = StarsDifficulty.MEDIUM.id,
    codeTag = GameTags.STARS,
    difficulties = StarsDifficulty.entries.map { it.id },
    thumbnail = ::starsThumbnail,
)

@HiltViewModel
class StarsViewModel @Inject constructor(
    store: SaveStore,
    writer: SaveWriter,
    hubStore: HubStore,
    sessions: SessionStore,
    stats: StatsRepository,
) : GameViewModel<StarsState, StarsAction, StarsConfig>(starsSpec, store, writer, hubStore, sessions, stats) {
    fun onNewGame(difficulty: StarsDifficulty) = onNewGame(difficulty.id)
}

private val FreecellCells.id get() = name.lowercase()

private val freecellSpec = GameSpec(
    engine = FreecellEngine,
    difficultyOf = { state: FreecellState -> state.mode.id },
    configFor = { id -> FreecellConfig(FreecellCells.entries.first { it.id == id }) },
    defaultDifficulty = FreecellCells.FOUR.id,
    dailyDifficulty = FreecellCells.FOUR.id,
    codeTag = GameTags.FREECELL,
    difficulties = FreecellCells.entries.map { it.id },
    thumbnail = ::freecellThumbnail,
)

@HiltViewModel
class FreecellViewModel @Inject constructor(
    store: SaveStore,
    writer: SaveWriter,
    hubStore: HubStore,
    sessions: SessionStore,
    stats: StatsRepository,
) : GameViewModel<FreecellState, FreecellAction, FreecellConfig>(freecellSpec, store, writer, hubStore, sessions, stats) {
    fun onNewGame(cells: FreecellCells) = onNewGame(cells.id)
}

private val CodeBreakerDifficulty.id get() = name.lowercase()

private val codeBreakerSpec = GameSpec(
    engine = CodeBreakerEngine,
    difficultyOf = { state: CodeBreakerState -> state.difficulty.id },
    configFor = { id -> CodeBreakerConfig(CodeBreakerDifficulty.entries.first { it.id == id }) },
    defaultDifficulty = CodeBreakerDifficulty.EASY.id,
    dailyDifficulty = CodeBreakerDifficulty.MEDIUM.id,
    codeTag = GameTags.CODEBREAKER,
    difficulties = CodeBreakerDifficulty.entries.map { it.id },
    isLost = { it.isLost },
    thumbnail = ::codeBreakerThumbnail,
)

@HiltViewModel
class CodeBreakerViewModel @Inject constructor(
    store: SaveStore,
    writer: SaveWriter,
    hubStore: HubStore,
    sessions: SessionStore,
    stats: StatsRepository,
) : GameViewModel<CodeBreakerState, CodeBreakerAction, CodeBreakerConfig>(codeBreakerSpec, store, writer, hubStore, sessions, stats) {
    fun onNewGame(difficulty: CodeBreakerDifficulty) = onNewGame(difficulty.id)
}

private val KillerDifficulty.id get() = name.lowercase()

private val killerSpec = GameSpec(
    engine = KillerEngine,
    difficultyOf = { state: KillerState -> state.difficulty.id },
    configFor = { id -> KillerConfig(KillerDifficulty.entries.first { it.id == id }) },
    defaultDifficulty = KillerDifficulty.EASY.id,
    dailyDifficulty = KillerDifficulty.MEDIUM.id,
    codeTag = GameTags.KILLER,
    difficulties = KillerDifficulty.entries.map { it.id },
    thumbnail = ::killerThumbnail,
)

@HiltViewModel
class KillerViewModel @Inject constructor(
    store: SaveStore,
    writer: SaveWriter,
    hubStore: HubStore,
    sessions: SessionStore,
    stats: StatsRepository,
) : GameViewModel<KillerState, KillerAction, KillerConfig>(killerSpec, store, writer, hubStore, sessions, stats) {
    fun onNewGame(difficulty: KillerDifficulty) = onNewGame(difficulty.id)
}
