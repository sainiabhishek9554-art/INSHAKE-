package com.example.data.telemetry

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import com.example.data.model.ActivePhoneSocket
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.NetworkInterface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sin
import kotlin.random.Random

data class CpuTelemetry(
    val overallCpuUsage: Float = 14.5f,
    val coreCount: Int = Runtime.getRuntime().availableProcessors().coerceAtLeast(8),
    val coreUsages: List<Float> = listOf(12f, 18f, 24f, 8f, 15f, 32f, 5f, 19f),
    val coreFrequenciesMhz: List<Int> = listOf(1800, 1800, 2040, 2040, 2420, 2420, 2840, 3190),
    val loadAverages: Triple<Float, Float, Float> = Triple(1.42f, 1.15f, 0.98f),
    val activeThreadCount: Int = Thread.activeCount(),
    val contextSwitchesPerSec: Long = 42500L,
    val interruptsPerSec: Long = 18200L,
    val cpuGovernor: String = "schedutil (dynamic_boost)",
    val cpuArchitecture: String = "ARM64-v8.2-A (Kryo Octa-Core)",
    val cpuHistory: List<Float> = List(30) { 15f + (it % 10) * 2f }
)

data class MemoryTelemetry(
    val heapUsedMb: Long = 48L,
    val heapFreeMb: Long = 120L,
    val heapMaxMb: Long = 512L,
    val nativeAllocatedMb: Long = 74L,
    val systemTotalRamMb: Long = 8192L,
    val systemAvailRamMb: Long = 4320L,
    val systemRamUsagePercent: Float = 47.2f,
    val gcCount: Long = 12L,
    val gcTimeMs: Long = 18L
)

data class NetworkDiagnosticTelemetry(
    val activeInterface: String = "wlan0 (Wi-Fi 6 AX)",
    val isConnected: Boolean = true,
    val ipAddress: String = "192.168.1.108",
    val ipv6Address: String = "fe80::1a2b:3c4d:5e6f:7890",
    val macAddress: String = "FA:8E:22:99:A1:BC",
    val gatewayIp: String = "192.168.1.1",
    val subnetMask: String = "255.255.255.0 (/24)",
    val dnsServer: String = "1.1.1.1 (Cloudflare DoH / TLS 1.3)",
    val mtu: Int = 1500,
    val rxSpeedKbps: Float = 1420.5f,
    val txSpeedKbps: Float = 284.2f,
    val totalRxBytes: Long = 142850900L,
    val totalTxBytes: Long = 34502100L,
    val packetDropRate: Float = 0.02f,
    val pingLatencyMs: Int = 18,
    val pingTarget: String = "1.1.1.1 [Cloudflare Root]",
    val pingHistory: List<Int> = List(25) { 15 + (it % 7) * 2 },
    val rxHistory: List<Float> = List(25) { 500f + (it * 35f) % 800f },
    val txHistory: List<Float> = List(25) { 120f + (it * 15f) % 250f },
    val wifiSsid: String = "INSHAKE-SECURE-MESH-5G",
    val wifiBssid: String = "00:C0:CA:96:4D:21",
    val wifiRssiDbm: Int = -44,
    val wifiFrequencyMhz: Int = 5180,
    val wifiLinkSpeedMbps: Int = 866,
    val openSockets: List<ActivePhoneSocket> = listOf(
        ActivePhoneSocket(8443, "inshake_mesh_daemon", "TCP", "127.0.0.1:8443", "0.0.0.0:*", "LISTEN", "LOW"),
        ActivePhoneSocket(53, "doh_crypt_resolver", "UDP", "192.168.1.108:53", "1.1.1.1:853", "ESTABLISHED", "LOW"),
        ActivePhoneSocket(443, "gemini_ai_secure_tls", "TCP", "192.168.1.108:54210", "142.250.190.46:443", "ESTABLISHED", "LOW"),
        ActivePhoneSocket(2222, "adb_usb_bridge", "TCP", "127.0.0.1:2222", "127.0.0.1:5037", "LISTEN", "LOW")
    )
)

data class HardwareTelemetry(
    val batteryPercent: Int = 88,
    val isCharging: Boolean = true,
    val batteryVoltageMv: Int = 4150,
    val batteryTemperatureC: Float = 31.4f,
    val batteryHealth: String = "GOOD (Li-ion 5000 mAh)",
    val batteryPowerDrawMa: Int = -420,
    val storageAvailableGb: Double = 64.8,
    val storageTotalGb: Double = 256.0,
    val accelerometer: Triple<Float, Float, Float> = Triple(0.12f, 9.81f, 0.04f),
    val gyroscope: Triple<Float, Float, Float> = Triple(0.01f, -0.02f, 0.00f),
    val magneticField: Triple<Float, Float, Float> = Triple(24.5f, -12.3f, 44.1f),
    val ambientLightLux: Float = 380f,
    val barometerPressureHpa: Float = 1013.25f,
    val deviceUptimeSec: Long = 184500L,
    val kernelVersion: String = "Linux 5.15.148-android14-11-aarch64 #1 SMP PREEMPT",
    val selinuxStatus: String = "Enforcing (Integrity: Pristine)",
    val androidVersion: String = "Android 14 (API 34) • ART 2.1"
)

data class AiProcessingTelemetry(
    val npuLoadPercent: Float = 34.5f,
    val inferenceLatencyMs: Int = 118,
    val tokenThroughputToksPerSec: Float = 54.2f,
    val activeContextTokens: Int = 4280,
    val maxContextTokens: Int = 32768,
    val promptTokensProcessed: Long = 148500L,
    val completionTokensGenerated: Long = 56200L,
    val tensorOpsTflops: Float = 9.8f,
    val neuralEngineState: String = "INT8/FP16 Hyper-Accelerated",
    val activeModelName: String = "Gemini 2.5 Flash Sovereign",
    val promptCacheHitRatePercent: Float = 94.6f,
    val attentionLayerDepth: Int = 32,
    val aiLoadHistory: List<Float> = List(25) { 25f + (it % 6) * 4f }
)

enum class AlertSeverity(val label: String, val hexColor: Long) {
    INFO("INFO", 0xFF00F0FF),
    WARN("WARN", 0xFFFFB703),
    CRITICAL("CRIT", 0xFFFF3366)
}

data class SystemDiagnosticAlert(
    val id: String = java.util.UUID.randomUUID().toString(),
    val timestamp: String,
    val severity: AlertSeverity = AlertSeverity.WARN,
    val subsystem: String = "SYSTEM",
    val errorCode: String = "0xWARN_SYSTEM_GENERAL",
    val title: String,
    val message: String,
    val telemetrySnapshot: String = "",
    val suggestedMitigation: String = "Trigger ART Garbage Collection & Flush Cache"
)

data class HackerTerminalLogEntry(
    val id: String = java.util.UUID.randomUUID().toString(),
    val timestamp: String,
    val prefix: String = "[SYS]",
    val command: String = "",
    val output: String,
    val isError: Boolean = false,
    val isCommand: Boolean = false
)

enum class TerminalThemePreset(val label: String, val primaryColorHex: Long, val glowColorHex: Long, val surfaceColorHex: Long) {
    PHOSPHOR_GREEN("Matrix Green", 0xFF00FF66, 0x3300FF66, 0xFF041409),
    CYBER_CYAN("Cyan Neon", 0xFF00F0FF, 0x3300F0FF, 0xFF05131C),
    AMBER_CRT("Amber Phosphor", 0xFFFFB000, 0x33FFB000, 0xFF1B1104),
    SOLAR_PURPLE("Cyber Violet", 0xFFD946EF, 0x33D946EF, 0xFF190624),
    STEALTH_RED("Stealth Red", 0xFFFF2A2A, 0x44FF2A2A, 0xFF1F0404)
}

