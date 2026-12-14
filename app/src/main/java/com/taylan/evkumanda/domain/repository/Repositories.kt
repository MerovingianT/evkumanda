package com.taylan.evkumanda.domain.repository

import com.taylan.evkumanda.domain.model.Action
import com.taylan.evkumanda.domain.model.Command
import com.taylan.evkumanda.domain.model.Device
import com.taylan.evkumanda.domain.model.DeviceWithActions
import com.taylan.evkumanda.domain.model.Scene
import kotlinx.coroutines.flow.Flow

interface DeviceRepository {
    fun observeDevices(): Flow<List<DeviceWithActions>>
    fun observeDevice(id: Long): Flow<DeviceWithActions?>
    suspend fun getDevices(): List<DeviceWithActions>
    suspend fun getDevice(id: Long): Device?
    suspend fun getAction(id: Long): Action?

    /** Yeni cihazı eylemleriyle birlikte kaydeder; sıralama numaralarını kendisi verir. */
    suspend fun addDevice(device: Device, actions: List<Action>): Long
    suspend fun updateDevice(device: Device)
    suspend fun deleteDevice(id: Long)

    suspend fun addAction(action: Action): Long
    suspend fun updateAction(action: Action)
    suspend fun deleteAction(id: Long)

    /** Eylemleri verilen sıraya göre yeniden numaralar. */
    suspend fun reorderActions(deviceId: Long, orderedActionIds: List<Long>)
    suspend fun reorderDevices(orderedDeviceIds: List<Long>)
}

interface SceneRepository {
    fun observeScenes(): Flow<List<Scene>>
    suspend fun getScenes(): List<Scene>
    suspend fun getScene(id: Long): Scene?
    suspend fun saveScene(scene: Scene): Long
    suspend fun deleteScene(id: Long)
}

/** Tarama listesinde bir güç kodu. */
data class ScanCandidate(
    val rank: Int,
    val popularity: Int,
    val signalKey: String,
    val command: Command,
)

/** Eşleşen kumanda ailesindeki bir tuş. */
data class CodeButton(
    val normalizedButton: String,
    val name: String,
    val signalKey: String,
    val command: Command,
    /** Kaç dosyada bu tuş+sinyal birlikte geçtiği; yüksek = daha güvenilir */
    val support: Int,
)

/** Önceden doldurulmuş IR kod veritabanı (salt okunur). */
interface IrCodeRepository {
    suspend fun scanCount(group: DeviceGroup): Int
    suspend fun scanCodes(group: DeviceGroup, fromRank: Int, limit: Int): List<ScanCandidate>
    suspend fun buttonsForPowerSignal(signalKey: String): List<CodeButton>
    suspend fun sourceInfo(): String?
}

/** Tarama için cihaz türü. [UNKNOWN] tüm türleri tarar. */
enum class DeviceGroup(val key: String) {
    SPEAKER("SPEAKER"),
    HEATER("HEATER"),
    FAN("FAN"),
    TV("TV"),
    LED("LED"),
    UNKNOWN("ALL"),
}

enum class ScanSpeed(val intervalMs: Long) {
    SLOW(400),
    NORMAL(250),
    FAST(120),
}

data class AppSettings(
    val scanSpeed: ScanSpeed = ScanSpeed.NORMAL,
    val hapticsEnabled: Boolean = true,
    /** Hızlı Ayarlar kutucuğunun gönderdiği eylem */
    val tileActionId: Long? = null,
    /** Ana ekran widget'ında gösterilen eylemler (en fazla 4) */
    val widgetActionIds: List<Long> = emptyList(),
)

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun current(): AppSettings
    suspend fun setScanSpeed(speed: ScanSpeed)
    suspend fun setHapticsEnabled(enabled: Boolean)
    suspend fun setTileActionId(actionId: Long?)
    suspend fun setWidgetActionIds(actionIds: List<Long>)
}
