package com.example.system

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import android.util.Log
import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.cos
import kotlin.math.sin

/**
 * Ambient Hardware Telemetry & OLED Protection Adapter.
 * Integrates real-time ambient lux sensor adaptation, OLED sub-pixel anti-burn-in shifting,
 * and camera punch-hole / notch flare coordinate tracking.
 */
class InshakeAmbientHardwareAdapter private constructor(private val context: Context) : SensorEventListener {

    companion object {
        private const val TAG = "InshakeAmbientAdapter"

        @Volatile
        private var INSTANCE: InshakeAmbientHardwareAdapter? = null

        fun getInstance(context: Context): InshakeAmbientHardwareAdapter {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: InshakeAmbientHardwareAdapter(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val lightSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)

    private val _ambientLux = MutableStateFlow(120f)
    val ambientLux: StateFlow<Float> = _ambientLux.asStateFlow()

    private val _adaptiveLuminanceScale = MutableStateFlow(0.90f)
    val adaptiveLuminanceScale: StateFlow<Float> = _adaptiveLuminanceScale.asStateFlow()

    private var isListeningToSensors = false

    fun startSensors() {
        if (isListeningToSensors || lightSensor == null) return
        try {
            sensorManager?.registerListener(this, lightSensor, SensorManager.SENSOR_DELAY_NORMAL)
            isListeningToSensors = true
            Log.i(TAG, "Ambient light sensor registered for dynamic glow adaptation")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to register light sensor", e)
        }
    }

    fun stopSensors() {
        if (!isListeningToSensors) return
        try {
            sensorManager?.unregisterListener(this)
            isListeningToSensors = false
        } catch (e: Exception) {
            Log.e(TAG, "Failed to unregister light sensor", e)
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_LIGHT) {
            val lux = event.values.firstOrNull() ?: 120f
            _ambientLux.value = lux

            // Adaptive Luminance Mapping:
            // < 10 Lux (Dark Bedroom): 0.50f
            // 10 - 500 Lux (Normal Room): 0.85f - 0.95f
            // > 1000 Lux (Bright Sunlight): 1.0f (Maximum HDR punch)
            val scale = when {
                lux < 15f -> 0.52f
                lux < 100f -> 0.75f
                lux < 600f -> 0.90f
                else -> 1.0f
            }
            _adaptiveLuminanceScale.value = scale
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    /**
     * Calculates dynamic sub-pixel OLED anti-burn-in micro-offset.
     * Oscillates imperceptibly within ±1.5 pixels across a 12-second period.
     */
    fun getOledSubPixelShift(): Offset {
        val timeSec = SystemClock.uptimeMillis() / 1000.0
        val shiftX = (sin(timeSec * 0.5) * 1.5).toFloat()
        val shiftY = (cos(timeSec * 0.4) * 1.5).toFloat()
        return Offset(shiftX, shiftY)
    }
}
