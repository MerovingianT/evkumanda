package com.taylan.evkumanda.ui.adddevice

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.taylan.evkumanda.R
import com.taylan.evkumanda.domain.model.Device
import com.taylan.evkumanda.domain.model.DeviceIcons
import com.taylan.evkumanda.domain.repository.DeviceGroup
import com.taylan.evkumanda.domain.repository.DeviceRepository
import com.taylan.evkumanda.domain.repository.ScanCandidate
import com.taylan.evkumanda.domain.repository.ScanSpeed
import com.taylan.evkumanda.domain.repository.SettingsRepository
import com.taylan.evkumanda.domain.usecase.ButtonOptions
import com.taylan.evkumanda.domain.usecase.ScanForDeviceUseCase
import com.taylan.evkumanda.transport.phoneir.PhoneIrTransport
import com.taylan.evkumanda.ui.common.buttonLabel
import com.taylan.evkumanda.ui.common.groupIcon
import com.taylan.evkumanda.ui.common.groupLabel
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class Stage { TRANSPORT, TYPE, INSTRUCTIONS, SCANNING, NARROWING, NOT_FOUND, BUTTONS, SAVE }

enum class ButtonStatus { UNTESTED, WORKS, FAILS }

data class ButtonUi(
    val normalized: String,
    val label: String,
    val optionIndex: Int,
    val optionCount: Int,
    val status: ButtonStatus,
)

data class AddDeviceUiState(
    val stage: Stage = Stage.TRANSPORT,
    val irAvailable: Boolean? = null,
    val group: DeviceGroup = DeviceGroup.UNKNOWN,
    val speed: ScanSpeed = ScanSpeed.NORMAL,
    val total: Int = 0,
    /** Sonraki gönderilecek kodun indeksi */
    val position: Int = 0,
    val lastSent: Int = -1,
    val scanning: Boolean = false,
    val narrowing: List<ScanCandidate> = emptyList(),
    val narrowIndex: Int = 0,
    val matchedKey: String? = null,
    val buttons: List<ButtonUi> = emptyList(),
    val loadingButtons: Boolean = false,
    val name: String = "",
    val room: String = "",
    val icon: String = "",
    val existingRooms: List<String> = emptyList(),
    val saving: Boolean = false,
)

sealed interface AddDeviceEvent {
    data class Error(val error: Throwable) : AddDeviceEvent
    data class Saved(val deviceId: Long) : AddDeviceEvent
}

