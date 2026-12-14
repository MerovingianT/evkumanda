package com.taylan.evkumanda.ir.encoder

import com.taylan.evkumanda.ir.IrProtocolType

/**
 * Bilinen bir protokolün (adres, komut) çiftini mikro-saniye cinsinden
 * açık/kapalı süre dizisine çevirir. Dizi her zaman "açık" (mark) ile başlar.
 */
interface IrEncoder {
    val protocol: IrProtocolType
    val frequencyHz: Int get() = protocol.frequencyHz

    fun encode(address: Long, command: Long): IntArray = encode(address, command, toggle = false)

    /**
     * [toggle]: RC5/RC6 gibi protokollerde her yeni basışta değişen bit.
     * Diğer protokoller bu parametreyi yok sayar.
     */
    fun encode(address: Long, command: Long, toggle: Boolean): IntArray
}

/** Açık/kapalı sürelerini biriktirir; ardışık aynı seviyeleri birleştirir. */
internal class PatternBuilder {
    private val durations = ArrayList<Int>(128)
    private var lastIsMark = false

    fun mark(us: Int) = add(true, us)
    fun space(us: Int) = add(false, us)

    private fun add(isMark: Boolean, us: Int) {
        if (us <= 0) return
        if (durations.isEmpty()) {
            if (!isMark) return // dizi "kapalı" ile başlayamaz
            durations += us
            lastIsMark = true
            return
        }
        if (isMark == lastIsMark) {
            durations[durations.lastIndex] += us
        } else {
            durations += us
            lastIsMark = isMark
        }
    }

    /** Sondaki "kapalı" süreyi atar; dizi her zaman "açık" ile biter. */
    fun build(): IntArray {
        if (durations.isNotEmpty() && !lastIsMark) durations.removeAt(durations.lastIndex)
        return durations.toIntArray()
    }

    val totalUs: Int get() = durations.sum()
}

/** [value] içindeki en düşük [bits] biti LSB önce yazar (pulse-distance kodlama). */
internal fun PatternBuilder.pulseDistanceLsbFirst(
    value: Long,
    bits: Int,
    bitMark: Int,
    oneSpace: Int,
    zeroSpace: Int,
) {
    for (i in 0 until bits) {
        mark(bitMark)
        space(if ((value shr i) and 1L == 1L) oneSpace else zeroSpace)
    }
}
