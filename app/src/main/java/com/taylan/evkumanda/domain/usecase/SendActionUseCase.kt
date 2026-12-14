package com.taylan.evkumanda.domain.usecase

import com.taylan.evkumanda.domain.model.Action
import com.taylan.evkumanda.domain.model.Command
import com.taylan.evkumanda.domain.model.Device
import com.taylan.evkumanda.domain.transport.CommandDispatcher
import javax.inject.Inject

/** Bir cihazın eylemini, cihazın taşıyıcısı üzerinden gönderir. */
class SendActionUseCase @Inject constructor(
    private val dispatcher: CommandDispatcher,
) {
    suspend operator fun invoke(device: Device, action: Action): Result<Unit> =
        dispatcher.dispatch(device.transportId, action.command)
}

/** Henüz kaydedilmemiş bir komutu (tarama, test, "Dene" butonu) gönderir. */
class SendCommandUseCase @Inject constructor(
    private val dispatcher: CommandDispatcher,
) {
    suspend operator fun invoke(transportId: String, command: Command): Result<Unit> =
        dispatcher.dispatch(transportId, command)
}
