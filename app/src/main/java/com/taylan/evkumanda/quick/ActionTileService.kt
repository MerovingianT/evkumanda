package com.taylan.evkumanda.quick

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast
import com.taylan.evkumanda.MainActivity
import com.taylan.evkumanda.R
import com.taylan.evkumanda.domain.repository.SettingsRepository
import com.taylan.evkumanda.domain.usecase.SendActionByIdUseCase
import com.taylan.evkumanda.domain.usecase.SendActionByIdUseCase.Outcome
import com.taylan.evkumanda.ui.common.userMessageRes
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Hızlı Ayarlar kutucuğu: Ayarlar'da seçilen tek bir eylemi gönderir. */
@AndroidEntryPoint
class ActionTileService : TileService() {

    @Inject lateinit var settings: SettingsRepository
    @Inject lateinit var sendById: SendActionByIdUseCase

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onStartListening() {
        super.onStartListening()
        scope.launch { refresh() }
    }

    private suspend fun refresh() {
        val tile = qsTile ?: return
        val id = settings.current().tileActionId
        val resolved = id?.let { sendById.resolve(it) }
        if (resolved == null) {
            tile.label = getString(R.string.tile_label)
            tile.subtitleCompat(getString(R.string.tile_not_set))
            tile.state = Tile.STATE_INACTIVE
        } else {
            val (device, action) = resolved
            tile.label = action.label
            tile.subtitleCompat(device.name)
            tile.state = Tile.STATE_ACTIVE
        }
        tile.updateTile()
    }

    override fun onClick() {
        super.onClick()
        scope.launch {
            val id = settings.current().tileActionId
            if (id == null) {
                openApp()
                return@launch
            }
            when (val outcome = sendById(id)) {
                is Outcome.Sent -> Unit
                is Outcome.NeedsConfirmation, Outcome.NotFound -> openApp()
                is Outcome.Failed -> Toast.makeText(this@ActionTileService, outcome.error.userMessageRes(), Toast.LENGTH_SHORT).show()
            }
        }
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun openApp() {
        val intent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE))
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    private fun Tile.subtitleCompat(text: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) subtitle = text
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        /** Seçim değişince kutucuğun etiketini yeniletir. */
        fun requestUpdate(context: android.content.Context) {
            requestListeningState(context, android.content.ComponentName(context, ActionTileService::class.java))
        }
    }
}
