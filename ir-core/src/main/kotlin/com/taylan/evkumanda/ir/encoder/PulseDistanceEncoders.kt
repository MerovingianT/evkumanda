package com.taylan.evkumanda.ir.encoder

import com.taylan.evkumanda.ir.IrProtocolType

/*
 * Pulse-distance protokoller. Zamanlamalar ve bit yerleşimi Flipper Zero firmware'iyle aynıdır
 * (lib/infrared/encoder_decoder). Tüm bitler LSB önce gönderilir, kare bir "stop" mark'ı ile biter.
 */

/** NEC (8-bit adres + ters, 8-bit komut + ters), NECext (16-bit adres, 16-bit komut), NEC42, NEC42ext. */
class NecEncoder(override val protocol: IrProtocolType = IrProtocolType.NEC) : IrEncoder {
    init {
        require(protocol in setOf(IrProtocolType.NEC, IrProtocolType.NEC_EXT, IrProtocolType.NEC42, IrProtocolType.NEC42_EXT))
    }

    override fun encode(address: Long, command: Long, toggle: Boolean): IntArray {
        val (data, bits) = when (protocol) {
            IrProtocolType.NEC -> {
                val a = address and 0xFF
                val c = command and 0xFF
                (a or (a.inv() and 0xFF shl 8) or (c shl 16) or (c.inv() and 0xFF shl 24)) to 32
            }
            IrProtocolType.NEC_EXT -> ((address and 0xFFFF) or ((command and 0xFFFF) shl 16)) to 32
            IrProtocolType.NEC42 -> {
                val a = address and 0x1FFF
                val c = command and 0xFF
                (a or (a.inv() and 0x1FFF shl 13) or (c shl 26) or (c.inv() and 0xFF shl 34)) to 42
            }
            else -> ((address and 0x3FFFFFF) or ((command and 0xFFFF) shl 26)) to 42
        }
        return PatternBuilder().apply {
            mark(9000); space(4500)
            pulseDistanceLsbFirst(data, bits, 560, 1690, 560)
            mark(560)
        }.build()
    }
}

/** Samsung32: 8-bit adres iki kez, 8-bit komut + ters. */
class Samsung32Encoder : IrEncoder {
    override val protocol = IrProtocolType.SAMSUNG32

    override fun encode(address: Long, command: Long, toggle: Boolean): IntArray {
        val a = address and 0xFF
        val c = command and 0xFF
        val data = a or (a shl 8) or (c shl 16) or (c.inv() and 0xFF shl 24)
        return PatternBuilder().apply {
            mark(4500); space(4500)
            pulseDistanceLsbFirst(data, 32, 550, 1650, 550)
            mark(550)
        }.build()
    }
}

/** Panasonic/Kaseikyo 48-bit. Adres: id(2) << 24 | vendor(16) << 8 | genre1(4) << 4 | genre2(4). Komut 10-bit. */
class KaseikyoEncoder : IrEncoder {
    override val protocol = IrProtocolType.KASEIKYO

    override fun encode(address: Long, command: Long, toggle: Boolean): IntArray {
        val id = (address shr 24) and 3
        val vendor = (address shr 8) and 0xFFFF
        val genre1 = (address shr 4) and 0xF
        val genre2 = address and 0xF
        val b = IntArray(6)
        b[0] = (vendor and 0xFF).toInt()
        b[1] = (vendor shr 8).toInt()
        var vp = b[0] xor b[1]
        vp = (vp and 0xF) xor (vp shr 4)
        b[2] = (vp and 0xF) or (genre1.toInt() shl 4)
        b[3] = genre2.toInt() or ((command and 0xF).toInt() shl 4)
        b[4] = (id.toInt() shl 6) or ((command shr 4) and 0x3F).toInt()
        b[5] = b[2] xor b[3] xor b[4]
        var data = 0L
        b.forEachIndexed { i, v -> data = data or ((v.toLong() and 0xFF) shl (8 * i)) }
        val unit = 432
        return PatternBuilder().apply {
            mark(8 * unit); space(4 * unit)
            pulseDistanceLsbFirst(data, 48, unit, 3 * unit, unit)
            mark(unit)
        }.build()
    }
}

/** RCA: 4-bit adres, 8-bit komut, ardından ikisinin tersleri. */
class RcaEncoder : IrEncoder {
    override val protocol = IrProtocolType.RCA

    override fun encode(address: Long, command: Long, toggle: Boolean): IntArray {
        val a = address and 0xF
        val c = command and 0xFF
        val data = a or (c shl 4) or (a.inv() and 0xF shl 12) or (c.inv() and 0xFF shl 16)
        return PatternBuilder().apply {
            mark(4000); space(4000)
            pulseDistanceLsbFirst(data, 24, 500, 2000, 1000)
            mark(500)
        }.build()
    }
}

/** Pioneer: NEC benzeri, 40 kHz; kare iki kez gönderilir. */
class PioneerEncoder : IrEncoder {
    override val protocol = IrProtocolType.PIONEER

    override fun encode(address: Long, command: Long, toggle: Boolean): IntArray {
        val a = address and 0xFF
        val c = command and 0xFF
        val data = a or (a.inv() and 0xFF shl 8) or (c shl 16) or (c.inv() and 0xFF shl 24)
        return PatternBuilder().apply {
            repeat(2) { i ->
                if (i > 0) space(26_000)
                mark(8500); space(4225)
                pulseDistanceLsbFirst(data, 32, 500, 1500, 500)
                mark(500)
            }
        }.build()
    }
}
