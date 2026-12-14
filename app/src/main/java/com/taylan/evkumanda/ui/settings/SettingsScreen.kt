package com.taylan.evkumanda.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.RadioButton
import com.taylan.evkumanda.data.repository.PrefsSettingsRepository
import com.taylan.evkumanda.domain.model.DeviceWithActions
import com.taylan.evkumanda.domain.repository.AppSettings
import com.taylan.evkumanda.domain.repository.ScanSpeed
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taylan.evkumanda.R
import com.taylan.evkumanda.ui.common.SimpleScaffold
import com.taylan.evkumanda.ui.common.userMessageRes

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val selectable by viewModel.selectableDevices.collectAsStateWithLifecycle()
    var picker by remember { mutableStateOf<PickerMode?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var showLicenses by remember { mutableStateOf(false) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) viewModel.export(uri)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.readImport(uri)
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            val msg = when (event) {
                SettingsEvent.TestSent -> context.getString(R.string.settings_ir_test_sent)
                is SettingsEvent.Error -> context.getString(event.error.userMessageRes())
                is SettingsEvent.Exported -> context.getString(R.string.backup_exported, event.devices, event.scenes)
                is SettingsEvent.Imported -> context.getString(
                    R.string.backup_imported, event.result.devices, event.result.actions, event.result.scenes,
                )
                is SettingsEvent.BackupError -> context.getString(R.string.backup_error, event.message.orEmpty())
            }
            snackbar.showSnackbar(msg)
        }
    }

    SimpleScaffold(title = stringResource(R.string.settings_title), snackbarHostState = snackbar) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            IrSection(state, onTest = viewModel::sendTest)
            PreferencesSection(settings, onSpeed = viewModel::setScanSpeed, onHaptics = viewModel::setHaptics)
            BackupSection(
                busy = state.busy,
                onExport = {
                    val date = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())
                    exportLauncher.launch("evkumanda-yedek-$date.json")
                },
                onImport = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
            )
            ShortcutsSection(settings, selectable, onPick = { picker = it }, onClearTile = { viewModel.setTileAction(null) })
            TransportsSection(state.transports)
            AboutSection(state, onLicenses = { showLicenses = true })
        }
    }

    state.pendingImport?.let { file ->
        AlertDialog(
            onDismissRequest = viewModel::cancelImport,
            title = { Text(stringResource(R.string.backup_import_title)) },
            text = { Text(stringResource(R.string.backup_import_text, file.devices.size, file.scenes.size)) },
            confirmButton = {
                Column(horizontalAlignment = Alignment.End) {
                    TextButton(onClick = { viewModel.confirmImport(replace = false) }) { Text(stringResource(R.string.backup_import_merge)) }
                    TextButton(onClick = { viewModel.confirmImport(replace = true) }) {
                        Text(stringResource(R.string.backup_import_replace), color = MaterialTheme.colorScheme.error)
                    }
                    TextButton(onClick = viewModel::cancelImport) { Text(stringResource(R.string.cancel)) }
                }
            },
        )
    }
    picker?.let { mode ->
        ActionPickerDialog(
            devices = selectable,
            initial = if (mode == PickerMode.TILE) listOfNotNull(settings.tileActionId) else settings.widgetActionIds,
            max = if (mode == PickerMode.TILE) 1 else PrefsSettingsRepository.MAX_WIDGET_ACTIONS,
            title = stringResource(if (mode == PickerMode.TILE) R.string.settings_tile_action else R.string.settings_widget_actions),
            onDone = { ids ->
                if (mode == PickerMode.TILE) viewModel.setTileAction(ids.firstOrNull()) else viewModel.setWidgetActions(ids)
                picker = null
            },
            onDismiss = { picker = null },
        )
    }
    if (showLicenses) {
        AlertDialog(
            onDismissRequest = { showLicenses = false },
            title = { Text(stringResource(R.string.settings_licenses)) },
            text = {
                Text(
                    stringResource(R.string.licenses_text),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
            },
            confirmButton = { TextButton(onClick = { showLicenses = false }) { Text(stringResource(R.string.ok)) } },
        )
    }
}

private enum class PickerMode { TILE, WIDGET }

@Composable
private fun ShortcutsSection(
    settings: AppSettings,
    devices: List<DeviceWithActions>,
    onPick: (PickerMode) -> Unit,
    onClearTile: () -> Unit,
) {
    val labels = devices.flatMap { d -> d.actions.map { it.id to "${it.label} (${d.device.name})" } }.toMap()
    val none = stringResource(R.string.settings_not_selected)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle(stringResource(R.string.settings_shortcuts))
            Text(stringResource(R.string.settings_shortcuts_desc), style = MaterialTheme.typography.bodySmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_tile_action))
                    Text(settings.tileActionId?.let { labels[it] } ?: none, style = MaterialTheme.typography.bodySmall)
                }
                if (settings.tileActionId != null) TextButton(onClick = onClearTile) { Text(stringResource(R.string.settings_clear)) }
                TextButton(onClick = { onPick(PickerMode.TILE) }, enabled = devices.isNotEmpty()) { Text(stringResource(R.string.settings_choose)) }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_widget_actions))
                    Text(
                        settings.widgetActionIds.mapNotNull { labels[it] }.joinToString(", ").ifEmpty { none },
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                TextButton(onClick = { onPick(PickerMode.WIDGET) }, enabled = devices.isNotEmpty()) { Text(stringResource(R.string.settings_choose)) }
            }
        }
    }
}

