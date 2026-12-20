package app.puzzles.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.puzzles.data.BackupException
import app.puzzles.data.BackupService
import app.puzzles.data.Settings
import app.puzzles.data.SettingsRepository
import app.puzzles.data.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository,
    private val backup: BackupService,
) : ViewModel() {
    private val _backupResult = MutableStateFlow<BackupOutcome?>(null)

    /** What the last export or import did, until the screen is left or [clearBackupResult] is called. */
    val backupResult: StateFlow<BackupOutcome?> = _backupResult

    fun clearBackupResult() {
        _backupResult.value = null
    }

    /** [open] is called off the main thread; null means the file could not be opened. */
    fun export(open: () -> OutputStream?) {
        viewModelScope.launch {
            _backupResult.value = withContext(Dispatchers.IO) {
                try {
                    val out = open() ?: return@withContext BackupOutcome.ExportFailed
                    out.use { backup.export(it) }
                    BackupOutcome.Exported
                } catch (e: IOException) {
                    BackupOutcome.ExportFailed
                }
            }
        }
    }

    fun import(open: () -> InputStream?) {
        viewModelScope.launch {
            _backupResult.value = withContext(Dispatchers.IO) {
                try {
                    val input = open() ?: return@withContext BackupOutcome.ImportFailed
                    input.use { backup.import(it) }
                    BackupOutcome.Imported
                } catch (e: BackupException) {
                    BackupOutcome.ImportFailed
                } catch (e: IOException) {
                    BackupOutcome.ImportFailed
                }
            }
        }
    }

    /** Null until the stored values are read, so the screen never shows a default as if it were the choice. */
    val settings: StateFlow<Settings?> = repository.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { repository.setTheme(mode) }
    }

    fun setHighContrast(enabled: Boolean) {
        viewModelScope.launch { repository.setHighContrast(enabled) }
    }

    fun setShowTimer(enabled: Boolean) {
        viewModelScope.launch { repository.setShowTimer(enabled) }
    }

    fun setShowTips(enabled: Boolean) {
        viewModelScope.launch { repository.setShowTips(enabled) }
    }

    fun setLeftHanded(enabled: Boolean) {
        viewModelScope.launch { repository.setLeftHanded(enabled) }
    }

    fun setZen(enabled: Boolean) {
        viewModelScope.launch { repository.setZen(enabled) }
    }

    fun setLargeCells(enabled: Boolean) {
        viewModelScope.launch { repository.setLargeCells(enabled) }
    }

    fun setFlagWarnings(enabled: Boolean) {
        viewModelScope.launch { repository.setFlagWarnings(enabled) }
    }

    fun setSounds(enabled: Boolean) {
        viewModelScope.launch { repository.setSounds(enabled) }
    }

    fun setHaptics(enabled: Boolean) {
        viewModelScope.launch { repository.setHaptics(enabled) }
    }
}

enum class BackupOutcome { Exported, ExportFailed, Imported, ImportFailed }
