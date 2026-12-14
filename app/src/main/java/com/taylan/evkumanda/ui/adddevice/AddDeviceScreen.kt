package com.taylan.evkumanda.ui.adddevice

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.SettingsRemote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taylan.evkumanda.R
import com.taylan.evkumanda.domain.model.DeviceIcons
import com.taylan.evkumanda.domain.repository.DeviceGroup
import com.taylan.evkumanda.domain.repository.ScanSpeed
import com.taylan.evkumanda.ui.common.SimpleScaffold
import com.taylan.evkumanda.ui.common.deviceIcon
import com.taylan.evkumanda.ui.common.deviceIconLabel
import com.taylan.evkumanda.ui.common.groupIcon
import com.taylan.evkumanda.ui.common.groupLabel
import com.taylan.evkumanda.ui.common.rememberHaptic
import com.taylan.evkumanda.ui.common.userMessageRes
import java.text.NumberFormat
import java.util.Locale

@Composable
fun AddDeviceScreen(
    onBack: () -> Unit,
    onSaved: (Long) -> Unit,
    onManualAdd: () -> Unit,
    viewModel: AddDeviceViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.events.collect { e ->
            when (e) {
                is AddDeviceEvent.Error -> snackbar.showSnackbar(context.getString(e.error.userMessageRes()))
                is AddDeviceEvent.Saved -> onSaved(e.deviceId)
            }
        }
    }

    // Uygulama arka plana geçerse taramayı duraklat (kalınan yerden devam edilebilir)
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.pauseScan() }

    // Tarama ve daraltma sırasında ekran açık kalsın
    val keepOn = state.stage == Stage.SCANNING || state.stage == Stage.NARROWING || state.stage == Stage.BUTTONS
    val view = LocalView.current
    DisposableEffect(keepOn) {
        view.keepScreenOn = keepOn
        onDispose { view.keepScreenOn = false }
    }

    val previous: Stage? = when (state.stage) {
        Stage.TRANSPORT -> null
        Stage.TYPE -> Stage.TRANSPORT
        Stage.INSTRUCTIONS -> Stage.TYPE
        Stage.SCANNING, Stage.NARROWING, Stage.NOT_FOUND -> Stage.INSTRUCTIONS
        Stage.BUTTONS -> Stage.INSTRUCTIONS
        Stage.SAVE -> Stage.BUTTONS
    }
    val goBack = { if (previous == null) onBack() else viewModel.backTo(previous) }
    BackHandler(enabled = previous != null) { goBack() }

    SimpleScaffold(
        title = stringResource(R.string.add_device_title),
        onBack = goBack,
        snackbarHostState = snackbar,
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (state.stage) {
                Stage.TRANSPORT -> TransportStage(state, viewModel::choosePhoneIr, onManualAdd)
                Stage.TYPE -> TypeStage(viewModel::chooseGroup)
                Stage.INSTRUCTIONS -> InstructionsStage(state, viewModel::setSpeed, viewModel::startScan)
                Stage.SCANNING -> ScanningStage(state, viewModel)
                Stage.NARROWING -> NarrowingStage(state, viewModel)
                Stage.NOT_FOUND -> NotFoundStage(viewModel::restartScan, onManualAdd)
                Stage.BUTTONS -> ButtonsStage(state, viewModel)
                Stage.SAVE -> SaveStage(state, viewModel)
            }
        }
    }
}

@Composable
private fun StageColumn(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) { content() }
}

@Composable
private fun TransportStage(state: AddDeviceUiState, onPhoneIr: () -> Unit, onManual: () -> Unit) {
    StageColumn {
        Text(stringResource(R.string.add_choose_transport), style = MaterialTheme.typography.titleLarge)
        val available = state.irAvailable != false
        TransportCard(
            title = stringResource(R.string.transport_phone_ir),
            subtitle = stringResource(if (available) R.string.transport_phone_ir_desc else R.string.error_no_ir_emitter),
            enabled = available,
            onClick = onPhoneIr,
        )
        listOf(R.string.transport_broadlink, R.string.transport_esphome, R.string.transport_shelly).forEach {
            TransportCard(stringResource(it), stringResource(R.string.status_coming_soon_long), enabled = false, onClick = {})
        }
        TextButton(onClick = onManual, enabled = available) {
            Icon(Icons.Outlined.Edit, null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.add_manual))
        }
    }
}

