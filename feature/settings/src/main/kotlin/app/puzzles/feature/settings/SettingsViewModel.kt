package app.puzzles.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.puzzles.data.Settings
import app.puzzles.data.SettingsRepository
import app.puzzles.data.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(private val repository: SettingsRepository) : ViewModel() {
    /** Null until the stored values are read, so the screen never shows a default as if it were the choice. */
    val settings: StateFlow<Settings?> = repository.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { repository.setTheme(mode) }
    }

    fun setShowTimer(enabled: Boolean) {
        viewModelScope.launch { repository.setShowTimer(enabled) }
    }

    fun setLargeCells(enabled: Boolean) {
        viewModelScope.launch { repository.setLargeCells(enabled) }
    }

    fun setFlagWarnings(enabled: Boolean) {
        viewModelScope.launch { repository.setFlagWarnings(enabled) }
    }

    fun setHaptics(enabled: Boolean) {
        viewModelScope.launch { repository.setHaptics(enabled) }
    }
}
