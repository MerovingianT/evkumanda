package com.taylan.evkumanda.ui.scenes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalIconButton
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taylan.evkumanda.R
import com.taylan.evkumanda.domain.model.Scene
import com.taylan.evkumanda.ui.common.ConfirmDialog
import com.taylan.evkumanda.ui.common.SimpleScaffold
import com.taylan.evkumanda.ui.common.rememberHaptic
import com.taylan.evkumanda.ui.common.userMessageRes

@Composable
fun ScenesScreen(
    onEdit: (sceneId: Long?) -> Unit,
    viewModel: ScenesViewModel = hiltViewModel(),
) {
    val scenes by viewModel.scenes.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val haptic = rememberHaptic()
    var confirm by remember { mutableStateOf<Pair<Scene, List<String>>?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { e ->
            snackbar.showSnackbar(
                when (e) {
                    is ScenesEvent.Done -> context.getString(R.string.scene_done, e.name)
                    is ScenesEvent.Error -> context.getString(e.error.userMessageRes())
                },
            )
        }
    }

    SimpleScaffold(
        title = stringResource(R.string.scenes_title),
        snackbarHostState = snackbar,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onEdit(null) },
                icon = { Icon(Icons.Outlined.Add, null) },
                text = { Text(stringResource(R.string.scene_new)) },
            )
        },
    ) { padding ->
        val list = scenes
        when {
            list == null -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            list.isEmpty() -> Column(
                Modifier.fillMaxSize().padding(padding).padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(Icons.Outlined.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.scenes_empty), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.scenes_empty_hint), textAlign = TextAlign.Center)
            }
            else -> LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(list, key = { it.id }) { scene ->
                    Card(Modifier.clickable { onEdit(scene.id) }) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.AutoAwesome, null)
                            Spacer(Modifier.width(16.dp))
                            Column(Modifier.weight(1f)) {
                                Text(scene.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    pluralStringResource(R.plurals.scene_steps, scene.steps.size, scene.steps.size),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            FilledTonalIconButton(onClick = {
                                haptic.tick()
                                viewModel.onRun(scene) { names -> confirm = scene to names }
                            }) {
                                Icon(Icons.Outlined.PlayArrow, stringResource(R.string.scene_run))
                            }
                        }
                    }
                }
            }
        }
    }

    confirm?.let { (scene, names) ->
        ConfirmDialog(
            title = stringResource(R.string.confirm_scene_title, scene.name),
            text = stringResource(R.string.confirm_scene_text, names.joinToString(", ")),
            onConfirm = { confirm = null; viewModel.run(scene) },
            onDismiss = { confirm = null },
        )
    }
}
