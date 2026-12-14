package com.taylan.evkumanda.ir.encoder

import com.taylan.evkumanda.ir.IrProtocolType
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class PulseDistanceEncodersTest {

    private val necHeader = intArrayOf(9000, 4500)

    @Test
    fun `NEC - LG TV guc 0x20DF10EF`() {
        // LG güç: adres 0x04, komut 0x08 → havada 0x20DF10EF (MSB önce okunuşu)
        val expected = pulseDistance(necHeader, "00100000 11011111 00010000 11101111", 560, 1690, 560)
        assertArrayEquals(expected, NecEncoder().encode(0x04, 0x08))
    }

    @Test
    fun `NEC - spec ornegi adres 0x00 komut 0x18`() {
        val expected = pulseDistance(necHeader, lsbFirst(0x00, 0xFF, 0x18, 0xE7), 560, 1690, 560)
        val actual = NecEncoder().encode(0x00, 0x18)
        assertArrayEquals(expected, actual)
        assertEquals(2 + 64 + 1, actual.size)
        assertEquals(38_000, NecEncoder().frequencyHz)
    }

    @Test
    fun `NECext - 16 bit adres ve komut ters alinmadan gonderilir`() {
        // Flipper: address "02 7D 00 00" → 0x7D02, command "1E E1 00 00" → 0xE11E
        val expected = pulseDistance(necHeader, lsbFirst(0x02, 0x7D, 0x1E, 0xE1), 560, 1690, 560)
        assertArrayEquals(expected, NecEncoder(IrProtocolType.NEC_EXT).encode(0x7D02, 0xE11E))
    }

    @Test
    fun `NEC adresin yalnizca alt 8 bitini kullanir`() {
        assertArrayEquals(NecEncoder().encode(0x04, 0x08), NecEncoder().encode(0xFF04, 0x1208))
    }

    @Test
    fun `NEC42 - 42 bit`() {
        val p = NecEncoder(IrProtocolType.NEC42).encode(0x1C, 0x05)
        assertEquals(2 + 84 + 1, p.size)
    }

    @Test
    fun `Samsung32 - Samsung TV guc E0E040BF`() {
        val expected = pulseDistance(intArrayOf(4500, 4500), "11100000 11100000 01000000 10111111", 550, 1650, 550)
        assertArrayEquals(expected, Samsung32Encoder().encode(0x07, 0x02))
    }

    @Test
    fun `Kaseikyo - Panasonic TV guc`() {
        // Flipper: address "80 02 20 00" → 0x00200280, command "D0 03 00 00" → 0x3D0
        // Havada baytlar: 02 20 80 00 3D BD (LSB önce)
        val expected = pulseDistance(intArrayOf(3456, 1728), lsbFirst(0x02, 0x20, 0x80, 0x00, 0x3D, 0xBD), 432, 1296, 432)
        assertArrayEquals(expected, KaseikyoEncoder().encode(0x00200280, 0x3D0))
    }

    @Test
    fun `RCA - adres ve komut sonra tersleri`() {
        // adres 0xF, komut 0x54 → bitler (LSB önce): A(4) C(8) ~A(4) ~C(8)
        val bits = "1111" + lsbFirst(0x54) + "0000" + lsbFirst(0xAB)
        val expected = pulseDistance(intArrayOf(4000, 4000), bits, 500, 2000, 1000)
        assertArrayEquals(expected, RcaEncoder().encode(0x0F, 0x54))
    }

    @Test
    fun `Pioneer - kare iki kez gonderilir`() {
        val frame = pulseDistance(intArrayOf(8500, 4225), lsbFirst(0xAA, 0x55, 0x1C, 0xE3), 500, 1500, 500)
        val expected = frame + intArrayOf(26_000) + frame
        assertArrayEquals(expected, PioneerEncoder().encode(0xAA, 0x1C))
        assertEquals(40_000, PioneerEncoder().frequencyHz)
    }
}
