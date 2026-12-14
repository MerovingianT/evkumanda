package com.taylan.evkumanda.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.taylan.evkumanda.domain.model.Command
import com.taylan.evkumanda.domain.transport.TransportRegistry
import com.taylan.evkumanda.domain.usecase.SendCommandUseCase
import com.taylan.evkumanda.ir.IrProtocolType
import com.taylan.evkumanda.transport.phoneir.PhoneIrTransport
import dagger.hilt.android.lifecycle.HiltViewModel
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
)

sealed interface SettingsEvent {
    data object TestSent : SettingsEvent
    data class Error(val error: Throwable) : SettingsEvent
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val registry: TransportRegistry,
    private val phoneIr: PhoneIrTransport,
    private val sendCommand: SendCommandUseCase,
) : ViewModel() {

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
