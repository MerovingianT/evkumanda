package com.taylan.evkumanda.data.db

import com.taylan.evkumanda.domain.model.Action
import com.taylan.evkumanda.domain.model.Command
import com.taylan.evkumanda.domain.model.Device
import com.taylan.evkumanda.domain.model.Scene
import com.taylan.evkumanda.domain.model.SceneStep
import com.taylan.evkumanda.domain.model.typeKey
import kotlinx.serialization.json.Json

/** Command ↔ JSON. `type` ayırıcısı sealed sınıfın @SerialName değeridir. */
object CommandJson {
    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        classDiscriminator = "type"
    }

    fun encode(command: Command): String = json.encodeToString(Command.serializer(), command)
    fun decode(text: String): Command = json.decodeFromString(Command.serializer(), text)
}

fun DeviceEntity.toDomain() = Device(id, name, room, icon, transportId, requiresConfirmation, sortOrder)

fun Device.toEntity() = DeviceEntity(id, name, room?.takeIf { it.isNotBlank() }, icon, transportId, requiresConfirmation, sortOrder)

fun ActionEntity.toDomain() = Action(
    id = id,
    deviceId = deviceId,
    label = label,
    icon = icon,
    command = CommandJson.decode(commandJson),
    repeatWhileHeld = repeatWhileHeld,
    sortOrder = sortOrder,
    pinned = pinned,
)

fun Action.toEntity() = ActionEntity(
    id = id,
    deviceId = deviceId,
    label = label,
    icon = icon,
    commandType = command.typeKey,
    commandJson = CommandJson.encode(command),
    repeatWhileHeld = repeatWhileHeld,
    sortOrder = sortOrder,
    pinned = pinned,
)

fun SceneEntity.toDomain(steps: List<SceneStepEntity>) =
    Scene(id, name, steps.sortedBy { it.position }.map { SceneStep(it.actionId, it.delayAfterMs) })
