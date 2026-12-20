package app.puzzles.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

@Serializable
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** User settings. Defaults apply until the user changes something: haptics on, sounds off (see docs/design.md). */
@Serializable
data class Settings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    /** Stronger text and board lines (7:1 text); works with light and dark. */
    val highContrast: Boolean = false,
    val haptics: Boolean = true,
    val sounds: Boolean = false,
    /** Mines: mark opened numbers that have more flags around them than they count. */
    val flagWarnings: Boolean = false,
    /** Mines: start zoomed in so that cells are at least 48 dp, and pan to reach the rest. */
    val largeCells: Boolean = false,
    val showTimer: Boolean = true,
    /** A technique tip above the board where the screen has room for it. */
    val showTips: Boolean = true,
    /** Zen mode: no timer and nothing recorded in the statistics. */
    val zen: Boolean = false,
    /** Mirrors one-handed controls (Mines: Flag on the left, Reveal on the right). */
    val leftHanded: Boolean = false,
    /** Ids of the games whose How to play sheet has been shown once. */
    val helpSeen: Set<String> = emptySet(),
)

/** Settings over a Preferences [DataStore]. The store is created by the app (one instance per file). */
class SettingsRepository(private val store: DataStore<Preferences>) {
    val settings: Flow<Settings> = store.data.map { p ->
        Settings(
            theme = p[THEME]?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } } ?: ThemeMode.SYSTEM,
            highContrast = p[HIGH_CONTRAST] ?: false,
            haptics = p[HAPTICS] ?: true,
            sounds = p[SOUNDS] ?: false,
            flagWarnings = p[FLAG_WARNINGS] ?: false,
            largeCells = p[LARGE_CELLS] ?: false,
            showTimer = p[SHOW_TIMER] ?: true,
            showTips = p[SHOW_TIPS] ?: true,
            zen = p[ZEN] ?: false,
            leftHanded = p[LEFT_HANDED] ?: false,
            helpSeen = p[HELP_SEEN] ?: emptySet(),
        )
    }

    suspend fun setTheme(mode: ThemeMode) {
        store.edit { it[THEME] = mode.name }
    }

    suspend fun setHighContrast(enabled: Boolean) {
        store.edit { it[HIGH_CONTRAST] = enabled }
    }

    suspend fun setHaptics(enabled: Boolean) {
        store.edit { it[HAPTICS] = enabled }
    }

    suspend fun setSounds(enabled: Boolean) {
        store.edit { it[SOUNDS] = enabled }
    }

    suspend fun setFlagWarnings(enabled: Boolean) {
        store.edit { it[FLAG_WARNINGS] = enabled }
    }

    suspend fun setLargeCells(enabled: Boolean) {
        store.edit { it[LARGE_CELLS] = enabled }
    }

    suspend fun setLeftHanded(enabled: Boolean) {
        store.edit { it[LEFT_HANDED] = enabled }
    }

    suspend fun setShowTimer(enabled: Boolean) {
        store.edit { it[SHOW_TIMER] = enabled }
    }

    suspend fun setShowTips(enabled: Boolean) {
        store.edit { it[SHOW_TIPS] = enabled }
    }

    suspend fun setZen(enabled: Boolean) {
        store.edit { it[ZEN] = enabled }
    }

    /** Replaces every setting with [s] (restoring a backup). Games whose help was seen stay seen. */
    suspend fun restore(s: Settings) {
        store.edit {
            it[THEME] = s.theme.name
            it[HIGH_CONTRAST] = s.highContrast
            it[HAPTICS] = s.haptics
            it[SOUNDS] = s.sounds
            it[FLAG_WARNINGS] = s.flagWarnings
            it[LARGE_CELLS] = s.largeCells
            it[SHOW_TIMER] = s.showTimer
            it[SHOW_TIPS] = s.showTips
            it[ZEN] = s.zen
            it[LEFT_HANDED] = s.leftHanded
            it[HELP_SEEN] = (it[HELP_SEEN] ?: emptySet()) + s.helpSeen
        }
    }

    suspend fun markHelpSeen(gameId: String) {
        store.edit { it[HELP_SEEN] = (it[HELP_SEEN] ?: emptySet()) + gameId }
    }

    // Key names are part of the stored format: never rename.
    private companion object {
        val THEME = stringPreferencesKey("theme")
        val HIGH_CONTRAST = booleanPreferencesKey("highContrast")
        val HAPTICS = booleanPreferencesKey("haptics")
        val SOUNDS = booleanPreferencesKey("sounds")
        val FLAG_WARNINGS = booleanPreferencesKey("flagWarnings")
        val LARGE_CELLS = booleanPreferencesKey("largeCells")
        val SHOW_TIMER = booleanPreferencesKey("showTimer")
        val SHOW_TIPS = booleanPreferencesKey("showTips")
        val ZEN = booleanPreferencesKey("zen")
        val LEFT_HANDED = booleanPreferencesKey("leftHanded")
        val HELP_SEEN = stringSetPreferencesKey("helpSeen")
    }
}

/** Call once per process: DataStore allows only one instance per file. A corrupt file falls back to the defaults. */
fun createSettingsRepository(context: Context) = SettingsRepository(
    PreferenceDataStoreFactory.create(corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }) {
        context.preferencesDataStoreFile("settings")
    },
)
