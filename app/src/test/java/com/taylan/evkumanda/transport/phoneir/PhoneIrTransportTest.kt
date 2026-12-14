package com.taylan.evkumanda.transport.phoneir

import com.taylan.evkumanda.domain.model.Command
import com.taylan.evkumanda.domain.model.RelayMode
import com.taylan.evkumanda.domain.transport.TransportException
import com.taylan.evkumanda.ir.IrProtocolType
import com.taylan.evkumanda.ir.encoder.NecEncoder
import com.taylan.evkumanda.ir.encoder.Rc5Encoder
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PhoneIrTransportTest {

    private class FakeEmitter(
        var present: Boolean = true,
        var ranges: List<IntRange> = listOf(30_000..60_000),
    ) : IrEmitter {
        val sent = mutableListOf<Pair<Int, IntArray>>()
        override fun hasEmitter() = present
        override fun carrierFrequencies() = ranges
        override fun transmit(frequencyHz: Int, pattern: IntArray) {
            sent += frequencyHz to pattern
        }
    }

    private fun TestScope.transport(emitter: IrEmitter, clock: Clock = Clock { currentTime }) =
        PhoneIrTransport(emitter, StandardTestDispatcher(testScheduler), clock)

    @Test
    fun `NEC komutu kodlanip gonderilir`() = runTest {
        val emitter = FakeEmitter()
        val t = transport(emitter)
        assertTrue(t.send(Command.IrProtocol(IrProtocolType.NEC, 0x04, 0x08)).isSuccess)
        assertEquals(1, emitter.sent.size)
        assertEquals(38_000, emitter.sent[0].first)
        assertArrayEquals(NecEncoder().encode(0x04, 0x08), emitter.sent[0].second)
    }

    @Test
    fun `IR verici yoksa cokmez, anlasilir hata doner`() = runTest {
        val emitter = FakeEmitter(present = false)
        val t = transport(emitter)
        assertFalse(t.isAvailable())
        val e = t.send(Command.IrRaw(38_000, intArrayOf(100, 100, 100))).exceptionOrNull() as TransportException
        assertEquals(TransportException.Reason.NO_IR_EMITTER, e.reason)
        assertTrue(emitter.sent.isEmpty())
    }

    @Test
    fun `desteklenmeyen frekans en yakin degere cekilir`() = runTest {
        val emitter = FakeEmitter(ranges = listOf(38_000..38_000, 40_000..40_000))
        val t = transport(emitter)
        t.send(Command.IrRaw(36_000, intArrayOf(500, 500, 500)))
        assertEquals(38_000, emitter.sent.single().first)
    }

    @Test
    fun `ardisik gonderimler arasinda en az 40 ms bosluk`() = runTest {
        val emitter = FakeEmitter()
        val t = transport(emitter)
        val raw = Command.IrRaw(38_000, intArrayOf(500, 500, 500))
        t.send(raw)
        val first = currentTime
        t.send(raw)
        assertTrue(currentTime - first >= PhoneIrTransport.MIN_GAP_MS)
        assertEquals(2, emitter.sent.size)
    }

    @Test
    fun `RC5 toggle yeni basista degisir, basili tutmada degismez`() = runTest {
        var now = 0L
        val emitter = FakeEmitter()
        val t = transport(emitter, Clock { now })
        val cmd = Command.IrProtocol(IrProtocolType.RC5, 0, 12)
        val off = Rc5Encoder().encode(0, 12, toggle = false)
        val on = Rc5Encoder().encode(0, 12, toggle = true)

        t.send(cmd) // ilk basış → toggle 0
        now += 100
        t.send(cmd) // basılı tutma → yine 0
        now += 1000
        t.send(cmd) // yeni basış → 1

        assertArrayEquals(off, emitter.sent[0].second)
        assertArrayEquals(off, emitter.sent[1].second)
        assertArrayEquals(on, emitter.sent[2].second)
    }

    @Test
    fun `role komutu desteklenmez`() = runTest {
        val t = transport(FakeEmitter())
        assertFalse(t.supports(Command.Relay(1, RelayMode.PULSE)))
    }

    @Test
    fun `uzun dizi 2 saniyelik parcalara bolunur`() {
        val pattern = IntArray(201) { if (it % 2 == 0) 500 else 20_000 } // ~2.06 s
        val chunks = PatternUtils.split(pattern)
        assertTrue(chunks.size >= 2)
        chunks.forEach { assertTrue(it.sum() <= 2_000_000) }
        assertEquals(pattern.toList(), chunks.flatMap { it.toList() })
    }

    @Test
    fun `frekans secimi`() {
        assertEquals(38_000, PatternUtils.pickFrequency(38_000, emptyList()))
        assertEquals(38_000, PatternUtils.pickFrequency(38_000, listOf(30_000..40_000)))
        assertEquals(30_000, PatternUtils.pickFrequency(20_000, listOf(30_000..40_000, 50_000..60_000)))
        assertEquals(50_000, PatternUtils.pickFrequency(48_000, listOf(30_000..40_000, 50_000..60_000)))
    }
}
