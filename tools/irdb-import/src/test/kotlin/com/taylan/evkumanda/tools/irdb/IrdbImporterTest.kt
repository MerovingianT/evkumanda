package com.taylan.evkumanda.tools.irdb

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.sql.DriverManager

class IrdbImporterTest {

    @get:Rule val tmp = TemporaryFolder()

    private val schema = File("../../app/schemas/com.taylan.evkumanda.data.irdb.IrdbDatabase/1.json")

    private fun irFile(vararg blocks: String) = "Filetype: IR signals file\nVersion: 1\n" + blocks.joinToString("") { "#\n$it\n" }

    private fun parsed(name: String, protocol: String, address: String, command: String) =
        "name: $name\ntype: parsed\nprotocol: $protocol\naddress: $address\ncommand: $command"

    @Test
    fun `populer guc kodu once gelir, ayni sinyal tekillesir`() {
        val root = tmp.newFolder("irdb")
        fun write(path: String, text: String) = File(root, path).apply { parentFile.mkdirs(); writeText(text) }

        // NEC 0x04/0x08 üç dosyada (biri ham yakalama olarak), Samsung tek dosyada
        write("Speakers/A/a.ir", irFile(parsed("Power", "NEC", "04 00 00 00", "08 00 00 00"), parsed("Vol_up", "NEC", "04 00 00 00", "02 00 00 00")))
        write("SoundBars/B/b.ir", irFile(parsed("POWER", "NEC", "04 00 00 00", "08 00 00 00"), parsed("Mute", "NEC", "04 00 00 00", "09 00 00 00")))
        val necRaw = com.taylan.evkumanda.ir.encoder.NecEncoder().encode(0x04, 0x08).joinToString(" ")
        write("Speakers/C/c.ir", irFile("name: On/Off\ntype: raw\nfrequency: 38000\nduty_cycle: 0.33\ndata: $necRaw"))
        write("Speakers/D/d.ir", irFile(parsed("Power", "Samsung32", "07 00 00 00", "02 00 00 00")))
        write("Heaters/E/e.ir", irFile(parsed("Power", "NEC", "01 00 00 00", "01 00 00 00")))
        write("ACs/F/f.ir", irFile(parsed("Power", "NEC", "09 00 00 00", "09 00 00 00"))) // klimalar dahil edilmez

        val out = File(tmp.root, "irdb.sqlite")
        val stats = IrdbImporter(root, schema, out).run()

        assertEquals(5, stats.codesets)
        assertEquals(1, stats.rawDecoded)
        assertEquals(mapOf("SPEAKER" to 2, "HEATER" to 1, "FAN" to 0, "TV" to 0, "LED" to 0, "ALL" to 3), stats.scanCounts)

        DriverManager.getConnection("jdbc:sqlite:${out.absolutePath}").use { db ->
            val rows = db.createStatement().executeQuery(
                "SELECT signal_key, popularity FROM scan_codes WHERE scan_group = 'SPEAKER' ORDER BY rank",
            ).use { rs -> generateSequence { if (rs.next()) rs.getString(1) to rs.getInt(2) else null }.toList() }
            assertEquals(listOf("NEC:4:8" to 3, "Samsung32:7:2" to 1), rows)

            // Eşleşen güç kodunun dosyalarındaki diğer tuşlar bulunabilmeli
            val buttons = db.createStatement().executeQuery(
                "SELECT DISTINCT normalized_button FROM codes WHERE codeset_id IN (SELECT codeset_id FROM codes WHERE signal_key = 'NEC:4:8') ORDER BY 1",
            ).use { rs -> generateSequence { if (rs.next()) rs.getString(1) else null }.toList() }
            assertEquals(listOf("MUTE", "POWER", "VOL_UP"), buttons)

            val version = db.createStatement().executeQuery("PRAGMA user_version").use { it.next(); it.getInt(1) }
            assertEquals(1, version)
            val hash = db.createStatement().executeQuery("SELECT identity_hash FROM room_master_table").use { it.next(); it.getString(1) }
            assertTrue(hash.isNotEmpty())
        }
    }
}
