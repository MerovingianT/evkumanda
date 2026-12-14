package com.taylan.evkumanda.ir.decoder

import com.taylan.evkumanda.ir.IrProtocolType
import com.taylan.evkumanda.ir.encoder.NecEncoder
import com.taylan.evkumanda.ir.encoder.Samsung32Encoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IrRawDecoderTest {

    /** Gerçek yakalamalardaki gibi ±%8 sapma ekler. */
    private fun jitter(p: IntArray) = IntArray(p.size) { i -> (p[i] * (if (i % 3 == 0) 1.08 else 0.93)).toInt() }

    @Test
    fun `NEC ham yakalamasi cozulur`() {
        val raw = jitter(NecEncoder().encode(0x04, 0x08))
        assertEquals(DecodedSignal(IrProtocolType.NEC, 0x04, 0x08), IrRawDecoder.decode(raw))
    }

    @Test
    fun `NECext ham yakalamasi cozulur`() {
        val raw = jitter(NecEncoder(IrProtocolType.NEC_EXT).encode(0x7D02, 0xE11E))
        assertEquals(DecodedSignal(IrProtocolType.NEC_EXT, 0x7D02, 0xE11E), IrRawDecoder.decode(raw))
    }

    @Test
    fun `sonunda tekrar kareleri olan NEC de cozulur`() {
        val raw = NecEncoder().encode(0x00, 0x18) + intArrayOf(40_000, 9000, 2250, 560)
        assertEquals(DecodedSignal(IrProtocolType.NEC, 0x00, 0x18), IrRawDecoder.decode(raw))
    }

    @Test
    fun `Samsung32 ham yakalamasi cozulur`() {
        val raw = jitter(Samsung32Encoder().encode(0x07, 0x02))
        assertEquals(DecodedSignal(IrProtocolType.SAMSUNG32, 0x07, 0x02), IrRawDecoder.decode(raw))
    }

    @Test
    fun `bilinmeyen sinyal cozulmez`() {
        // Bose SoundDock (IRDB'den), farklı bir protokol
        val bose = intArrayOf(1042, 1461, 540, 1460, 541, 1460, 541, 1460, 541, 1459, 542, 1459, 542, 454, 536)
        assertNull(IrRawDecoder.decode(bose))
    }

    @Test
    fun `ham imza kucuk sapmalara dayanikli, farkli sinyallerde farkli`() {
        val a = intArrayOf(1042, 1461, 540, 1460, 541, 454, 536, 60_000, 1042, 1461, 540)
        val aJitter = intArrayOf(1050, 1450, 545, 1470, 536, 460, 540, 50_000, 1000, 1000, 500)
        val b = intArrayOf(1042, 1461, 540, 454, 541, 1460, 536)
        assertEquals(IrRawDecoder.rawSignature(38_000, a), IrRawDecoder.rawSignature(38_000, aJitter))
        assertNotEquals(IrRawDecoder.rawSignature(38_000, a), IrRawDecoder.rawSignature(38_000, b))
    }
}
