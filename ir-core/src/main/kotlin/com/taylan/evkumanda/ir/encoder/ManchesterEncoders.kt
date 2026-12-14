package com.taylan.evkumanda.ir.encoder

import com.taylan.evkumanda.ir.IrProtocolType

/**
 * Philips RC5 / RC5X. Manchester, yarım bit 888 µs; bitler MSB önce:
 * S1=1, S2 (RC5'te 1, RC5X'te komutun 7. bitinin tersi), toggle, 5-bit adres, 6-bit komut.
 * RC5'te 1 = kapalı→açık, 0 = açık→kapalı.
 */
class Rc5Encoder(override val protocol: IrProtocolType = IrProtocolType.RC5) : IrEncoder {
    init {
        require(protocol == IrProtocolType.RC5 || protocol == IrProtocolType.RC5X)
    }

    override fun encode(address: Long, command: Long, toggle: Boolean): IntArray {
        // Flipper'da RC5X komutu 6 bit tutar; 7. bit protokol adıyla ifade edilir.
        val field = protocol == IrProtocolType.RC5 && (command and 0x40) == 0L
        val bits = ArrayList<Boolean>(14)
        bits += true
        bits += field
        bits += toggle
        for (i in 4 downTo 0) bits += (address shr i) and 1L == 1L
        for (i in 5 downTo 0) bits += (command shr i) and 1L == 1L

        val half = 888
        return PatternBuilder().apply {
            for (bit in bits) {
                if (bit) { space(half); mark(half) } else { mark(half); space(half) }
            }
        }.build()
    }
}

/**
 * Philips RC6 mode 0. Başlık 2666 µs açık + 889 µs kapalı; yarım bit 444 µs.
 * RC6'da 1 = açık→kapalı, 0 = kapalı→açık. Başlangıç biti 1, mod 000, toggle biti çift genişlikte,
 * ardından 8-bit adres ve 8-bit komut (MSB önce).
 */
class Rc6Encoder : IrEncoder {
    override val protocol = IrProtocolType.RC6

    override fun encode(address: Long, command: Long, toggle: Boolean): IntArray {
        val t = 444
        val b = PatternBuilder()
        fun bit(value: Boolean, width: Int = t) {
            if (value) { b.mark(width); b.space(width) } else { b.space(width); b.mark(width) }
        }
        b.mark(2666); b.space(889)
        bit(true) // başlangıç
        repeat(3) { bit(false) } // mod 0
        bit(toggle, 2 * t)
        for (i in 7 downTo 0) bit((address shr i) and 1L == 1L)
        for (i in 7 downTo 0) bit((command shr i) and 1L == 1L)
        return b.build()
    }
}
