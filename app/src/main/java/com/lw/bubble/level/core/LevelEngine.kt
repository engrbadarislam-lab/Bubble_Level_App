package com.lw.bubble.level.core

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Reads device orientation and emits calibrated [LevelReading]s.
 *
 * We prefer TYPE_ROTATION_VECTOR because it is a *fused* sensor (accelerometer +
 * gyroscope + magnetometer combined by the OS). It is far smoother and less noisy
 * than raw accelerometer readings, which matters a lot for a level that people
 * stare at. On the rare device without it we fall back to the game rotation
 * vector, then to nothing.
 *
 * The engine itself is stateless about calibration/smoothing config: it takes the
 * calibration offset each frame via [offsetProvider] so the UI can recalibrate
 * live without us re-registering the sensor.
 */
class LevelEngine(context: Context) {

    private val sensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    private val rotationSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)

    val isAvailable: Boolean get() = rotationSensor != null

    // Low-pass smoothing factor. Lower = smoother but laggier. 0.15 feels natural.
    private val smoothing = 0.15f

    private val rotationMatrix = FloatArray(9)
    private val orientation = FloatArray(3)

    /**
     * Cold flow of readings. [offsetProvider] returns the current calibration
     * offset (rawPitch, rawRoll captured when the user tapped "calibrate").
     */
    fun readings(offsetProvider: () -> Pair<Float, Float>): Flow<LevelReading> = callbackFlow {
        var smoothedPitch = 0f
        var smoothedRoll = 0f
        var seeded = false

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                runCatching {
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    SensorManager.getOrientation(rotationMatrix, orientation)

                    // orientation = [azimuth, pitch, roll] in radians.
                    val rawPitch = Math.toDegrees(orientation[1].toDouble()).toFloat()
                    val rawRoll = Math.toDegrees(orientation[2].toDouble()).toFloat()

                    if (!seeded) {
                        smoothedPitch = rawPitch
                        smoothedRoll = rawRoll
                        seeded = true
                    } else {
                        smoothedPitch += smoothing * (rawPitch - smoothedPitch)
                        smoothedRoll += smoothing * (rawRoll - smoothedRoll)
                    }

                    val (offPitch, offRoll) = offsetProvider()
                    trySend(
                        LevelReading(
                            pitchDeg = smoothedPitch - offPitch,
                            rollDeg = smoothedRoll - offRoll,
                        )
                    )
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        if (rotationSensor != null) {
            sensorManager.registerListener(
                listener,
                rotationSensor,
                SensorManager.SENSOR_DELAY_GAME, // ~50Hz, smooth without draining battery
            )
        }
        awaitClose { sensorManager.unregisterListener(listener) }
    }

    /**
     * Capture the current raw orientation as the new "flat" reference.
     * Returns the raw (pitch, roll) to persist as the calibration offset.
     * Call this while a fresh reading is available; here we read a one-shot value.
     */
    fun captureRawOffset(current: LevelReading, existingOffset: Pair<Float, Float>): Pair<Float, Float> {
        // current is already offset-corrected, so add back the existing offset
        // to recover the raw orientation, which becomes the new offset.
        return (current.pitchDeg + existingOffset.first) to (current.rollDeg + existingOffset.second)
    }
}
