package com.example.system.max.hardware

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.sqrt

/**
 * Phase 2: Physical IMU Kinematic Gesture & Motion Engine
 * Processes accelerometer, gyroscope, and rotation vector sensors to detect real-time hardware gestures.
 */
class MaxImuKinematicGestureEngine private constructor(private val context: Context) : SensorEventListener {

    companion object {
        private const val TAG = "MaxKinematicEngine"

        @Volatile
        private var INSTANCE: MaxImuKinematicGestureEngine? = null

        fun getInstance(context: Context): MaxImuKinematicGestureEngine {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: MaxImuKinematicGestureEngine(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    data class ImuTelemetry(
        val accelX: Float = 0f,
        val accelY: Float = 0f,
        val accelZ: Float = 0f,
        val gForce: Float = 1.0f,
        val gyroX: Float = 0f,
        val gyroY: Float = 0f,
        val gyroZ: Float = 0f,
        val pitchDeg: Float = 0f,
        val rollDeg: Float = 0f,
        val lastRecognizedGesture: String = "IDLE",
        val gestureTimestampMs: Long = 0L
    )

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val gyroSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    private val _telemetry = MutableStateFlow(ImuTelemetry())
    val telemetry: StateFlow<ImuTelemetry> = _telemetry.asStateFlow()

    private var lastShakeTime = 0L
    private var shakeCount = 0
    private var isListening = false

    var onDoubleShakeDetected: (() -> Unit)? = null
    var onWristFlickDetected: (() -> Unit)? = null
    var onFaceDownDetected: (() -> Unit)? = null

    fun startListening() {
        if (isListening) return
        accelSensor?.let { sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
        gyroSensor?.let { sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
        isListening = true
        Log.d(TAG, "IMU Kinematic Listener Started")
    }

    fun stopListening() {
        if (!isListening) return
        sensorManager?.unregisterListener(this)
        isListening = false
        Log.d(TAG, "IMU Kinematic Listener Stopped")
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return

        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]

                val rawMagnitude = sqrt((x * x + y * y + z * z).toDouble()).toFloat()
                val gForce = rawMagnitude / SensorManager.GRAVITY_EARTH

                val pitch = Math.toDegrees(kotlin.math.atan2(y.toDouble(), sqrt((x * x + z * z).toDouble()))).toFloat()
                val roll = Math.toDegrees(kotlin.math.atan2(-x.toDouble(), z.toDouble())).toFloat()

                // Shake detection
                val now = System.currentTimeMillis()
                var recognized = _telemetry.value.lastRecognizedGesture

                if (gForce > 2.4f) {
                    if (now - lastShakeTime < 500) {
                        shakeCount++
                        if (shakeCount >= 2) {
                            recognized = "DOUBLE_SHAKE"
                            onDoubleShakeDetected?.invoke()
                            shakeCount = 0
                        }
                    } else {
                        shakeCount = 1
                    }
                    lastShakeTime = now
                }

                // Face-down detection (z < -8.5 m/s^2)
                if (z < -8.5f && kotlin.math.abs(x) < 3.0f && kotlin.math.abs(y) < 3.0f) {
                    if (recognized != "FACE_DOWN_STEALTH") {
                        recognized = "FACE_DOWN_STEALTH"
                        onFaceDownDetected?.invoke()
                    }
                }

                _telemetry.value = _telemetry.value.copy(
                    accelX = x,
                    accelY = y,
                    accelZ = z,
                    gForce = gForce,
                    pitchDeg = pitch,
                    rollDeg = roll,
                    lastRecognizedGesture = recognized,
                    gestureTimestampMs = if (recognized != _telemetry.value.lastRecognizedGesture) now else _telemetry.value.gestureTimestampMs
                )
            }
            Sensor.TYPE_GYROSCOPE -> {
                val gx = event.values[0]
                val gy = event.values[1]
                val gz = event.values[2]

                // Wrist flick detection (sudden rotational velocity on Z or Y axis > 4.5 rad/s)
                val rotationalVelocity = sqrt((gx * gx + gy * gy + gz * gz).toDouble()).toFloat()
                var recognized = _telemetry.value.lastRecognizedGesture
                val now = System.currentTimeMillis()

                if (rotationalVelocity > 4.5f) {
                    recognized = "WRIST_FLICK"
                    onWristFlickDetected?.invoke()
                }

                _telemetry.value = _telemetry.value.copy(
                    gyroX = gx,
                    gyroY = gy,
                    gyroZ = gz,
                    lastRecognizedGesture = recognized,
                    gestureTimestampMs = if (recognized != _telemetry.value.lastRecognizedGesture) now else _telemetry.value.gestureTimestampMs
                )
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
