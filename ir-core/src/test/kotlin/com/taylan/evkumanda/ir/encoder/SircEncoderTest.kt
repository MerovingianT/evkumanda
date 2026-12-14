package com.taylan.evkumanda.ir.encoder

import com.taylan.evkumanda.ir.IrProtocolType
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class SircEncoderTest {

    /** Havadaki bit sırasından (LSB önce) tek SIRC karesi. */
    private fun frame(airBits: String): IntArray {
        val out = mutableListOf(2400)
        airBits.filter { it == '0' || it == '1' }.forEach {
            out += 600
            out += if (it == '1') 1200 else 600
        }
        return out.toIntArray()
    }

    private fun threeTimes(f: IntArray): IntArray {
        val gap = 45_000 - f.sum()
        return f + intArrayOf(gap) + f + intArrayOf(gap) + f
    }

    @Test
    fun `SIRC12 - Sony TV guc 0xA90`() {
        // adres 1, komut 0x15 → havada 1010100 10000 (0xA90)
        val expected = threeTimes(frame("1010100 10000"))
        val actual = SircEncoder().encode(0x01, 0x15)
        assertArrayEquals(expected, actual)
        assertEquals(40_000, SircEncoder().frequencyHz)
    }

    @Test
    fun `SIRC kareler 45 ms periyotla 3 kez tekrarlanir`() {
        val p = SircEncoder().encode(0x01, 0x15)
        val single = frame("1010100 10000")
        assertEquals(3 * single.size + 2, p.size)
        assertEquals(45_000, p.take(single.size + 1).sum())
    }

    @Test
    fun `SIRC15 - 8 bit adres`() {
        val expected = threeTimes(frame("0011110" + " 10100100"))
        assertArrayEquals(expected, SircEncoder(IrProtocolType.SIRC15).encode(0x25, 0x3C))
    }

    @Test
    fun `SIRC20 - 13 bit adres`() {
        // komut 0x15, adres 0x1A01 (13 bit) → 1010100 + 1000000001011
        val expected = threeTimes(frame("1010100 1000000001011"))
        assertArrayEquals(expected, SircEncoder(IrProtocolType.SIRC20).encode(0x1A01, 0x15))
    }
}
