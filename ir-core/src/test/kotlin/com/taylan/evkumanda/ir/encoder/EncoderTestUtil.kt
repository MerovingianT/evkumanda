package com.taylan.evkumanda.ir.encoder

/**
 * Teste özel: "hava üstünde" gönderilme sırasıyla yazılmış bit dizisinden ("0010 1101 ...")
 * pulse-distance zamanlama dizisi kurar. Böylece beklenen değerler, kodlayıcının iç
 * mantığından bağımsız olarak bilinen gerçek kodlardan yazılabilir.
 */
fun pulseDistance(
    header: IntArray,
    airBits: String,
    bitMark: Int,
    one: Int,
    zero: Int,
    stopMark: Int = bitMark,
): IntArray {
    val out = header.toMutableList()
    airBits.filter { it == '0' || it == '1' }.forEach {
        out += bitMark
        out += if (it == '1') one else zero
    }
    out += stopMark
    return out.toIntArray()
}

/** Bir baytı LSB önce gönderim sırasıyla yazar: 0x07 → "11100000". */
fun lsbFirst(vararg bytes: Int): String =
    bytes.joinToString(" ") { b -> (0 until 8).joinToString("") { i -> if ((b shr i) and 1 == 1) "1" else "0" } }
