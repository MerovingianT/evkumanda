package com.taylan.evkumanda.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.taylan.evkumanda.R
import com.taylan.evkumanda.ui.common.SimpleScaffold

@Composable
fun SettingsScreen() {
    SimpleScaffold(title = stringResource(R.string.settings_title)) { padding ->
        Box(Modifier.fillMaxSize().padding(padding))
    }
}
