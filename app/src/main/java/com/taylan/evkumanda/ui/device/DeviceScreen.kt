package com.taylan.evkumanda.ui.device

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.taylan.evkumanda.ui.common.SimpleScaffold

@Composable
fun DeviceScreen(deviceId: Long, onBack: () -> Unit) {
    SimpleScaffold(title = "", onBack = onBack) { padding ->
        Box(Modifier.fillMaxSize().padding(padding))
    }
}
