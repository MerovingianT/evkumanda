package com.taylan.evkumanda.ui.scenes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taylan.evkumanda.R
import com.taylan.evkumanda.domain.model.DeviceWithActions
import com.taylan.evkumanda.ui.common.ConfirmDialog
import com.taylan.evkumanda.ui.common.SimpleScaffold
import com.taylan.evkumanda.ui.common.actionIcon
import com.taylan.evkumanda.ui.common.deviceIcon
import com.taylan.evkumanda.ui.common.userMessageRes

@Composable
fun SceneEditScreen(
    onBack: () -> Unit,
    viewModel: SceneEditViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var picking by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmTest by remember { mutableStateOf<List<String>?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { e ->
            when (e) {
                SceneEditEvent.Saved, SceneEditEvent.Deleted -> onBack()
                SceneEditEvent.NeedName -> snackbar.showSnackbar(context.getString(R.string.scene_need_name))
                SceneEditEvent.TestDone -> snackbar.showSnackbar(context.getString(R.string.scene_test_done))
                is SceneEditEvent.Error -> snackbar.showSnackbar(context.getString(e.error.userMessageRes()))
            }
        }
    }

    SimpleScaffold(
        title = stringResource(if (state.sceneId == null) R.string.scene_new else R.string.scene_edit),
        onBack = onBack,
        snackbarHostState = snackbar,
        actions = {
            if (state.sceneId != null) {
                IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Outlined.Delete, stringResource(R.string.delete)) }
            }
            TextButton(onClick = viewModel::save, enabled = state.canSave) { Text(stringResource(R.string.save)) }
        },
    ) { padding ->
        if (state.loading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@SimpleScaffold
        }
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                OutlinedTextField(
                    value = state.name,
                    onValueChange = viewModel::setName,
                    label = { Text(stringResource(R.string.scene_name)) },
                    placeholder = { Text(stringResource(R.string.scene_name_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                Text(stringResource(R.string.scene_steps_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            }
            if (state.steps.isEmpty()) {
                item { Text(stringResource(R.string.scene_steps_empty), style = MaterialTheme.typography.bodyMedium) }
            }
            itemsIndexed(state.steps, key = { _, s -> s.key }) { index, step ->
                val desc = state.describe(step.actionId)
                Card {
                    Column(Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${index + 1}.", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(desc?.second ?: stringResource(R.string.scene_step_missing), style = MaterialTheme.typography.titleSmall)
                                desc?.first?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                            }
                            IconButton(onClick = { viewModel.move(step.key, -1) }, enabled = index > 0) {
                                Icon(Icons.Outlined.KeyboardArrowUp, stringResource(R.string.move_up))
                            }
                            IconButton(onClick = { viewModel.move(step.key, 1) }, enabled = index < state.steps.lastIndex) {
                                Icon(Icons.Outlined.KeyboardArrowDown, stringResource(R.string.move_down))
                            }
                            IconButton(onClick = { viewModel.removeStep(step.key) }) {
                                Icon(Icons.Outlined.Delete, stringResource(R.string.delete))
                            }
                        }
                        if (index < state.steps.lastIndex) {
                            DelayPicker(step.delayAfterMs) { viewModel.setDelay(step.key, it) }
                        }
                    }
                }
            }
            item {
                OutlinedButton(onClick = { picking = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Add, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.scene_add_step))
                }
            }
            item {
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = { viewModel.onTest { confirmTest = it } },
                        enabled = state.steps.isNotEmpty() && !state.running,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.PlayArrow, null)
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.scene_test))
                    }
                    Button(onClick = viewModel::save, enabled = state.canSave, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.save))
                    }
                }
            }
        }
    }

    if (picking) {
        ActionPickerDialog(state.devices, onPick = { viewModel.addStep(it); picking = false }, onDismiss = { picking = false })
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = stringResource(R.string.scene_delete_title, state.name),
            text = stringResource(R.string.scene_delete_text),
            confirmLabel = stringResource(R.string.delete),
            onConfirm = { confirmDelete = false; viewModel.delete() },
            onDismiss = { confirmDelete = false },
        )
    }
    confirmTest?.let { names ->
        ConfirmDialog(
            title = stringResource(R.string.confirm_scene_title, state.name.ifBlank { stringResource(R.string.scene_new) }),
            text = stringResource(R.string.confirm_scene_text, names.joinToString(", ")),
            onConfirm = { confirmTest = null; viewModel.test() },
            onDismiss = { confirmTest = null },
        )
    }
}

@Composable
private fun DelayPicker(ms: Int, onChange: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { open = true }) {
            Icon(Icons.Outlined.Timer, null)
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.scene_wait, formatDelay(ms)))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            SceneEditViewModel.DELAY_OPTIONS.forEach { option ->
                DropdownMenuItem(text = { Text(formatDelay(option)) }, onClick = { onChange(option); open = false })
            }
        }
    }
}

private fun formatDelay(ms: Int): String = when {
    ms == 0 -> "0 sn"
    ms % 1000 == 0 -> "${ms / 1000} sn"
    else -> "%.1f sn".format(ms / 1000.0).replace('.', ',')
}

@Composable
private fun ActionPickerDialog(devices: List<DeviceWithActions>, onPick: (Long) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.scene_add_step)) },
        text = {
            if (devices.all { it.actions.isEmpty() }) {
                Text(stringResource(R.string.scene_no_actions))
            } else {
                LazyColumn(Modifier.heightIn(max = 480.dp)) {
                    devices.filter { it.actions.isNotEmpty() }.forEach { d ->
                        item(key = "d" + d.device.id) {
                            Row(Modifier.padding(top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(deviceIcon(d.device.icon), null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Text(d.device.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            HorizontalDivider()
                        }
                        d.actions.forEach { a ->
                            item(key = "a" + a.id) {
                                Row(
                                    Modifier.fillMaxWidth().clickable { onPick(a.id) }.padding(vertical = 12.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    actionIcon(a.icon)?.let { Icon(it, null) } ?: Spacer(Modifier.width(24.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Text(a.label)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
