package com.taylan.evkumanda.ui.common

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Garage
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Pool
import androidx.compose.material.icons.outlined.Speaker
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material.icons.outlined.DevicesOther
import androidx.compose.material.icons.outlined.Fence
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.automirrored.outlined.Input
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.BrightnessHigh
import androidx.compose.material.icons.outlined.BrightnessLow
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.PowerOff
import androidx.compose.material.icons.outlined.Power
import androidx.compose.ui.graphics.vector.ImageVector
import com.taylan.evkumanda.R
import com.taylan.evkumanda.domain.model.DeviceIcons
import com.taylan.evkumanda.domain.repository.DeviceGroup
import com.taylan.evkumanda.ir.ButtonNormalizer as B

/** Standart tuş adı → Türkçe etiket. */
@StringRes
fun buttonLabelRes(normalized: String): Int? = when (normalized) {
    B.POWER -> R.string.btn_power
    B.POWER_ON -> R.string.btn_power_on
    B.POWER_OFF -> R.string.btn_power_off
    B.VOL_UP -> R.string.btn_vol_up
    B.VOL_DOWN -> R.string.btn_vol_down
    B.MUTE -> R.string.btn_mute
    B.INPUT -> R.string.btn_input
    B.MODE -> R.string.btn_mode
    B.TEMP_UP -> R.string.btn_temp_up
    B.TEMP_DOWN -> R.string.btn_temp_down
    B.FAN -> R.string.btn_fan
    B.FAN_UP -> R.string.btn_fan_up
    B.FAN_DOWN -> R.string.btn_fan_down
    B.TIMER -> R.string.btn_timer
    B.OSC -> R.string.btn_osc
    B.PLAY_PAUSE -> R.string.btn_play_pause
    B.PLAY -> R.string.btn_play
    B.PAUSE -> R.string.btn_pause
    B.STOP -> R.string.btn_stop
    B.NEXT -> R.string.btn_next
    B.PREV -> R.string.btn_prev
    B.CH_UP -> R.string.btn_ch_up
    B.CH_DOWN -> R.string.btn_ch_down
    B.BLUETOOTH -> R.string.btn_bluetooth
    B.SLEEP -> R.string.btn_sleep
    B.BRIGHT_UP -> R.string.btn_bright_up
    B.BRIGHT_DOWN -> R.string.btn_bright_down
    B.BASS_UP -> R.string.btn_bass_up
    B.BASS_DOWN -> R.string.btn_bass_down
    B.UP -> R.string.btn_up
    B.DOWN -> R.string.btn_down
    B.LEFT -> R.string.btn_left
    B.RIGHT -> R.string.btn_right
    B.OK -> R.string.btn_ok
    B.MENU -> R.string.btn_menu
    B.BACK -> R.string.btn_back
    B.HOME -> R.string.btn_home
    else -> null
}

/** Etiket: bilinen tuşlar için Türkçe karşılık, diğerleri için kaynak dosyadaki ad. */
fun buttonLabel(context: Context, normalized: String, originalName: String): String =
    buttonLabelRes(normalized)?.let { context.getString(it) }
        ?: originalName.replace('_', ' ').trim().replaceFirstChar { it.uppercase() }

