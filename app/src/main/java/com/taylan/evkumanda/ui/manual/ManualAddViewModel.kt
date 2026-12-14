package com.taylan.evkumanda.ui.manual

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.taylan.evkumanda.R
import com.taylan.evkumanda.di.IoDispatcher
import com.taylan.evkumanda.domain.model.Action
import com.taylan.evkumanda.domain.model.Command
import com.taylan.evkumanda.domain.model.Device
import com.taylan.evkumanda.domain.model.DeviceIcons
import com.taylan.evkumanda.domain.model.toCommand
import com.taylan.evkumanda.domain.repository.DeviceRepository
import com.taylan.evkumanda.domain.usecase.ScanForDeviceUseCase
import com.taylan.evkumanda.ir.ButtonNormalizer
import com.taylan.evkumanda.ir.IrProtocolType
import com.taylan.evkumanda.ir.parser.FlipperIrParser
import com.taylan.evkumanda.ir.parser.ProntoParser
import com.taylan.evkumanda.transport.phoneir.PhoneIrTransport
import com.taylan.evkumanda.ui.common.buttonLabel
import com.taylan.evkumanda.ui.navigation.ManualAddRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

enum class ManualMode { PROTOCOL, FLIPPER, PRONTO }

data class PendingButton(val id: Int, val label: String, val normalized: String, val command: Command, val selected: Boolean = true)

data class ManualAddState(
    val existingDeviceId: Long? = null,
    val existingDeviceName: String = "",
    val name: String = "",
    val room: String = "",
    val icon: String = DeviceIcons.OTHER,
    val existingRooms: List<String> = emptyList(),
    val mode: ManualMode = ManualMode.PROTOCOL,
    val protocol: IrProtocolType = IrProtocolType.NEC,
    val address: String = "",
    val command: String = "",
    val label: String = "",
    val flipperText: String = "",
    /** Flipper metninden çözülen, henüz listeye eklenmemiş sinyaller */
    val parsed: List<PendingButton> = emptyList(),
    val prontoText: String = "",
    val pending: List<PendingButton> = emptyList(),
    val saving: Boolean = false,
) {
    val isNewDevice get() = existingDeviceId == null
    val canSave get() = pending.isNotEmpty() && !saving && (!isNewDevice || name.isNotBlank())
}

sealed interface ManualEvent {
    data class Message(@StringRes val res: Int, val arg: String? = null) : ManualEvent
    data class Error(val error: Throwable) : ManualEvent
    data class Saved(val deviceId: Long, val newDevice: Boolean) : ManualEvent
}

/**
 * Elle ekleme: protokol+adres+komut, Flipper `.ir` metni/dosyası veya Pronto Hex.
 * Yeni bir cihaz oluşturur ya da [ManualAddRoute.deviceId] verilmişse mevcut cihaza tuş ekler.
 */
