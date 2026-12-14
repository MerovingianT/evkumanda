package com.taylan.evkumanda.ui.scenes

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.taylan.evkumanda.domain.model.DeviceWithActions
import com.taylan.evkumanda.domain.model.Scene
import com.taylan.evkumanda.domain.model.SceneStep
import com.taylan.evkumanda.domain.repository.DeviceRepository
import com.taylan.evkumanda.domain.repository.SceneRepository
import com.taylan.evkumanda.domain.usecase.RunSceneUseCase
import com.taylan.evkumanda.ui.navigation.SceneEditRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EditStep(val key: Int, val actionId: Long, val delayAfterMs: Int)

data class SceneEditState(
    val loading: Boolean = true,
    val sceneId: Long? = null,
    val name: String = "",
    val steps: List<EditStep> = emptyList(),
    val devices: List<DeviceWithActions> = emptyList(),
    val saving: Boolean = false,
    val running: Boolean = false,
) {
    val canSave get() = name.isNotBlank() && steps.isNotEmpty() && !saving

    fun describe(actionId: Long): Pair<String, String>? {
        for (d in devices) d.actions.firstOrNull { it.id == actionId }?.let { return d.device.name to it.label }
        return null
    }

    fun toScene() = Scene(id = sceneId ?: 0, name = name.trim(), steps = steps.map { SceneStep(it.actionId, it.delayAfterMs) })
}

sealed interface SceneEditEvent {
    data object Saved : SceneEditEvent
    data object Deleted : SceneEditEvent
    data object NeedName : SceneEditEvent
    data object TestDone : SceneEditEvent
    data class Error(val error: Throwable) : SceneEditEvent
}

@HiltViewModel
class SceneEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val scenes: SceneRepository,
    private val devices: DeviceRepository,
    private val runScene: RunSceneUseCase,
) : ViewModel() {

    private val sceneId = savedStateHandle.toRoute<SceneEditRoute>().sceneId
    private var nextKey = 0

    private val _state = MutableStateFlow(SceneEditState(sceneId = sceneId))
    val state: StateFlow<SceneEditState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<SceneEditEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<SceneEditEvent> = _events

    init {
        viewModelScope.launch {
            val all = devices.getDevices()
            val scene = sceneId?.let { scenes.getScene(it) }
            _state.update {
                it.copy(
                    loading = false,
                    devices = all,
                    name = scene?.name.orEmpty(),
                    steps = scene?.steps.orEmpty().map { s -> EditStep(nextKey++, s.actionId, s.delayAfterMs) },
                )
            }
        }
    }

    fun setName(name: String) = _state.update { it.copy(name = name) }

    fun addStep(actionId: Long) = _state.update {
        it.copy(steps = it.steps + EditStep(nextKey++, actionId, DEFAULT_DELAY_MS))
    }

    fun removeStep(key: Int) = _state.update { s -> s.copy(steps = s.steps.filterNot { it.key == key }) }

    fun move(key: Int, by: Int) = _state.update { s ->
        val i = s.steps.indexOfFirst { it.key == key }
        val j = i + by
        if (i < 0 || j !in s.steps.indices) return@update s
        val list = s.steps.toMutableList()
        list[i] = list[j].also { list[j] = list[i] }
        s.copy(steps = list)
    }

    fun setDelay(key: Int, ms: Int) = _state.update { s ->
        s.copy(steps = s.steps.map { if (it.key == key) it.copy(delayAfterMs = ms) else it })
    }

    /** Kaydetmeden dener. Onay gerektiren cihaz varsa [needsConfirmation] çağrılır. */
    fun onTest(needsConfirmation: (List<String>) -> Unit) {
        val scene = _state.value.toScene()
        if (scene.steps.isEmpty()) return
        viewModelScope.launch {
            val list = runScene.confirmationDevices(scene)
            if (list.isEmpty()) test() else needsConfirmation(list.map { it.name })
        }
    }

    fun test() {
        val scene = _state.value.toScene()
        _state.update { it.copy(running = true) }
        viewModelScope.launch {
            runScene(scene)
                .onSuccess { _events.emit(SceneEditEvent.TestDone) }
                .onFailure { _events.emit(SceneEditEvent.Error(it)) }
            _state.update { it.copy(running = false) }
        }
    }

    fun save() {
        val s = _state.value
        if (s.name.isBlank()) {
            _events.tryEmit(SceneEditEvent.NeedName)
            return
        }
        if (!s.canSave) return
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            runCatching { scenes.saveScene(s.toScene()) }
                .onSuccess { _events.emit(SceneEditEvent.Saved) }
                .onFailure {
                    _state.update { st -> st.copy(saving = false) }
                    _events.emit(SceneEditEvent.Error(it))
                }
        }
    }

    fun delete() {
        val id = sceneId ?: return
        viewModelScope.launch {
            scenes.deleteScene(id)
            _events.emit(SceneEditEvent.Deleted)
        }
    }

    companion object {
        const val DEFAULT_DELAY_MS = 500
        val DELAY_OPTIONS = listOf(0, 300, 500, 1000, 2000, 3000, 5000, 10_000, 30_000)
    }
}
