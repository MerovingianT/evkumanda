package com.taylan.evkumanda.data.backup

import com.taylan.evkumanda.domain.model.Command
import com.taylan.evkumanda.ir.IrProtocolType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupFormatTest {

    private val sample = BackupFile(
        exportedAtMillis = 123,
        devices = listOf(
            BackupDevice(
                ref = 5, name = "Salon TV", room = "Salon", icon = "tv", transportId = "phone_ir", requiresConfirmation = true,
                actions = listOf(
                    BackupAction(10, "Güç", "power", Command.IrProtocol(IrProtocolType.SAMSUNG32, 7, 2), pinned = true),
                    BackupAction(11, "Ses +", "vol_up", Command.IrRaw(38_000, intArrayOf(9000, 4500, 560)), repeatWhileHeld = true),
                ),
            ),
        ),
        scenes = listOf(BackupScene("Film", listOf(BackupStep(10, 1000), BackupStep(11, 0)))),
    )

    @Test
    fun `round trip keeps everything`() {
        val text = BackupFormat.encode(sample)
        assertTrue(text.contains("\"type\": \"ir_protocol\""))
        assertTrue(text.contains("\"protocol\": \"SAMSUNG32\""))
        assertEquals(sample, BackupFormat.decode(text))
    }

    @Test
    fun `unknown fields are ignored`() {
        val text = BackupFormat.encode(sample).replaceFirst("{", "{\n  \"future\": 1,")
        assertEquals(sample, BackupFormat.decode(text))
    }

    @Test(expected = InvalidBackupException::class)
    fun `foreign json is rejected`() {
        BackupFormat.decode("""{"format":"something-else","version":1}""")
    }

    @Test(expected = InvalidBackupException::class)
    fun `newer version is rejected`() {
        BackupFormat.decode("""{"format":"evkumanda-backup","version":99}""")
    }

    @Test(expected = InvalidBackupException::class)
    fun `garbage is rejected`() {
        BackupFormat.decode("not json")
    }
}
