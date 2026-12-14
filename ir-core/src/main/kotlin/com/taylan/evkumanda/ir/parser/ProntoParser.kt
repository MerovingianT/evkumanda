package com.taylan.evkumanda.ir.parser

import kotlin.math.roundToInt

/**
 * Pronto Hex ("0000 006D 0022 0002 0156 00AB ...") ayrıştırıcısı.
 *
 * - 1. kelime: 0000 (öğrenilmiş, modüleli). Diğer türler desteklenmez.
 * - 2. kelime: frekans kodu; frekans = 1 000 000 / (kod × 0.241246) Hz.
 * - 3. ve 4. kelime: tek seferlik ve tekrar dizisindeki çift (açık+kapalı) sayısı.
 * - Kalan kelimeler: süreler, taşıyıcı periyodu cinsinden.
 */
object ProntoParser {
    private const val PRONTO_CLOCK = 0.241246

    data class Pronto(val frequencyHz: Int, val pattern: IntArray)

    fun parse(text: String): Pronto {
        val words = text.trim().split(Regex("[\\s,]+")).filter { it.isNotEmpty() }.map {
            require(it.length == 4 && it.all { c -> c.isDigit() || c.lowercaseChar() in 'a'..'f' }) { "geçersiz Pronto kelimesi: $it" }
            it.toInt(16)
        }
        require(words.size >= 6) { "Pronto kodu çok kısa" }
        require(words[0] == 0x0000) { "yalnızca öğrenilmiş (0000) Pronto kodları desteklenir" }
        val freqCode = words[1]
        require(freqCode > 0) { "geçersiz frekans kodu" }
        val onceCount = words[2]
        val repeatCount = words[3]
        val expected = 4 + 2 * (onceCount + repeatCount)
        require(words.size >= expected) { "Pronto uzunluğu uyuşmuyor: ${words.size} < $expected" }

        val periodUs = freqCode * PRONTO_CLOCK
        val frequencyHz = (1_000_000 / periodUs).roundToInt()
        val once = words.subList(4, 4 + 2 * onceCount)
        val repeat = words.subList(4 + 2 * onceCount, expected)
        val body = once.ifEmpty { repeat }
        var pattern = body.map { (it * periodUs).roundToInt() }
        // Dizi "açık" ile bitsin (sondaki uzun "kapalı"yı at)
        if (pattern.size % 2 == 0) pattern = pattern.dropLast(1)
        return Pronto(frequencyHz, pattern.toIntArray())
    }
}
