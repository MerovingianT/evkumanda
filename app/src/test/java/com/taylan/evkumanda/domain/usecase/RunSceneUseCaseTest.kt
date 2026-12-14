package com.taylan.evkumanda.domain.usecase

import com.taylan.evkumanda.domain.model.Action
import com.taylan.evkumanda.domain.model.Command
import com.taylan.evkumanda.domain.model.Device
import com.taylan.evkumanda.domain.model.DeviceWithActions
import com.taylan.evkumanda.domain.model.Scene
import com.taylan.evkumanda.domain.model.SceneStep
import com.taylan.evkumanda.domain.repository.DeviceRepository
import com.taylan.evkumanda.domain.transport.Capability
import com.taylan.evkumanda.domain.transport.CommandDispatcher
import com.taylan.evkumanda.domain.transport.Transport
import com.taylan.evkumanda.domain.transport.TransportException
import com.taylan.evkumanda.domain.transport.TransportRegistry
import com.taylan.evkumanda.ir.IrProtocolType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RunSceneUseCaseTest {

    private class Recorder(val failOn: Set<Long> = emptySet(), val clock: () -> Long) : Transport {
        val sent = mutableListOf<Pair<Long, Long>>() // komut -> zaman
        override val id = "phone_ir"
        override val displayName = "Test"
        override val capabilities = setOf(Capability.IR_SEND)
        override fun supports(command: Command) = true
        override suspend fun isAvailable() = true
        override suspend fun send(command: Command): Result<Unit> {
            val c = (command as Command.IrProtocol).command
            if (c in failOn) return Result.failure(TransportException(TransportException.Reason.SEND_FAILED))
            sent += c to clock()
            return Result.success(Unit)
        }
    }

    private val tv = Device(id = 1, name = "TV", room = null, icon = "tv", transportId = "phone_ir")
    private val heater = Device(id = 2, name = "Isıtıcı", room = null, icon = "heater", transportId = "phone_ir", requiresConfirmation = true)
    private fun action(id: Long, deviceId: Long) =
        Action(id = id, deviceId = deviceId, label = "A$id", icon = null, command = Command.IrProtocol(IrProtocolType.NEC, 0, id))

    private val actions = listOf(action(10, 1), action(11, 1), action(20, 2))

    private inner class Devices : DeviceRepository {
        override fun observeDevices(): Flow<List<DeviceWithActions>> = emptyFlow()
        override fun observeDevice(id: Long): Flow<DeviceWithActions?> = emptyFlow()
        override suspend fun getDevices() = emptyList<DeviceWithActions>()
        override suspend fun getDevice(id: Long): Device? = listOf(tv, heater).firstOrNull { it.id == id }
        override suspend fun getAction(id: Long): Action? = actions.firstOrNull { it.id == id }
        override suspend fun addDevice(device: Device, actions: List<Action>) = 0L
        override suspend fun updateDevice(device: Device) = Unit
        override suspend fun deleteDevice(id: Long) = Unit
        override suspend fun addAction(action: Action) = 0L
        override suspend fun updateAction(action: Action) = Unit
        override suspend fun deleteAction(id: Long) = Unit
        override suspend fun reorderActions(deviceId: Long, orderedActionIds: List<Long>) = Unit
        override suspend fun reorderDevices(orderedDeviceIds: List<Long>) = Unit
    }

    @Test
    fun `adimlar sirayla ve beklemelerle gonderilir, silinmis eylem atlanir`() = runTest {
        val t = Recorder(clock = { currentTime })
        val uc = RunSceneUseCase(Devices(), SendActionUseCase(CommandDispatcher(TransportRegistry(setOf(t)))))
        val scene = Scene(name = "Film", steps = listOf(SceneStep(10, 1000), SceneStep(99, 500), SceneStep(11, 0)))
        assertTrue(uc(scene).isSuccess)
        assertEquals(listOf(10L to 0L, 11L to 1500L), t.sent)
    }

    @Test
    fun `hata olsa da kalan adimlar calisir ve ilk hata doner`() = runTest {
        val t = Recorder(failOn = setOf(10), clock = { currentTime })
        val uc = RunSceneUseCase(Devices(), SendActionUseCase(CommandDispatcher(TransportRegistry(setOf(t)))))
        val result = uc(Scene(name = "x", steps = listOf(SceneStep(10, 0), SceneStep(11, 0))))
        assertTrue(result.isFailure)
        assertEquals(listOf(11L), t.sent.map { it.first })
    }

    @Test
    fun `onay gerektiren cihazlar tekil listelenir`() = runTest {
        val uc = RunSceneUseCase(Devices(), SendActionUseCase(CommandDispatcher(TransportRegistry(emptySet()))))
        val list = uc.confirmationDevices(Scene(name = "x", steps = listOf(SceneStep(20, 0), SceneStep(10, 0), SceneStep(20, 0))))
        assertEquals(listOf("Isıtıcı"), list.map { it.name })
    }
}
