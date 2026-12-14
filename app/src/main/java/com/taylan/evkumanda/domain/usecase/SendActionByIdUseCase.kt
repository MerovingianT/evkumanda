package com.taylan.evkumanda.domain.usecase

import com.taylan.evkumanda.domain.model.Action
import com.taylan.evkumanda.domain.model.Device
import com.taylan.evkumanda.domain.repository.DeviceRepository
import javax.inject.Inject

/**
 * Uygulama dışından (Hızlı Ayarlar kutucuğu, widget) bir eylemi kimliğiyle gönderir.
 * Onay gerektiren cihazlarda göndermez; çağıran taraf uygulamayı açmalıdır.
 */
class SendActionByIdUseCase @Inject constructor(
    private val devices: DeviceRepository,
    private val sendAction: SendActionUseCase,
) {
    sealed interface Outcome {
        data class Sent(val action: Action) : Outcome
        data class NeedsConfirmation(val device: Device, val action: Action) : Outcome
        data object NotFound : Outcome
        data class Failed(val error: Throwable) : Outcome
    }

    suspend fun resolve(actionId: Long): Pair<Device, Action>? {
        val action = devices.getAction(actionId) ?: return null
        val device = devices.getDevice(action.deviceId) ?: return null
        return device to action
    }

    suspend operator fun invoke(actionId: Long): Outcome {
        val (device, action) = resolve(actionId) ?: return Outcome.NotFound
        if (device.requiresConfirmation) return Outcome.NeedsConfirmation(device, action)
        return sendAction(device, action).fold({ Outcome.Sent(action) }, { Outcome.Failed(it) })
    }
}
