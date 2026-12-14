package com.taylan.evkumanda.ui.device

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taylan.evkumanda.R
import com.taylan.evkumanda.domain.model.Action
import com.taylan.evkumanda.domain.model.Device
import com.taylan.evkumanda.domain.model.DeviceWithActions
import com.taylan.evkumanda.ui.adddevice.DeviceForm
import com.taylan.evkumanda.ui.common.ActionButton
import com.taylan.evkumanda.ui.common.ConfirmDialog
import com.taylan.evkumanda.ui.common.SimpleScaffold
import com.taylan.evkumanda.ui.common.TextInputDialog
import com.taylan.evkumanda.ui.common.actionIcon
import com.taylan.evkumanda.ui.common.rememberReorderState
import com.taylan.evkumanda.ui.common.userMessageRes

@Composable
fun DeviceScreen(
    onBack: () -> Unit,
    onScanAction: (Long) -> Unit,
    onManualAction: (Long) -> Unit,
    viewModel: DeviceViewModel = hiltViewModel(),
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val editing by viewModel.editing.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var menuOpen by remember { mutableStateOf(false) }
    var editDevice by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { e ->
            val msg = when (e) {
                is DeviceEvent.Error -> context.getString(e.error.userMessageRes())
                DeviceEvent.HoldHint -> context.getString(R.string.hold_to_send)
                DeviceEvent.PinLimit -> context.getString(R.string.pin_limit)
            }
            snackbar.showSnackbar(msg)
        }
    }
    LaunchedEffect(ui) { if (ui is DeviceUi.Deleted) onBack() }

    val data = (ui as? DeviceUi.Ready)?.data
    SimpleScaffold(
        title = data?.device?.name.orEmpty(),
        onBack = onBack,
        snackbarHostState = snackbar,
        actions = {
            if (data != null) {
                IconButton(onClick = { viewModel.setEditing(!editing) }) {
                    Icon(
                        if (editing) Icons.Outlined.Done else Icons.Outlined.Edit,
                        stringResource(if (editing) R.string.done else R.string.edit_buttons),
                    )
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) { Icon(Icons.Outlined.MoreVert, stringResource(R.string.more)) }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.device_edit)) },
                            leadingIcon = { Icon(Icons.Outlined.Edit, null) },
                            onClick = { menuOpen = false; editDevice = true },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.device_delete)) },
                            leadingIcon = { Icon(Icons.Outlined.Delete, null) },
                            onClick = { menuOpen = false; confirmDelete = true },
                        )
                    }
                }
            }
        },
    ) { padding ->
        when {
            data == null -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            editing -> EditList(
                data,
                Modifier.padding(padding),
                viewModel,
                onScan = { onScanAction(data.device.id) },
                onManual = { onManualAction(data.device.id) },
            )
            else -> RemoteGrid(data, Modifier.padding(padding), viewModel, onEdit = { viewModel.setEditing(true) })
        }
    }

    if (editDevice && data != null) {
        EditDeviceDialog(data.device, onSave = { viewModel.updateDevice(it); editDevice = false }, onDismiss = { editDevice = false })
    }
    if (confirmDelete && data != null) {
        ConfirmDialog(
            title = stringResource(R.string.device_delete_title, data.device.name),
            text = stringResource(R.string.device_delete_text),
            confirmLabel = stringResource(R.string.delete),
            onConfirm = { confirmDelete = false; viewModel.deleteDevice() },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun RemoteGrid(data: DeviceWithActions, modifier: Modifier, vm: DeviceViewModel, onEdit: () -> Unit) {
    if (data.actions.isEmpty()) {
        Column(
            modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.device_no_actions), textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            FilledTonalButton(onClick = onEdit) { Text(stringResource(R.string.add_button)) }
        }
        return
    }
    Column(modifier.fillMaxSize()) {
        if (data.device.requiresConfirmation) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Lock, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.hold_to_send))
                }
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
        ) {
            items(data.actions, key = { it.id }) { action ->
                ActionButton(
                    action = action,
                    onSend = { vm.send(action) },
                    requiresHold = data.device.requiresConfirmation,
                    onHoldHint = vm::holdHint,
                    modifier = Modifier.height(96.dp),
                )
            }
        }
    }
}

