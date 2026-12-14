package com.taylan.evkumanda.domain.model

import com.taylan.evkumanda.ir.IrProtocolType
import com.taylan.evkumanda.ir.encoder.IrEncoders
import com.taylan.evkumanda.ir.parser.FlipperIrParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CommandSignalTest {

    @Test
    fun `protocol command key matches database format`() {
        assertEquals("NEC:4:8", Command.IrProtocol(IrProtocolType.NEC, 4, 8).signalKey())
    }

    @Test
    fun `raw NEC capture decodes to same key as parsed`() {
        val pattern = IrEncoders.forProtocol(IrProtocolType.NEC).encode(4, 8)
        assertEquals("NEC:4:8", Command.IrRaw(38_000, pattern).signalKey())
    }

    @Test
    fun `relay has no signal key`() {
        assertNull(Command.Relay(1, RelayMode.PULSE).signalKey())
    }

    @Test
    fun `flipper signals convert to commands`() {
        val text = """
            Filetype: IR signals file
            Version: 1
            #
            name: Power
            type: parsed
            protocol: NECext
            address: 01 02 00 00
            command: 03 00 00 00
            #
            name: Vol_up
            type: raw
            frequency: 38000
            duty_cycle: 0.330000
            data: 9000 4500 560 560 560
        """.trimIndent()
        val cmds = FlipperIrParser.parse(text).signals.map { it.toCommand() }
        assertEquals(Command.IrProtocol(IrProtocolType.NEC_EXT, 0x0201, 3), cmds[0])
        assertEquals(Command.IrRaw(38_000, intArrayOf(9000, 4500, 560, 560, 560)), cmds[1])
    }
}
