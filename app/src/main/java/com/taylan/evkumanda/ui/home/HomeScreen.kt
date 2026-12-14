package com.taylan.evkumanda.ui.home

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.SettingsRemote
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import com.taylan.evkumanda.domain.model.Scene
import com.taylan.evkumanda.ui.common.ActionButton
import com.taylan.evkumanda.ui.common.ConfirmDialog
import com.taylan.evkumanda.ui.common.SimpleScaffold
import com.taylan.evkumanda.ui.common.deviceIcon
import com.taylan.evkumanda.ui.common.userMessageRes

@Composable
fun HomeScreen(
    onAddDevice: () -> Unit,
    onOpenDevice: (Long) -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var confirmScene by remember { mutableStateOf<Pair<Scene, List<String>>?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { e ->
            val msg = when (e) {
                is HomeEvent.Error -> context.getString(e.error.userMessageRes())
                is HomeEvent.SceneDone -> context.getString(R.string.scene_done, e.name)
                HomeEvent.HoldHint -> context.getString(R.string.hold_to_send)
            }
            snackbar.showSnackbar(msg)
        }
    }

    SimpleScaffold(
        title = stringResource(R.string.home_title),
        snackbarHostState = snackbar,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddDevice,
                icon = { Icon(Icons.Filled.Add, null) },
                text = { Text(stringResource(R.string.home_add_device)) },
            )
        },
    ) { padding ->
        when {
            state.loading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            state.rooms.isEmpty() -> EmptyHome(Modifier.padding(padding))
            else -> LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (state.scenes.isNotEmpty()) {
                    item(key = "scenes") {
                        SceneChips(state.scenes) { scene ->
                            viewModel.onSceneClick(scene) { devices -> confirmScene = scene to devices }
                        }
                    }
                }
                state.rooms.forEach { group ->
                    item(key = "room:${group.room}") {
                        Text(
                            group.room ?: stringResource(R.string.home_no_room),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                    items(group.devices, key = { "device:${it.device.id}" }) { card ->
                        DeviceCardView(
                            card,
                            onOpen = { onOpenDevice(card.device.id) },
                            onSend = { viewModel.send(card.device, it) },
                            onHoldHint = { viewModel.holdHint() },
                        )
                    }
                }
            }
        }
    }

    confirmScene?.let { (scene, names) ->
        ConfirmDialog(
            title = stringResource(R.string.confirm_scene_title, scene.name),
            text = stringResource(R.string.confirm_scene_text, names.joinToString(", ")),
            onConfirm = { confirmScene = null; viewModel.runScene(scene) },
            onDismiss = { confirmScene = null },
        )
    }
}

@Composable
private fun EmptyHome(modifier: Modifier) {
    Column(
        modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Outlined.SettingsRemote, null, Modifier.size(72.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.home_empty), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun SceneChips(scenes: List<Scene>, onClick: (Scene) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(scenes, key = { it.id }) { scene ->
            AssistChip(
                onClick = { onClick(scene) },
                label = { Text(scene.name) },
                leadingIcon = { Icon(Icons.Outlined.AutoAwesome, null) },
            )
        }
    }
}

@Composable
private fun DeviceCardView(
    card: DeviceCard,
    onOpen: () -> Unit,
    onSend: (com.taylan.evkumanda.domain.model.Action) -> Unit,
    onHoldHint: () -> Unit,
) {
    Card(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(deviceIcon(card.device.icon), null, Modifier.size(28.dp))
                Spacer(Modifier.width(12.dp))
                Text(card.device.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            }
            if (card.quickActions.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    card.quickActions.forEach { action ->
                        ActionButton(
                            action = action,
                            onSend = { onSend(action) },
                            compact = true,
                            requiresHold = card.device.requiresConfirmation,
                            onHoldHint = onHoldHint,
                            modifier = Modifier.weight(1f).height(64.dp),
                        )
                    }
                    repeat(3 - card.quickActions.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
