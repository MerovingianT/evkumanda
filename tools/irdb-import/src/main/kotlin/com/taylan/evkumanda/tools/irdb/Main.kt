package com.taylan.evkumanda.tools.irdb

import com.taylan.evkumanda.ir.ButtonNormalizer
import com.taylan.evkumanda.ir.decoder.IrRawDecoder
import com.taylan.evkumanda.ir.decoder.SignalKey
import com.taylan.evkumanda.ir.parser.FlipperIrParser
import com.taylan.evkumanda.ir.parser.IrSignal
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.sql.Connection
import java.sql.DriverManager
import java.time.Instant
import kotlin.system.exitProcess

/**
 * Flipper-IRDB'den `assets/irdb.sqlite` üretir.
 *
 * Kullanım:
 *   ./gradlew :tools:irdb-import:run --args="--irdb /yol/Flipper-IRDB --schema app/schemas/...IrdbDatabase/1.json --out app/src/main/assets/irdb.sqlite"
 */
fun main(args: Array<String>) {
    val opts = args.toList().windowed(2, 2, partialWindows = false).associate { (k, v) -> k to v }
    val irdb = File(opts["--irdb"] ?: usage())
    val schema = File(opts["--schema"] ?: usage())
    val out = File(opts["--out"] ?: usage())
    require(irdb.isDirectory) { "IRDB klasörü bulunamadı: $irdb" }
    require(schema.isFile) { "Şema bulunamadı: $schema" }

    val stats = IrdbImporter(irdb, schema, out).run()
    println(stats)
}

private fun usage(): Nothing {
    System.err.println("Kullanım: --irdb <Flipper-IRDB klasörü> --schema <IrdbDatabase şema JSON> --out <irdb.sqlite>")
    exitProcess(2)
}

/** IRDB klasörü → uygulamadaki cihaz türü. Klimalar (ACs) Faz 1 kapsamında değil. */
val CATEGORY_GROUPS: Map<String, String> = linkedMapOf(
    "Speakers" to "SPEAKER",
    "SoundBars" to "SPEAKER",
    "Audio_and_Video_Receivers" to "SPEAKER",
    "Heaters" to "HEATER",
    "Fans" to "FAN",
    "Air_Purifiers" to "FAN",
    "Humidifiers" to "FAN",
    "TVs" to "TV",
    "Projectors" to "TV",
    "Universal_TV_Remotes" to "TV",
    "LED_Lighting" to "LED",
)

const val GROUP_ALL = "ALL"

data class ImportedCode(
    val id: Long,
    val codesetId: Long,
    val buttonName: String,
    val normalized: String,
    val type: String,
    val protocol: String?,
    val address: Long?,
    val command: Long?,
    val frequency: Int?,
    val rawData: String?,
    val signalKey: String,
)

data class ImportedCodeset(
    val id: Long,
    val category: String,
    val group: String,
    val sourceFile: String,
    val brandHint: String?,
)

data class ImportStats(
    val files: Int,
    val codesets: Int,
    val codes: Int,
    val rawDecoded: Int,
    val rawKept: Int,
    val skippedSignals: Int,
    val scanCounts: Map<String, Int>,
)

class IrdbImporter(private val irdbRoot: File, private val schemaFile: File, private val out: File) {

