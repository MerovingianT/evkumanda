package com.taylan.evkumanda.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.taylan.evkumanda.data.backup.BackupFile
import com.taylan.evkumanda.data.backup.BackupFormat
import com.taylan.evkumanda.data.backup.BackupManager
import com.taylan.evkumanda.data.backup.ImportResult
import com.taylan.evkumanda.di.IoDispatcher
import com.taylan.evkumanda.domain.model.Command
import com.taylan.evkumanda.domain.model.DeviceWithActions
import com.taylan.evkumanda.domain.repository.AppSettings
import com.taylan.evkumanda.domain.repository.DeviceRepository
import com.taylan.evkumanda.domain.repository.IrCodeRepository
import com.taylan.evkumanda.domain.repository.ScanSpeed
import com.taylan.evkumanda.domain.repository.SettingsRepository
import com.taylan.evkumanda.domain.transport.TransportRegistry
import com.taylan.evkumanda.domain.usecase.SendCommandUseCase
import com.taylan.evkumanda.ir.IrProtocolType
import com.taylan.evkumanda.transport.phoneir.PhoneIrTransport
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TransportStatus(
    val id: String,
    val name: String,
    val available: Boolean,
)

data class IrInfo(
    val hasEmitter: Boolean,
    val frequencies: List<IntRange>,
)

data class SettingsState(
    val irInfo: IrInfo? = null,
    val transports: List<TransportStatus> = emptyList(),
    val testing: Boolean = false,
    val busy: Boolean = false,
    /** Okunmuş, kullanıcının "ekle/değiştir" seçimini bekleyen yedek */
    val pendingImport: BackupFile? = null,
    val irdbSource: String? = null,
    val appVersion: String = "",
)

sealed interface SettingsEvent {
    data object TestSent : SettingsEvent
    data class Error(val error: Throwable) : SettingsEvent
    data class Exported(val devices: Int, val scenes: Int) : SettingsEvent
    data class Imported(val result: ImportResult) : SettingsEvent
    data class BackupError(val message: String?) : SettingsEvent
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val registry: TransportRegistry,
    private val phoneIr: PhoneIrTransport,
    private val sendCommand: SendCommandUseCase,
    private val settingsRepository: SettingsRepository,
    private val backup: BackupManager,
    private val irCodes: IrCodeRepository,
    devices: DeviceRepository,
    @ApplicationContext private val context: Context,
    @IoDispatcher private val io: CoroutineDispatcher,
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    /** Kutucuk/widget için seçilebilen eylemler: onay gerektirmeyen cihazlarınkiler. */
    val selectableDevices: StateFlow<List<DeviceWithActions>> = devices.observeDevices()
        .map { list -> list.filter { !it.device.requiresConfirmation && it.actions.isNotEmpty() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setTileAction(actionId: Long?) {
        viewModelScope.launch { settingsRepository.setTileActionId(actionId) }
    }

    fun setWidgetActions(actionIds: List<Long>) {
        viewModelScope.launch { settingsRepository.setWidgetActionIds(actionIds) }
    }

    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<SettingsEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<SettingsEvent> = _events

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val transports = registry.all.map { TransportStatus(it.id, it.displayName, it.isAvailable()) }
            val ir = IrInfo(phoneIr.isAvailable(), phoneIr.carrierFrequencies())
            _state.update { it.copy(irInfo = ir, transports = transports) }
            val source = runCatching { irCodes.sourceInfo() }.getOrNull()
            val version = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull()
            _state.update { it.copy(irdbSource = source, appVersion = version.orEmpty()) }
        }
    }

    fun setScanSpeed(speed: ScanSpeed) {
        viewModelScope.launch { settingsRepository.setScanSpeed(speed) }
    }

    fun setHaptics(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHapticsEnabled(enabled) }
    }

    fun export(uri: Uri) = runBusy {
        val file = backup.export()
        withContext(io) {
            context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(BackupFormat.encode(file).encodeToByteArray()) }
                ?: error("yazılamadı")
        }
        _events.emit(SettingsEvent.Exported(file.devices.size, file.scenes.size))
    }

    /** Dosyayı okur ve doğrular; uygulama, kullanıcı ekle/değiştir seçince yapılır. */
    fun readImport(uri: Uri) = runBusy {
        val text = withContext(io) {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() } ?: error("okunamadı")
        }
        val file = BackupFormat.decode(text)
        _state.update { it.copy(pendingImport = file) }
    }

    fun cancelImport() = _state.update { it.copy(pendingImport = null) }

    fun confirmImport(replace: Boolean) {
        val file = _state.value.pendingImport ?: return
        _state.update { it.copy(pendingImport = null) }
        runBusy { _events.emit(SettingsEvent.Imported(backup.import(file, replace))) }
    }

    private fun runBusy(block: suspend () -> Unit) {
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            runCatching { block() }.onFailure { _events.emit(SettingsEvent.BackupError(it.message)) }
            _state.update { it.copy(busy = false) }
        }
    }

    /** Sabit bir NEC kodu gönderir; telefon kamerasıyla verici ucunda ışık görülmeli. */
    fun sendTest() {
        if (_state.value.testing) return
        viewModelScope.launch {
            _state.update { it.copy(testing = true) }
            sendCommand(PhoneIrTransport.ID, TEST_COMMAND)
                .onSuccess { _events.emit(SettingsEvent.TestSent) }
                .onFailure { _events.emit(SettingsEvent.Error(it)) }
            _state.update { it.copy(testing = false) }
        }
    }

    companion object {
        val TEST_COMMAND = Command.IrProtocol(IrProtocolType.NEC, address = 0x00, command = 0x00)
    }
}
