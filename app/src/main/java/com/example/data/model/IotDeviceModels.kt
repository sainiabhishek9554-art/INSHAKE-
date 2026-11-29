package com.example.data.model

enum class IotDeviceType {
    SMART_LIGHT,
    SMART_TV,
    THERMOSTAT,
    SMART_PLUG,
    SECURITY_CAM,
    SPEAKER
}

data class SmartIotDevice(
    val id: String,
    val name: String,
    val location: String, // e.g., "Living Room", "Workstation", "Bedroom"
    val type: IotDeviceType,
    val isOnline: Boolean = true,
    val isPoweredOn: Boolean = false,
    val primaryValueStr: String = "", // e.g., "75% Brightness", "21°C", "142 Watts"
    val secondaryValueStr: String = "", // e.g., "Cyan RGB", "HDMI 1", "Cooling Mode"
    val levelValue: Int = 80, // e.g., Brightness 80%, Vol 80%, Temp 21
    val ipAddress: String = "192.168.1.100",
    val signalStrengthDbm: Int = -52
)

data class LivePerformanceMetrics(
    val cpuUsagePercent: Int = 18,
    val ramUsageMb: Int = 3480,
    val ramTotalMb: Int = 6144,
    val wifiDownMbps: Float = 142.5f,
    val wifiUpMbps: Float = 48.2f,
    val batteryTempCelsius: Float = 31.4f,
    val renderFps: Int = 60,
    val gpuLoadPercent: Int = 22
)
