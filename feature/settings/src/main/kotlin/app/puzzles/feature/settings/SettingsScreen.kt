package app.puzzles.feature.settings

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.res.painterResource
import app.puzzles.core.designsystem.R as DesignR
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.puzzles.data.Settings
import app.puzzles.data.ThemeMode

@Composable
fun SettingsRoute(onBack: () -> Unit, onAbout: () -> Unit, modifier: Modifier = Modifier, viewModel: SettingsViewModel = hiltViewModel()) {
    val resolver = LocalContext.current.contentResolver
    val outcome by viewModel.backupResult.collectAsStateWithLifecycle()
    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri: Uri? ->
        if (uri != null) viewModel.export { resolver.openOutputStream(uri) }
    }
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) viewModel.import { resolver.openInputStream(uri) }
    }
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    settings?.let {
        SettingsScreen(
            it,
            viewModel::setTheme,
            viewModel::setHighContrast,
            viewModel::setHaptics,
            viewModel::setSounds,
            viewModel::setFlagWarnings,
            viewModel::setLargeCells,
            viewModel::setShowTimer,
            viewModel::setShowTips,
            viewModel::setZen,
            viewModel::setLeftHanded,
            outcome,
            { viewModel.clearBackupResult(); exportPicker.launch("puzzles-backup.zip") },
            { viewModel.clearBackupResult(); importPicker.launch(arrayOf("application/zip", "application/octet-stream")) },
            onAbout,
            onBack,
            modifier,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: Settings,
    onThemeChange: (ThemeMode) -> Unit,
    onHighContrastChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onSoundsChange: (Boolean) -> Unit,
    onFlagWarningsChange: (Boolean) -> Unit,
    onLargeCellsChange: (Boolean) -> Unit,
    onShowTimerChange: (Boolean) -> Unit,
    onShowTipsChange: (Boolean) -> Unit,
    onZenChange: (Boolean) -> Unit,
    onLeftHandedChange: (Boolean) -> Unit,
    backupOutcome: BackupOutcome?,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onAbout: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.safeDrawingPadding()) {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title), Modifier.semantics { heading() }) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(DesignR.drawable.ic_arrow_back), stringResource(R.string.settings_back))
                    }
                },
            )
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                GroupHeading(R.string.settings_group_appearance)
                Text(stringResource(R.string.settings_theme), style = MaterialTheme.typography.bodyLarge)
                Column(Modifier.selectableGroup()) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = mode == settings.theme
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .selectable(selected = selected, role = Role.RadioButton) { onThemeChange(mode) },
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = selected, onClick = null)
                            Text(stringResource(mode.labelRes()))
                        }
                    }
                }
                SwitchRow(R.string.settings_high_contrast, settings.highContrast, onHighContrastChange)
                GroupHeading(R.string.settings_group_play)
                SwitchRow(R.string.settings_timer, settings.showTimer, onShowTimerChange)
                SwitchRow(R.string.settings_tips, settings.showTips, onShowTipsChange)
                SwitchRow(R.string.settings_zen, settings.zen, onZenChange)
                Text(stringResource(R.string.settings_zen_hint), style = MaterialTheme.typography.bodyMedium)
                SwitchRow(R.string.settings_haptics, settings.haptics, onHapticsChange)
                SwitchRow(R.string.settings_sounds, settings.sounds, onSoundsChange)
                GroupHeading(R.string.settings_group_accessibility)
                SwitchRow(R.string.settings_flag_warnings, settings.flagWarnings, onFlagWarningsChange)
                SwitchRow(R.string.settings_large_cells, settings.largeCells, onLargeCellsChange)
                SwitchRow(R.string.settings_left_handed, settings.leftHanded, onLeftHandedChange)
                GroupHeading(R.string.settings_group_backup)
                Text(stringResource(R.string.settings_backup_hint), style = MaterialTheme.typography.bodyMedium)
                ActionRow(R.string.settings_export, onExport)
                ActionRow(R.string.settings_import, onImport)
                backupOutcome?.let {
                    Text(
                        stringResource(it.messageRes()),
                        Modifier.padding(vertical = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (it == BackupOutcome.Exported || it == BackupOutcome.Imported) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                    )
                }
                HorizontalDivider(Modifier.padding(top = 8.dp))
                Text(
                    stringResource(R.string.settings_about),
                    Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.Button, onClick = onAbout)
                        .wrapContentHeight(Alignment.CenterVertically),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

@Composable
private fun GroupHeading(@StringRes label: Int) {
    Text(
        stringResource(label),
        Modifier.padding(top = 16.dp).semantics { heading() },
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun SwitchRow(@StringRes label: Int, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(label), Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}

private fun ThemeMode.labelRes() = when (this) {
    ThemeMode.SYSTEM -> R.string.settings_theme_system
    ThemeMode.LIGHT -> R.string.settings_theme_light
    ThemeMode.DARK -> R.string.settings_theme_dark
}

@Composable
private fun ActionRow(@StringRes label: Int, onClick: () -> Unit) {
    Text(
        stringResource(label),
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onClick)
            .wrapContentHeight(Alignment.CenterVertically),
        style = MaterialTheme.typography.bodyLarge,
    )
}

private fun BackupOutcome.messageRes() = when (this) {
    BackupOutcome.Exported -> R.string.backup_done_export
    BackupOutcome.ExportFailed -> R.string.backup_failed_export
    BackupOutcome.Imported -> R.string.backup_done_import
    BackupOutcome.ImportFailed -> R.string.backup_failed_import
}