    fun run(): ImportStats {
        val codesets = mutableListOf<ImportedCodeset>()
        val codes = mutableListOf<ImportedCode>()
        var files = 0
        var rawDecoded = 0
        var rawKept = 0
        var skipped = 0

        for ((category, group) in CATEGORY_GROUPS) {
            val dir = File(irdbRoot, category)
            if (!dir.isDirectory) continue
            dir.walkTopDown().filter { it.isFile && it.extension.equals("ir", ignoreCase = true) }
                .sortedBy { it.path }
                .forEach { file ->
                    files++
                    val parsed = FlipperIrParser.parse(file.readText(Charsets.UTF_8))
                    skipped += parsed.skipped.size
                    if (parsed.signals.isEmpty()) return@forEach
                    val rel = file.relativeTo(irdbRoot).invariantSeparatorsPath
                    val brand = file.relativeTo(dir).invariantSeparatorsPath.split('/').let { if (it.size > 1) it[0] else null }
                    val codeset = ImportedCodeset(codesets.size + 1L, category, group, rel, brand)
                    codesets += codeset
                    val seen = HashSet<String>()
                    for (s in parsed.signals) {
                        val normalized = ButtonNormalizer.normalize(s.name)
                        if (normalized.isEmpty()) continue
                        val code = when (s) {
                            is IrSignal.Parsed -> ImportedCode(
                                0, codeset.id, s.name, normalized, "parsed", s.protocol.flipperName,
                                s.address, s.command, s.protocol.frequencyHz, null,
                                SignalKey.parsed(s.protocol, s.address, s.command),
                            )
                            is IrSignal.Raw -> {
                                val decoded = IrRawDecoder.decode(s.pattern)
                                if (decoded != null) {
                                    rawDecoded++
                                    ImportedCode(
                                        0, codeset.id, s.name, normalized, "parsed", decoded.protocol.flipperName,
                                        decoded.address, decoded.command, decoded.protocol.frequencyHz, null,
                                        SignalKey.parsed(decoded.protocol, decoded.address, decoded.command),
                                    )
                                } else {
                                    rawKept++
                                    ImportedCode(
                                        0, codeset.id, s.name, normalized, "raw", null, null, null,
                                        s.frequencyHz, s.pattern.joinToString(" "),
                                        IrRawDecoder.rawSignature(s.frequencyHz, s.pattern),
                                    )
                                }
                            }
                        }
                        // Aynı dosyada aynı tuş + aynı sinyal bir kez tutulur
                        if (seen.add(code.normalized + "|" + code.signalKey)) {
                            codes += code.copy(id = codes.size + 1L)
                        }
                    }
                }
        }

        val scan = buildScanOrder(codesets, codes)
        write(codesets, codes, scan)
        return ImportStats(
            files = files,
            codesets = codesets.size,
            codes = codes.size,
            rawDecoded = rawDecoded,
            rawKept = rawKept,
            skippedSignals = skipped,
            scanCounts = scan.mapValues { it.value.size },
        )
    }

    data class ScanEntry(val signalKey: String, val codeId: Long, val popularity: Int)

    /**
     * Her tür (ve ALL) için güç kodlarının tarama sırası. Popülerlik: o sinyalin geçtiği farklı dosya sayısı.
     * Eşitlikte "POWER" (aç/kapa) "POWER_ON"/"POWER_OFF"dan, çözülmüş kod ham koddan önce gelir.
     */
    fun buildScanOrder(codesets: List<ImportedCodeset>, codes: List<ImportedCode>): Map<String, List<ScanEntry>> {
        val groupOf = codesets.associate { it.id to it.group }
        val powerCodes = codes.filter { it.normalized in ButtonNormalizer.POWER_BUTTONS }
        val groups = CATEGORY_GROUPS.values.distinct() + GROUP_ALL
        return groups.associateWith { group ->
            val inGroup = if (group == GROUP_ALL) powerCodes else powerCodes.filter { groupOf[it.codesetId] == group }
            inGroup.groupBy { it.signalKey }.map { (key, list) ->
                val best = list.minWith(
                    compareBy<ImportedCode> { ButtonNormalizer.POWER_BUTTONS.indexOf(it.normalized) }
                        .thenBy { if (it.type == "parsed") 0 else 1 }
                        .thenBy { it.id },
                )
                Triple(ScanEntry(key, best.id, list.map { it.codesetId }.distinct().size), best, list)
            }.sortedWith(
                compareByDescending<Triple<ScanEntry, ImportedCode, List<ImportedCode>>> { it.first.popularity }
                    .thenBy { ButtonNormalizer.POWER_BUTTONS.indexOf(it.second.normalized) }
                    .thenBy { if (it.second.type == "parsed") 0 else 1 }
                    .thenBy { it.first.signalKey },
            ).map { it.first }
        }
    }

