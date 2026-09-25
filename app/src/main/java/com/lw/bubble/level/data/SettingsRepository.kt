package com.lw.bubble.level.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.lw.bubble.level.ui.theme.AppTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** Immutable snapshot of user settings consumed by the UI. */
data class Settings(
    val theme: AppTheme = AppTheme.DEEP_BLUE,
    val keepScreenOn: Boolean = false,
    val slopeUnit: SlopeUnit = SlopeUnit.DEGREES,
    val levelingSound: Boolean = false,
    val calibPitch: Float = 0f,
    val calibRoll: Float = 0f,
    val rulerCalibration: Float = 1f,
    val rulerUnitInches: Boolean = false,
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val SLOPE_UNIT = stringPreferencesKey("slope_unit")
        val SOUND = booleanPreferencesKey("leveling_sound")
        val CALIB_PITCH = floatPreferencesKey("calib_pitch")
        val CALIB_ROLL = floatPreferencesKey("calib_roll")
        val RULER_CALIBRATION = floatPreferencesKey("ruler_calibration")
        val RULER_UNIT_INCHES = booleanPreferencesKey("ruler_unit_inches")
    }

    val settings: Flow<Settings> = context.dataStore.data.map { p ->
        Settings(
            theme = runCatching { AppTheme.valueOf(p[Keys.THEME] ?: AppTheme.DEEP_BLUE.name) }
                .getOrDefault(AppTheme.DEEP_BLUE),
            keepScreenOn = p[Keys.KEEP_SCREEN_ON] ?: false,
            slopeUnit = runCatching { SlopeUnit.valueOf(p[Keys.SLOPE_UNIT] ?: SlopeUnit.DEGREES.name) }
                .getOrDefault(SlopeUnit.DEGREES),
            levelingSound = p[Keys.SOUND] ?: false,
            calibPitch = p[Keys.CALIB_PITCH] ?: 0f,
            calibRoll = p[Keys.CALIB_ROLL] ?: 0f,
            rulerCalibration = p[Keys.RULER_CALIBRATION] ?: 1f,
            rulerUnitInches = p[Keys.RULER_UNIT_INCHES] ?: false,
        )
    }

    suspend fun setTheme(theme: AppTheme) =
        context.dataStore.edit { it[Keys.THEME] = theme.name }

    suspend fun setKeepScreenOn(value: Boolean) =
        context.dataStore.edit { it[Keys.KEEP_SCREEN_ON] = value }

    suspend fun setSlopeUnit(unit: SlopeUnit) =
        context.dataStore.edit { it[Keys.SLOPE_UNIT] = unit.name }

    suspend fun setLevelingSound(value: Boolean) =
        context.dataStore.edit { it[Keys.SOUND] = value }

    suspend fun setCalibration(pitch: Float, roll: Float) =
        context.dataStore.edit {
            it[Keys.CALIB_PITCH] = pitch
            it[Keys.CALIB_ROLL] = roll
        }

    suspend fun setRulerCalibration(factor: Float) =
        context.dataStore.edit { it[Keys.RULER_CALIBRATION] = factor }

    suspend fun setRulerUnitInches(inches: Boolean) =
        context.dataStore.edit { it[Keys.RULER_UNIT_INCHES] = inches }

    suspend fun resetCalibration() =
        context.dataStore.edit {
            it[Keys.CALIB_PITCH] = 0f
            it[Keys.CALIB_ROLL] = 0f
            it[Keys.RULER_CALIBRATION] = 1f
        }
}
