package com.taylan.evkumanda.ir.parser

import com.taylan.evkumanda.ir.IrProtocolType
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FlipperIrParserTest {

    private val sample = """
        Filetype: IR signals file
        Version: 1
        #
        # Örnek hoparlör
        #
        name: Power
        type: parsed
        protocol: NEC
        address: 07 00 00 00
        command: 02 00 00 00
        #
        name: Vol_up
        type: raw
        frequency: 38000
        duty_cycle: 0.330000
        data: 9024 4512 579 552 579 1680
        #
        name: Vol_dn
        type: parsed
        protocol: NECext
        address: 02 7D 00 00
        command: 1E E1 00 00
    """.trimIndent()

    @Test
    fun `parsed ve raw sinyaller ayristirilir`() {
        val result = FlipperIrParser.parse(sample)
        assertEquals(emptyList<String>(), result.skipped)
        assertEquals(3, result.signals.size)

        val power = result.signals[0] as IrSignal.Parsed
        assertEquals("Power", power.name)
        assertEquals(IrProtocolType.NEC, power.protocol)
        assertEquals(0x07L, power.address)
        assertEquals(0x02L, power.command)

        val vol = result.signals[1] as IrSignal.Raw
        assertEquals(38_000, vol.frequencyHz)
        assertEquals(0.33, vol.dutyCycle, 1e-9)
        // Çift sayıda süre → sondaki "kapalı" atılır
        assertArrayEquals(intArrayOf(9024, 4512, 579, 552, 579), vol.pattern)

        val dn = result.signals[2] as IrSignal.Parsed
        assertEquals(IrProtocolType.NEC_EXT, dn.protocol)
        assertEquals(0x7D02L, dn.address)
        assertEquals(0xE11EL, dn.command)
    }

    @Test
    fun `CRLF satir sonlari ve kucuk harf protokol`() {
        val text = "Filetype: IR signals file\r\nVersion: 1\r\n#\r\nname: Mute\r\ntype: parsed\r\nprotocol: necext\r\naddress: 01 00 00 00\r\ncommand: 0A 00 00 00\r\n"
        val s = FlipperIrParser.parse(text).signals.single() as IrSignal.Parsed
        assertEquals("Mute", s.name)
        assertEquals(IrProtocolType.NEC_EXT, s.protocol)
        assertEquals(0x0AL, s.command)
    }

    @Test
    fun `bilinmeyen protokol atlanir, digerleri okunur`() {
        val text = """
            name: A
            type: parsed
            protocol: Foo
            address: 00 00 00 00
            command: 00 00 00 00
            #
            name: B
            type: parsed
            protocol: RC5
            address: 00 00 00 00
            command: 0C 00 00 00
        """.trimIndent()
        val result = FlipperIrParser.parse(text)
        assertEquals(1, result.signals.size)
        assertEquals("B", result.signals[0].name)
        assertEquals(1, result.skipped.size)
        assertTrue(result.skipped[0].startsWith("A"))
    }

    @Test
    fun `ayirici olmadan art arda gelen bloklar`() {
        val text = """
            name: A
            type: parsed
            protocol: NEC
            address: 01 00 00 00
            command: 02 00 00 00
            name: B
            type: parsed
            protocol: NEC
            address: 01 00 00 00
            command: 03 00 00 00
        """.trimIndent()
        assertEquals(listOf("A", "B"), FlipperIrParser.parse(text).signals.map { it.name })
    }

    @Test
    fun `little endian hex`() {
        assertEquals(0x07L, FlipperIrParser.parseLeHex("07 00 00 00"))
        assertEquals(0x00200280L, FlipperIrParser.parseLeHex("80 02 20 00"))
        assertEquals("80 02 20 00", FlipperIrParser.formatLeHex(0x00200280))
    }

    @Test
    fun `yazip tekrar okuma ayni sonucu verir`() {
        val original = FlipperIrParser.parse(sample).signals
        val again = FlipperIrParser.parse(FlipperIrParser.write(original)).signals
        assertEquals(original, again)
    }
}
