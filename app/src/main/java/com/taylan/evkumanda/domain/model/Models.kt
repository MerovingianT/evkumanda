package com.taylan.evkumanda.domain.model

data class Device(
    val id: Long = 0,
    val name: String,
    val room: String?,
    val icon: String,
    val transportId: String,
    val requiresConfirmation: Boolean = false,
    val sortOrder: Int = 0,
)

data class Action(
    val id: Long = 0,
    val deviceId: Long,
    val label: String,
    val icon: String?,
    val command: Command,
    val repeatWhileHeld: Boolean = false,
    val sortOrder: Int = 0,
    /** Ana ekrandaki kartta doğrudan gösterilsin mi (en fazla 3). */
    val pinned: Boolean = false,
)

data class Scene(
    val id: Long = 0,
    val name: String,
    val steps: List<SceneStep>,
)

data class SceneStep(
    val actionId: Long,
    val delayAfterMs: Int,
)

/** Cihaz ve eylemleri birlikte. */
data class DeviceWithActions(
    val device: Device,
    val actions: List<Action>,
)
