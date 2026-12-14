package com.taylan.evkumanda.ui.device

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.taylan.evkumanda.domain.model.Action
import com.taylan.evkumanda.domain.model.signalKey
import com.taylan.evkumanda.domain.repository.CodeButton
import com.taylan.evkumanda.domain.repository.DeviceRepository
import com.taylan.evkumanda.domain.usecase.ScanForDeviceUseCase
import com.taylan.evkumanda.ui.common.buttonLabel
import com.taylan.evkumanda.ui.navigation.ScanActionRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CandidateButton(
    val key: String,
    val normalized: String,
    val label: String,
    val option: CodeButton,
    val added: Boolean = false,
)

data class ScanActionState(
    val loading: Boolean = true,
    val deviceName: String = "",
    val candidates: List<CandidateButton> = emptyList(),
)

/**
 * Mevcut bir cihaza tarama ile tuş ekleme: cihazın kayıtlı kodlarının geçtiği kumanda ailelerindeki,
 * henüz eklenmemiş tuşları listeler. Kullanıcı "Dene" ile gönderip çalışanları ekler.
 */
@HiltViewModel
class ScanActionViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val devices: DeviceRepository,
    private val scan: ScanForDeviceUseCase,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val deviceId = savedStateHandle.toRoute<ScanActionRoute>().deviceId
    private var transportId = ""

    private val _state = MutableStateFlow(ScanActionState())
    val state: StateFlow<ScanActionState> = _state.asStateFlow()

    private val _errors = MutableSharedFlow<Throwable>(extraBufferCapacity = 4)
    val errors: SharedFlow<Throwable> = _errors

    init {
        viewModelScope.launch {
            val device = devices.getDevices().firstOrNull { it.device.id == deviceId }
            if (device == null) {
                _state.update { it.copy(loading = false) }
                return@launch
            }
            transportId = device.device.transportId
            val existing = device.actions.mapNotNull { it.command.signalKey() }.toSet()
            val seen = HashSet<String>()
            val list = mutableListOf<CandidateButton>()
            for (key in existing) {
                for (group in scan.buttonsFor(key)) {
                    for (option in group.options) {
                        if (option.signalKey in existing) continue
                        if (!seen.add(group.normalizedButton + "|" + option.signalKey)) continue
                        list += CandidateButton(
                            key = group.normalizedButton + "|" + option.signalKey,
                            normalized = group.normalizedButton,
                            label = buttonLabel(context, group.normalizedButton, option.name),
                            option = option,
                        )
                    }
                }
            }
            _state.update { ScanActionState(loading = false, deviceName = device.device.name, candidates = list) }
        }
    }

    fun tryButton(c: CandidateButton) {
        viewModelScope.launch { scan.send(transportId, c.option.command).onFailure { _errors.emit(it) } }
    }

    fun add(c: CandidateButton) {
        viewModelScope.launch {
            devices.addAction(
                Action(
                    deviceId = deviceId,
                    label = c.label,
                    icon = c.normalized.lowercase(),
                    command = c.option.command,
                    repeatWhileHeld = c.normalized in ScanForDeviceUseCase.REPEATABLE,
                ),
            )
            _state.update { s -> s.copy(candidates = s.candidates.map { if (it.key == c.key) it.copy(added = true) else it }) }
        }
    }
}