    private fun write(codesets: List<ImportedCodeset>, codes: List<ImportedCode>, scan: Map<String, List<ScanEntry>>) {
        out.parentFile?.mkdirs()
        if (out.exists()) out.delete()
        DriverManager.getConnection("jdbc:sqlite:${out.absolutePath}").use { db ->
            db.autoCommit = false
            createSchema(db)

            db.prepareStatement("INSERT INTO codesets (id, category, device_group, source_file, brand_hint) VALUES (?,?,?,?,?)").use { st ->
                for (c in codesets) {
                    st.setLong(1, c.id); st.setString(2, c.category); st.setString(3, c.group)
                    st.setString(4, c.sourceFile); st.setString(5, c.brandHint)
                    st.addBatch()
                }
                st.executeBatch()
            }
            db.prepareStatement(
                "INSERT INTO codes (id, codeset_id, button_name, normalized_button, type, protocol, address, command, frequency, raw_data, signal_key) VALUES (?,?,?,?,?,?,?,?,?,?,?)",
            ).use { st ->
                for (c in codes) {
                    st.setLong(1, c.id); st.setLong(2, c.codesetId); st.setString(3, c.buttonName)
                    st.setString(4, c.normalized); st.setString(5, c.type); st.setString(6, c.protocol)
                    if (c.address != null) st.setLong(7, c.address) else st.setNull(7, java.sql.Types.INTEGER)
                    if (c.command != null) st.setLong(8, c.command) else st.setNull(8, java.sql.Types.INTEGER)
                    if (c.frequency != null) st.setInt(9, c.frequency) else st.setNull(9, java.sql.Types.INTEGER)
                    st.setString(10, c.rawData); st.setString(11, c.signalKey)
                    st.addBatch()
                }
                st.executeBatch()
            }
            db.prepareStatement("INSERT INTO scan_codes (id, scan_group, rank, signal_key, code_id, popularity) VALUES (?,?,?,?,?,?)").use { st ->
                var id = 1L
                for ((group, entries) in scan) {
                    entries.forEachIndexed { rank, e ->
                        st.setLong(1, id++); st.setString(2, group); st.setInt(3, rank)
                        st.setString(4, e.signalKey); st.setLong(5, e.codeId); st.setInt(6, e.popularity)
                        st.addBatch()
                    }
                }
                st.executeBatch()
            }
            db.prepareStatement("INSERT INTO meta (key, value) VALUES (?,?)").use { st ->
                val meta = mapOf(
                    "source" to "Flipper-IRDB (https://github.com/Lucaslhm/Flipper-IRDB), CC0 1.0",
                    "source_commit" to gitCommit(irdbRoot),
                    "generated_at" to Instant.now().toString(),
                    "codesets" to codesets.size.toString(),
                    "codes" to codes.size.toString(),
                )
                for ((k, v) in meta) { st.setString(1, k); st.setString(2, v); st.addBatch() }
                st.executeBatch()
            }
            db.commit()
            db.autoCommit = true
            db.createStatement().use { it.execute("VACUUM") }
        }
    }

    /** Tabloları Room'un dışa aktardığı şemadan birebir oluşturur; böylece createFromAsset doğrulaması geçer. */
    private fun createSchema(db: Connection) {
        val root = Json.parseToJsonElement(schemaFile.readText()).jsonObject.getValue("database").jsonObject
        val version = root.getValue("version").jsonPrimitive.content.toInt()
        db.createStatement().use { st ->
            for (entity in root.getValue("entities").jsonArray) {
                val e = entity.jsonObject
                val table = e.getValue("tableName").jsonPrimitive.content
                st.execute(e.getValue("createSql").jsonPrimitive.content.replace("\${TABLE_NAME}", table))
                e["indices"]?.jsonArray?.forEach { idx ->
                    st.execute(idx.jsonObject.getValue("createSql").jsonPrimitive.content.replace("\${TABLE_NAME}", table))
                }
            }
            for (q in root.getValue("setupQueries").jsonArray) st.execute(q.jsonPrimitive.content)
            st.execute("PRAGMA user_version = $version")
        }
    }

    private fun gitCommit(dir: File): String = runCatching {
        ProcessBuilder("git", "-C", dir.absolutePath, "rev-parse", "HEAD").start().inputStream.bufferedReader().readText().trim()
    }.getOrDefault("").ifEmpty { "bilinmiyor" }
}
