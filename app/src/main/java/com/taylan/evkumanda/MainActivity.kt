package com.taylan.evkumanda

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.taylan.evkumanda.domain.model.Scene
import com.taylan.evkumanda.domain.repository.AppSettings
import com.taylan.evkumanda.domain.repository.SceneRepository
import com.taylan.evkumanda.domain.repository.SettingsRepository
import com.taylan.evkumanda.domain.usecase.RunSceneUseCase
import com.taylan.evkumanda.quick.ExternalSurfaces
import com.taylan.evkumanda.ui.common.ConfirmDialog
import com.taylan.evkumanda.ui.common.LocalHapticsEnabled
import com.taylan.evkumanda.ui.common.userMessageRes
import com.taylan.evkumanda.ui.navigation.EvKumandaNavHost
import com.taylan.evkumanda.ui.theme.EvKumandaTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var sceneRepository: SceneRepository
    @Inject lateinit var runScene: RunSceneUseCase

    /** Kısayoldan gelen, onay bekleyen senaryo ve onay isteyen cihaz adları */
    private var pendingScene by mutableStateOf<Pair<Scene, List<String>>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by settingsRepository.settings.collectAsStateWithLifecycle(AppSettings())
            CompositionLocalProvider(LocalHapticsEnabled provides settings.hapticsEnabled) {
                EvKumandaTheme {
                    EvKumandaNavHost()
                    pendingScene?.let { (scene, names) ->
                        ConfirmDialog(
                            title = stringResource(R.string.confirm_scene_title, scene.name),
                            text = stringResource(R.string.confirm_scene_text, names.joinToString(", ")),
                            onConfirm = { pendingScene = null; execute(scene) },
                            onDismiss = { pendingScene = null },
                        )
                    }
                }
            }
        }
        if (savedInstanceState == null) handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    /** Uygulama kısayolundan senaryo çalıştırma. */
    private fun handleIntent(intent: Intent?) {
        if (intent?.action != ExternalSurfaces.ACTION_RUN_SCENE) return
        val id = intent.getLongExtra(ExternalSurfaces.EXTRA_SCENE_ID, -1)
        intent.action = null
        lifecycleScope.launch {
            val scene = sceneRepository.getScene(id)
            if (scene == null) {
                Toast.makeText(this@MainActivity, R.string.shortcut_scene_missing, Toast.LENGTH_SHORT).show()
                return@launch
            }
            val names = runScene.confirmationDevices(scene).map { it.name }
            if (names.isEmpty()) execute(scene) else pendingScene = scene to names
        }
    }

    private fun execute(scene: Scene) {
        lifecycleScope.launch {
            val result = runScene(scene)
            val text = result.fold(
                { getString(R.string.scene_done, scene.name) },
                { getString(it.userMessageRes()) },
            )
            Toast.makeText(this@MainActivity, text, Toast.LENGTH_SHORT).show()
        }
    }
}
