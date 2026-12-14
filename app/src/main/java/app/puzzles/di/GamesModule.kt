package app.puzzles.di

import app.puzzles.feature.hub.HubGame
import app.puzzles.games.merge.ui.R as MergeR
import app.puzzles.games.mines.Difficulty as MinesDifficulty
import app.puzzles.games.mines.ui.nameRes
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

/** One `@IntoSet` line per game: the Hub lists whatever is registered here. */
@Module
@InstallIn(SingletonComponent::class)
object GamesModule {
    @Provides @IntoSet
    fun sudoku() = HubGame(
        id = "sudoku",
        nameRes = SudokuR.string.sudoku_name,
        sortOrder = 10,
        difficultyNames = Difficulty.entries.associate { it.name.lowercase() to it.nameRes },
    )

    @Provides @IntoSet
    fun mines() = HubGame(
        id = "mines",
        nameRes = MinesR.string.mines_name,
        sortOrder = 20,
        difficultyNames = MinesDifficulty.entries.associate { it.name.lowercase() to it.nameRes },
    )

    @Provides @IntoSet
    fun merge() = HubGame(id = "merge", nameRes = MergeR.string.merge_name, sortOrder = 30)

    @Provides @IntoSet
    fun switches() = HubGame(id = "switches", nameRes = SwitchesR.string.switches_name, sortOrder = 40)
}
