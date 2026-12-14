package com.taylan.evkumanda.ir.encoder

import com.taylan.evkumanda.ir.IrProtocolType
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ManchesterEncodersTest {

    @Test
    fun `RC5 - TV guc adres 0 komut 12 toggle 0`() {
        // Bitler: 1 1 0 | 00000 | 001100  (1 = kapalı→açık, 0 = açık→kapalı, yarım bit 888 µs)
        // Baştaki "kapalı" atılır, ardışık aynı seviyeler birleşir (elle hesaplandı).
        val h = 888
        val expected = intArrayOf(h, h, 2 * h, h) + IntArray(13) { h } + intArrayOf(2 * h, h, h, 2 * h, h, h)
        assertArrayEquals(expected, Rc5Encoder().encode(0, 12, toggle = false))
        assertEquals(36_000, Rc5Encoder().frequencyHz)
    }

    @Test
    fun `RC5 toggle biti diziyi degistirir`() {
        val e = Rc5Encoder()
        assertFalse(e.encode(0, 12, toggle = false).contentEquals(e.encode(0, 12, toggle = true)))
    }

    @Test
    fun `RC5 toplam suresi 14 bit eksi bastaki yarim bit`() {
        val p = Rc5Encoder().encode(5, 33, toggle = true)
        // İlk bit 1 olduğu için baştaki yarım bit (kapalı) atılır; son yarım bit kapalıysa o da atılır.
        val total = p.sum()
        assert(total == 27 * 888 || total == 26 * 888) { "toplam $total" }
    }

    @Test
    fun `RC5X ikinci baslangic biti sifir`() {
        // RC5X'te S2 = 0 → ikinci bit açık→kapalı: dizi M(888) S(888) M(888) ... yerine M S MM ... olmamalı
        val rc5 = Rc5Encoder(IrProtocolType.RC5).encode(0, 12)
        val rc5x = Rc5Encoder(IrProtocolType.RC5X).encode(0, 12)
        assertEquals(888, rc5[0])
        assertEquals(888, rc5[1])
        assertEquals(1776, rc5x[0]) // S1'in açık yarısı + S2'nin açık yarısı birleşir
    }

    @Test
    fun `RC6 mode 0 - adres 0 komut 0x0C toggle 0`() {
        // Başlık 2666/889, başlangıç 1, mod 000, toggle 0 (çift genişlik), adres 0x00, komut 0x0C (elle hesaplandı)
        val prefix = intArrayOf(2666, 889, 444, 888, 444, 444, 444, 444, 444, 888, 888)
        val address = IntArray(16) { 444 }
        val command = intArrayOf(444, 444, 444, 444, 444, 444, 444, 888, 444, 444, 888, 444, 444, 444)
        val expected = prefix + address + command
        assertArrayEquals(expected, Rc6Encoder().encode(0, 0x0C, toggle = false))
        assertEquals(36_000, Rc6Encoder().frequencyHz)
    }

    @Test
    fun `RC6 toggle biti diziyi degistirir`() {
        val e = Rc6Encoder()
        assertFalse(e.encode(0, 0x0C, toggle = false).contentEquals(e.encode(0, 0x0C, toggle = true)))
    }
}