@Composable
private fun TransportCard(title: String, subtitle: String, enabled: Boolean, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (enabled) Icons.Outlined.SettingsRemote else Icons.Outlined.Lock, null, Modifier.size(32.dp))
            Spacer(Modifier.width(16.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun TypeStage(onChoose: (DeviceGroup) -> Unit) {
    StageColumn {
        Text(stringResource(R.string.add_choose_type), style = MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.add_choose_type_hint), style = MaterialTheme.typography.bodyMedium)
        // "Bilmiyorum" en üstte ve öne çıkmış: marka/tür bilmeden de bulunabilir
        Button(onClick = { onChoose(DeviceGroup.UNKNOWN) }, modifier = Modifier.fillMaxWidth().height(64.dp)) {
            Icon(Icons.AutoMirrored.Outlined.HelpOutline, null)
            Spacer(Modifier.width(12.dp))
            Text(stringResource(R.string.group_unknown), style = MaterialTheme.typography.titleMedium)
        }
        val groups = DeviceGroup.entries.filter { it != DeviceGroup.UNKNOWN }
        groups.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { g ->
                    Card(onClick = { onChoose(g) }, modifier = Modifier.weight(1f).aspectRatio(1.6f)) {
                        Column(
                            Modifier.fillMaxSize().padding(12.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(deviceIcon(groupIcon(g)), null, Modifier.size(36.dp))
                            Spacer(Modifier.height(8.dp))
                            Text(stringResource(groupLabel(g)), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SpeedSelector(speed: ScanSpeed, onSpeed: (ScanSpeed) -> Unit) {
    val labels = mapOf(
        ScanSpeed.SLOW to R.string.speed_slow,
        ScanSpeed.NORMAL to R.string.speed_normal,
        ScanSpeed.FAST to R.string.speed_fast,
    )
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        ScanSpeed.entries.forEachIndexed { i, s ->
            SegmentedButton(
                selected = s == speed,
                onClick = { onSpeed(s) },
                shape = SegmentedButtonDefaults.itemShape(i, ScanSpeed.entries.size),
            ) { Text(stringResource(labels.getValue(s))) }
        }
    }
}

@Composable
private fun InstructionsStage(state: AddDeviceUiState, onSpeed: (ScanSpeed) -> Unit, onStart: () -> Unit) {
    StageColumn {
        Text(stringResource(R.string.scan_instructions_title), style = MaterialTheme.typography.titleLarge)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("1. " + stringResource(R.string.scan_instructions_1))
                Text("2. " + stringResource(R.string.scan_instructions_2))
                Text("3. " + stringResource(R.string.scan_instructions_3))
            }
        }
        Text(stringResource(R.string.scan_speed), style = MaterialTheme.typography.titleSmall)
        SpeedSelector(state.speed, onSpeed)
        if (state.total > 0) {
            Text(
                stringResource(R.string.scan_total, formatNumber(state.total), estimateMinutes(state.total, state.speed)),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Button(
            onClick = onStart,
            enabled = state.total > 0,
            modifier = Modifier.fillMaxWidth().height(64.dp),
        ) {
            Text(
                stringResource(if (state.position > 0) R.string.scan_resume else R.string.scan_start),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun ScanningStage(state: AddDeviceUiState, vm: AddDeviceViewModel) {
    val haptic = rememberHaptic()
    Column(
        Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(if (state.scanning) R.string.scan_running else R.string.scan_paused),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Text(stringResource(R.string.scan_watch_device), textAlign = TextAlign.Center)
        val progress = if (state.total == 0) 0f else state.position.toFloat() / state.total
        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(8.dp))
        Text(
            "${formatNumber(state.position)} / ${formatNumber(state.total)}",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        SpeedSelector(state.speed, vm::setSpeed)
        Spacer(Modifier.weight(1f))
        if (state.scanning) {
            // Büyük DUR butonu
            Button(
                onClick = { haptic.tick(); vm.stopScan() },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.size(200.dp),
            ) {
                Text(stringResource(R.string.scan_stop), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = vm::pauseScan) { Text(stringResource(R.string.scan_pause)) }
        } else {
            Button(onClick = vm::startScan, modifier = Modifier.fillMaxWidth().height(64.dp)) {
                Text(stringResource(R.string.scan_resume), style = MaterialTheme.typography.titleMedium)
            }
            if (state.lastSent >= 0) {
                OutlinedButton(onClick = vm::stopScan, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.scan_check_last))
                }
            }
        }
        Spacer(Modifier.weight(0.3f))
    }
}

@Composable
private fun NarrowingStage(state: AddDeviceUiState, vm: AddDeviceViewModel) {
    val haptic = rememberHaptic()
    StageColumn {
        Text(stringResource(R.string.narrow_title), style = MaterialTheme.typography.titleLarge)
        Text(
            stringResource(R.string.narrow_progress, state.narrowIndex + 1, state.narrowing.size),
            style = MaterialTheme.typography.titleMedium,
        )
        LinearProgressIndicator(
            progress = { (state.narrowIndex + 1f) / state.narrowing.size.coerceAtLeast(1) },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(stringResource(R.string.narrow_hint))
        FilledTonalButton(onClick = { haptic.tick(); vm.sendNarrowingCandidate() }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.narrow_resend))
        }
        Text(stringResource(R.string.narrow_question), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { haptic.tick(); vm.narrowingAnswer(false) }, modifier = Modifier.weight(1f).height(72.dp)) {
                Icon(Icons.Outlined.Close, null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.no), style = MaterialTheme.typography.titleMedium)
            }
            Button(onClick = { haptic.tick(); vm.narrowingAnswer(true) }, modifier = Modifier.weight(1f).height(72.dp)) {
                Icon(Icons.Outlined.Done, null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.yes), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun NotFoundStage(onRestart: () -> Unit, onManual: () -> Unit) {
    StageColumn {
        Icon(Icons.Outlined.ErrorOutline, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.error)
        Text(stringResource(R.string.not_found_title), style = MaterialTheme.typography.titleLarge)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
            Text(stringResource(R.string.not_found_rf_hint), Modifier.padding(16.dp))
        }
        Button(onClick = onRestart, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.scan_restart)) }
        OutlinedButton(onClick = onManual, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.add_manual)) }
    }
}

@Composable
private fun ButtonsStage(state: AddDeviceUiState, vm: AddDeviceViewModel) {
    val haptic = rememberHaptic()
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Text(stringResource(R.string.buttons_title), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.buttons_hint), style = MaterialTheme.typography.bodyMedium)
        }
        if (state.loadingButtons) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            LazyColumn(
                Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(state.buttons, key = { _, b -> b.normalized }) { index, b ->
                    ButtonRow(
                        b,
                        onTry = { haptic.tick(); vm.tryButton(index) },
                        onWorks = { vm.markButton(index, true) },
                        onFails = { vm.markFailedAndTryNext(index) },
                    )
                }
            }
        }
        val count = state.buttons.count { it.status == ButtonStatus.WORKS }
        Button(
            onClick = vm::toSave,
            enabled = count > 0,
            modifier = Modifier.fillMaxWidth().padding(16.dp).height(56.dp),
        ) { Text(stringResource(R.string.buttons_continue, count)) }
    }
}

@Composable
private fun ButtonRow(b: ButtonUi, onTry: () -> Unit, onWorks: () -> Unit, onFails: () -> Unit) {
    val container = when (b.status) {
        ButtonStatus.WORKS -> MaterialTheme.colorScheme.primaryContainer
        ButtonStatus.FAILS -> MaterialTheme.colorScheme.surfaceVariant
        ButtonStatus.UNTESTED -> MaterialTheme.colorScheme.surfaceContainer
    }
    Card(colors = CardDefaults.cardColors(containerColor = container)) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(b.label, style = MaterialTheme.typography.titleMedium)
                val sub = when (b.status) {
                    ButtonStatus.WORKS -> stringResource(R.string.button_works)
                    ButtonStatus.FAILS -> stringResource(R.string.button_fails)
                    ButtonStatus.UNTESTED ->
                        if (b.optionCount > 1) stringResource(R.string.button_option, b.optionIndex + 1, b.optionCount) else ""
                }
                if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.bodySmall)
            }
            FilledTonalButton(onClick = onTry, enabled = b.status != ButtonStatus.FAILS) { Text(stringResource(R.string.button_try)) }
            IconButton(onClick = onFails, enabled = b.status != ButtonStatus.FAILS) {
                Icon(Icons.Outlined.Close, stringResource(R.string.button_mark_fails))
            }
            IconButton(onClick = onWorks) {
                Icon(
                    Icons.Outlined.CheckCircle,
                    stringResource(R.string.button_mark_works),
                    tint = if (b.status == ButtonStatus.WORKS) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SaveStage(state: AddDeviceUiState, vm: AddDeviceViewModel) {
    StageColumn {
        Text(stringResource(R.string.save_title), style = MaterialTheme.typography.titleLarge)
        DeviceForm(
            name = state.name,
            room = state.room,
            icon = state.icon,
            existingRooms = state.existingRooms,
            onName = vm::setName,
            onRoom = vm::setRoom,
            onIcon = vm::setIcon,
        )
        Button(
            onClick = vm::save,
            enabled = state.name.isNotBlank() && !state.saving,
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) { Text(stringResource(R.string.save)) }
    }
}

/** İsim, oda ve ikon alanları (cihaz ekleme ve düzenlemede ortak). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeviceForm(
    name: String,
    room: String,
    icon: String,
    existingRooms: List<String>,
    onName: (String) -> Unit,
    onRoom: (String) -> Unit,
    onIcon: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = name,
            onValueChange = onName,
            label = { Text(stringResource(R.string.field_name)) },
            placeholder = { Text(stringResource(R.string.field_name_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = room,
            onValueChange = onRoom,
            label = { Text(stringResource(R.string.field_room)) },
            placeholder = { Text(stringResource(R.string.field_room_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        val suggestions = (existingRooms + listOf("Salon", "Yatak odası", "Mutfak", "Çalışma odası", "Bahçe")).distinct()
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            suggestions.forEach { r ->
                FilterChip(selected = r == room, onClick = { onRoom(if (r == room) "" else r) }, label = { Text(r) })
            }
        }
        Text(stringResource(R.string.field_icon), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DeviceIcons.all.forEach { key ->
                FilterChip(
                    selected = key == icon,
                    onClick = { onIcon(key) },
                    leadingIcon = { Icon(deviceIcon(key), null) },
                    label = { Text(stringResource(deviceIconLabel(key))) },
                )
            }
        }
    }
}

private fun formatNumber(n: Int): String = NumberFormat.getIntegerInstance(Locale.forLanguageTag("tr-TR")).format(n)

private fun estimateMinutes(total: Int, speed: ScanSpeed): Int =
    ((total * (speed.intervalMs + 80)) / 60_000.0).let { kotlin.math.ceil(it).toInt().coerceAtLeast(1) }
