package com.taylan.evkumanda.ir.parser

import com.taylan.evkumanda.ir.IrProtocolType

/** `.ir` dosyasındaki tek bir sinyal. */
sealed interface IrSignal {
    val name: String

    data class Parsed(
        override val name: String,
        val protocol: IrProtocolType,
        val address: Long,
        val command: Long,
    ) : IrSignal

    data class Raw(
        override val name: String,
        val frequencyHz: Int,
        val dutyCycle: Double,
        val pattern: IntArray,
    ) : IrSignal {
        override fun equals(other: Any?) = other is Raw && other.name == name &&
            other.frequencyHz == frequencyHz && other.dutyCycle == dutyCycle && other.pattern.contentEquals(pattern)

        override fun hashCode() = name.hashCode() * 31 + pattern.contentHashCode()
    }
}

data class IrParseResult(
    val signals: List<IrSignal>,
    /** Atlanan bloklar: bilinmeyen protokol, bozuk veri vb. */
    val skipped: List<String>,
)

/**
 * Flipper Zero `.ir` (IR signals file) ayrıştırıcısı.
 *
 * ```
 * Filetype: IR signals file
 * Version: 1
 * #
 * name: Power
 * type: parsed
 * protocol: NEC
 * address: 07 00 00 00
 * command: 02 00 00 00
 * #
 * name: Vol_up
 * type: raw
 * frequency: 38000
 * duty_cycle: 0.330000
 * data: 9024 4512 579 552 ...
 * ```
 * Adres ve komut baytları little-endian'dır ("07 00 00 00" → 0x07).
 */
object FlipperIrParser {

    fun parse(text: String): IrParseResult {
        val signals = mutableListOf<IrSignal>()
        val skipped = mutableListOf<String>()
        var block = LinkedHashMap<String, String>()

        fun flush() {
            if (block.isEmpty()) return
            val current = block
            block = LinkedHashMap()
            if ("name" !in current) {
                // Dosya başlığı (Filetype/Version) veya isimsiz blok
                if (current.keys.any { it == "type" || it == "data" || it == "protocol" }) skipped += "isimsiz sinyal"
                return
            }
            runCatching { toSignal(current) }
                .onSuccess { signals += it }
                .onFailure { skipped += "${current["name"]}: ${it.message}" }
        }

        text.lineSequence().forEach { rawLine ->
            val line = rawLine.trim().trimStart('﻿')
            when {
                line.isEmpty() -> Unit
                line.startsWith("#") -> flush()
                else -> {
                    val idx = line.indexOf(':')
                    if (idx <= 0) return@forEach
                    val key = line.substring(0, idx).trim().lowercase()
                    val value = line.substring(idx + 1).trim()
                    // Ayırıcı '#' olmadan yeni bir "name:" gelirse önceki bloğu kapat.
                    if (key == "name" && "name" in block) flush()
                    block[key] = value
                }
            }
        }
        flush()
        return IrParseResult(signals, skipped)
    }

    private fun toSignal(b: Map<String, String>): IrSignal {
        val name = b.getValue("name")
        return when (b["type"]?.lowercase()) {
            "parsed" -> {
                val protocolName = b["protocol"] ?: error("protocol yok")
                val protocol = IrProtocolType.fromFlipperName(protocolName) ?: error("bilinmeyen protokol $protocolName")
                IrSignal.Parsed(
                    name = name,
                    protocol = protocol,
                    address = parseLeHex(b["address"] ?: error("address yok")),
                    command = parseLeHex(b["command"] ?: error("command yok")),
                )
            }
            "raw" -> {
                val pattern = (b["data"] ?: error("data yok"))
                    .split(Regex("\\s+")).filter { it.isNotEmpty() }
                    .map { it.toInt() }
                    .let { normalizeRaw(it) }
                require(pattern.isNotEmpty()) { "boş data" }
                IrSignal.Raw(
                    name = name,
                    frequencyHz = b["frequency"]?.toDouble()?.toInt() ?: 38_000,
                    dutyCycle = b["duty_cycle"]?.toDoubleOrNull() ?: 0.33,
                    pattern = pattern,
                )
            }
            else -> error("bilinmeyen tür ${b["type"]}")
        }
    }

    /** "07 00 00 00" → 0x07; "02 7D 00 00" → 0x7D02 (little-endian). */
    fun parseLeHex(value: String): Long {
        val bytes = value.split(Regex("\\s+")).filter { it.isNotEmpty() }
        require(bytes.isNotEmpty() && bytes.size <= 8) { "geçersiz bayt dizisi: $value" }
        var result = 0L
        bytes.forEachIndexed { i, hex -> result = result or (hex.toLong(16) shl (8 * i)) }
        return result
    }

    /** Değeri Flipper biçiminde yazar: 0x7D02 → "02 7D 00 00". */
    fun formatLeHex(value: Long): String =
        (0 until 4).joinToString(" ") { i -> "%02X".format((value shr (8 * i)) and 0xFF) }

    /** Negatif/sıfır değerleri temizler, dizi "açık" ile bitecek şekilde sondaki "kapalı"yı atar. */
    private fun normalizeRaw(values: List<Int>): IntArray {
        val v = values.map { kotlin.math.abs(it) }.filter { it > 0 }.toMutableList()
        if (v.size % 2 == 0 && v.isNotEmpty()) v.removeAt(v.lastIndex)
        return v.toIntArray()
    }

    /** Sinyalleri Flipper `.ir` biçiminde yazar (dışa aktarma için). */
    fun write(signals: List<IrSignal>): String = buildString {
        appendLine("Filetype: IR signals file")
        appendLine("Version: 1")
        for (s in signals) {
            appendLine("#")
            appendLine("name: ${s.name}")
            when (s) {
                is IrSignal.Parsed -> {
                    appendLine("type: parsed")
                    appendLine("protocol: ${s.protocol.flipperName}")
                    appendLine("address: ${formatLeHex(s.address)}")
                    appendLine("command: ${formatLeHex(s.command)}")
                }
                is IrSignal.Raw -> {
                    appendLine("type: raw")
                    appendLine("frequency: ${s.frequencyHz}")
                    appendLine("duty_cycle: %.6f".format(java.util.Locale.ROOT, s.dutyCycle))
                    appendLine("data: ${s.pattern.joinToString(" ")}")
                }
            }
        }
    }
}