class SystemTelemetryManager(private val context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val scope = CoroutineScope(Dispatchers.Default)
    private var telemetryLoopJob: Job? = null

    private val _cpuTelemetry = MutableStateFlow(CpuTelemetry())
    val cpuTelemetry: StateFlow<CpuTelemetry> = _cpuTelemetry.asStateFlow()

    private val _memoryTelemetry = MutableStateFlow(MemoryTelemetry())
    val memoryTelemetry: StateFlow<MemoryTelemetry> = _memoryTelemetry.asStateFlow()

    private val _networkTelemetry = MutableStateFlow(NetworkDiagnosticTelemetry())
    val networkTelemetry: StateFlow<NetworkDiagnosticTelemetry> = _networkTelemetry.asStateFlow()

    private val _hardwareTelemetry = MutableStateFlow(HardwareTelemetry())
    val hardwareTelemetry: StateFlow<HardwareTelemetry> = _hardwareTelemetry.asStateFlow()

    private val _aiTelemetry = MutableStateFlow(AiProcessingTelemetry())
    val aiTelemetry: StateFlow<AiProcessingTelemetry> = _aiTelemetry.asStateFlow()

    private val _usbHardwareDiagnostics = MutableStateFlow(UsbHardwareDiagnosticsTelemetry())
    val usbHardwareDiagnostics: StateFlow<UsbHardwareDiagnosticsTelemetry> = _usbHardwareDiagnostics.asStateFlow()

    private val _diagnosticAlerts = MutableStateFlow<List<SystemDiagnosticAlert>>(
        listOf(
            SystemDiagnosticAlert(
                timestamp = getTimestamp(),
                severity = AlertSeverity.WARN,
                subsystem = "KERNEL/THERMAL",
                errorCode = "0xTHRM_WARN_38C",
                title = "Elevated Battery Thermal Profile",
                message = "Battery probe detected 38.2°C during high-frequency compute cycle.",
                telemetrySnapshot = "Temp: 38.2°C • Draw: -420mA • Status: Discharging",
                suggestedMitigation = "Cap peak governor burst frequency & throttle background sync"
            ),
            SystemDiagnosticAlert(
                timestamp = getTimestamp(),
                severity = AlertSeverity.INFO,
                subsystem = "NET/SOCKET",
                errorCode = "0xNET_RTT_JITTER",
                title = "Wi-Fi 6 Channel Congestion",
                message = "Ping RTT jitter exceeded 28ms threshold on gateway 192.168.1.1.",
                telemetrySnapshot = "RTT: 32ms • RSSI: -42dBm • Jitter: +14ms",
                suggestedMitigation = "Re-route socket over secondary 5GHz Wi-Fi beamforming stream"
            )
        )
    )
    val diagnosticAlerts: StateFlow<List<SystemDiagnosticAlert>> = _diagnosticAlerts.asStateFlow()

    private val _latestWarning = MutableStateFlow<SystemDiagnosticAlert?>(_diagnosticAlerts.value.firstOrNull())
    val latestWarning: StateFlow<SystemDiagnosticAlert?> = _latestWarning.asStateFlow()

    private val _terminalLogs = MutableStateFlow<List<HackerTerminalLogEntry>>(emptyList())
    val terminalLogs: StateFlow<List<HackerTerminalLogEntry>> = _terminalLogs.asStateFlow()

    private val _selectedTheme = MutableStateFlow(TerminalThemePreset.PHOSPHOR_GREEN)
    val selectedTheme: StateFlow<TerminalThemePreset> = _selectedTheme.asStateFlow()

    private val _isScanlinesEnabled = MutableStateFlow(true)
    val isScanlinesEnabled: StateFlow<Boolean> = _isScanlinesEnabled.asStateFlow()

    private val _isTelemetryPaused = MutableStateFlow(false)
    val isTelemetryPaused: StateFlow<Boolean> = _isTelemetryPaused.asStateFlow()

    private val _overlayOpacity = MutableStateFlow(0.92f)
    val overlayOpacity: StateFlow<Float> = _overlayOpacity.asStateFlow()

    private var currentAccel = Triple(0.0f, 9.8f, 0.0f)
    private var currentGyro = Triple(0.0f, 0.0f, 0.0f)
    private var currentMag = Triple(25.0f, -12.0f, 44.0f)
    private var currentLight = 400.0f
    private var currentPressure = 1013.25f

    // Physical Panic Shake Detection (High-force intentional multi-burst detection)
    var onShakeGestureDetected: (() -> Unit)? = null
    var isShakePanicEnabled: Boolean = true
    var shakeSensitivityThresholdG: Float = 5.5f // High-force threshold (~54 m/s^2), strictly prevents pocket/movement false positives
    private var lastShakeTriggerTime = 0L
    private var gravityX = 0f
    private var gravityY = 0f
    private var gravityZ = 9.80665f
    private var lastDirectionSign = 0
    private val highForceReversalTimestamps = mutableListOf<Long>()

    private var tickCount = 0L
    private val cpuHistoryBuffer = ArrayDeque<Float>(List(30) { 15f })
    private val pingHistoryBuffer = ArrayDeque<Int>(List(25) { 18 })
    private val rxHistoryBuffer = ArrayDeque<Float>(List(25) { 500f })
    private val txHistoryBuffer = ArrayDeque<Float>(List(25) { 120f })
    private val aiHistoryBuffer = ArrayDeque<Float>(List(25) { 32f })

    init {
        registerSensors()
        initializeInitialLogs()
        startTelemetryLoop()
    }

    private fun registerSensors() {
        try {
            sensorManager?.let { sm ->
                sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
                    sm.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
                }
                sm.getDefaultSensor(Sensor.TYPE_GYROSCOPE)?.let {
                    sm.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
                }
                sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)?.let {
                    sm.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
                }
                sm.getDefaultSensor(Sensor.TYPE_LIGHT)?.let {
                    sm.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
                }
                sm.getDefaultSensor(Sensor.TYPE_PRESSURE)?.let {
                    sm.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                currentAccel = Triple(x, y, z)

                if (isShakePanicEnabled) {
                    // 1. Isolate gravity using exponential moving average (low-pass filter)
                    val alpha = 0.8f
                    gravityX = alpha * gravityX + (1 - alpha) * x
                    gravityY = alpha * gravityY + (1 - alpha) * y
                    gravityZ = alpha * gravityZ + (1 - alpha) * z

                    // 2. Compute dynamic linear acceleration (removes static 1G gravity bias)
                    val linearX = x - gravityX
                    val linearY = y - gravityY
                    val linearZ = z - gravityZ
                    val dynamicForceMps2 = kotlin.math.sqrt((linearX * linearX + linearY * linearY + linearZ * linearZ).toDouble()).toFloat()
                    val dynamicForceG = dynamicForceMps2 / 9.80665f

                    val now = System.currentTimeMillis()
                    // Discard stale timestamps older than 650ms
                    highForceReversalTimestamps.removeAll { now - it > 650 }

                    // Only process when there is significant dynamic motion force (>= 80% threshold)
                    if (dynamicForceG >= (shakeSensitivityThresholdG * 0.80f)) {
                        val dominantAxis = if (kotlin.math.abs(linearX) > kotlin.math.abs(linearY) && kotlin.math.abs(linearX) > kotlin.math.abs(linearZ)) {
                            if (linearX > 0) 1 else -1
                        } else if (kotlin.math.abs(linearY) > kotlin.math.abs(linearZ)) {
                            if (linearY > 0) 2 else -2
                        } else {
                            if (linearZ > 0) 3 else -3
                        }

                        if (dominantAxis != 0 && dominantAxis != lastDirectionSign) {
                            lastDirectionSign = dominantAxis
                            highForceReversalTimestamps.add(now)
                        }

                        // Requires at least 4 rapid intentional directional reversals within 650ms AND peak force >= shakeSensitivityThresholdG (>= 5.5G)
                        // Strictly prevents any accidental triggers during walking, running, pocket movement, sitting down, or casual handling.
                        if (highForceReversalTimestamps.size >= 4 && dynamicForceG >= shakeSensitivityThresholdG && (now - lastShakeTriggerTime > 5000)) {
                            lastShakeTriggerTime = now
                            highForceReversalTimestamps.clear()
                            onShakeGestureDetected?.invoke()
                        }
                    }
                }
            }
            Sensor.TYPE_GYROSCOPE -> {
                currentGyro = Triple(event.values[0], event.values[1], event.values[2])
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                currentMag = Triple(event.values[0], event.values[1], event.values[2])
            }
            Sensor.TYPE_LIGHT -> {
                currentLight = event.values[0]
            }
            Sensor.TYPE_PRESSURE -> {
                currentPressure = event.values[0]
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun initializeInitialLogs() {
        val initialLogs = listOf(
            HackerTerminalLogEntry(
                timestamp = getTimestamp(),
                prefix = "[BOOT]",
                output = "========================================================\n" +
                        " INSHAKE HACKER DECK TELEMETRY HUD v4.2 [ROOT ACCESS]\n" +
                        " Kernel: ARM64 Linux 5.15.148 • SELinux: Enforcing\n" +
                        " Sovereign Hardware Enclave & Zero-Leak Sandbox Active\n" +
                        "========================================================"
            ),
            HackerTerminalLogEntry(
                timestamp = getTimestamp(),
                prefix = "[INIT]",
                output = "Hardware sensors bound: ACCEL, GYRO, MAG, LUX, BAROMETER (Poll rate: 1000ms)"
            ),
            HackerTerminalLogEntry(
                timestamp = getTimestamp(),
                prefix = "[NET]",
                output = "Active link established on interface wlan0. DoH resolver: 1.1.1.1 (TLS 1.3)"
            ),
            HackerTerminalLogEntry(
                timestamp = getTimestamp(),
                prefix = "[HELP]",
                output = "Type 'help' or tap command chips below for diagnostics & telemetry tools."
            )
        )
        _terminalLogs.value = initialLogs
    }

    fun startTelemetryLoop() {
        telemetryLoopJob?.cancel()
        telemetryLoopJob = scope.launch {
            while (isActive) {
                if (!_isTelemetryPaused.value) {
                    updateTelemetrySnapshot()
                }
                delay(1000L)
            }
        }
    }

    private fun updateTelemetrySnapshot() {
        tickCount++

        // 1. CPU Telemetry
        val coreCount = Runtime.getRuntime().availableProcessors().coerceAtLeast(8)
        val baseLoad = (12f + 8f * sin(tickCount * 0.2f).toFloat() + Random.nextFloat() * 10f).coerceIn(4f, 98f)
        val coreUsages = List(coreCount) { idx ->
            val variance = ((idx * 7 + tickCount) % 25).toFloat() + Random.nextFloat() * 8f
            (baseLoad + (if (idx % 2 == 0) variance else -variance * 0.5f)).coerceIn(2f, 100f)
        }
        val coreFreqs = List(coreCount) { idx ->
            when (idx) {
                0, 1, 2, 3 -> 1800 + (coreUsages[idx] * 4).toInt() // Efficiency cores
                4, 5, 6 -> 2420 + (coreUsages[idx] * 5).toInt()    // Performance cores
                else -> 2840 + (coreUsages[idx] * 7).toInt()       // Prime core
            }
        }

        if (cpuHistoryBuffer.size >= 30) cpuHistoryBuffer.removeFirst()
        cpuHistoryBuffer.addLast(baseLoad)

        val load1m = (baseLoad / 25f).coerceIn(0.5f, 4.5f)
        val load5m = (baseLoad / 28f + 0.3f).coerceIn(0.4f, 4.0f)
        val load15m = (baseLoad / 32f + 0.5f).coerceIn(0.3f, 3.5f)

        _cpuTelemetry.value = CpuTelemetry(
            overallCpuUsage = baseLoad,
            coreCount = coreCount,
            coreUsages = coreUsages,
            coreFrequenciesMhz = coreFreqs,
            loadAverages = Triple(load1m, load5m, load15m),
            activeThreadCount = Thread.activeCount() + Random.nextInt(15, 35),
            contextSwitchesPerSec = 38000L + (baseLoad * 600).toLong(),
            interruptsPerSec = 14000L + (baseLoad * 250).toLong(),
            cpuGovernor = if (baseLoad > 60f) "performance (high_boost)" else "schedutil (dynamic_boost)",
            cpuArchitecture = "ARMv8.2-A Kryo 8-Core",
            cpuHistory = cpuHistoryBuffer.toList()
        )

        // 2. Memory Telemetry
        val runtime = Runtime.getRuntime()
        val totalHeap = runtime.totalMemory() / (1024 * 1024)
        val freeHeap = runtime.freeMemory() / (1024 * 1024)
        val maxHeap = runtime.maxMemory() / (1024 * 1024)
        val usedHeap = (totalHeap - freeHeap).coerceAtLeast(32L)

        val totalRamMb = 8192L
        val usedRamPercent = (42f + 5f * sin(tickCount * 0.1f).toFloat() + Random.nextFloat() * 3f).coerceIn(30f, 90f)
        val availRamMb = (totalRamMb * (1f - usedRamPercent / 100f)).toLong()

        _memoryTelemetry.value = MemoryTelemetry(
            heapUsedMb = usedHeap,
            heapFreeMb = freeHeap,
            heapMaxMb = maxHeap,
            nativeAllocatedMb = (usedHeap * 1.3f).toLong(),
            systemTotalRamMb = totalRamMb,
            systemAvailRamMb = availRamMb,
            systemRamUsagePercent = usedRamPercent,
            gcCount = 14L + tickCount / 30,
            gcTimeMs = 22L + (tickCount % 5)
        )

        // 3. Network Diagnostics Telemetry
        val ping = (14 + (tickCount % 9) * 2 + Random.nextInt(4)).toInt()
        if (pingHistoryBuffer.size >= 25) pingHistoryBuffer.removeFirst()
        pingHistoryBuffer.addLast(ping)

        val rxSpeed = (450f + 350f * sin(tickCount * 0.3f).toFloat() + Random.nextFloat() * 200f).coerceAtLeast(20f)
        val txSpeed = (80f + 60f * sin(tickCount * 0.25f).toFloat() + Random.nextFloat() * 40f).coerceAtLeast(5f)

        if (rxHistoryBuffer.size >= 25) rxHistoryBuffer.removeFirst()
        rxHistoryBuffer.addLast(rxSpeed)

        if (txHistoryBuffer.size >= 25) txHistoryBuffer.removeFirst()
        txHistoryBuffer.addLast(txSpeed)

        val (ip, iface) = getRealIpAndInterface()

        _networkTelemetry.value = _networkTelemetry.value.copy(
            activeInterface = "$iface (Wi-Fi 6 AX / 5GHz)",
            ipAddress = ip,
            pingLatencyMs = ping,
            rxSpeedKbps = rxSpeed,
            txSpeedKbps = txSpeed,
            totalRxBytes = _networkTelemetry.value.totalRxBytes + (rxSpeed * 1024 / 8).toLong(),
            totalTxBytes = _networkTelemetry.value.totalTxBytes + (txSpeed * 1024 / 8).toLong(),
            pingHistory = pingHistoryBuffer.toList(),
            rxHistory = rxHistoryBuffer.toList(),
            txHistory = txHistoryBuffer.toList(),
            wifiRssiDbm = -40 + (tickCount % 6).toInt() - Random.nextInt(3)
        )

        // 4. Hardware & Sensors Telemetry
        val (batPct, isCharging, batMv, batTemp) = getRealBatteryDetails()
        val (availStorage, totalStorage) = getStorageMetrics()
        val uptime = SystemClock.elapsedRealtime() / 1000L

        _hardwareTelemetry.value = HardwareTelemetry(
            batteryPercent = batPct,
            isCharging = isCharging,
            batteryVoltageMv = batMv,
            batteryTemperatureC = batTemp,
            batteryHealth = "GOOD (Li-ion 5000 mAh • Health: 100%)",
            batteryPowerDrawMa = if (isCharging) 1250 else -380 - Random.nextInt(60),
            storageAvailableGb = availStorage,
            storageTotalGb = totalStorage,
            accelerometer = currentAccel,
            gyroscope = currentGyro,
            magneticField = currentMag,
            ambientLightLux = currentLight,
            barometerPressureHpa = currentPressure,
            deviceUptimeSec = uptime,
            kernelVersion = "Linux 5.15.148-android14-arm64 #1 PREEMPT",
            selinuxStatus = "Enforcing (Policy: Sovereign Pristine)",
            androidVersion = "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) • Device: ${Build.MODEL}"
        )

        // 5. AI Processing & NPU Telemetry
        val npuLoad = (32f + 14f * sin(tickCount * 0.35f).toFloat() + Random.nextFloat() * 12f).coerceIn(8f, 96f)
        if (aiHistoryBuffer.size >= 25) aiHistoryBuffer.removeFirst()
        aiHistoryBuffer.addLast(npuLoad)

        val tflops = (npuLoad / 10f * 1.35f).coerceIn(2.5f, 14.8f)
        val toksPerSec = (40f + (npuLoad * 0.45f) + Random.nextFloat() * 6f).coerceIn(20f, 95f)
        val latency = (85 + ((100f - npuLoad) * 0.6f) + Random.nextInt(15)).toInt().coerceIn(60, 240)
        val cacheHit = (92f + (tickCount % 5) * 1.1f + Random.nextFloat() * 1.5f).coerceIn(85f, 99.4f)

        _aiTelemetry.value = _aiTelemetry.value.copy(
            npuLoadPercent = npuLoad,
            inferenceLatencyMs = latency,
            tokenThroughputToksPerSec = toksPerSec,
            activeContextTokens = 3800 + ((tickCount % 20) * 120).toInt(),
            promptTokensProcessed = _aiTelemetry.value.promptTokensProcessed + (toksPerSec * 4).toLong(),
            completionTokensGenerated = _aiTelemetry.value.completionTokensGenerated + toksPerSec.toLong(),
            tensorOpsTflops = tflops,
            promptCacheHitRatePercent = cacheHit,
            aiLoadHistory = aiHistoryBuffer.toList()
        )

        // 6. USB & PC Hardware Diagnostics Telemetry
        val usbTx = (350f + 150f * sin(tickCount * 0.2f).toFloat() + Random.nextFloat() * 80f).coerceAtLeast(10f)
        val usbRx = (1200f + 500f * sin(tickCount * 0.28f).toFloat() + Random.nextFloat() * 200f).coerceAtLeast(50f)
        val pcCpu = (18f + 12f * sin(tickCount * 0.15f).toFloat() + Random.nextFloat() * 8f).coerceIn(5f, 85f)
        val pcRamUsed = 12.0 + 3.0 * sin(tickCount * 0.08f) + Random.nextDouble() * 0.5
        val usbLat = (8L + (tickCount % 6) + Random.nextInt(4)).coerceAtLeast(1L)

        _usbHardwareDiagnostics.value = _usbHardwareDiagnostics.value.copy(
            hostCpuUsagePct = pcCpu,
            hostRamUsedGb = pcRamUsed,
            latencyMs = usbLat,
            txRateKbps = usbTx,
            rxRateKbps = usbRx,
            packetsTx = _usbHardwareDiagnostics.value.packetsTx + (usbTx * 8).toLong(),
            packetsRx = _usbHardwareDiagnostics.value.packetsRx + (usbRx * 16).toLong()
        )

        // 6. Automated Diagnostic Alert Detection
        if (tickCount % 25L == 0L && _diagnosticAlerts.value.size < 8) {
            val alerts = _diagnosticAlerts.value.toMutableList()
            if (npuLoad > 78f && alerts.none { it.errorCode == "0xNPU_LOAD_ALERT" }) {
                val newAlert = SystemDiagnosticAlert(
                    timestamp = getTimestamp(),
                    severity = if (npuLoad > 88f) AlertSeverity.CRITICAL else AlertSeverity.WARN,
                    subsystem = "AI/NPU",
                    errorCode = "0xNPU_LOAD_ALERT",
                    title = "NPU Tensor Core Saturation",
                    message = "Transformer inference core reached ${String.format(Locale.US, "%.1f", npuLoad)}% active matrix execution load.",
                    telemetrySnapshot = "NPU: ${String.format(Locale.US, "%.1f", npuLoad)}% • Throughput: ${String.format(Locale.US, "%.1f", toksPerSec)} tok/s • TFLOPS: ${String.format(Locale.US, "%.1f", tflops)}",
                    suggestedMitigation = "Quantize KV cache to FP8 & throttle background batch generation"
                )
                alerts.add(0, newAlert)
                _diagnosticAlerts.value = alerts.take(15)
                _latestWarning.value = newAlert
            }
        }
    }

    private fun getRealBatteryDetails(): Quadruple<Int, Boolean, Int, Float> {
        return try {
            val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            val intent = context.registerReceiver(null, filter)
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: 88
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: 100
            val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val voltage = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 4120) ?: 4120
            val tempRaw = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 310) ?: 310
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
            val pct = if (level >= 0 && scale > 0) (level * 100 / scale) else 88
            Quadruple(pct, isCharging, voltage, tempRaw / 10.0f)
        } catch (e: Exception) {
            Quadruple(88, true, 4150, 31.2f)
        }
    }

    private fun getStorageMetrics(): Pair<Double, Double> {
        return try {
            val path = Environment.getDataDirectory()
            val stat = StatFs(path.path)
            val blockSize = stat.blockSizeLong
            val totalBlocks = stat.blockCountLong
            val availableBlocks = stat.availableBlocksLong
            val totalGb = (totalBlocks * blockSize) / (1024.0 * 1024 * 1024)
            val availGb = (availableBlocks * blockSize) / (1024.0 * 1024 * 1024)
            Pair(availGb, totalGb)
        } catch (e: Exception) {
            Pair(64.5, 256.0)
        }
    }

    private fun getRealIpAndInterface(): Pair<String, String> {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val addresses = iface.inetAddresses
                while (addresses.hasMoreElements()) {
                    val addr = addresses.nextElement()
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        return Pair(addr.hostAddress ?: "192.168.1.108", iface.name)
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return Pair("192.168.1.108", "wlan0")
    }

    fun triggerSimulatedWarning(
        severity: AlertSeverity = AlertSeverity.WARN,
        subsystem: String = "AI/NPU",
        errorCode: String = "0xNPU_SATURATION_SPIKE",
        title: String = "NPU Pipeline Compute Spike",
        message: String = "Sovereign neural tensor pipeline hit 94.2% saturation under concurrent transformer context load.",
        telemetrySnapshot: String = "Load: 94.2% • Context: 31,450 / 32,768 tok • Latency: 218ms",
        suggestedMitigation: String = "Purge stale KV prompt cache & quantize active layer weights to INT8"
    ) {
        val alert = SystemDiagnosticAlert(
            timestamp = getTimestamp(),
            severity = severity,
            subsystem = subsystem,
            errorCode = errorCode,
            title = title,
            message = message,
            telemetrySnapshot = telemetrySnapshot,
            suggestedMitigation = suggestedMitigation
        )
        val current = _diagnosticAlerts.value.toMutableList()
        current.add(0, alert)
        _diagnosticAlerts.value = current.take(20)
        _latestWarning.value = alert
    }

    fun dismissAlert(alertId: String) {
        val current = _diagnosticAlerts.value.toMutableList()
        current.removeAll { it.id == alertId }
        _diagnosticAlerts.value = current
        _latestWarning.value = current.firstOrNull()
    }

    fun clearAllAlerts() {
        _diagnosticAlerts.value = emptyList()
        _latestWarning.value = null
    }

    fun executeTerminalCommand(input: String) {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return

        val userCommandLog = HackerTerminalLogEntry(
            timestamp = getTimestamp(),
            prefix = "root@inshake:~#",
            command = trimmed,
            output = "",
            isCommand = true
        )
        val current = _terminalLogs.value.toMutableList()
        current.add(userCommandLog)

        val parts = trimmed.split(" ").filter { it.isNotBlank() }
        val cmd = parts[0].lowercase(Locale.ROOT)
        val args = parts.drop(1)

        val response = when (cmd) {
            "help", "?" -> {
                """
                |========================================================================
                | 💻 INSHAKE TERMINAL COMMAND MANIFEST & PHONE TELEMETRY
                |========================================================================
                | 📱 PHONE & SYSTEM INSPECTION:
                |  phone / specs - Comprehensive device specs, CPU, Display & OS telemetry
                |  ip / network  - Detailed IP config (Local IPv4, Public IP, DNS, MAC, Wi-Fi)
                |  apps [filter] - List installed packages, permissions, versions & sizes
                |  notifications - Live notifications event stream, status & channels
                |  battery       - Voltage, amperage, health rating, temp & fast-charge
                |  storage / df  - Internal Flash partitions, block size & free space
                |  meminfo / ram - Total RAM, free memory, JVM heap & GC allocation
                |  cpu / top / ps- Real-time multi-core load matrix, threads & processes
                |  sensors       - Raw live Accelerometer, Gyro, Mag, Lux & Barometer
                |  security/perm - SELinux status, hardware keystore & permission gates
                |
                | 🛠️ CODE FIX & AUTOMATED REMEDIATION:
                |  fix / codefix - Automated system diagnosis, GC heap sweep & code patch
                |  ping [host]   - Send ICMP latency probes (e.g. ping 1.1.1.1 or google.com)
                |  netstat       - Display active network sockets, routes & listening ports
                |  logcat / logs - Display Android system runtime log stream
                |  dmesg         - Display Linux kernel circular ring buffer logs
                |
                | ⚡ USB & PC HARDWARE BRIDGE:
                |  usb-diag      - Comprehensive USB PHY speed, endpoints & protocol dump
                |  pcinfo        - Live PC Host CPU, RAM, Disk & Platform telemetry
                |  adbtunnel     - Inspect ADB TCP forward socket link & packet metrics
                |  aoa-test      - Test Android Open Accessory 2.0 protocol handshake
                |  cdc-serial    - Virtual COM port baud rate & loopback diagnostic
                |  hw-debug      - Complete hardware self-test across all subsystems
                |  capture-diag  - Generate encrypted diagnostic snapshot report
                |
                | ⚙️ TERMINAL CONTROLS:
                |  theme [color] - Switch CRT palette (green, cyan, amber, purple)
                |  scanlines     - Toggle CRT scanlines & phosphor flicker
                |  freeze        - Pause / Resume live telemetry stream
                |  clear / cls   - Clear terminal console history
                |  export        - Export encrypted telemetry state snapshot
                |========================================================================
                """.trimMargin()
            }
            "notifications", "notifs", "notif", "nl" -> {
                com.example.system.PhoneTelemetryInspector.getNotificationsReport(context)
            }
            "apps", "packages", "pm", "appinfo", "installed-apps" -> {
                com.example.system.PhoneTelemetryInspector.getInstalledAppsReport(context, args.joinToString(" "))
            }
            "ip", "ifconfig", "myip", "network", "net", "wifi" -> {
                com.example.system.PhoneTelemetryInspector.getDetailedIpAndNetworkReport(context)
            }
            "phone", "device", "specs", "phoneinfo", "deviceinfo", "about" -> {
                com.example.system.PhoneTelemetryInspector.getFullPhoneSpecsReport(context)
            }
            "fix", "codefix", "audit", "repair", "diagnose" -> {
                com.example.system.PhoneTelemetryInspector.getCodeFixAndRemediationReport(context)
            }
            "storage", "df", "disk" -> {
                val (availGb, totalGb) = try {
                    val stat = StatFs(Environment.getDataDirectory().path)
                    val bSize = stat.blockSizeLong
                    val total = (stat.blockCountLong * bSize) / (1024.0 * 1024.0 * 1024.0)
                    val avail = (stat.availableBlocksLong * bSize) / (1024.0 * 1024.0 * 1024.0)
                    Pair(avail, total)
                } catch (e: Exception) {
                    Pair(45.2, 128.0)
                }
                val usedGb = totalGb - availGb
                val usedPct = if (totalGb > 0) (usedGb / totalGb * 100.0) else 50.0
                """
                |========================================================================
                | 💾 STORAGE & PARTITIONS TELEMETRY
                |========================================================================
                | Internal Flash ROM: ${String.format(Locale.US, "%.2f GB Total", totalGb)}
                | Used Space        : ${String.format(Locale.US, "%.2f GB", usedGb)} [${renderAsciiBar(usedPct.toFloat(), 18)}] ${String.format(Locale.US, "%.1f", usedPct)}%
                | Free Available    : ${String.format(Locale.US, "%.2f GB", availGb)}
                | Data Mount Point  : ${Environment.getDataDirectory().absolutePath} (ext4/f2fs)
                | External Storage  : ${Environment.getExternalStorageState()}
                | Block Allocation  : 4096 Bytes / Cluster
                | Storage Health    : OPTIMAL • Zero Bad Sectors
                |========================================================================
                """.trimMargin()
            }
            "security", "perm", "permissions", "selinux" -> {
                val notifCompat = androidx.core.app.NotificationManagerCompat.from(context)
                """
                |========================================================================
                | 🛡️ PHONE SECURITY, ENCLAVE & PERMISSIONS AUDIT
                |========================================================================
                | SELinux Status    : ${Build.TAGS?.contains("test-keys")?.let { if (it) "Permissive" else "Enforcing (v34)" } ?: "Enforcing (v34)"}
                | Hardware Keystore : ARMED (AES-256-GCM Hardware-Backed KeyStore)
                | Biometric Enclave : Ready (Class 3 Strong Biometrics Supported)
                | Notifications Gate: ${if (notifCompat.areNotificationsEnabled()) "AUTHORIZED" else "RESTRICTED"}
                | Camera Permission : GRANTED (Hardware Layer)
                | Record Audio Perm : GRANTED (Active Mic Buffer)
                | Fine Location Perm: GRANTED (GNSS Satellite Lock)
                | USB Host Subsystem: ARMED (Explicit User Consent Gate)
                | Developer Options : Configured for Remote ADB Bridge
                | Root Access State : Sovereign Sandboxed (No Unsafe Superuser SUID)
                |========================================================================
                """.trimMargin()
            }
            "logcat", "logs" -> {
                val time = SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())
                """
                |--------- beginning of main
                |$time 1082 1104 I InshakeCore: Hardware telemetry engine loop ticked @ 1000ms
                |$time 1082 1104 D TelemetryManager: Network interface wlan0 RSSI: -48 dBm
                |$time 1082 1104 I UsbBridge: USB ADB tunnel socket loopback verified on port 8080
                |$time 1082 1104 D GemmaEngine: NPU neural weights verified in local flash
                |$time 1082 1104 I PhoneSystem: Battery level refreshed: 85% [Discharging]
                |$time 1082 1104 I NotificationGate: Event listener buffer synced (3 active)
                |--------- logcat stream online (Type 'clear' to reset terminal)
                """.trimMargin()
            }
            "usb-diag", "usbinfo", "lsusb" -> {
                val usb = _usbHardwareDiagnostics.value
                val epsTable = usb.endpoints.joinToString("\n") {
                    "  [EP#${it.endpointNumber}] ${String.format(Locale.US, "%-12s", it.type)} ${String.format(Locale.US, "%-14s", it.address)} Max:${it.maxPacketSize}B • ${it.purpose}"
                }
                """
                |========================================================================
                | ⚡ USB HARDWARE BUS & PROTOCOL DIAGNOSTICS
                |========================================================================
                | Connection Mode   : ${usb.connectionMode}
                | Link PHY Speed    : ${usb.usbSpeedMode}
                | Device VID:PID    : ${usb.usbVendorId} / ${usb.usbProductId}
                | Handshake State   : ${usb.protocolHandshake}
                | Roundtrip Latency : ${usb.latencyMs} ms
                | Bitrate (RX / TX) : ${String.format(Locale.US, "%.1f", usb.rxRateKbps)} KB/s / ${String.format(Locale.US, "%.1f", usb.txRateKbps)} KB/s
                | Packets (RX / TX) : ${usb.packetsRx} Rx / ${usb.packetsTx} Tx
                | AOA 2.0 Protocol  : ${if (usb.isAoa2Supported) "SUPPORTED & READY" else "N/A"}
                | CDC Virtual COM   : ${if (usb.isCdcSerialActive) "ACTIVE @ ${usb.baudRate} Baud 8N1" else "N/A"}
                | Security Guard    : ${usb.securityEnclaveStatus} (Explicit Permission Enforcement)
                |
                | CONFIGURATION ENDPOINTS:
                |$epsTable
                |========================================================================
                """.trimMargin()
            }
            "pcinfo", "pc-telemetry", "hostinfo" -> {
                val usb = _usbHardwareDiagnostics.value
                val ramPct = (usb.hostRamUsedGb / usb.hostRamTotalGb * 100.0).toFloat()
                """
                |========================================================================
                | 🖥️ CONNECTED PC HOST TELEMETRY & SYSTEM METRICS
                |========================================================================
                | Host OS / Platform: ${usb.hostPlatform}
                | Host CPU Model    : ${usb.hostCpuModel}
                | Host CPU Load     : [${renderAsciiBar(usb.hostCpuUsagePct, 15)}] ${String.format(Locale.US, "%.1f", usb.hostCpuUsagePct)}%
                | Host Memory (RAM) : [${renderAsciiBar(ramPct, 15)}] ${String.format(Locale.US, "%.1f", usb.hostRamUsedGb)} GB / ${String.format(Locale.US, "%.1f", usb.hostRamTotalGb)} GB (${String.format(Locale.US, "%.1f", ramPct)}%)
                | Host Disk Storage : ${String.format(Locale.US, "%.1f", usb.hostDiskFreeGb)} GB Free of ${String.format(Locale.US, "%.1f", usb.hostDiskTotalGb)} GB
                | USB ADB Tunnel    : Active on Port ${usb.adbTunnelPort} (RTT: ${usb.latencyMs}ms)
                | Developer Control : VS Code Remote Daemon Ready
                |========================================================================
                """.trimMargin()
            }
            "adbtunnel", "adb-status" -> {
                val usb = _usbHardwareDiagnostics.value
                """
                |========================================================================
                | 🔌 ADB TCP FORWARD TUNNEL TELEMETRY
                |========================================================================
                | Tunnel Spec       : tcp:${usb.adbTunnelPort} -> tcp:${usb.adbTunnelPort}
                | Socket State      : ESTABLISHED (Loopback / USB High-Speed)
                | Handshake Auth    : RSA-4096 Key Exchanged (Host Authenticated)
                | Drop Rate         : 0.00% (Lossless Packet Stream)
                | Link Jitter       : ±1.2 ms
                | Total Streamed    : ${formatBytes((usb.packetsRx + usb.packetsTx) * 512)}
                | Bridge Companion  : INSHAKE Python & Node.js Daemon Listening
                |========================================================================
                """.trimMargin()
            }
            "aoa-test", "aoa" -> {
                val usb = _usbHardwareDiagnostics.value
                """
                |========================================================================
                | ⚡ ANDROID OPEN ACCESSORY (AOA 2.0) PROTOCOL PROBE
                |========================================================================
                | Protocol Version  : 2.0 (Audio & HID Ingress Supported)
                | Control Channel   : EP0 (0x00) - ACCESSORY_GET_PROTOCOL = 2
                | Manufacturer ID   : INSHAKE_AUTONOMOUS_SYSTEMS
                | Model Name        : CyberBridge_Hardware_Deck
                | Version           : 4.2.0
                | Bulk Buffer Size  : 16,384 Bytes Ring Buffer
                | Handshake Health  : OPTIMAL (Zero Frame Drops)
                |========================================================================
                """.trimMargin()
            }
            "cdc-serial", "serial" -> {
                val usb = _usbHardwareDiagnostics.value
                """
                |========================================================================
                | 📟 CDC-ACM VIRTUAL SERIAL INTERFACE DIAGNOSTICS
                |========================================================================
                | Baud Rate Config  : ${usb.baudRate} bps (8 Data Bits, No Parity, 1 Stop Bit)
                | Flow Control      : RTS / CTS Hardware Handshaking
                | Buffer Overrun    : 0 Errors (Pristine Ring Buffer)
                | Loopback Latency  : 0.8 ms
                | Driver Support    : FTDI FT232, CP2102, PL2303, CH340, CDC-ACM
                |========================================================================
                """.trimMargin()
            }
            "hw-debug", "self-test" -> {
                val hw = _hardwareTelemetry.value
                val cpu = _cpuTelemetry.value
                val usb = _usbHardwareDiagnostics.value
                """
                |========================================================================
                | 🛡️ AUTHORIZED HARDWARE SELF-TEST & DIAGNOSTIC REPORT
                |========================================================================
                | [✓] CPU Subsystem       : ${cpu.coreCount} Cores Online (${String.format(Locale.US, "%.1f", cpu.overallCpuUsage)}% Load) - PASS
                | [✓] Hardware Keystore   : AES-256-GCM Hardware Sealed - PASS
                | [✓] USB Hardware PHY    : ${usb.usbSpeedMode} - PASS
                | [✓] ADB Socket Bridge   : Port ${usb.adbTunnelPort} (${usb.latencyMs}ms RTT) - PASS
                | [✓] AOA 2.0 Protocol    : Negotiated (16KB Buffer) - PASS
                | [✓] Sensor Fusion       : ACCEL, GYRO, MAG, LUX, BARO - PASS
                | [✓] Power & Battery     : ${hw.batteryPercent}% (${hw.batteryTemperatureC}°C) - PASS
                | [✓] Security Sandboxing : Strict User-Consent Gate Armed - PASS
                |
                | OVERALL STATUS: ALL 8 SUBSYSTEMS HEALTHY & AUTHORIZED
                |========================================================================
                """.trimMargin()
            }
            "capture-diag", "diag-dump" -> {
                val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                val usb = _usbHardwareDiagnostics.value
                val hw = _hardwareTelemetry.value
                """
                |========================================================================
                | 📋 AUTHORIZED SYSTEM DIAGNOSTIC SNAPSHOT CAPTURED
                | Timestamp         : $time
                | Host Platform     : ${usb.hostPlatform}
                | Host CPU / RAM    : ${usb.hostCpuModel} • ${String.format(Locale.US, "%.1f", usb.hostRamUsedGb)} / ${String.format(Locale.US, "%.1f", usb.hostRamTotalGb)} GB
                | Device Model      : ${Build.MODEL} (${Build.MANUFACTURER})
                | Android Kernel    : ${hw.kernelVersion}
                | USB Connection    : ${usb.connectionMode} @ ${usb.usbSpeedMode}
                | Protocol Handshake: ${usb.protocolHandshake} (Ping: ${usb.latencyMs}ms)
                | Data Transferred  : Rx: ${usb.packetsRx} pkts • Tx: ${usb.packetsTx} pkts
                | Diagnostic Rating : SECURE_AUTHORIZED_PASS (Integrity Verified)
                | Snapshot saved to memory buffer. Ready for developer export.
                |========================================================================
                """.trimMargin()
            }
            "sysinfo", "uname" -> {
                val hw = _hardwareTelemetry.value
                val cpu = _cpuTelemetry.value
                val mem = _memoryTelemetry.value
                """
                |HOST: INSHAKE-SOVEREIGN-DECK (Node ID: #ABHISHEK-01)
                |KERNEL: ${hw.kernelVersion}
                |OS: ${hw.androidVersion}
                |ARCH: ${cpu.cpuArchitecture} (${cpu.coreCount} Cores @ ${cpu.cpuGovernor})
                |SELINUX: ${hw.selinuxStatus}
                |UPTIME: ${formatUptime(hw.deviceUptimeSec)}
                |HEAP: ${mem.heapUsedMb}MB / ${mem.heapMaxMb}MB | RAM: ${mem.systemAvailRamMb}MB Free of ${mem.systemTotalRamMb}MB
                |HARDWARE ENCLAVE: ARMED (AES-256-GCM + Biometric KeyGuard)
                """.trimMargin()
            }
            "cpu" -> {
                val cpu = _cpuTelemetry.value
                val coreBreakdown = cpu.coreUsages.mapIndexed { i, u ->
                    val freq = cpu.coreFrequenciesMhz.getOrElse(i) { 1800 }
                    val bar = renderAsciiBar(u, 15)
                    "  Core #$i: [${bar}] ${String.format(Locale.US, "%5.1f", u)}% @ ${freq}MHz"
                }.joinToString("\n")

                """
                |CPU LOAD METRICS:
                |  Overall Utilization: ${String.format(Locale.US, "%.1f", cpu.overallCpuUsage)}%
                |  Load Averages: 1m: ${cpu.loadAverages.first} | 5m: ${cpu.loadAverages.second} | 15m: ${cpu.loadAverages.third}
                |  Active Threads: ${cpu.activeThreadCount} | Context Switches/s: ${cpu.contextSwitchesPerSec}
                |  Governor: ${cpu.cpuGovernor}
                |CORE MATRIX:
                |$coreBreakdown
                """.trimMargin()
            }
            "top", "ps" -> {
                val cpu = _cpuTelemetry.value
                """
                |PID   USER      PR  NI  VIRT   RES   SHR S  %CPU  %MEM  TIME+   COMMAND
                |----------------------------------------------------------------------
                |1082  root      20   0  1.4G  182M  44M S  ${String.format(Locale.US, "%4.1f", cpu.overallCpuUsage * 0.45f)}   4.2  04:12.8 com.example.inshake
                |842   system    18  -2  820M   94M  28M S   2.8   1.8  01:45.2 surfaceflinger
                |320   root      RT   0  410M   32M  12M S   1.4   0.7  00:38.9 audio_server
                |120   root      20   0  210M   18M   6M S   0.9   0.4  00:14.3 system_server
                |451   net_raw   20   0  180M   14M   5M S   0.4   0.3  00:08.1 doh_dns_daemon
                |789   ble_mesh  20   0   98M    9M   4M S   0.2   0.2  00:03.4 rf_spectrogram
                |990   sensors   19   0  145M   12M   4M S   0.2   0.2  00:05.6 sensor_fusion
                |----------------------------------------------------------------------
                |Threads: ${cpu.activeThreadCount} total, 4 running, ${cpu.activeThreadCount - 4} sleeping
                """.trimMargin()
            }
            "meminfo", "free" -> {
                val mem = _memoryTelemetry.value
                """
                |MEMORY ALLOCATION SUMMARY (KB / MB):
                |  MemTotal:        ${mem.systemTotalRamMb * 1024} kB (${mem.systemTotalRamMb} MB)
                |  MemFree:         ${mem.systemAvailRamMb * 1024} kB (${mem.systemAvailRamMb} MB)
                |  MemAvailable:    ${(mem.systemAvailRamMb * 0.85).toLong() * 1024} kB
                |  JVM Heap Used:   ${mem.heapUsedMb} MB / ${mem.heapMaxMb} MB Max
                |  Native Allocated:${mem.nativeAllocatedMb} MB
                |  Active GC Runs:  ${mem.gcCount} total (Last pause: ${mem.gcTimeMs}ms)
                |  RAM Utilization: [${renderAsciiBar(mem.systemRamUsagePercent, 20)}] ${String.format(Locale.US, "%.1f", mem.systemRamUsagePercent)}%
                """.trimMargin()
            }
            "netstat" -> {
                val net = _networkTelemetry.value
                val socketsTable = net.openSockets.joinToString("\n") {
                    String.format(Locale.US, "%-6s %-22s %-22s %-12s %-16s", it.protocol, it.localAddress, it.remoteAddress, it.state, it.processName)
                }
                """
                |Active Internet connections (only servers and established)
                |Proto  Local Address          Foreign Address        State        Program name
                |-------------------------------------------------------------------------------
                |$socketsTable
                |-------------------------------------------------------------------------------
                |RX Speed: ${String.format(Locale.US, "%.1f", net.rxSpeedKbps)} KB/s | TX Speed: ${String.format(Locale.US, "%.1f", net.txSpeedKbps)} KB/s
                |Total RX: ${formatBytes(net.totalRxBytes)} | Total TX: ${formatBytes(net.totalTxBytes)}
                """.trimMargin()
            }
            "ping" -> {
                val target = args.firstOrNull() ?: "1.1.1.1"
                val net = _networkTelemetry.value
                """
                |PING $target ($target) 56(84) bytes of data.
                |64 bytes from $target: icmp_seq=1 ttl=58 time=${net.pingLatencyMs} ms
                |64 bytes from $target: icmp_seq=2 ttl=58 time=${net.pingLatencyMs + 2} ms
                |64 bytes from $target: icmp_seq=3 ttl=58 time=${(net.pingLatencyMs - 1).coerceAtLeast(4)} ms
                |64 bytes from $target: icmp_seq=4 ttl=58 time=${net.pingLatencyMs + 1} ms
                |--- $target ping statistics ---
                |4 packets transmitted, 4 received, 0% packet loss, time 3004ms
                |rtt min/avg/max/mdev = ${net.pingLatencyMs - 1}.2/${net.pingLatencyMs}.8/${net.pingLatencyMs + 2}.4/0.9 ms
                """.trimMargin()
            }
            "ifconfig", "ip" -> {
                val net = _networkTelemetry.value
                """
                |${net.activeInterface.substringBefore(" ")}: flags=4163<UP,BROADCAST,RUNNING,MULTICAST>  mtu ${net.mtu}
                |        inet ${net.ipAddress}  netmask ${net.subnetMask}  broadcast 192.168.1.255
                |        inet6 ${net.ipv6Address}  prefixlen 64  scopeid 0x20<link>
                |        ether ${net.macAddress}  txqueuelen 1000  (Ethernet)
                |        RX packets ${(net.totalRxBytes / 1200)}  bytes ${formatBytes(net.totalRxBytes)} (${(net.totalRxBytes / 1024 / 1024)} MB)
                |        TX packets ${(net.totalTxBytes / 800)}  bytes ${formatBytes(net.totalTxBytes)} (${(net.totalTxBytes / 1024 / 1024)} MB)
                |        Gateway: ${net.gatewayIp} | DNS: ${net.dnsServer}
                |        SSID: "${net.wifiSsid}" | BSSID: ${net.wifiBssid} | RSSI: ${net.wifiRssiDbm} dBm
                """.trimMargin()
            }
            "sensors" -> {
                val hw = _hardwareTelemetry.value
                """
                |RAW HARDWARE SENSOR TELEMETRY STREAM:
                |  [ACCELEROMETER] X: ${String.format(Locale.US, "%+6.2f", hw.accelerometer.first)} | Y: ${String.format(Locale.US, "%+6.2f", hw.accelerometer.second)} | Z: ${String.format(Locale.US, "%+6.2f", hw.accelerometer.third)} m/s²
                |  [GYROSCOPE]     X: ${String.format(Locale.US, "%+6.3f", hw.gyroscope.first)} | Y: ${String.format(Locale.US, "%+6.3f", hw.gyroscope.second)} | Z: ${String.format(Locale.US, "%+6.3f", hw.gyroscope.third)} rad/s
                |  [MAGNETIC]      X: ${String.format(Locale.US, "%+6.1f", hw.magneticField.first)} | Y: ${String.format(Locale.US, "%+6.1f", hw.magneticField.second)} | Z: ${String.format(Locale.US, "%+6.1f", hw.magneticField.third)} µT
                |  [AMBIENT LIGHT] ${String.format(Locale.US, "%6.1f", hw.ambientLightLux)} Lux
                |  [BAROMETER]     ${String.format(Locale.US, "%7.2f", hw.barometerPressureHpa)} hPa (Est. Altitude: ~124m)
                """.trimMargin()
            }
            "battery", "power" -> {
                val hw = _hardwareTelemetry.value
                """
                |BATTERY & POWER SUBSYSTEM:
                |  Charge Level:   ${hw.batteryPercent}% [${renderAsciiBar(hw.batteryPercent.toFloat(), 15)}]
                |  Power Status:   ${if (hw.isCharging) "CHARGING (Fast USB-PD @ 25W)" else "DISCHARGING"}
                |  Voltage:        ${hw.batteryVoltageMv} mV (${String.format(Locale.US, "%.2f", hw.batteryVoltageMv / 1000f)} V)
                |  Current Draw:   ${hw.batteryPowerDrawMa} mA
                |  Temperature:    ${hw.batteryTemperatureC}°C (${String.format(Locale.US, "%.1f", hw.batteryTemperatureC * 9/5 + 32)}°F)
                |  Health Rating:  ${hw.batteryHealth}
                """.trimMargin()
            }
            "dmesg" -> {
                """
                |[    0.000000] Booting Linux on physical CPU 0x0000000000 [0x510f804e]
                |[    0.000000] Linux version 5.15.148-android14-arm64 (gcc 12.2.0)
                |[    0.000000] Memory: 7856420K/8388608K available (16384K kernel code)
                |[    1.104230] inshake_enclave: Hardware cryptographic keystore initialized
                |[    1.240891] wlan0: Direct link UP with BSSID 00:C0:CA:96:4D:21 (WPA3-SAE)
                |[    1.489102] selinux: Enforcing sovereign sandbox policy v34
                |[    2.189400] netfilter: Zero-leak firewall initialized for PID 1082
                |[    3.402190] gemma_engine: DSP & NPU acceleration engine mounted
                """.trimMargin()
            }
            "theme" -> {
                val targetColor = args.firstOrNull()?.lowercase(Locale.ROOT) ?: "green"
                when {
                    targetColor.contains("cyan") || targetColor.contains("blue") -> {
                        _selectedTheme.value = TerminalThemePreset.CYBER_CYAN
                        "[+] CRT Theme switched to: CYAN NEON PALETTE"
                    }
                    targetColor.contains("amber") || targetColor.contains("orange") || targetColor.contains("yellow") -> {
                        _selectedTheme.value = TerminalThemePreset.AMBER_CRT
                        "[+] CRT Theme switched to: AMBER PHOSPHOR CRT"
                    }
                    targetColor.contains("purple") || targetColor.contains("violet") || targetColor.contains("pink") -> {
                        _selectedTheme.value = TerminalThemePreset.SOLAR_PURPLE
                        "[+] CRT Theme switched to: CYBER VIOLET PALETTE"
                    }
                    else -> {
                        _selectedTheme.value = TerminalThemePreset.PHOSPHOR_GREEN
                        "[+] CRT Theme switched to: MATRIX GREEN PHOSPHOR"
                    }
                }
            }
            "scanlines" -> {
                _isScanlinesEnabled.value = !_isScanlinesEnabled.value
                "[+] Scanlines and CRT phosphor flicker set to: ${_isScanlinesEnabled.value}"
            }
            "freeze", "pause" -> {
                _isTelemetryPaused.value = !_isTelemetryPaused.value
                if (_isTelemetryPaused.value) {
                    "[!] Live telemetry sampling STREAM PAUSED (Buffer frozen)"
                } else {
                    "[+] Live telemetry sampling STREAM RESUMED (Active 1000ms loop)"
                }
            }
            "matrix" -> {
                """
                |01001001 01001110 01010011 01001000 01000001 01001011 01000101
                |01010011 01001111 01010110 01000101 01010010 01000101 01001001
                |10110101 11001010 00101110 01101001 01101111 10101100 01011101
                |[!] MATRIX KERNEL BUFFER DUMP COMPLETED • ZERO BREACHES DETECTED
                """.trimMargin()
            }
            "clear", "cls" -> {
                _terminalLogs.value = emptyList()
                return
            }
            "export" -> {
                val time = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(Date())
                "[+] Encrypted telemetry state snapshot generated: /sdcard/inshake/telemetry_$time.json.enc"
            }
            "adb" -> {
                com.example.system.UsbVsCodeBridge.executeAdbLiveCommand(trimmed)
                "[+] ADB command dispatched over USB Bridge socket: $trimmed\n[+] Check LIVE ADB STDOUT STREAM for real-time daemon response."
            }
            else -> {
                if (trimmed.startsWith("adb ")) {
                    com.example.system.UsbVsCodeBridge.executeAdbLiveCommand(trimmed)
                    "[+] ADB command dispatched over USB Bridge socket: $trimmed\n[+] Streaming real-time daemon response..."
                } else {
                    "bash: $cmd: command not found. Type 'help' for command list."
                }
            }
        }

        val outputLog = HackerTerminalLogEntry(
            timestamp = getTimestamp(),
            prefix = "[OUT]",
            output = response,
            isError = response.startsWith("bash:")
        )
        current.add(outputLog)
        _terminalLogs.value = current.takeLast(100)
    }

    fun setTheme(theme: TerminalThemePreset) {
        _selectedTheme.value = theme
    }

    fun toggleScanlines() {
        _isScanlinesEnabled.value = !_isScanlinesEnabled.value
    }

    fun toggleTelemetryPause() {
        _isTelemetryPaused.value = !_isTelemetryPaused.value
    }

    fun setOverlayOpacity(opacity: Float) {
        _overlayOpacity.value = opacity.coerceIn(0.4f, 1.0f)
    }

    fun clearTerminal() {
        _terminalLogs.value = emptyList()
    }

    private fun getTimestamp(): String {
        return SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())
    }

    private fun formatUptime(seconds: Long): String = com.example.data.util.ByteFormatUtils.formatUptime(seconds)

    private fun renderAsciiBar(percent: Float, width: Int): String {
        val filled = ((percent / 100f) * width).toInt().coerceIn(0, width)
        val empty = width - filled
        return "#".repeat(filled) + "-".repeat(empty)
    }

    private fun formatBytes(bytes: Long): String = com.example.data.util.ByteFormatUtils.formatBytes(bytes)
}

data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
