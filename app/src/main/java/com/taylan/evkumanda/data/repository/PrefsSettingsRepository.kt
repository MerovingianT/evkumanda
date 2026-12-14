package com.taylan.evkumanda.data.repository

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.taylan.evkumanda.domain.repository.AppSettings
import com.taylan.evkumanda.domain.repository.ScanSpeed
import com.taylan.evkumanda.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Basit ayarlar SharedPreferences'ta tutulur. */
@Singleton
class PrefsSettingsRepository @Inject constructor(
    @ApplicationContext context: Context,
) : SettingsRepository {
    private val prefs: SharedPreferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(read())

    override val settings: StateFlow<AppSettings> = state.asStateFlow()

    override suspend fun current(): AppSettings = state.value

    override suspend fun setScanSpeed(speed: ScanSpeed) = update { putString(KEY_SPEED, speed.name) }

    override suspend fun setHapticsEnabled(enabled: Boolean) = update { putBoolean(KEY_HAPTICS, enabled) }

    override suspend fun setTileActionId(actionId: Long?) = update {
        if (actionId == null) remove(KEY_TILE) else putLong(KEY_TILE, actionId)
    }

    override suspend fun setWidgetActionIds(actionIds: List<Long>) = update {
        putString(KEY_WIDGET, actionIds.take(MAX_WIDGET_ACTIONS).joinToString(","))
    }

    private fun update(block: SharedPreferences.Editor.() -> Unit) {
        prefs.edit(commit = true, action = block)
        state.value = read()
    }

    private fun read() = AppSettings(
        scanSpeed = prefs.getString(KEY_SPEED, null)?.let { runCatching { ScanSpeed.valueOf(it) }.getOrNull() } ?: ScanSpeed.NORMAL,
        hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
        tileActionId = if (prefs.contains(KEY_TILE)) prefs.getLong(KEY_TILE, 0) else null,
        widgetActionIds = prefs.getString(KEY_WIDGET, null).orEmpty().split(',').mapNotNull { it.toLongOrNull() },
    )

    companion object {
        const val MAX_WIDGET_ACTIONS = 4
        private const val KEY_WIDGET = "widget_actions"
        private const val KEY_SPEED = "scan_speed"
        private const val KEY_HAPTICS = "haptics"
        private const val KEY_TILE = "tile_action"
    }
}
