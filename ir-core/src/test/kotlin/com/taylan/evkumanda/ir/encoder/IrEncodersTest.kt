package com.taylan.evkumanda.ir.encoder

import com.taylan.evkumanda.ir.IrProtocolType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IrEncodersTest {

    @Test
    fun `her protokolun kodlayicisi var ve gecerli dizi uretir`() {
        for (p in IrProtocolType.entries) {
            val encoder = IrEncoders.forProtocol(p)
            assertEquals(p, encoder.protocol)
            val pattern = encoder.encode(0x12, 0x34)
            assertTrue("$p boş", pattern.isNotEmpty())
            assertTrue("$p tek sayıda olmalı (açık ile biter)", pattern.size % 2 == 1)
            assertTrue("$p pozitif süreler", pattern.all { it > 0 })
            // Tek bir iletim ~2 saniyeyi geçmemeli
            assertTrue("$p çok uzun", pattern.sum() < 2_000_000)
        }
    }

    @Test
    fun `Flipper protokol adlari eslenir`() {
        assertEquals(IrProtocolType.NEC_EXT, IrProtocolType.fromFlipperName("NECext"))
        assertEquals(IrProtocolType.SAMSUNG32, IrProtocolType.fromFlipperName("samsung32"))
        assertEquals(null, IrProtocolType.fromFlipperName("Bilinmeyen"))
    }
}
