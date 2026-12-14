package com.taylan.evkumanda.ir.parser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ProntoParserTest {

    // NEC kodu (adres 0x04, komut 0x08 civarı; yalnız biçim testi)
    private val nec = "0000 006D 0022 0002 0156 00AB 0015 0015 0015 0015 0015 0040 0015 0015 0015 0015 " +
        "0015 0015 0015 0015 0015 0015 0015 0040 0015 0040 0015 0015 0015 0040 0015 0040 0015 0040 " +
        "0015 0040 0015 0040 0015 0015 0015 0015 0015 0015 0015 0040 0015 0015 0015 0015 0015 0015 " +
        "0015 0015 0015 0040 0015 0040 0015 0040 0015 0015 0015 0040 0015 0040 0015 0040 0015 0040 " +
        "0015 05F7 0156 0055 0015 0E47"

    @Test
    fun `frekans ve sureler hesaplanir`() {
        val p = ProntoParser.parse(nec)
        // 0x6D = 109 → 1e6 / (109 × 0.241246) ≈ 38029 Hz
        assertEquals(38_029, p.frequencyHz)
        // 0x0156 = 342 periyot × 26.296 µs ≈ 8993 µs
        assertEquals(8993, p.pattern[0])
        assertEquals(4497, p.pattern[1])
        // 0x22 = 34 çift = 68 süre; sondaki "kapalı" atılır
        assertEquals(67, p.pattern.size)
        assertTrue(p.pattern.size % 2 == 1)
    }

    @Test
    fun `tek seferlik dizi yoksa tekrar dizisi kullanilir`() {
        val p = ProntoParser.parse("0000 0067 0000 0002 0060 0018 0030 0018")
        assertEquals(3, p.pattern.size)
        assertEquals(40_244, p.frequencyHz)
    }

    @Test
    fun `gecersiz kodlar reddedilir`() {
        assertThrows(IllegalArgumentException::class.java) { ProntoParser.parse("0100 006D 0001 0000 0010 0010") }
        assertThrows(IllegalArgumentException::class.java) { ProntoParser.parse("0000 006D 0005 0000 0010 0010") }
        assertThrows(IllegalArgumentException::class.java) { ProntoParser.parse("merhaba") }
    }
}
