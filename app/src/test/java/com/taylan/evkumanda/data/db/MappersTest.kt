package com.taylan.evkumanda.data.db

import com.taylan.evkumanda.data.irdb.RoomIrCodeRepository
import com.taylan.evkumanda.domain.model.Action
import com.taylan.evkumanda.domain.model.Command
import com.taylan.evkumanda.domain.model.RelayMode
import com.taylan.evkumanda.ir.IrProtocolType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MappersTest {

    private val commands = listOf(
        Command.IrProtocol(IrProtocolType.NEC_EXT, 0x7D02, 0xE11E),
        Command.IrRaw(38_000, intArrayOf(9000, 4500, 560)),
        Command.Rf(433.92, byteArrayOf(1, 2, 3)),
        Command.Relay(channel = 0, mode = RelayMode.PULSE, pulseMs = 800),
    )

    @Test
    fun `tum komut turleri JSON uzerinden geri okunur`() {
        for (c in commands) {
            assertEquals(c, CommandJson.decode(CommandJson.encode(c)))
        }
    }

    @Test
    fun `JSON tur alani kararlidir`() {
        val json = CommandJson.encode(Command.IrProtocol(IrProtocolType.NEC, 0, 0x18))
        assertTrue(json, json.contains("\"type\":\"ir_protocol\""))
        assertTrue(json, json.contains("\"protocol\":\"NEC\""))
    }

    @Test
    fun `eylem entity donusumu`() {
        val action = Action(5, 2, "Ses +", "vol_up", commands[0], repeatWhileHeld = true, sortOrder = 3, pinned = true)
        val entity = action.toEntity()
        assertEquals("ir_protocol", entity.commandType)
        assertEquals(action, entity.toDomain())
    }

    @Test
    fun `irdb satirindan komut`() {
        assertEquals(
            Command.IrProtocol(IrProtocolType.SAMSUNG32, 7, 2),
            RoomIrCodeRepository.toCommand("parsed", "Samsung32", 7, 2, 38_000, null),
        )
        assertEquals(
            Command.IrRaw(38_000, intArrayOf(100, 200, 300)),
            RoomIrCodeRepository.toCommand("raw", null, null, null, 38_000, "100 200 300"),
        )
        assertEquals(null, RoomIrCodeRepository.toCommand("parsed", "Yok", 1, 1, null, null))
    }
}
