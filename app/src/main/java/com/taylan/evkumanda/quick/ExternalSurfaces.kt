package com.taylan.evkumanda.quick

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.glance.appwidget.updateAll
import com.taylan.evkumanda.MainActivity
import com.taylan.evkumanda.R
import com.taylan.evkumanda.di.ApplicationScope
import com.taylan.evkumanda.domain.repository.DeviceRepository
import com.taylan.evkumanda.domain.repository.SceneRepository
import com.taylan.evkumanda.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Uygulama dışındaki yüzeyleri (widget, Hızlı Ayarlar kutucuğu, senaryo kısayolları) veriyle güncel tutar.
 * Uygulama açılışında bir kez başlatılır.
 */
@Singleton
class ExternalSurfaces @Inject constructor(
    @ApplicationContext private val context: Context,
    private val devices: DeviceRepository,
    private val scenes: SceneRepository,
    private val settings: SettingsRepository,
    @ApplicationScope private val scope: CoroutineScope,
) {
    @OptIn(FlowPreview::class)
    fun start() {
        scope.launch {
            scenes.observeScenes()
                .map { list -> list.map { it.id to it.name } }
                .distinctUntilChanged()
                .collect { runCatching { publishShortcuts(it) } }
        }
        scope.launch {
            combine(devices.observeDevices(), settings.settings) { d, s ->
                Triple(d.map { it.device }, d.flatMap { it.actions }.map { it.id to it.label }, s.tileActionId to s.widgetActionIds)
            }
                .distinctUntilChanged()
                .debounce(300)
                .collect {
                    runCatching { ActionsWidget().updateAll(context) }
                    runCatching { ActionTileService.requestUpdate(context) }
                }
        }
    }

    private fun publishShortcuts(list: List<Pair<Long, String>>) {
        val max = minOf(MAX_SHORTCUTS, ShortcutManagerCompat.getMaxShortcutCountPerActivity(context))
        val shortcuts = list.take(max).mapIndexed { rank, (id, name) ->
            ShortcutInfoCompat.Builder(context, "scene_$id")
                .setShortLabel(name)
                .setLongLabel(context.getString(R.string.shortcut_run_scene, name))
                .setIcon(IconCompat.createWithResource(context, R.drawable.ic_shortcut_scene))
                .setIntent(runSceneIntent(context, id))
                .setRank(rank)
                .build()
        }
        ShortcutManagerCompat.setDynamicShortcuts(context, shortcuts)
    }

    companion object {
        private const val MAX_SHORTCUTS = 4
        const val ACTION_RUN_SCENE = "com.taylan.evkumanda.action.RUN_SCENE"
        const val EXTRA_SCENE_ID = "scene_id"

        fun runSceneIntent(context: Context, sceneId: Long): Intent =
            Intent(context, MainActivity::class.java)
                .setAction(ACTION_RUN_SCENE)
                .putExtra(EXTRA_SCENE_ID, sceneId)
    }
}
