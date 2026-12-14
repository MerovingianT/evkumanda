package com.taylan.evkumanda.data.backup

import com.taylan.evkumanda.data.db.CommandJson
import com.taylan.evkumanda.domain.model.Command
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Dışa aktarma dosyası. Kimlikler ([BackupDevice.ref], [BackupAction.ref]) yalnızca dosya içindeki
 * bağlantılar içindir (senaryo adımı → eylem); içe aktarırken yeni kimlikler verilir.
 */
@Serializable
data class BackupFile(
    val format: String = FORMAT,
    val version: Int = VERSION,
    val exportedAtMillis: Long = 0,
    val devices: List<BackupDevice> = emptyList(),
    val scenes: List<BackupScene> = emptyList(),
) {
    companion object {
        const val FORMAT = "evkumanda-backup"
        const val VERSION = 1
    }
}

@Serializable
data class BackupDevice(
    val ref: Long,
    val name: String,
    val room: String? = null,
    val icon: String,
    val transportId: String,
    val requiresConfirmation: Boolean = false,
    val actions: List<BackupAction> = emptyList(),
)

@Serializable
data class BackupAction(
    val ref: Long,
    val label: String,
    val icon: String? = null,
    val command: Command,
    val repeatWhileHeld: Boolean = false,
    val pinned: Boolean = false,
)

@Serializable
data class BackupScene(
    val name: String,
    val steps: List<BackupStep> = emptyList(),
)

@Serializable
data class BackupStep(val actionRef: Long, val delayAfterMs: Int = 0)

class InvalidBackupException(message: String, cause: Throwable? = null) : Exception(message, cause)

object BackupFormat {
    private val json = Json(CommandJson.json) {
        prettyPrint = true
        prettyPrintIndent = "  "
    }

    fun encode(file: BackupFile): String = json.encodeToString(BackupFile.serializer(), file)

    fun decode(text: String): BackupFile {
        val file = try {
            json.decodeFromString(BackupFile.serializer(), text)
        } catch (e: Exception) {
            throw InvalidBackupException("JSON okunamadı", e)
        }
        if (file.format != BackupFile.FORMAT) throw InvalidBackupException("Bu dosya bir Ev Kumandası yedeği değil")
        if (file.version > BackupFile.VERSION) throw InvalidBackupException("Yedek daha yeni bir sürümle oluşturulmuş")
        return file
    }
}