/** Eylem ikon anahtarı (standart tuş adının küçük harfi) → ikon. */
fun actionIcon(key: String?): ImageVector? = when (key?.uppercase()) {
    B.POWER -> Icons.Outlined.PowerSettingsNew
    B.POWER_ON -> Icons.Outlined.Power
    B.POWER_OFF -> Icons.Outlined.PowerOff
    B.VOL_UP -> Icons.AutoMirrored.Outlined.VolumeUp
    B.VOL_DOWN -> Icons.Outlined.Remove
    B.MUTE -> Icons.AutoMirrored.Outlined.VolumeOff
    B.INPUT -> Icons.AutoMirrored.Outlined.Input
    B.MODE -> Icons.Outlined.Tune
    B.TEMP_UP, B.TEMP_DOWN -> Icons.Outlined.Thermostat
    B.FAN, B.FAN_UP, B.FAN_DOWN -> Icons.Outlined.Air
    B.TIMER -> Icons.Outlined.Timer
    B.OSC -> Icons.Outlined.Sync
    B.BLUETOOTH -> Icons.Outlined.Bluetooth
    B.PLAY_PAUSE, B.PLAY -> Icons.Outlined.PlayArrow
    B.PAUSE -> Icons.Outlined.Pause
    B.STOP -> Icons.Outlined.Stop
    B.NEXT -> Icons.Outlined.SkipNext
    B.PREV -> Icons.Outlined.SkipPrevious
    B.UP, B.CH_UP -> Icons.Outlined.KeyboardArrowUp
    B.DOWN, B.CH_DOWN -> Icons.Outlined.KeyboardArrowDown
    B.LEFT -> Icons.AutoMirrored.Outlined.KeyboardArrowLeft
    B.RIGHT -> Icons.AutoMirrored.Outlined.KeyboardArrowRight
    B.OK -> Icons.Outlined.Circle
    B.MENU -> Icons.Outlined.Menu
    B.BACK -> Icons.AutoMirrored.Outlined.ArrowBack
    B.HOME -> Icons.Outlined.Home
    B.SLEEP -> Icons.Outlined.Bedtime
    B.BRIGHT_UP -> Icons.Outlined.BrightnessHigh
    B.BRIGHT_DOWN -> Icons.Outlined.BrightnessLow
    B.BASS_UP -> Icons.Outlined.Add
    B.BASS_DOWN -> Icons.Outlined.Remove
    "CUSTOM" -> Icons.Outlined.TouchApp
    else -> null
}

fun deviceIcon(key: String): ImageVector = when (key) {
    DeviceIcons.SPEAKER -> Icons.Outlined.Speaker
    DeviceIcons.HEATER -> Icons.Outlined.Whatshot
    DeviceIcons.FAN -> Icons.Outlined.Air
    DeviceIcons.TV -> Icons.Outlined.Tv
    DeviceIcons.LIGHT -> Icons.Outlined.Lightbulb
    DeviceIcons.PROJECTOR -> Icons.Outlined.Videocam
    DeviceIcons.AC -> Icons.Outlined.AcUnit
    DeviceIcons.GARAGE -> Icons.Outlined.Garage
    DeviceIcons.GATE -> Icons.Outlined.Fence
    DeviceIcons.POOL -> Icons.Outlined.Pool
    else -> Icons.Outlined.DevicesOther
}

@StringRes
fun deviceIconLabel(key: String): Int = when (key) {
    DeviceIcons.SPEAKER -> R.string.icon_speaker
    DeviceIcons.HEATER -> R.string.icon_heater
    DeviceIcons.FAN -> R.string.icon_fan
    DeviceIcons.TV -> R.string.icon_tv
    DeviceIcons.LIGHT -> R.string.icon_light
    DeviceIcons.PROJECTOR -> R.string.icon_projector
    DeviceIcons.AC -> R.string.icon_ac
    DeviceIcons.GARAGE -> R.string.icon_garage
    DeviceIcons.GATE -> R.string.icon_gate
    DeviceIcons.POOL -> R.string.icon_pool
    else -> R.string.icon_other
}

@StringRes
fun groupLabel(group: DeviceGroup): Int = when (group) {
    DeviceGroup.SPEAKER -> R.string.group_speaker
    DeviceGroup.HEATER -> R.string.group_heater
    DeviceGroup.FAN -> R.string.group_fan
    DeviceGroup.TV -> R.string.group_tv
    DeviceGroup.LED -> R.string.group_led
    DeviceGroup.UNKNOWN -> R.string.group_unknown
}

fun groupIcon(group: DeviceGroup): String = when (group) {
    DeviceGroup.SPEAKER -> DeviceIcons.SPEAKER
    DeviceGroup.HEATER -> DeviceIcons.HEATER
    DeviceGroup.FAN -> DeviceIcons.FAN
    DeviceGroup.TV -> DeviceIcons.TV
    DeviceGroup.LED -> DeviceIcons.LIGHT
    DeviceGroup.UNKNOWN -> DeviceIcons.OTHER
}
