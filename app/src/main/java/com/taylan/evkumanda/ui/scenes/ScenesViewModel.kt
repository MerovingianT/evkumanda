package com.taylan.evkumanda.ui.scenes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.taylan.evkumanda.domain.model.Scene
import com.taylan.evkumanda.domain.repository.SceneRepository
import com.taylan.evkumanda.domain.usecase.RunSceneUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ScenesEvent {
    data class Error(val error: Throwable) : ScenesEvent
    data class Done(val name: String) : ScenesEvent
}

@HiltViewModel
class ScenesViewModel @Inject constructor(
    scenes: SceneRepository,
    private val runScene: RunSceneUseCase,
) : ViewModel() {

    /** null = yükleniyor */
    val scenes: StateFlow<List<Scene>?> = scenes.observeScenes()
        .map<List<Scene>, List<Scene>?> { it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _events = MutableSharedFlow<ScenesEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<ScenesEvent> = _events

    fun onRun(scene: Scene, needsConfirmation: (List<String>) -> Unit) {
        viewModelScope.launch {
            val devices = runScene.confirmationDevices(scene)
            if (devices.isEmpty()) run(scene) else needsConfirmation(devices.map { it.name })
        }
    }

    fun run(scene: Scene) {
        viewModelScope.launch {
            runScene(scene)
                .onSuccess { _events.emit(ScenesEvent.Done(scene.name)) }
                .onFailure { _events.emit(ScenesEvent.Error(it)) }
        }
    }
}
