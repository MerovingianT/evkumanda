package com.taylan.evkumanda.data.irdb

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Query
import androidx.room.RoomDatabase

@Database(
    entities = [CodesetEntity::class, CodeEntity::class, ScanCodeEntity::class, MetaEntity::class],
    version = IrdbDatabase.VERSION,
    exportSchema = true,
)
abstract class IrdbDatabase : RoomDatabase() {
    abstract fun dao(): IrdbDao

    companion object {
        /** Değiştiğinde asset yeniden üretilmeli; Room eski kopyayı atıp yenisini kopyalar. */
        const val VERSION = 1
        const val ASSET_PATH = "irdb.sqlite"
        const val DB_NAME = "irdb.db"
    }
}

/** Tarama listesindeki bir satır + gönderilecek kod. */
data class ScanCodeRow(
    val rank: Int,
    val popularity: Int,
    val signalKey: String,
    val type: String,
    val protocol: String?,
    val address: Long?,
    val command: Long?,
    val frequency: Int?,
    val rawData: String?,
)

/** Bir codeset'teki tuş (sinyale göre tekilleştirilmiş). */
data class CodesetButtonRow(
    val normalizedButton: String,
    val buttonName: String,
    val signalKey: String,
    val type: String,
    val protocol: String?,
    val address: Long?,
    val command: Long?,
    val frequency: Int?,
    val rawData: String?,
    /** Bu sinyalin, eşleşen codeset'lerden kaçında geçtiği */
    val support: Int,
)

@Dao
interface IrdbDao {

    @Query("SELECT COUNT(*) FROM scan_codes WHERE scan_group = :group")
    suspend fun scanCount(group: String): Int

    @Query(
        """
        SELECT s.`rank` AS `rank`, s.popularity AS popularity, s.signal_key AS signalKey, c.type AS type,
               c.protocol AS protocol, c.address AS address, c.command AS command,
               c.frequency AS frequency, c.raw_data AS rawData
        FROM scan_codes s JOIN codes c ON c.id = s.code_id
        WHERE s.scan_group = :group AND s.`rank` >= :fromRank
        ORDER BY s.`rank` LIMIT :limit
        """,
    )
    suspend fun scanCodes(group: String, fromRank: Int, limit: Int): List<ScanCodeRow>

    /**
     * Verilen güç sinyalini içeren dosyalardaki tüm tuşlar; aynı tuş+sinyal birleştirilir,
     * en çok dosyada geçenler önce gelir.
     */
    @Query(
        """
        SELECT c.normalized_button AS normalizedButton, MIN(c.button_name) AS buttonName,
               c.signal_key AS signalKey, c.type AS type, c.protocol AS protocol, c.address AS address,
               c.command AS command, c.frequency AS frequency, MIN(c.raw_data) AS rawData,
               COUNT(DISTINCT c.codeset_id) AS support
        FROM codes c
        WHERE c.codeset_id IN (SELECT codeset_id FROM codes WHERE signal_key = :powerSignalKey)
        GROUP BY c.normalized_button, c.signal_key
        ORDER BY support DESC, c.normalized_button
        """,
    )
    suspend fun buttonsForPowerSignal(powerSignalKey: String): List<CodesetButtonRow>

    @Query("SELECT value FROM meta WHERE `key` = :key")
    suspend fun meta(key: String): String?
}
