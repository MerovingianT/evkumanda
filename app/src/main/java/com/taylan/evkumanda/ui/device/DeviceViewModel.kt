package com.taylan.evkumanda.ui.device

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.taylan.evkumanda.domain.model.Action
import com.taylan.evkumanda.domain.model.Device
import com.taylan.evkumanda.domain.model.DeviceWithActions
import com.taylan.evkumanda.domain.repository.DeviceRepository
import com.taylan.evkumanda.domain.usecase.SendActionUseCase
import com.taylan.evkumanda.ui.navigation.DeviceRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface DeviceUi {
    data object Loading : DeviceUi
    data object Deleted : DeviceUi
    data class Ready(val data: DeviceWithActions) : DeviceUi
}

sealed interface DeviceEvent {
    data class Error(val error: Throwable) : DeviceEvent
    data object HoldHint : DeviceEvent
    data object PinLimit : DeviceEvent
}

@HiltViewModel
class DeviceViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val devices: DeviceRepository,
    private val sendAction: SendActionUseCase,
) : ViewModel() {

    val deviceId: Long = savedStateHandle.toRoute<DeviceRoute>().deviceId

    val state: StateFlow<DeviceUi> = devices.observeDevice(deviceId)
        .map { it?.let { d -> DeviceUi.Ready(d) } ?: DeviceUi.Deleted }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DeviceUi.Loading)

    private val _editing = MutableStateFlow(false)
    val editing: StateFlow<Boolean> = _editing.asStateFlow()

    private val _events = MutableSharedFlow<DeviceEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<DeviceEvent> = _events

    private val current: DeviceWithActions? get() = (state.value as? DeviceUi.Ready)?.data

    fun send(action: Action) {
        val device = current?.device ?: return
        viewModelScope.launch {
            sendAction(device, action).onFailure { _events.emit(DeviceEvent.Error(it)) }
        }
    }

    fun holdHint() {
        _events.tryEmit(DeviceEvent.HoldHint)
    }

    fun setEditing(editing: Boolean) {
        _editing.value = editing
    }

    fun reorder(orderedIds: List<Long>) = launch { devices.reorderActions(deviceId, orderedIds) }

    fun rename(action: Action, label: String) = launch { devices.updateAction(action.copy(label = label)) }

    fun togglePinned(action: Action) {
        val pinnedCount = current?.actions?.count { it.pinned } ?: 0
        if (!action.pinned && pinnedCount >= MAX_PINNED) {
            _events.tryEmit(DeviceEvent.PinLimit)
            return
        }
        launch { devices.updateAction(action.copy(pinned = !action.pinned)) }
    }

    fun toggleRepeat(action: Action) = launch { devices.updateAction(action.copy(repeatWhileHeld = !action.repeatWhileHeld)) }

    fun deleteAction(action: Action) = launch { devices.deleteAction(action.id) }

    fun updateDevice(device: Device) = launch { devices.updateDevice(device) }

    fun deleteDevice() = launch { devices.deleteDevice(deviceId) }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { block() }.onFailure { _events.emit(DeviceEvent.Error(it)) }
        }
    }

    companion object {
        const val MAX_PINNED = 3
    }
}
