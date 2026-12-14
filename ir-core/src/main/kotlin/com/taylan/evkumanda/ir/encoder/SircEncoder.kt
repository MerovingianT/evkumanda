package com.taylan.evkumanda.ir.encoder

import com.taylan.evkumanda.ir.IrProtocolType

/**
 * Sony SIRC (12/15/20 bit). Pulse-width: 1 = 1200 µs mark, 0 = 600 µs mark, aralar 600 µs.
 * 7-bit komut, ardından 5/8/13-bit adres; LSB önce. Sony cihazlar komutu ancak en az
 * 3 kez alınca kabul eder; kareler 45 ms periyotla tekrarlanır.
 */
class SircEncoder(override val protocol: IrProtocolType = IrProtocolType.SIRC) : IrEncoder {
    private val addressBits = when (protocol) {
        IrProtocolType.SIRC -> 5
        IrProtocolType.SIRC15 -> 8
        IrProtocolType.SIRC20 -> 13
        else -> throw IllegalArgumentException("SIRC değil: $protocol")
    }

    override fun encode(address: Long, command: Long, toggle: Boolean): IntArray {
        val data = (command and 0x7F) or ((address and ((1L shl addressBits) - 1)) shl 7)
        val bits = 7 + addressBits
        val builder = PatternBuilder()
        repeat(REPEATS) { frame ->
            val frameStart = builder.totalUs
            builder.mark(2400)
            for (i in 0 until bits) {
                builder.space(600)
                builder.mark(if ((data shr i) and 1L == 1L) 1200 else 600)
            }
            if (frame < REPEATS - 1) builder.space(PERIOD_US - (builder.totalUs - frameStart))
        }
        return builder.build()
    }

    companion object {
        const val REPEATS = 3
        const val PERIOD_US = 45_000
    }
}
