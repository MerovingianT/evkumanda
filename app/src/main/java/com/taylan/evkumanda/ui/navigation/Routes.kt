package com.taylan.evkumanda.ui.navigation

import kotlinx.serialization.Serializable

@Serializable data object HomeRoute
@Serializable data object ScenesRoute
@Serializable data object SettingsRoute
@Serializable data object AddDeviceRoute
@Serializable data class DeviceRoute(val deviceId: Long)
