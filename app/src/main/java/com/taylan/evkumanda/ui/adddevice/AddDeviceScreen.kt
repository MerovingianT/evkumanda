package com.taylan.evkumanda.ui.adddevice

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.taylan.evkumanda.R
import com.taylan.evkumanda.ui.common.SimpleScaffold

@Composable
fun AddDeviceScreen(onBack: () -> Unit) {
    SimpleScaffold(title = stringResource(R.string.add_device_title), onBack = onBack) { padding ->
        Box(Modifier.fillMaxSize().padding(padding))
    }
}
