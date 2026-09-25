package com.lw.bubble.level.ui.ruler

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lw.bubble.level.AppContainer
import com.lw.bubble.level.data.Settings
import com.lw.bubble.level.data.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class RulerViewModel(
    private val settingsRepo: SettingsRepository,
) : ViewModel() {

    val settings: StateFlow<Settings> =
        settingsRepo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, Settings())

    fun setCalibration(factor: Float) = viewModelScope.launch {
        settingsRepo.setRulerCalibration(factor.coerceIn(0.5f, 2.0f))
    }

    fun setUnitInches(inches: Boolean) = viewModelScope.launch {
        settingsRepo.setRulerUnitInches(inches)
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            RulerViewModel(container.settings) as T
    }
}
