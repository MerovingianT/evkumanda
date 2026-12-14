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
import androidx.compose.material3.Button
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
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            val msg = when (event) {
                SettingsEvent.TestSent -> context.getString(R.string.settings_ir_test_sent)
                is SettingsEvent.Error -> context.getString(event.error.userMessageRes())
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
            TransportsSection(state.transports)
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
