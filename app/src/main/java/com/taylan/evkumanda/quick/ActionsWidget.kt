package com.taylan.evkumanda.quick

import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.taylan.evkumanda.MainActivity
import com.taylan.evkumanda.R
import com.taylan.evkumanda.domain.repository.DeviceRepository
import com.taylan.evkumanda.domain.repository.SettingsRepository
import com.taylan.evkumanda.domain.usecase.SendActionByIdUseCase
import com.taylan.evkumanda.domain.usecase.SendActionByIdUseCase.Outcome
import com.taylan.evkumanda.ui.common.userMessageRes
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun devices(): DeviceRepository
    fun settings(): SettingsRepository
    fun sendById(): SendActionByIdUseCase
}

private fun Context.entryPoint() = EntryPointAccessors.fromApplication(applicationContext, WidgetEntryPoint::class.java)

private data class WidgetButton(val actionId: Long, val label: String, val deviceName: String, val needsConfirmation: Boolean)

/** Ana ekran widget'ı: Ayarlar'da seçilen 2–4 eylem. Onay gerektiren cihazların eylemleri uygulamayı açar. */
class ActionsWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val ep = context.entryPoint()
        val ids = ep.settings().current().widgetActionIds
        val all = ep.devices().getDevices()
        val buttons = ids.mapNotNull { actionId ->
            all.firstNotNullOfOrNull { d ->
                d.actions.firstOrNull { it.id == actionId }?.let { WidgetButton(it.id, it.label, d.device.name, d.device.requiresConfirmation) }
            }
        }
        val emptyText = context.getString(R.string.widget_empty)
        provideContent {
            GlanceTheme { Content(buttons, emptyText) }
        }
    }

    @Composable
    private fun Content(buttons: List<WidgetButton>, emptyText: String) {
        Box(
            GlanceModifier.fillMaxSize().background(GlanceTheme.colors.widgetBackground).cornerRadius(20.dp).padding(8.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (buttons.isEmpty()) {
                Text(
                    emptyText,
                    modifier = GlanceModifier.fillMaxWidth().clickable(actionStartActivity<MainActivity>()),
                    style = TextStyle(color = GlanceTheme.colors.onSurface, textAlign = TextAlign.Center, fontSize = 13.sp),
                )
            } else {
                Row(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    buttons.forEachIndexed { i, b ->
                        if (i > 0) Spacer(GlanceModifier.width(6.dp))
                        val click = if (b.needsConfirmation) {
                            actionStartActivity<MainActivity>()
                        } else {
                            actionRunCallback<SendActionCallback>(actionParametersOf(SendActionCallback.ACTION_ID to b.actionId))
                        }
                        Column(
                            GlanceModifier.defaultWeight().fillMaxHeight()
                                .background(GlanceTheme.colors.primaryContainer).cornerRadius(16.dp)
                                .padding(4.dp).clickable(click),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                b.label,
                                maxLines = 2,
                                style = TextStyle(
                                    color = GlanceTheme.colors.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    textAlign = TextAlign.Center,
                                ),
                            )
                            Spacer(GlanceModifier.height(2.dp))
                            Text(
                                b.deviceName,
                                maxLines = 1,
                                style = TextStyle(color = GlanceTheme.colors.onPrimaryContainer, fontSize = 11.sp, textAlign = TextAlign.Center),
                            )
                        }
                    }
                }
            }
        }
    }
}

class SendActionCallback : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[ACTION_ID] ?: return
        val outcome = context.entryPoint().sendById()(id)
        val message = when (outcome) {
            is Outcome.Sent -> null
            is Outcome.Failed -> outcome.error.userMessageRes()
            is Outcome.NeedsConfirmation -> R.string.hold_to_send
            Outcome.NotFound -> R.string.widget_missing
        }
        if (message != null) {
            withContext(Dispatchers.Main) { Toast.makeText(context, message, Toast.LENGTH_SHORT).show() }
        }
    }

    companion object {
        val ACTION_ID = ActionParameters.Key<Long>("action_id")
    }
}

class ActionsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ActionsWidget()
}
