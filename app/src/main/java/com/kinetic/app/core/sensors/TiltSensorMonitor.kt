package com.kinetic.app.core.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.atan2
import kotlin.math.sqrt

/**
 * Normalized device tilt vector in [-1f, 1f] used for 3D Relic card perspective & specular glare.
 * - [pitch]: forward/backward tilt (drives rotationX)
 * - [roll]: left/right tilt (drives rotationY)
 */
data class TiltReading(
    val pitch: Float = 0f,
    val roll: Float = 0f
)

/**
 * Lifecycle-aware [SensorManager] collector that prefers [Sensor.TYPE_GAME_ROTATION_VECTOR]
 * / [Sensor.TYPE_ROTATION_VECTOR] and falls back gracefully to [Sensor.TYPE_ACCELEROMETER]
 * with an exponential low-pass filter to eliminate micro-jitter.
 */
class TiltSensorMonitor(context: Context) {

    private val sensorManager =
        context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    fun observeTilt(): Flow<TiltReading> = callbackFlow {
        val manager = sensorManager
        if (manager == null) {
            trySend(TiltReading())
            awaitClose { }
            return@callbackFlow
        }

        val sensor = manager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
            ?: manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (sensor == null) {
            trySend(TiltReading())
            awaitClose { }
            return@callbackFlow
        }

        val rotationMatrix = FloatArray(9)
        val orientationAngles = FloatArray(3)
        var filteredPitch = 0f
        var filteredRoll = 0f
        var baselinePitch: Float? = null
        var baselineRoll: Float? = null
        val alpha = 0.14f // Smooth low-pass smoothing constant

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val rawPitch: Float
                val rawRoll: Float

                when (event.sensor.type) {
                    Sensor.TYPE_GAME_ROTATION_VECTOR,
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        SensorManager.getOrientation(rotationMatrix, orientationAngles)
                        // orientationAngles[1] = pitch (rad), orientationAngles[2] = roll (rad)
                        rawPitch = orientationAngles[1]
                        rawRoll = orientationAngles[2]
                    }

                    else -> {
                        val ax = event.values[0]
                        val ay = event.values[1]
                        val az = event.values[2]
                        rawPitch = atan2(ay.toDouble(), sqrt((ax * ax + az * az).toDouble())).toFloat()
                        rawRoll = atan2(-ax.toDouble(), az.toDouble()).toFloat()
                    }
                }

                // Capture comfortable viewing posture as neutral zero on first sample
                if (baselinePitch == null) {
                    baselinePitch = rawPitch
                    baselineRoll = rawRoll
                }

                val deltaPitch = ((rawPitch - (baselinePitch ?: 0f)) / 0.55f).coerceIn(-1f, 1f)
                val deltaRoll = ((rawRoll - (baselineRoll ?: 0f)) / 0.55f).coerceIn(-1f, 1f)

                filteredPitch += alpha * (deltaPitch - filteredPitch)
                filteredRoll += alpha * (deltaRoll - filteredRoll)

                trySend(TiltReading(pitch = filteredPitch, roll = filteredRoll))
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        awaitClose {
            manager.unregisterListener(listener)
        }
    }
}