@Composable
private fun ActionPickerDialog(
    devices: List<DeviceWithActions>,
    initial: List<Long>,
    max: Int,
    title: String,
    onDone: (List<Long>) -> Unit,
    onDismiss: () -> Unit,
) {
    var selected by remember { mutableStateOf(initial.filter { id -> devices.any { d -> d.actions.any { it.id == id } } }) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            LazyColumn(Modifier.heightIn(max = 460.dp)) {
                devices.forEach { d ->
                    item(key = "d" + d.device.id) {
                        Text(
                            d.device.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                        )
                    }
                    items(d.actions, key = { "a" + it.id }) { a ->
                        val checked = a.id in selected
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                selected = when {
                                    checked -> selected - a.id
                                    max == 1 -> listOf(a.id)
                                    selected.size < max -> selected + a.id
                                    else -> selected
                                }
                            },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (max == 1) RadioButton(selected = checked, onClick = null) else Checkbox(checked = checked, onCheckedChange = null)
                            Spacer(Modifier.width(8.dp))
                            Text(a.label, Modifier.padding(vertical = 12.dp))
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onDone(selected) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun PreferencesSection(settings: AppSettings, onSpeed: (ScanSpeed) -> Unit, onHaptics: (Boolean) -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle(stringResource(R.string.settings_preferences))
            Text(stringResource(R.string.settings_scan_speed))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                val speeds = ScanSpeed.entries
                speeds.forEachIndexed { i, speed ->
                    SegmentedButton(
                        selected = settings.scanSpeed == speed,
                        onClick = { onSpeed(speed) },
                        shape = SegmentedButtonDefaults.itemShape(i, speeds.size),
                    ) {
                        Text(
                            stringResource(
                                when (speed) {
                                    ScanSpeed.SLOW -> R.string.speed_slow
                                    ScanSpeed.NORMAL -> R.string.speed_normal
                                    ScanSpeed.FAST -> R.string.speed_fast
                                },
                            ),
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_haptics))
                    Text(stringResource(R.string.settings_haptics_desc), style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = settings.hapticsEnabled, onCheckedChange = onHaptics)
            }
        }
    }
}

@Composable
private fun BackupSection(busy: Boolean, onExport: () -> Unit, onImport: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle(stringResource(R.string.settings_backup))
            Text(stringResource(R.string.settings_backup_desc), style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onExport, enabled = !busy, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Upload, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.backup_export))
                }
                OutlinedButton(onClick = onImport, enabled = !busy, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Download, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.backup_import))
                }
            }
        }
    }
}

@Composable
private fun AboutSection(state: SettingsState, onLicenses: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle(stringResource(R.string.settings_about))
            Text(stringResource(R.string.about_text, state.appVersion))
            state.irdbSource?.let {
                Text(stringResource(R.string.about_irdb, it.take(12)), style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = onLicenses) { Text(stringResource(R.string.settings_licenses)) }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun IrSection(state: SettingsState, onTest: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle(stringResource(R.string.settings_ir_title))
            val info = state.irInfo
            if (info == null) {
                CircularProgressIndicator(Modifier.size(24.dp))
                return@Column
            }
            StatusRow(
                ok = info.hasEmitter,
                text = stringResource(if (info.hasEmitter) R.string.settings_ir_present else R.string.error_no_ir_emitter),
            )
            if (info.frequencies.isNotEmpty()) {
                Text(
                    stringResource(R.string.settings_ir_frequencies) + "\n" +
                        info.frequencies.joinToString("\n") { "• ${it.first / 1000.0} – ${it.last / 1000.0} kHz" },
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.settings_ir_test_hint), style = MaterialTheme.typography.bodySmall)
            Button(onClick = onTest, enabled = info.hasEmitter && !state.testing, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.settings_ir_test))
            }
        }
    }
}

@Composable
private fun TransportsSection(transports: List<TransportStatus>) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle(stringResource(R.string.settings_transports))
            transports.forEach { t ->
                StatusRow(
                    ok = t.available,
                    text = t.name + " — " + stringResource(if (t.available) R.string.status_ready else R.string.status_unavailable),
                )
            }
            listOf(R.string.transport_broadlink, R.string.transport_esphome, R.string.transport_shelly).forEach {
                Text(stringResource(it) + " — " + stringResource(R.string.status_coming_soon), color = MaterialTheme.colorScheme.outline)
            }
        }
    }
}

@Composable
private fun StatusRow(ok: Boolean, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            if (ok) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
            contentDescription = null,
            tint = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
        )
        Spacer(Modifier.width(8.dp))
        Text(text)
    }
}
