package com.taylan.evkumanda.domain.usecase

import com.taylan.evkumanda.domain.model.Device
import com.taylan.evkumanda.domain.model.Scene
import com.taylan.evkumanda.domain.repository.DeviceRepository
import kotlinx.coroutines.delay
import javax.inject.Inject

/** Bir senaryonun adımlarını sırayla, aralarındaki bekleme süreleriyle çalıştırır. */
class RunSceneUseCase @Inject constructor(
    private val devices: DeviceRepository,
    private val sendAction: SendActionUseCase,
) {
    /** Senaryoda onay gerektiren cihaz var mı? Varsa başlatmadan önce tek bir onay alınır. */
    suspend fun confirmationDevices(scene: Scene): List<Device> =
        scene.steps.mapNotNull { step -> devices.getAction(step.actionId)?.let { devices.getDevice(it.deviceId) } }
            .filter { it.requiresConfirmation }
            .distinctBy { it.id }

    /**
     * Adımları çalıştırır. Bir adım başarısız olursa diğerlerine devam edilir; en az bir hata varsa
     * ilk hata döner. Silinmiş eylemler atlanır.
     */
    suspend operator fun invoke(scene: Scene): Result<Unit> {
        var firstError: Throwable? = null
        for ((index, step) in scene.steps.withIndex()) {
            val action = devices.getAction(step.actionId)
            val device = action?.let { devices.getDevice(it.deviceId) }
            if (action != null && device != null) {
                sendAction(device, action).onFailure { if (firstError == null) firstError = it }
            }
            if (index < scene.steps.lastIndex && step.delayAfterMs > 0) delay(step.delayAfterMs.toLong())
        }
        return firstError?.let { Result.failure(it) } ?: Result.success(Unit)
    }
}