@Composable
private fun EditList(
    data: DeviceWithActions,
    modifier: Modifier,
    vm: DeviceViewModel,
    onScan: () -> Unit,
    onManual: () -> Unit,
) {
    val listState = rememberLazyListState()
    val reorder = rememberReorderState(data.actions, listState, keyOf = { it.id }) { list -> vm.reorder(list.map { it.id }) }
    var renaming by remember { mutableStateOf<Action?>(null) }
    var deleting by remember { mutableStateOf<Action?>(null) }

    LazyColumn(
        modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "hint") {
            Text(stringResource(R.string.edit_hint), style = MaterialTheme.typography.bodyMedium)
        }
        items(reorder.items, key = { it.id }) { action ->
            with(reorder) {
                Card(Modifier.draggableItem(action.id)) {
                    Row(Modifier.padding(start = 4.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.DragHandle,
                            stringResource(R.string.drag_to_reorder),
                            Modifier.dragHandle(action.id).padding(12.dp),
                        )
                        actionIcon(action.icon)?.let { Icon(it, null, Modifier.size(20.dp)) }
                        Spacer(Modifier.width(8.dp))
                        Text(action.label, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                        IconButton(onClick = { vm.togglePinned(action) }) {
                            Icon(
                                Icons.Outlined.PushPin,
                                stringResource(R.string.pin_to_home),
                                tint = if (action.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            )
                        }
                        IconButton(onClick = { vm.toggleRepeat(action) }) {
                            Icon(
                                Icons.Outlined.Repeat,
                                stringResource(R.string.repeat_while_held),
                                tint = if (action.repeatWhileHeld) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            )
                        }
                        IconButton(onClick = { renaming = action }) { Icon(Icons.Outlined.Edit, stringResource(R.string.rename)) }
                        IconButton(onClick = { deleting = action }) { Icon(Icons.Outlined.Delete, stringResource(R.string.delete)) }
                    }
                }
            }
        }
        item(key = "add") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                Text(stringResource(R.string.add_button), style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = onScan, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.Search, null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.add_button_scan))
                    }
                    OutlinedButton(onClick = onManual, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.Keyboard, null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.add_button_manual))
                    }
                }
            }
        }
    }

    renaming?.let { a ->
        TextInputDialog(
            title = stringResource(R.string.rename),
            initial = a.label,
            label = stringResource(R.string.field_name),
            onConfirm = { vm.rename(a, it); renaming = null },
            onDismiss = { renaming = null },
        )
    }
    deleting?.let { a ->
        ConfirmDialog(
            title = stringResource(R.string.delete_button_title, a.label),
            text = stringResource(R.string.delete_button_text),
            confirmLabel = stringResource(R.string.delete),
            onConfirm = { vm.deleteAction(a); deleting = null },
            onDismiss = { deleting = null },
        )
    }
}

@Composable
private fun EditDeviceDialog(device: Device, onSave: (Device) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(device.name) }
    var room by remember { mutableStateOf(device.room.orEmpty()) }
    var icon by remember { mutableStateOf(device.icon) }
    var confirm by remember { mutableStateOf(device.requiresConfirmation) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.device_edit)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                DeviceForm(name, room, icon, emptyList(), { name = it }, { room = it }, { icon = it })
                ListItem(
                    headlineContent = { Text(stringResource(R.string.requires_confirmation)) },
                    supportingContent = { Text(stringResource(R.string.requires_confirmation_desc)) },
                    trailingContent = { Switch(checked = confirm, onCheckedChange = { confirm = it }) },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(device.copy(name = name.trim(), room = room.trim().ifEmpty { null }, icon = icon, requiresConfirmation = confirm)) },
                enabled = name.isNotBlank(),
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
