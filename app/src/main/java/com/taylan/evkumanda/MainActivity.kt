package com.taylan.evkumanda

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taylan.evkumanda.domain.repository.AppSettings
import com.taylan.evkumanda.domain.repository.SettingsRepository
import com.taylan.evkumanda.ui.common.LocalHapticsEnabled
import com.taylan.evkumanda.ui.navigation.EvKumandaNavHost
import com.taylan.evkumanda.ui.theme.EvKumandaTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by settingsRepository.settings.collectAsStateWithLifecycle(AppSettings())
            CompositionLocalProvider(LocalHapticsEnabled provides settings.hapticsEnabled) {
                EvKumandaTheme {
                    EvKumandaNavHost()
                }
            }
        }
    }
}
