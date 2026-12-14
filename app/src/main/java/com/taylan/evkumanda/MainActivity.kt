package com.taylan.evkumanda

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.taylan.evkumanda.ui.navigation.EvKumandaNavHost
import com.taylan.evkumanda.ui.theme.EvKumandaTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EvKumandaTheme {
                EvKumandaNavHost()
            }
        }
    }
}
