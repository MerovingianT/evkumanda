package com.taylan.evkumanda.ui.manual

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taylan.evkumanda.R
import com.taylan.evkumanda.ir.IrProtocolType
import com.taylan.evkumanda.ui.adddevice.DeviceForm
import com.taylan.evkumanda.ui.common.SimpleScaffold
import com.taylan.evkumanda.ui.common.rememberHaptic
import com.taylan.evkumanda.ui.common.userMessageRes

@Composable
fun ManualAddScreen(
    onBack: () -> Unit,
    onSaved: (deviceId: Long, newDevice: Boolean) -> Unit,
    viewModel: ManualAddViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importFile(uri)
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { e ->
            when (e) {
                is ManualEvent.Message -> snackbar.showSnackbar(
                    if (e.arg != null) context.getString(e.res, e.arg) else context.getString(e.res),
                )
                is ManualEvent.Error -> snackbar.showSnackbar(context.getString(e.error.userMessageRes()))
                is ManualEvent.Saved -> onSaved(e.deviceId, e.newDevice)
            }
        }
    }

    val title = if (state.isNewDevice) {
        stringResource(R.string.manual_title_new)
    } else {
        stringResource(R.string.manual_title_existing, state.existingDeviceName)
    }

    SimpleScaffold(
        title = title,
        onBack = onBack,
        snackbarHostState = snackbar,
        actions = { TextButton(onClick = viewModel::save, enabled = state.canSave) { Text(stringResource(R.string.save)) } },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.isNewDevice) {
                item {
                    DeviceForm(
                        name = state.name,
                        room = state.room,
                        icon = state.icon,
                        existingRooms = state.existingRooms,
                        onName = viewModel::setName,
                        onRoom = viewModel::setRoom,
                        onIcon = viewModel::setIcon,
                    )
                }
                item { HorizontalDivider() }
            }
            item {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    val modes = ManualMode.entries
                    modes.forEachIndexed { i, mode ->
                        SegmentedButton(
                            selected = state.mode == mode,
                            onClick = { viewModel.setMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(i, modes.size),
                        ) {
                            Text(
                                stringResource(
                                    when (mode) {
                                        ManualMode.PROTOCOL -> R.string.manual_mode_protocol
                                        ManualMode.FLIPPER -> R.string.manual_mode_flipper
                                        ManualMode.PRONTO -> R.string.manual_mode_pronto
                                    },
                                ),
                            )
                        }
                    }
                }
            }
            when (state.mode) {
                ManualMode.PROTOCOL -> item {
                    ProtocolForm(
                        state = state,
                        onTry = { haptic.tick(); viewModel.tryProtocol() },
                        viewModel = viewModel,
                    )
                }
                ManualMode.PRONTO -> item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = state.prontoText,
                            onValueChange = viewModel::setProntoText,
                            label = { Text(stringResource(R.string.manual_pronto_hint)) },
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
                        )
                        LabelField(state.label, viewModel::setLabel)
                        TryAddRow(onTry = { haptic.tick(); viewModel.tryPronto() }, onAdd = viewModel::addPronto)
                    }
                }
                ManualMode.FLIPPER -> {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { picker.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Outlined.FileOpen, null)
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.manual_import_file))
                            }
                            OutlinedTextField(
                                value = state.flipperText,
                                onValueChange = viewModel::setFlipperText,
                                label = { Text(stringResource(R.string.manual_flipper_hint)) },
                                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp, max = 260.dp),
                            )
                            FilledTonalButton(onClick = viewModel::parseFlipper, enabled = state.flipperText.isNotBlank()) {
                                Text(stringResource(R.string.manual_parse))
                            }
                        }
                    }
                    if (state.parsed.isNotEmpty()) {
                        items(state.parsed, key = { "p" + it.id }) { b ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = b.selected, onCheckedChange = { viewModel.toggleParsed(b.id) })
                                Text(b.label, Modifier.weight(1f))
                                TextButton(onClick = { haptic.tick(); viewModel.tryButton(b) }) { Text(stringResource(R.string.button_try)) }
                            }
                        }
                        item {
                            Button(onClick = viewModel::addParsed, enabled = state.parsed.any { it.selected }) {
                                Text(stringResource(R.string.manual_add_selected))
                            }
                        }
                    }
                }
            }
            item {
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.manual_pending, state.pending.size),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            if (state.pending.isEmpty()) {
                item { Text(stringResource(R.string.manual_pending_empty), style = MaterialTheme.typography.bodyMedium) }
            }
            items(state.pending, key = { "q" + it.id }) { b ->
                Card {
                    Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(b.label, Modifier.weight(1f))
                        TextButton(onClick = { haptic.tick(); viewModel.tryButton(b) }) { Text(stringResource(R.string.button_try)) }
                        IconButton(onClick = { viewModel.removePending(b.id) }) {
                            Icon(Icons.Outlined.Delete, stringResource(R.string.delete))
                        }
                    }
                }
            }
            item {
                Button(onClick = viewModel::save, enabled = state.canSave, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.save))
                }
            }
        }
    }
}

@Composable
private fun ProtocolForm(state: ManualAddState, onTry: () -> Unit, viewModel: ManualAddViewModel) {
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box {
            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.manual_protocol, state.protocol.flipperName), Modifier.weight(1f))
                Icon(Icons.Outlined.ArrowDropDown, null)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                IrProtocolType.entries.forEach { p ->
                    DropdownMenuItem(
                        text = { Text("${p.flipperName}  ·  ${p.frequencyHz / 1000} kHz") },
                        onClick = { viewModel.setProtocol(p); expanded = false },
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HexField(state.address, viewModel::setAddress, stringResource(R.string.manual_address), Modifier.weight(1f))
            HexField(state.command, viewModel::setCommand, stringResource(R.string.manual_command), Modifier.weight(1f))
        }
        Text(stringResource(R.string.manual_hex_note), style = MaterialTheme.typography.bodySmall)
        LabelField(state.label, viewModel::setLabel)
        TryAddRow(onTry = onTry, onAdd = viewModel::addProtocol)
    }
}

@Composable
private fun HexField(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        prefix = { Text("0x") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, keyboardType = KeyboardType.Ascii),
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
        modifier = modifier,
    )
}

@Composable
private fun LabelField(value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(R.string.manual_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun TryAddRow(onTry: () -> Unit, onAdd: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilledTonalButton(onClick = onTry, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.button_try)) }
        Button(onClick = onAdd, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.manual_add_to_list)) }
    }
}
