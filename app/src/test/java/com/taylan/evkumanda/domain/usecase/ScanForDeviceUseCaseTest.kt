package com.taylan.evkumanda.domain.usecase

import app.cash.turbine.test
import com.taylan.evkumanda.domain.model.Action
import com.taylan.evkumanda.domain.model.Command
import com.taylan.evkumanda.domain.model.Device
import com.taylan.evkumanda.domain.model.DeviceWithActions
import com.taylan.evkumanda.domain.repository.CodeButton
import com.taylan.evkumanda.domain.repository.DeviceGroup
import com.taylan.evkumanda.domain.repository.DeviceRepository
import com.taylan.evkumanda.domain.repository.IrCodeRepository
import com.taylan.evkumanda.domain.repository.ScanCandidate
import com.taylan.evkumanda.domain.transport.Capability
import com.taylan.evkumanda.domain.transport.CommandDispatcher
import com.taylan.evkumanda.domain.transport.Transport
import com.taylan.evkumanda.domain.transport.TransportException
import com.taylan.evkumanda.domain.transport.TransportRegistry
import com.taylan.evkumanda.ir.IrProtocolType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanForDeviceUseCaseTest {

    private class RecordingTransport(var fail: Boolean = false) : Transport {
        val sent = mutableListOf<Command>()
        override val id = "phone_ir"
        override val displayName = "Test"
        override val capabilities = setOf(Capability.IR_SEND)
        override fun supports(command: Command) = true
        override suspend fun isAvailable() = true
        override suspend fun send(command: Command): Result<Unit> {
            if (fail) return Result.failure(TransportException(TransportException.Reason.NO_IR_EMITTER))
            sent += command
            return Result.success(Unit)
        }
    }

    private fun nec(cmd: Long) = Command.IrProtocol(IrProtocolType.NEC, 0, cmd)
    private val candidates = (0 until 20).map { ScanCandidate(it, 20 - it, "NEC:0:${it.toString(16)}", nec(it.toLong())) }

    private class FakeIrCodes(private val list: List<ScanCandidate>, private val buttons: List<CodeButton> = emptyList()) : IrCodeRepository {
        override suspend fun scanCount(group: DeviceGroup) = list.size
        override suspend fun scanCodes(group: DeviceGroup, fromRank: Int, limit: Int) = list.drop(fromRank).take(limit)
        override suspend fun buttonsForPowerSignal(signalKey: String) = buttons
        override suspend fun sourceInfo(): String? = null
    }

    private class FakeDevices : DeviceRepository {
        var saved: Pair<Device, List<Action>>? = null
        override fun observeDevices(): Flow<List<DeviceWithActions>> = emptyFlow()
        override fun observeDevice(id: Long): Flow<DeviceWithActions?> = emptyFlow()
        override suspend fun getDevices() = emptyList<DeviceWithActions>()
        override suspend fun getDevice(id: Long): Device? = null
        override suspend fun getAction(id: Long): Action? = null
        override suspend fun addDevice(device: Device, actions: List<Action>): Long { saved = device to actions; return 1 }
        override suspend fun updateDevice(device: Device) = Unit
        override suspend fun deleteDevice(id: Long) = Unit
        override suspend fun addAction(action: Action) = 1L
        override suspend fun updateAction(action: Action) = Unit
        override suspend fun deleteAction(id: Long) = Unit
        override suspend fun reorderActions(deviceId: Long, orderedActionIds: List<Long>) = Unit
        override suspend fun reorderDevices(orderedDeviceIds: List<Long>) = Unit
    }

    private fun useCase(
        transport: RecordingTransport = RecordingTransport(),
        irCodes: IrCodeRepository = FakeIrCodes(candidates),
        devices: DeviceRepository = FakeDevices(),
    ) = ScanForDeviceUseCase(irCodes, SendCommandUseCase(CommandDispatcher(TransportRegistry(setOf(transport)))), devices)

    @Test
    fun `tarama kaldigi yerden devam eder ve sirayla gonderir`() = runTest {
        val transport = RecordingTransport()
        val uc = useCase(transport)
        uc.scan("phone_ir", candidates, fromIndex = 17, intervalMs = 250).test {
            assertEquals(17, awaitItem())
            assertEquals(18, awaitItem())
            assertEquals(19, awaitItem())
            awaitComplete()
        }
        assertEquals(listOf(nec(17), nec(18), nec(19)), transport.sent)
    }

    @Test
    fun `gonderim hatasi taramayi hatayla bitirir`() = runTest {
        val uc = useCase(RecordingTransport(fail = true))
        uc.scan("phone_ir", candidates, 0, 250).test {
            val e = awaitError() as TransportException
            assertEquals(TransportException.Reason.NO_IR_EMITTER, e.reason)
        }
    }

    @Test
    fun `daraltma adaylari tepki suresine gore secilir`() {
        val uc = useCase()
        // 250 ms aralık, 1500 ms tepki → 6 + 2 = 8 aday
        val picked = uc.narrowingCandidates(candidates, lastSentIndex = 12, intervalMs = 250)
        assertEquals((5..12).toList(), picked.map { it.rank })
        // Başa yakınsa sıfırdan başlar
        assertEquals((0..3).toList(), uc.narrowingCandidates(candidates, 3, 250).map { it.rank })
        // Yavaş hızda daha az aday
        assertEquals(6, uc.narrowingCandidates(candidates, 12, 400).size)
        assertTrue(uc.narrowingCandidates(candidates, -1, 250).isEmpty())
    }

    @Test
    fun `tuslar standart ada gore gruplanir, onemliler once`() = runTest {
        val buttons = listOf(
            CodeButton("MUTE", "Mute", "NEC:0:9", nec(9), 3),
            CodeButton("VOL_UP", "Vol_up", "NEC:0:2", nec(2), 2),
            CodeButton("VOL_UP", "VOL+", "NEC:0:3", nec(3), 5),
            CodeButton("POWER", "Power", "NEC:0:1", nec(1), 1),
            CodeButton("POWER", "Power", "NEC:0:7", nec(7), 9),
            CodeButton("EQ", "EQ", "NEC:0:a", nec(10), 8),
        )
        val uc = useCase(irCodes = FakeIrCodes(candidates, buttons))
        val result = uc.buttonsFor("NEC:0:1")
        assertEquals(listOf("POWER", "VOL_UP", "MUTE", "EQ"), result.map { it.normalizedButton })
        // Eşleşen güç kodu, desteği az olsa da ilk seçenek
        assertEquals("NEC:0:1", result[0].options.first().signalKey)
        // Diğer tuşlarda en çok desteklenen önce
        assertEquals(listOf("NEC:0:3", "NEC:0:2"), result[1].options.map { it.signalKey })
    }

    @Test
    fun `kayitta onemli tuslar sabitlenir, ses tuslari basili tutulunca tekrarlar`() = runTest {
        val devices = FakeDevices()
        val uc = useCase(devices = devices)
        uc.saveDevice(
            Device(name = "Salon hoparlörü", room = "Salon", icon = "speaker", transportId = "phone_ir"),
            listOf(
                ScanForDeviceUseCase.SavedButton("MUTE", "Sessiz", nec(9)),
                ScanForDeviceUseCase.SavedButton("POWER", "Aç/Kapa", nec(1)),
                ScanForDeviceUseCase.SavedButton("VOL_UP", "Ses +", nec(2)),
                ScanForDeviceUseCase.SavedButton("VOL_DOWN", "Ses −", nec(3)),
            ),
        )
        val actions = devices.saved!!.second
        assertEquals(listOf(false, true, true, true), actions.map { it.pinned })
        assertEquals(listOf(false, false, true, true), actions.map { it.repeatWhileHeld })
    }
}
