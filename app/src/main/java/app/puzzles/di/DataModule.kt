package app.puzzles.di

import android.content.Context
import app.puzzles.data.HubStore
import app.puzzles.data.SaveStore
import app.puzzles.data.SaveWriter
import app.puzzles.data.SessionStore
import app.puzzles.data.BackupService
import app.puzzles.data.SettingsRepository
import app.puzzles.data.createSettingsRepository
import app.puzzles.data.stats.StatsDatabase
import app.puzzles.data.stats.StatsRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    @Provides @Singleton
    fun saveStore(@ApplicationContext context: Context) = SaveStore(context.filesDir)

    @Provides @Singleton
    fun hubStore(@ApplicationContext context: Context) = HubStore(context.filesDir)

    @Provides @Singleton
    fun sessionStore(@ApplicationContext context: Context) = SessionStore(context.filesDir)

    /** Lives as long as the process, so the last move is written even after the screen is gone. */
    @Provides @Singleton
    fun saveWriter(store: SaveStore) = SaveWriter(CoroutineScope(SupervisorJob()), store)

    /** Room opens the file lazily on the first query, so this costs nothing at cold start. */
    @Provides @Singleton
    fun statsRepository(@ApplicationContext context: Context) = StatsRepository(StatsDatabase.create(context).results())

    @Provides @Singleton
    fun settingsRepository(@ApplicationContext context: Context) = createSettingsRepository(context)

    @Provides @Singleton
    fun backupService(stats: StatsRepository, settings: SettingsRepository) = BackupService(stats, settings)
}
