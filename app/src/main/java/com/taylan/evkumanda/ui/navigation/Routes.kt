package com.taylan.evkumanda.ui.navigation

import kotlinx.serialization.Serializable

@Serializable data object HomeRoute
@Serializable data object ScenesRoute
@Serializable data object SettingsRoute
@Serializable data object AddDeviceRoute
@Serializable data class DeviceRoute(val deviceId: Long)

/** Elle kod ekleme. [deviceId] null ise yeni cihaz oluşturulur, değilse o cihaza eylem eklenir. */
@Serializable data class ManualAddRoute(val deviceId: Long? = null)

/** Mevcut bir cihaza tarama ile yeni tuş ekleme. */
@Serializable data class ScanActionRoute(val deviceId: Long)

/** Senaryo düzenleyici. [sceneId] null ise yeni senaryo. */
@Serializable data class SceneEditRoute(val sceneId: Long? = null)