@HiltViewModel
class AddDeviceViewModel @Inject constructor(
    private val saved: SavedStateHandle,
    private val scan: ScanForDeviceUseCase,
    private val phoneIr: PhoneIrTransport,
    private val settings: SettingsRepository,
    private val devices: DeviceRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val transportId = PhoneIrTransport.ID
    private var candidates: List<ScanCandidate> = emptyList()
    private var buttonOptions: List<ButtonOptions> = emptyList()
    private var scanJob: Job? = null

    private val _state = MutableStateFlow(restore())
    val state: StateFlow<AddDeviceUiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<AddDeviceEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<AddDeviceEvent> = _events

    init {
        viewModelScope.launch {
            val ir = phoneIr.isAvailable()
            val speed = settings.current().scanSpeed
            val rooms = devices.getDevices().mapNotNull { it.device.room }.distinct().sorted()
            _state.update { it.copy(irAvailable = ir, speed = if (saved.contains(KEY_SPEED)) it.speed else speed, existingRooms = rooms) }
            // Süreç yeniden başlatıldıysa kalınan aşamanın verisini yeniden yükle
            val s = _state.value
            if (s.stage >= Stage.INSTRUCTIONS) loadCandidates(s.group)
            if (s.stage == Stage.SCANNING) _state.update { it.copy(scanning = false) }
            if (s.stage == Stage.NARROWING) {
                _state.update { it.copy(narrowing = scan.narrowingCandidates(candidates, it.lastSent, it.speed.intervalMs)) }
            }
            if (s.stage >= Stage.BUTTONS) s.matchedKey?.let { loadButtons(it) }
        }
    }

    // --- Aşama geçişleri ---

    fun choosePhoneIr() = setStage(Stage.TYPE)

    fun chooseGroup(group: DeviceGroup) {
        _state.update {
            it.copy(
                group = group,
                position = 0,
                lastSent = -1,
                name = context.getString(groupLabel(group)).takeIf { group != DeviceGroup.UNKNOWN }.orEmpty(),
                icon = groupIcon(group),
            )
        }
        persist()
        viewModelScope.launch { loadCandidates(group) }
        setStage(Stage.INSTRUCTIONS)
    }

    fun setSpeed(speed: ScanSpeed) {
        _state.update { it.copy(speed = speed) }
        persist()
        // Tarama sürüyorsa yeni hızla devam et
        if (_state.value.scanning) {
            stopScanJob()
            startScan()
        }
    }

    fun startScan() {
        if (scanJob?.isActive == true) return
        val s = _state.value
        if (candidates.isEmpty()) return
        if (s.position >= candidates.size) {
            setStage(Stage.NOT_FOUND)
            return
        }
        _state.update { it.copy(stage = Stage.SCANNING, scanning = true) }
        persist()
        scanJob = viewModelScope.launch {
            scan.scan(transportId, candidates, s.position, s.speed.intervalMs)
                .catch { e ->
                    _state.update { it.copy(scanning = false) }
                    _events.emit(AddDeviceEvent.Error(e))
                }
                .onCompletion { cause ->
                    // Liste bittiyse (DUR'a basılmadan) bulunamadı
                    if (cause == null && _state.value.scanning && _state.value.position >= candidates.size) {
                        _state.update { it.copy(scanning = false, stage = Stage.NOT_FOUND) }
                        persist()
                    }
                }
                .collect { index ->
                    _state.update { it.copy(position = index + 1, lastSent = index) }
                    persist()
                }
        }
    }

    /** Arka plana geçince ya da kullanıcı "Duraklat" derse. Aday seçimi yapılmaz. */
    fun pauseScan() {
        stopScanJob()
        _state.update { it.copy(scanning = false) }
    }

    /** DUR: son gönderilen kodlar aday olur. */
    fun stopScan() {
        stopScanJob()
        val s = _state.value
        val picked = scan.narrowingCandidates(candidates, s.lastSent, s.speed.intervalMs)
        if (picked.isEmpty()) {
            _state.update { it.copy(scanning = false) }
            return
        }
        _state.update { it.copy(scanning = false, stage = Stage.NARROWING, narrowing = picked, narrowIndex = 0) }
        persist()
        sendNarrowingCandidate()
    }

    fun sendNarrowingCandidate() {
        val s = _state.value
        val c = s.narrowing.getOrNull(s.narrowIndex) ?: return
        viewModelScope.launch {
            scan.send(transportId, c.command).onFailure { _events.emit(AddDeviceEvent.Error(it)) }
        }
    }

    fun narrowingAnswer(isThis: Boolean) {
        val s = _state.value
        val current = s.narrowing.getOrNull(s.narrowIndex) ?: return
        if (isThis) {
            _state.update { it.copy(matchedKey = current.signalKey, stage = Stage.BUTTONS) }
            persist()
            viewModelScope.launch { loadButtons(current.signalKey) }
            return
        }
        if (s.narrowIndex + 1 < s.narrowing.size) {
            _state.update { it.copy(narrowIndex = it.narrowIndex + 1) }
            persist()
            sendNarrowingCandidate()
        } else {
            // Adayların hiçbiri değil: taramaya kalınan yerden devam
            _state.update { it.copy(stage = if (it.position >= candidates.size) Stage.NOT_FOUND else Stage.SCANNING) }
            persist()
        }
    }

    fun restartScan() {
        _state.update { it.copy(position = 0, lastSent = -1, stage = Stage.INSTRUCTIONS) }
        persist()
    }

    fun backTo(stage: Stage) {
        stopScanJob()
        _state.update { it.copy(stage = stage, scanning = false) }
        persist()
    }

    // --- Tuşlar ---

    fun tryButton(index: Int) {
        val b = _state.value.buttons.getOrNull(index) ?: return
        val option = buttonOptions.getOrNull(index)?.options?.getOrNull(b.optionIndex) ?: return
        viewModelScope.launch {
            scan.send(transportId, option.command).onFailure { _events.emit(AddDeviceEvent.Error(it)) }
        }
    }

    fun markButton(index: Int, works: Boolean) {
        _state.update { s ->
            s.copy(
                buttons = s.buttons.mapIndexed { i, b ->
                    when {
                        i != index -> b
                        works -> b.copy(status = ButtonStatus.WORKS)
                        b.optionIndex + 1 < b.optionCount -> b.copy(optionIndex = b.optionIndex + 1, status = ButtonStatus.UNTESTED)
                        else -> b.copy(status = ButtonStatus.FAILS)
                    }
                },
            )
        }
    }

    /** "Çalışmadı" dendiyse sıradaki seçeneği hemen dener. */
    fun markFailedAndTryNext(index: Int) {
        val before = _state.value.buttons.getOrNull(index) ?: return
        markButton(index, works = false)
        if (before.optionIndex + 1 < before.optionCount) tryButton(index)
    }

    fun toSave() = setStage(Stage.SAVE)

    fun setName(name: String) = _state.update { it.copy(name = name) }.also { persist() }
    fun setRoom(room: String) = _state.update { it.copy(room = room) }.also { persist() }
    fun setIcon(icon: String) = _state.update { it.copy(icon = icon) }.also { persist() }

    fun save() {
        val s = _state.value
        if (s.saving || s.name.isBlank()) return
        val chosen = s.buttons.withIndex().filter { it.value.status == ButtonStatus.WORKS }.mapNotNull { (i, b) ->
            buttonOptions.getOrNull(i)?.options?.getOrNull(b.optionIndex)?.let {
                ScanForDeviceUseCase.SavedButton(b.normalized, b.label, it.command)
            }
        }
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            runCatching {
                scan.saveDevice(
                    Device(name = s.name.trim(), room = s.room.trim().ifEmpty { null }, icon = s.icon, transportId = transportId,
                        requiresConfirmation = DeviceIcons.requiresConfirmationByDefault(s.icon)),
                    chosen,
                )
            }.onSuccess { id ->
                saved.keys().toList().forEach { saved.remove<Any>(it) }
                _events.emit(AddDeviceEvent.Saved(id))
            }.onFailure {
                _state.update { st -> st.copy(saving = false) }
                _events.emit(AddDeviceEvent.Error(it))
            }
        }
    }

    // --- Yardımcılar ---

    private suspend fun loadCandidates(group: DeviceGroup) {
        candidates = scan.candidates(group)
        _state.update { it.copy(total = candidates.size) }
    }

    private suspend fun loadButtons(signalKey: String) {
        _state.update { it.copy(loadingButtons = true) }
        buttonOptions = scan.buttonsFor(signalKey)
        val previous = _state.value.buttons.associateBy { it.normalized }
        val ui = buttonOptions.map { o ->
            previous[o.normalizedButton] ?: ButtonUi(
                normalized = o.normalizedButton,
                label = buttonLabel(context, o.normalizedButton, o.originalName),
                optionIndex = 0,
                optionCount = o.options.size,
                // Eşleşen güç kodu zaten çalıştı
                status = if (o.options.first().signalKey == signalKey) ButtonStatus.WORKS else ButtonStatus.UNTESTED,
            )
        }
        _state.update { it.copy(buttons = ui, loadingButtons = false) }
    }

    private fun stopScanJob() {
        scanJob?.cancel()
        scanJob = null
    }

    private fun setStage(stage: Stage) {
        _state.update { it.copy(stage = stage) }
        persist()
    }

    private fun persist() {
        val s = _state.value
        saved[KEY_STAGE] = s.stage.name
        saved[KEY_GROUP] = s.group.name
        saved[KEY_SPEED] = s.speed.name
        saved[KEY_POSITION] = s.position
        saved[KEY_LAST_SENT] = s.lastSent
        saved[KEY_NARROW_INDEX] = s.narrowIndex
        saved[KEY_MATCHED] = s.matchedKey
        saved[KEY_NAME] = s.name
        saved[KEY_ROOM] = s.room
        saved[KEY_ICON] = s.icon
    }

    private fun restore(): AddDeviceUiState {
        val stage = saved.get<String>(KEY_STAGE)?.let { runCatching { Stage.valueOf(it) }.getOrNull() } ?: return AddDeviceUiState()
        return AddDeviceUiState(
            stage = stage,
            group = saved.get<String>(KEY_GROUP)?.let { DeviceGroup.valueOf(it) } ?: DeviceGroup.UNKNOWN,
            speed = saved.get<String>(KEY_SPEED)?.let { ScanSpeed.valueOf(it) } ?: ScanSpeed.NORMAL,
            position = saved[KEY_POSITION] ?: 0,
            lastSent = saved[KEY_LAST_SENT] ?: -1,
            narrowIndex = saved[KEY_NARROW_INDEX] ?: 0,
            matchedKey = saved[KEY_MATCHED],
            name = saved[KEY_NAME] ?: "",
            room = saved[KEY_ROOM] ?: "",
            icon = saved[KEY_ICON] ?: "",
        )
    }

    private companion object {
        const val KEY_STAGE = "stage"
        const val KEY_GROUP = "group"
        const val KEY_SPEED = "speed"
        const val KEY_POSITION = "position"
        const val KEY_LAST_SENT = "last_sent"
        const val KEY_NARROW_INDEX = "narrow_index"
        const val KEY_MATCHED = "matched"
        const val KEY_NAME = "name"
        const val KEY_ROOM = "room"
        const val KEY_ICON = "icon"
    }
}
