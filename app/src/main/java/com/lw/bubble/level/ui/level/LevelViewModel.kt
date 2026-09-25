package com.lw.bubble.level.ui.level

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lw.bubble.level.AppContainer
import com.lw.bubble.level.core.LevelEngine
import com.lw.bubble.level.core.LevelReading
import com.lw.bubble.level.data.Settings
import com.lw.bubble.level.data.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LevelViewModel(
    private val engine: LevelEngine,
    private val settingsRepo: SettingsRepository,
) : ViewModel() {

    // Live calibration offset, kept in memory and mirrored from persisted settings.
    private val offset = MutableStateFlow(0f to 0f)

    val settings: StateFlow<Settings> =
        settingsRepo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, Settings())

    // The engine reads offset.value live each frame, so calibration changes take
    // effect without re-subscribing the sensor.
    val reading: StateFlow<LevelReading> =
        engine.readings { offset.value }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(2000), LevelReading())

    init {
        viewModelScope.launch {
            settingsRepo.settings.collect { offset.value = it.calibPitch to it.calibRoll }
        }
    }

    fun calibrate() {
        val current = reading.value
        val newOffset = engine.captureRawOffset(current, offset.value)
        offset.value = newOffset
        viewModelScope.launch {
            settingsRepo.setCalibration(newOffset.first, newOffset.second)
        }
    }

    val isSensorAvailable: Boolean get() = engine.isAvailable

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            LevelViewModel(container.levelEngine, container.settings) as T
    }
}
