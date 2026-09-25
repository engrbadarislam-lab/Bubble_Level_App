package com.lw.bubble.level.core

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.tan

/**
 * A single, calibrated orientation sample.
 *
 * [pitchDeg] = tilt around the device's X axis (top edge up/down).
 * [rollDeg]  = tilt around the device's Y axis (left/right edge up/down).
 *
 * For a phone lying flat on its back on a table, a perfectly level surface
 * gives pitch = 0 and roll = 0, and the bullseye bubble sits dead center.
 */
data class LevelReading(
    val pitchDeg: Float = 0f,
    val rollDeg: Float = 0f,
) {
    /** Total tilt from horizontal, used by the round bullseye level. */
    val magnitudeDeg: Float get() = hypot(pitchDeg, rollDeg)

    /** True when both axes are within [tolerance] degrees of level. */
    fun isLevel(tolerance: Float = 0.4f): Boolean =
        abs(pitchDeg) <= tolerance && abs(rollDeg) <= tolerance

    companion object {
        /** Convert an angle in degrees to slope percent grade (rise/run * 100). */
        fun toPercent(deg: Float): Float =
            (tan(Math.toRadians(deg.toDouble())) * 100.0).toFloat()
    }
}
