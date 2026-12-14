package com.taylan.evkumanda.data.irdb

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * Önceden doldurulmuş kod veritabanı (assets/irdb.sqlite). Tablolar `tools/irdb-import` tarafından,
 * Room'un dışa aktardığı şema JSON'u (app/schemas/...IrdbDatabase/N.json) kullanılarak oluşturulur.
 * Bu sınıflar değişirse: şemayı yeniden üret ve aracı tekrar çalıştır (bkz. tools/irdb-import/README.md).
 */

/** Bir kaynak `.ir` dosyası. Marka bilgisi saklanır ama kullanıcıya sorulmaz. */
@Entity(tableName = "codesets", indices = [Index("device_group")])
data class CodesetEntity(
    @PrimaryKey val id: Long,
    /** Flipper-IRDB klasörü: "Speakers", "Heaters"... */
    val category: String,
    /** Uygulamadaki tür: SPEAKER, HEATER, FAN, TV, LED */
    @ColumnInfo(name = "device_group") val deviceGroup: String,
    @ColumnInfo(name = "source_file") val sourceFile: String,
    @ColumnInfo(name = "brand_hint") val brandHint: String?,
)

@Entity(
    tableName = "codes",
    indices = [Index("codeset_id"), Index("signal_key"), Index("normalized_button")],
)
data class CodeEntity(
    @PrimaryKey val id: Long,
    @ColumnInfo(name = "codeset_id") val codesetId: Long,
    @ColumnInfo(name = "button_name") val buttonName: String,
    @ColumnInfo(name = "normalized_button") val normalizedButton: String,
    /** "parsed" | "raw" */
    val type: String,
    /** Flipper protokol adı ("NEC", "NECext"...), raw için null */
    val protocol: String?,
    val address: Long?,
    val command: Long?,
    /** Hz; parsed için protokolün frekansı */
    val frequency: Int?,
    /** Raw için boşlukla ayrılmış µs süreleri */
    @ColumnInfo(name = "raw_data") val rawData: String?,
    /** Aynı sinyali tanımlayan anahtar: "NEC:4:8" veya "RAW:<özet>" */
    @ColumnInfo(name = "signal_key") val signalKey: String,
)

/** Tarama sırası: her tür için güç kodları, popülerliğe göre. */
@Entity(tableName = "scan_codes", indices = [Index(value = ["scan_group", "rank"], unique = true)])
data class ScanCodeEntity(
    @PrimaryKey val id: Long,
    /** SPEAKER, HEATER, FAN, TV, LED veya ALL */
    @ColumnInfo(name = "scan_group") val scanGroup: String,
    val rank: Int,
    @ColumnInfo(name = "signal_key") val signalKey: String,
    /** Gönderilecek temsilci kod */
    @ColumnInfo(name = "code_id") val codeId: Long,
    /** Bu sinyalin geçtiği farklı dosya sayısı */
    val popularity: Int,
)

@Entity(tableName = "meta")
data class MetaEntity(
    @PrimaryKey val key: String,
    val value: String,
)
