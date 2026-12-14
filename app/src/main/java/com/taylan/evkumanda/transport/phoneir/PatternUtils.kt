package com.taylan.evkumanda.transport.phoneir

/** Saf yardımcılar: frekans seçimi ve uzun dizilerin bölünmesi. */
object PatternUtils {

    /** [requested] desteklenen aralıklardan birinde değilse en yakın desteklenen değeri döner. */
    fun pickFrequency(requested: Int, supported: List<IntRange>): Int {
        if (supported.isEmpty() || supported.any { requested in it }) return requested
        return supported
            .map { r -> if (requested < r.first) r.first else r.last }
            .minBy { kotlin.math.abs(it - requested) }
    }

    /**
     * Toplamı [maxUs]'yi aşan diziyi, yalnızca "kapalı" sürelerin ardından bölerek parçalar.
     * Her parça "açık" ile başlar. Tek bir açık/kapalı çifti zaten [maxUs]'den uzunsa o parça yine
     * de tek başına gönderilir.
     */
    fun split(pattern: IntArray, maxUs: Int = 2_000_000): List<IntArray> {
        if (pattern.sum() <= maxUs) return listOf(pattern)
        val chunks = mutableListOf<IntArray>()
        var start = 0
        var sum = 0L
        var i = 0
        while (i < pattern.size) {
            sum += pattern[i]
            val isSpace = i % 2 == 1
            val next = if (i + 1 < pattern.size) pattern[i + 1] + (if (i + 2 < pattern.size) pattern[i + 2] else 0) else 0
            if (isSpace && sum + next > maxUs && i > start) {
                chunks += pattern.copyOfRange(start, i + 1)
                start = i + 1
                sum = 0
            }
            i++
        }
        if (start < pattern.size) chunks += pattern.copyOfRange(start, pattern.size)
        return chunks
    }
}
