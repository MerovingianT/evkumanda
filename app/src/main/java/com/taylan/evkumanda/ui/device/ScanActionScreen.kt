package com.taylan.evkumanda.ui.device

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
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taylan.evkumanda.R
import com.taylan.evkumanda.ui.common.SimpleScaffold
import com.taylan.evkumanda.ui.common.rememberHaptic
import com.taylan.evkumanda.ui.common.userMessageRes

@Composable
fun ScanActionScreen(
    onBack: () -> Unit,
    onManual: () -> Unit,
    viewModel: ScanActionViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val haptic = rememberHaptic()
    LaunchedEffect(Unit) { viewModel.errors.collect { snackbar.showSnackbar(context.getString(it.userMessageRes())) } }

    SimpleScaffold(title = stringResource(R.string.add_button_scan_title), onBack = onBack, snackbarHostState = snackbar) { padding ->
        when {
            state.loading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            state.candidates.isEmpty() -> Column(
                Modifier.fillMaxSize().padding(padding).padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(R.string.add_button_scan_empty), textAlign = TextAlign.Center)
                Spacer(Modifier.height(16.dp))
                Button(onClick = onManual) { Text(stringResource(R.string.add_button_manual)) }
            }
            else -> LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item { Text(stringResource(R.string.add_button_scan_hint), style = MaterialTheme.typography.bodyMedium) }
                items(state.candidates, key = { it.key }) { c ->
                    Card {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(c.label, style = MaterialTheme.typography.titleSmall)
                                Text(c.option.name, style = MaterialTheme.typography.bodySmall)
                            }
                            FilledTonalButton(onClick = { haptic.tick(); viewModel.tryButton(c) }) { Text(stringResource(R.string.button_try)) }
                            Spacer(Modifier.width(4.dp))
                            IconButton(onClick = { viewModel.add(c) }, enabled = !c.added) {
                                Icon(
                                    if (c.added) Icons.Outlined.Check else Icons.Outlined.Add,
                                    stringResource(R.string.add),
                                    tint = if (c.added) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
