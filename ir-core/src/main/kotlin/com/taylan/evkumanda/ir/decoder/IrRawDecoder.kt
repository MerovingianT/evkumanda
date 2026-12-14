package com.taylan.evkumanda.ir.decoder

import com.taylan.evkumanda.ir.IrProtocolType
import kotlin.math.abs
import kotlin.math.roundToInt

data class DecodedSignal(val protocol: IrProtocolType, val address: Long, val command: Long)

/**
 * Ham (raw) yakalamaları bilinen protokollere geri çözer. Amaç tekilleştirme:
 * aynı kodun hem "parsed" hem "raw" kopyası olduğunda tarama sırasında iki kez gönderilmemesi.
 * Şimdilik NEC / NECext ve Samsung32 desteklenir (IRDB'deki ham kayıtların çoğu bunlardır).
 */
object IrRawDecoder {

    private const val TOLERANCE = 0.25

    fun decode(pattern: IntArray): DecodedSignal? =
        decodeNec(pattern) ?: decodeSamsung(pattern)

    private fun near(value: Int, expected: Int) = abs(value - expected) <= expected * TOLERANCE

    /** Başlıktan sonra 32 bit pulse-distance veriyi okur (LSB önce). */
    private fun readPulseDistance32(p: IntArray, start: Int, mark: Int, one: Int, zero: Int): Long? {
        if (p.size < start + 64 + 1) return null
        var data = 0L
        for (bit in 0 until 32) {
            val m = p[start + 2 * bit]
            val s = p[start + 2 * bit + 1]
            if (!near(m, mark)) return null
            data = data or when {
                near(s, one) -> 1L shl bit
                near(s, zero) -> 0L
                else -> return null
            }
        }
        if (!near(p[start + 64], mark)) return null // stop biti
        return data
    }

    private fun decodeNec(p: IntArray): DecodedSignal? {
        if (p.size < 67 || !near(p[0], 9000) || !near(p[1], 4500)) return null
        val data = readPulseDistance32(p, 2, 560, 1690, 560) ?: return null
        val a0 = data and 0xFF
        val a1 = (data shr 8) and 0xFF
        val c0 = (data shr 16) and 0xFF
        val c1 = (data shr 24) and 0xFF
        return if (a0 == (a1.inv() and 0xFF) && c0 == (c1.inv() and 0xFF)) {
            DecodedSignal(IrProtocolType.NEC, a0, c0)
        } else {
            DecodedSignal(IrProtocolType.NEC_EXT, data and 0xFFFF, (data shr 16) and 0xFFFF)
        }
    }

    private fun decodeSamsung(p: IntArray): DecodedSignal? {
        if (p.size < 67 || !near(p[0], 4500) || !near(p[1], 4500)) return null
        val data = readPulseDistance32(p, 2, 550, 1650, 550) ?: return null
        val a0 = data and 0xFF
        val a1 = (data shr 8) and 0xFF
        val c0 = (data shr 16) and 0xFF
        val c1 = (data shr 24) and 0xFF
        if (a0 != a1 || c0 != (c1.inv() and 0xFF)) return null
        return DecodedSignal(IrProtocolType.SAMSUNG32, a0, c0)
    }

    /**
     * Çözülemeyen ham sinyal için yaklaşık imza: ilk kare (20 ms'den uzun ilk boşluğa kadar) alınır,
     * süreler birbirine yakınlığa göre kümelenir (%30 içinde olanlar aynı küme) ve her süre küme
     * sırasıyla ifade edilir. Böylece yakalamalar arasındaki küçük sapmalar aynı imzayı verir.
     */
    fun rawSignature(frequencyHz: Int, pattern: IntArray): String {
        val frameEnd = pattern.indices.firstOrNull { it % 2 == 1 && pattern[it] > 20_000 } ?: pattern.size
        val frame = pattern.copyOf(frameEnd)
        val sorted = frame.sorted()
        val clusterOf = HashMap<Int, Int>()
        var cluster = 0
        var clusterStart = sorted.firstOrNull() ?: 0
        for (v in sorted) {
            if (v > clusterStart * 1.3) {
                cluster++
                clusterStart = v
            }
            clusterOf[v] = cluster
        }
        val shape = frame.joinToString("") { clusterOf.getValue(it).toString(36) }
        return "RAW:${(frequencyHz / 1000.0).roundToInt()}:" + shape.hashCode().toUInt().toString(16) + ":" + frameEnd
    }
}

/** Sinyal kimliği: aynı fiziksel kodun farklı kayıtlarını eşlemek için. */
object SignalKey {
    fun parsed(protocol: IrProtocolType, address: Long, command: Long) =
        "${protocol.flipperName}:${address.toString(16)}:${command.toString(16)}"
}
