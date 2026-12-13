package app.puzzles.di

import app.puzzles.feature.hub.HubGame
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
    fun switches() = HubGame(id = "switches", nameRes = SwitchesR.string.switches_name, sortOrder = 40)
}
