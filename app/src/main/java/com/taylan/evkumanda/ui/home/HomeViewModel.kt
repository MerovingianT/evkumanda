package com.taylan.evkumanda.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.taylan.evkumanda.domain.model.Action
import com.taylan.evkumanda.domain.model.Device
import com.taylan.evkumanda.domain.model.DeviceWithActions
import com.taylan.evkumanda.domain.model.Scene
import com.taylan.evkumanda.domain.repository.DeviceRepository
import com.taylan.evkumanda.domain.repository.SceneRepository
import com.taylan.evkumanda.domain.usecase.RunSceneUseCase
import com.taylan.evkumanda.domain.usecase.SendActionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RoomGroup(val room: String?, val devices: List<DeviceCard>)

data class DeviceCard(val device: Device, val quickActions: List<Action>)

data class HomeState(
    val loading: Boolean = true,
    val rooms: List<RoomGroup> = emptyList(),
    val scenes: List<Scene> = emptyList(),
)

sealed interface HomeEvent {
    data class Error(val error: Throwable) : HomeEvent
    data class SceneDone(val name: String) : HomeEvent
    data object HoldHint : HomeEvent
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    devices: DeviceRepository,
    scenes: SceneRepository,
    private val sendAction: SendActionUseCase,
    private val runSceneUseCase: RunSceneUseCase,
) : ViewModel() {

    val state: StateFlow<HomeState> = combine(devices.observeDevices(), scenes.observeScenes()) { list, sceneList ->
        HomeState(loading = false, rooms = group(list), scenes = sceneList)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState())

    private val _events = MutableSharedFlow<HomeEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<HomeEvent> = _events

    fun send(device: Device, action: Action) {
        viewModelScope.launch {
            sendAction(device, action).onFailure { _events.emit(HomeEvent.Error(it)) }
        }
    }

    /** Onay gerektiren cihaz varsa [needsConfirmation] çağrılır; yoksa senaryo hemen başlar. */
    fun onSceneClick(scene: Scene, needsConfirmation: (List<String>) -> Unit) {
        viewModelScope.launch {
            val devices = runSceneUseCase.confirmationDevices(scene)
            if (devices.isEmpty()) runScene(scene) else needsConfirmation(devices.map { it.name })
        }
    }

    fun holdHint() {
        _events.tryEmit(HomeEvent.HoldHint)
    }

    fun runScene(scene: Scene) {
        viewModelScope.launch {
            runSceneUseCase(scene)
                .onSuccess { _events.emit(HomeEvent.SceneDone(scene.name)) }
                .onFailure { _events.emit(HomeEvent.Error(it)) }
        }
    }

    companion object {
        /** Odalara göre gruplar; odasız cihazlar en sonda. Kartta sabitlenmiş en fazla 3 eylem (yoksa ilk eylem). */
        fun group(list: List<DeviceWithActions>): List<RoomGroup> =
            list.groupBy { it.device.room?.takeIf { r -> r.isNotBlank() } }
                .toList()
                .sortedWith(compareBy<Pair<String?, List<DeviceWithActions>>> { it.first == null }.thenBy { it.first })
                .map { (room, items) ->
                    RoomGroup(room, items.map { d ->
                        val pinned = d.actions.filter { it.pinned }.take(3)
                        DeviceCard(d.device, pinned.ifEmpty { d.actions.take(1) })
                    })
                }
    }
}
