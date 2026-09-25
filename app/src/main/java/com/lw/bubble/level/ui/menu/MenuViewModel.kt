package com.lw.bubble.level.ui.menu

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lw.bubble.level.AppContainer
import com.lw.bubble.level.data.Access
import com.lw.bubble.level.data.Entitlements
import com.lw.bubble.level.data.PremiumFeature
import com.lw.bubble.level.data.Settings
import com.lw.bubble.level.data.SettingsRepository
import com.lw.bubble.level.data.SlopeUnit
import com.lw.bubble.level.ui.theme.AppTheme
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MenuViewModel(
    private val settingsRepo: SettingsRepository,
    private val entitlements: Entitlements,
) : ViewModel() {

    val settings: StateFlow<Settings> =
        settingsRepo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, Settings())

    val access: StateFlow<Access> =
        entitlements.access.stateIn(viewModelScope, SharingStarted.Eagerly, Access())

    /** Gated: Keep the Screen On is a premium row on the paywall. */
    fun trySetKeepScreenOn(value: Boolean): Boolean {
        // Turning it OFF is always allowed.
        if (!value) {
            viewModelScope.launch { settingsRepo.setKeepScreenOn(false) }
            return true
        }
        if (!access.value.isUnlocked(PremiumFeature.KEEP_SCREEN_ON)) return false
        viewModelScope.launch { settingsRepo.setKeepScreenOn(true) }
        return true
    }

    fun setSlopeUnit(unit: SlopeUnit) = viewModelScope.launch {
        settingsRepo.setSlopeUnit(unit)
    }

    fun setLevelingSound(value: Boolean) = viewModelScope.launch {
        settingsRepo.setLevelingSound(value)
    }

    fun resetCalibration() = viewModelScope.launch {
        settingsRepo.resetCalibration()
    }

    /**
     * Grant a 24h unlock. In phase 3 this is only called after a rewarded ad
     * actually completes; for now it lets the gating flow be exercised on-device.
     */
    fun grantTimedUnlock(feature: PremiumFeature) = viewModelScope.launch {
        entitlements.grantTimedUnlock(feature)
    }

    /** Debug only — see Entitlements.clearAll(). */
    fun clearEntitlements() = viewModelScope.launch {
        entitlements.clearAll()
    }

    /** Only applies the theme if it is unlocked; otherwise the caller shows the paywall. */
    fun trySetTheme(theme: AppTheme): Boolean {
        val locked = theme == AppTheme.VIBRANT_YELLOW &&
            !access.value.isUnlocked(PremiumFeature.VIBRANT_YELLOW)
        if (locked) return false
        viewModelScope.launch { settingsRepo.setTheme(theme) }
        return true
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            MenuViewModel(container.settings, container.entitlements) as T
    }
}
