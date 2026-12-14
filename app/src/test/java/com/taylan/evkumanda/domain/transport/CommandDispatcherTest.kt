package com.taylan.evkumanda.domain.transport

import com.taylan.evkumanda.domain.model.Command
import com.taylan.evkumanda.domain.model.RelayMode
import com.taylan.evkumanda.ir.IrProtocolType
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandDispatcherTest {

    private class FakeTransport(override val id: String) : Transport {
        val sent = mutableListOf<Command>()
        override val displayName = id
        override val capabilities = setOf(Capability.IR_SEND)
        override fun supports(command: Command) = command is Command.IrProtocol || command is Command.IrRaw
        override suspend fun isAvailable() = true
        override suspend fun send(command: Command): Result<Unit> {
            sent += command
            return Result.success(Unit)
        }
    }

    private val ir = Command.IrProtocol(IrProtocolType.NEC, 0x00, 0x18)

    @Test
    fun `komutu dogru tasiyiciya iletir`() = runTest {
        val a = FakeTransport("a")
        val b = FakeTransport("b")
        val dispatcher = CommandDispatcher(TransportRegistry(setOf(a, b)))

        assertTrue(dispatcher.dispatch("b", ir).isSuccess)
        assertEquals(emptyList<Command>(), a.sent)
        assertEquals(listOf<Command>(ir), b.sent)
    }

    @Test
    fun `bilinmeyen tasiyici hatasi`() = runTest {
        val dispatcher = CommandDispatcher(TransportRegistry(emptySet()))
        val error = dispatcher.dispatch("yok", ir).exceptionOrNull() as TransportException
        assertEquals(TransportException.Reason.TRANSPORT_NOT_FOUND, error.reason)
    }

    @Test
    fun `desteklenmeyen komut gonderilmez`() = runTest {
        val a = FakeTransport("a")
        val dispatcher = CommandDispatcher(TransportRegistry(setOf(a)))
        val error = dispatcher.dispatch("a", Command.Relay(1, RelayMode.PULSE)).exceptionOrNull() as TransportException
        assertEquals(TransportException.Reason.UNSUPPORTED_COMMAND, error.reason)
        assertTrue(a.sent.isEmpty())
    }
}
