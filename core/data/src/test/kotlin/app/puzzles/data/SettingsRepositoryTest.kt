package app.puzzles.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/** In-memory store: the real file-backed one cannot rename over an existing file on Windows in unit tests. */
internal class MemoryStore : DataStore<Preferences> {
    private val state = MutableStateFlow(emptyPreferences())
    override val data: Flow<Preferences> = state

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
        val next = transform(state.value)
        state.value = next
        return next
    }
}

class SettingsRepositoryTest {
    @Test fun defaultsWhenNothingStored() = runBlocking {
        assertEquals(Settings(ThemeMode.SYSTEM, haptics = true, sounds = false), SettingsRepository(MemoryStore()).settings.first())
    }

    @Test fun changesAreStoredAndReadBack() = runBlocking {
        val r = SettingsRepository(MemoryStore())
        r.setTheme(ThemeMode.DARK)
        r.setHaptics(false)
        r.setSounds(true)
        r.setFlagWarnings(true)
        assertEquals(Settings(ThemeMode.DARK, haptics = false, sounds = true, flagWarnings = true), r.settings.first())
    }

    @Test fun helpSeenAccumulates() = runBlocking {
        val r = SettingsRepository(MemoryStore())
        r.markHelpSeen("mines")
        r.markHelpSeen("merge")
        r.markHelpSeen("mines")
        assertEquals(setOf("mines", "merge"), r.settings.first().helpSeen)
    }

    @Test fun unknownThemeNameFallsBackToSystem() = runBlocking {
        val store = MemoryStore()
        store.edit { it[stringPreferencesKey("theme")] = "SEPIA" }
        assertEquals(ThemeMode.SYSTEM, SettingsRepository(store).settings.first().theme)
    }
}