@HiltViewModel
class ManualAddViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val devices: DeviceRepository,
    private val scan: ScanForDeviceUseCase,
    @ApplicationContext private val context: Context,
    @IoDispatcher private val io: CoroutineDispatcher,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<ManualAddRoute>()
    private val transportId = PhoneIrTransport.ID
    private var nextId = 0

    private val _state = MutableStateFlow(ManualAddState(existingDeviceId = route.deviceId))
    val state: StateFlow<ManualAddState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<ManualEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<ManualEvent> = _events

    init {
        viewModelScope.launch {
            val all = devices.getDevices()
            val rooms = all.mapNotNull { it.device.room }.distinct()
            val existing = route.deviceId?.let { id -> all.firstOrNull { it.device.id == id }?.device }
            _state.update { it.copy(existingRooms = rooms, existingDeviceName = existing?.name.orEmpty()) }
        }
    }

    fun setName(v: String) = _state.update { it.copy(name = v) }
    fun setRoom(v: String) = _state.update { it.copy(room = v) }
    fun setIcon(v: String) = _state.update { it.copy(icon = v) }
    fun setMode(v: ManualMode) = _state.update { it.copy(mode = v) }
    fun setProtocol(v: IrProtocolType) = _state.update { it.copy(protocol = v) }
    fun setAddress(v: String) = _state.update { it.copy(address = v.filter(::isHexChar).take(8)) }
    fun setCommand(v: String) = _state.update { it.copy(command = v.filter(::isHexChar).take(8)) }
    fun setLabel(v: String) = _state.update { it.copy(label = v) }
    fun setFlipperText(v: String) = _state.update { it.copy(flipperText = v) }
    fun setProntoText(v: String) = _state.update { it.copy(prontoText = v) }

    // --- Protokol ---

    private fun protocolCommand(): Command? {
        val s = _state.value
        val address = s.address.toLongOrNull(16)
        val command = s.command.toLongOrNull(16)
        if (address == null || command == null) {
            message(R.string.manual_error_hex)
            return null
        }
        return Command.IrProtocol(s.protocol, address, command)
    }

    fun tryProtocol() = protocolCommand()?.let(::send)

    fun addProtocol() {
        val cmd = protocolCommand() ?: return
        if (addPending(_state.value.label, cmd)) _state.update { it.copy(label = "", command = "") }
    }

    // --- Pronto ---

    private fun prontoCommand(): Command? = runCatching {
        ProntoParser.parse(_state.value.prontoText).let { Command.IrRaw(it.frequencyHz, it.pattern) }
    }.getOrElse {
        message(R.string.manual_error_pronto, it.message)
        null
    }

    fun tryPronto() = prontoCommand()?.let(::send)

    fun addPronto() {
        val cmd = prontoCommand() ?: return
        if (addPending(_state.value.label, cmd)) _state.update { it.copy(label = "", prontoText = "") }
    }

    // --- Flipper .ir ---

    fun parseFlipper() {
        val result = FlipperIrParser.parse(_state.value.flipperText)
        val items = result.signals.map { sig ->
            val normalized = ButtonNormalizer.normalize(sig.name)
            PendingButton(nextId++, buttonLabel(context, normalized, sig.name), normalized, sig.toCommand())
        }
        _state.update { it.copy(parsed = items) }
        when {
            items.isEmpty() -> message(R.string.manual_parse_none)
            result.skipped.isNotEmpty() -> message(R.string.manual_parse_skipped, result.skipped.size.toString())
        }
    }

    fun importFile(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                withContext(io) {
                    val text = context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
                        ?: error("okunamadı")
                    val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                        ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
                    text to name
                }
            }.onSuccess { (text, fileName) ->
                _state.update {
                    it.copy(
                        mode = ManualMode.FLIPPER,
                        flipperText = text,
                        name = if (it.isNewDevice && it.name.isBlank() && fileName != null) {
                            fileName.substringBeforeLast('.').replace('_', ' ')
                        } else it.name,
                    )
                }
                parseFlipper()
            }.onFailure { message(R.string.manual_error_file) }
        }
    }

    fun toggleParsed(id: Int) = _state.update { s ->
        s.copy(parsed = s.parsed.map { if (it.id == id) it.copy(selected = !it.selected) else it })
    }

    fun addParsed() = _state.update { s ->
        val chosen = s.parsed.filter { it.selected }
        s.copy(pending = s.pending + chosen, parsed = s.parsed.filterNot { it.selected })
    }

    // --- Liste ---

    fun tryButton(b: PendingButton) = send(b.command)

    fun removePending(id: Int) = _state.update { s -> s.copy(pending = s.pending.filterNot { it.id == id }) }

    private fun addPending(label: String, command: Command): Boolean {
        if (label.isBlank()) {
            message(R.string.manual_error_label)
            return false
        }
        val normalized = ButtonNormalizer.normalize(label)
        _state.update { it.copy(pending = it.pending + PendingButton(nextId++, label.trim(), normalized, command)) }
        return true
    }

    private fun send(command: Command) {
        viewModelScope.launch { scan.send(transportId, command).onFailure { _events.emit(ManualEvent.Error(it)) } }
    }

    private fun message(@StringRes res: Int, arg: String? = null) {
        _events.tryEmit(ManualEvent.Message(res, arg))
    }

    fun save() {
        val s = _state.value
        if (!s.canSave) {
            if (s.isNewDevice && s.name.isBlank()) message(R.string.manual_error_name)
            return
        }
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            runCatching {
                val existingId = s.existingDeviceId
                if (existingId != null) {
                    s.pending.forEach { b ->
                        devices.addAction(
                            Action(
                                deviceId = existingId,
                                label = b.label,
                                icon = b.normalized.lowercase(),
                                command = b.command,
                                repeatWhileHeld = b.normalized in ScanForDeviceUseCase.REPEATABLE,
                            ),
                        )
                    }
                    existingId
                } else {
                    scan.saveDevice(
                        Device(name = s.name.trim(), room = s.room.trim().ifEmpty { null }, icon = s.icon, transportId = transportId,
                        requiresConfirmation = DeviceIcons.requiresConfirmationByDefault(s.icon)),
                        s.pending.map { ScanForDeviceUseCase.SavedButton(it.normalized, it.label, it.command) },
                    )
                }
            }.onSuccess { id ->
                _events.emit(ManualEvent.Saved(id, s.isNewDevice))
            }.onFailure {
                _state.update { st -> st.copy(saving = false) }
                _events.emit(ManualEvent.Error(it))
            }
        }
    }

    private fun isHexChar(c: Char) = c.isDigit() || c.lowercaseChar() in 'a'..'f'
}
