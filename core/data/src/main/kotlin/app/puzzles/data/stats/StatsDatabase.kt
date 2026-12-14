package app.puzzles.data.stats

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [GameResult::class], version = 2, exportSchema = true, autoMigrations = [AutoMigration(from = 1, to = 2)])
abstract class StatsDatabase : RoomDatabase() {
    abstract fun results(): GameResultDao

    companion object {
        /** Opened lazily by Room on first query, so it never slows cold start. */
        fun create(context: Context): StatsDatabase =
            Room.databaseBuilder(context.applicationContext, StatsDatabase::class.java, "stats.db").build()
    }
}
