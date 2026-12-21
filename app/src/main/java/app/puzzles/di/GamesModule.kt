package app.puzzles.di

import app.puzzles.data.Thumbnail
import app.puzzles.feature.hub.HubGame
import app.puzzles.games.binary.Difficulty as BinaryDifficulty
import app.puzzles.games.binary.ui.R as BinaryR
import app.puzzles.games.binary.ui.nameRes as binaryNameRes
import app.puzzles.games.freecell.Cells as FreecellCells
import app.puzzles.games.freecell.ui.R as FreecellR
import app.puzzles.games.freecell.ui.nameRes as freecellNameRes
import app.puzzles.games.codebreaker.Difficulty as CodeBreakerDifficulty
import app.puzzles.games.codebreaker.ui.R as CodeBreakerR
import app.puzzles.games.killer.Difficulty as KillerDifficulty
import app.puzzles.games.killer.ui.R as KillerR
import app.puzzles.games.killer.ui.nameRes as killerNameRes
import app.puzzles.games.codebreaker.ui.nameRes as codeBreakerNameRes
import app.puzzles.games.stars.Difficulty as StarsDifficulty
import app.puzzles.games.stars.ui.R as StarsR
import app.puzzles.games.stars.ui.nameRes as starsNameRes
import app.puzzles.games.merge.ui.R as MergeR
import app.puzzles.games.mines.Difficulty as MinesDifficulty
import app.puzzles.games.mines.ui.nameRes
import app.puzzles.games.pixel.Difficulty as PixelDifficulty
import app.puzzles.games.pixel.ui.R as PixelR
import app.puzzles.games.pixel.ui.nameRes as pixelNameRes
import app.puzzles.games.solitaire.Draw as SolitaireDraw
import app.puzzles.games.solitaire.ui.R as SolitaireR
import app.puzzles.games.solitaire.ui.nameRes as solitaireNameRes
import app.puzzles.games.mines.ui.R as MinesR
import app.puzzles.games.sudoku.Difficulty
import app.puzzles.games.sudoku.ui.nameRes
import app.puzzles.games.sudoku.ui.R as SudokuR
import app.puzzles.games.switches.ui.R as SwitchesR
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

private const val SUDOKU_SAMPLE =
    "o..x....." + "...o..o.." + ".o.....x." + "o...x...o" + "..x.o.x.." + "x...o...o" + ".x.....o." + "..o..x..." + ".....o..x"

/** One `@IntoSet` line per game: the Hub lists whatever is registered here. */
@Module
@InstallIn(SingletonComponent::class)
object GamesModule {
    @Provides @IntoSet
    fun sudoku() = HubGame(
        id = "sudoku",
        nameRes = SudokuR.string.sudoku_name,
        sortOrder = 10,
        thumbnail = Thumbnail(width = 9, cells = SUDOKU_SAMPLE, block = 3),
        accent = { it.gameSudoku },
        difficultyNames = Difficulty.entries.associate { it.name.lowercase() to it.nameRes },
    )

    @Provides @IntoSet
    fun killer() = HubGame(
        id = "killer",
        nameRes = KillerR.string.killer_name,
        sortOrder = 15,
        thumbnail = Thumbnail(width = 9, cells = SUDOKU_SAMPLE, block = 3),
        accent = { it.gameKiller },
        difficultyNames = KillerDifficulty.entries.associate { it.name.lowercase() to it.killerNameRes },
    )

    @Provides @IntoSet
    fun mines() = HubGame(
        id = "mines",
        nameRes = MinesR.string.mines_name,
        sortOrder = 20,
        thumbnail = Thumbnail(width = 6, cells = "cccccc" + "cfxxcc" + "cx..xc" + "xx..xf" + "....xc" + "..xxcc"),
        accent = { it.gameMines },
        difficultyNames = MinesDifficulty.entries.associate { it.name.lowercase() to it.nameRes },
    )

    @Provides @IntoSet
    fun merge() = HubGame(
        id = "merge",
        nameRes = MergeR.string.merge_name,
        sortOrder = 30,
        thumbnail = Thumbnail(width = 4, cells = "...." + ".1.." + "21.." + "5431"),
        accent = { it.gameMerge },
        timed = false,
    )

    @Provides @IntoSet
    fun switches() = HubGame(
        id = "switches",
        nameRes = SwitchesR.string.switches_name,
        sortOrder = 40,
        thumbnail = Thumbnail(width = 5, cells = "..#.." + ".###." + "##.##" + ".###." + "..#.."),
        accent = { it.gameSwitches },
    )

    @Provides @IntoSet
    fun binary() = HubGame(
        id = "binary",
        nameRes = BinaryR.string.binary_name,
        sortOrder = 50,
        thumbnail = Thumbnail(width = 6, cells = "o.x..." + ".o..xo" + "x.o..." + "..xo.x" + "o....o" + ".xo..."),
        accent = { it.gameBinary },
        difficultyNames = BinaryDifficulty.entries.associate { it.name.lowercase() to it.binaryNameRes },
    )

    @Provides @IntoSet
    fun pixel() = HubGame(
        id = "pixel",
        nameRes = PixelR.string.pixel_name,
        sortOrder = 60,
        thumbnail = Thumbnail(width = 5, cells = ".o.o." + "ooooo" + "ooooo" + ".ooo." + "..o.."),
        accent = { it.gamePixel },
        difficultyNames = PixelDifficulty.entries.associate { it.name.lowercase() to it.pixelNameRes },
    )

    @Provides @IntoSet
    fun freecell() = HubGame(
        id = "freecell",
        nameRes = FreecellR.string.freecell_name,
        sortOrder = 75,
        thumbnail = Thumbnail(width = 8, cells = "cx..cx.." + "cxx.cxx." + "cxxxcxxx" + "cxxxcxxx" + ".xxx.xxx"),
        accent = { it.gameFreecell },
        difficultyNames = FreecellCells.entries.associate { it.name.lowercase() to it.freecellNameRes },
    )

    @Provides @IntoSet
    fun codeBreaker() = HubGame(
        id = "codebreaker",
        nameRes = CodeBreakerR.string.codebreaker_name,
        sortOrder = 90,
        thumbnail = Thumbnail(width = 4, cells = "cccc" + "xxxx" + "xxxx" + "xxxx" + "...." + "...."),
        accent = { it.gameCodebreaker },
        difficultyNames = CodeBreakerDifficulty.entries.associate { it.name.lowercase() to it.codeBreakerNameRes },
    )

    @Provides @IntoSet
    fun stars() = HubGame(
        id = "stars",
        nameRes = StarsR.string.stars_name,
        sortOrder = 80,
        thumbnail = Thumbnail(width = 5, cells = "o...." + "...o." + ".o..." + "....o" + "..o.."),
        accent = { it.gameStars },
        difficultyNames = StarsDifficulty.entries.associate { it.name.lowercase() to it.starsNameRes },
    )

    @Provides @IntoSet
    fun solitaire() = HubGame(
        id = "solitaire",
        nameRes = SolitaireR.string.solitaire_name,
        sortOrder = 70,
        thumbnail = Thumbnail(width = 7, cells = "x......" + "cx....." + "ccx...." + "cccx..." + "ccccx.." + "cccccx." + "ccccccx"),
        accent = { it.gameSolitaire },
        difficultyNames = SolitaireDraw.entries.associate { it.name.lowercase() to it.solitaireNameRes },
    )
}
