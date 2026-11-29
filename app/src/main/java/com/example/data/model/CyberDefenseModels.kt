package com.example.data.model

enum class ThreatSeverity(val label: String, val levelNumber: Int) {
    CRITICAL("CRITICAL THREAT", 1),
    HIGH("HIGH ALERT", 2),
    MEDIUM("SUSPICIOUS", 3),
    LOW("INFORMATIONAL", 4)
}

enum class ThreatCategory(val title: String, val iconTag: String) {
    UNAUTHORIZED_SOCKET("Open Socket Anomaly", "socket"),
    WIFI_HANDSHAKE_TAMPER("Wi-Fi Handshake Tamper", "handshake"),
    TRAFFIC_SPIKE("Covert Traffic Burst", "traffic"),
    BEACON_SPOOF("BLE Beacon Spoofing", "beacon"),
    ROGUE_AP("Rogue Evil Twin AP", "rogue_ap")
}

data class HeuristicThreatItem(
    val id: String,
    val title: String,
    val category: ThreatCategory,
    val severity: ThreatSeverity,
    val description: String,
    val sourceAddress: String,
    val targetInterface: String,
    val timestamp: String,
    val isMitigated: Boolean = false,
    val mitigationAction: String,
    val confidenceScore: Int
)

enum class DefconLevel(
    val levelNumber: Int,
    val label: String,
    val statusText: String,
    val colorHex: Long
) {
    DEFCON_1(1, "DEFCON 1", "MAXIMUM HARDENING - ACTIVE INTRUSION MITIGATED", 0xFFFF2A6D),
    DEFCON_2(2, "DEFCON 2", "HIGH THREAT - MULTIPLE UNVERIFIED PROBES", 0xFFFF8C00),
    DEFCON_3(3, "DEFCON 3", "ELEVATED ALERT - ACTIVE HEURISTICS INSPECTING", 0xFFFFE600),
    DEFCON_4(4, "DEFCON 4", "GUARDED STATE - BACKGROUND PROTOCOLS NOMINAL", 0xFF00F0FF),
    DEFCON_5(5, "DEFCON 5", "SECURE MESH - ALL NODES PRISTINE", 0xFF00FF66)
}

data class DefenseMatrixNode(
    val id: String,
    val name: String,
    val status: String, // HARDENED, WATCHING, WARNING, QUARANTINED
    val integrityPercent: Int,
    val anomalyCount: Int,
    val metricSummary: String
)

data class PanicLockdownState(
    val isPanicLockdownActive: Boolean = false,
    val lastLockdownTimestamp: String = "",
    val clearedClipboard: Boolean = false,
    val droppedCaches: Boolean = false,
    val killedAppsCount: Int = 0,
    val stealthRadioEngaged: Boolean = false,
    val lockdownTriggerReason: String = ""
)

data class TrafficSpikeMetrics(
    val currentRateKbps: Float = 142.5f,
    val baselineRateKbps: Float = 64.0f,
    val peakSpikeKbps: Float = 1850.0f,
    val isSpikeActive: Boolean = false,
    val anomalousPort: Int = 4444,
    val anomalyProtocol: String = "RAW_UDP_BURST",
    val remoteHost: String = "198.51.100.42"
)

enum class RfBandType(
    val label: String,
    val startFreqMhz: Float,
    val endFreqMhz: Float,
    val description: String,
    val defaultChannels: List<String>
) {
    BLE_2_4_GHZ(
        "BLE 2.4 GHz",
        2402f,
        2480f,
        "Bluetooth Low Energy 40 channels (Adv Ch 37, 38, 39)",
        listOf("Ch 37 (2402M)", "Ch 38 (2426M)", "Ch 39 (2480M)", "Data Ch 12 (2428M)")
    ),
    WIFI_2_4_GHZ(
        "Wi-Fi 2.4 GHz",
        2412f,
        2472f,
        "802.11 b/g/n/ax ISM Channels 1 to 13 (20 MHz channels)",
        listOf("Ch 1 (2412M)", "Ch 6 (2437M)", "Ch 11 (2462M)")
    ),
    WIFI_5_GHZ(
        "Wi-Fi 5 GHz",
        5180f,
        5825f,
        "802.11 a/n/ac/ax UNII-1/2/3 High-Throughput Spectrum",
        listOf("Ch 36 (5180M)", "Ch 48 (5240M)", "Ch 149 (5745M)", "Ch 161 (5805M)")
    ),
    CELLULAR_LTE_5G(
        "Cellular Sub-6",
        700f,
        3800f,
        "Carrier Telemetry LTE B1/B3/B7/B28 & 5G NR n78",
        listOf("LTE B1 (2100M)", "LTE B3 (1800M)", "LTE B7 (2600M)", "5G n78 (3500M)")
    ),
    SUB_GHZ_ISM(
        "Sub-GHz ISM",
        410f,
        940f,
        "Sub-GHz LoRa / Key Fobs / Smart Meters / Sensors",
        listOf("433.92 MHz", "868.30 MHz", "915.00 MHz")
    )
}

data class RfSignalPeak(
    val frequencyMhz: Float,
    val signalPowerDbm: Float,
    val label: String,
    val band: RfBandType,
    val protocol: String
)

data class BleBeaconSpoofReport(
    val id: String,
    val name: String,
    val macAddress: String,
    val rssiDbm: Int,
    val beaconType: String,
    val isSpoofed: Boolean,
    val spoofIndicators: List<String>,
    val radarAngleDeg: Float,
    val calculatedDistanceM: Float,
    val threatRating: ThreatSeverity
)

data class RogueApAlert(
    val id: String,
    val ssid: String,
    val bssid: String,
    val channel: Int,
    val signalDbm: Int,
    val securityType: String,
    val isEvilTwin: Boolean,
    val isCaptivePortalTrap: Boolean,
    val isBssDuplicate: Boolean,
    val targetLegitSsid: String,
    val legitBssid: String,
    val riskScore: Int,
    val isQuarantined: Boolean = false,
    val alertDetails: String
)

enum class LogThreatType(val label: String, val badgeColor: Long) {
    ALL("All Events", 0xFF00F0FF),
    IDS_INTRUSION("IDS Intrusion", 0xFFFF2A6D),
    SIGNAL_SPIKE("Signal Spike", 0xFFFF8C00),
    DEFENSE_ACTION("Defense Action", 0xFF00FF66),
    ROGUE_AP("Rogue AP", 0xFFFF0055),
    BEACON_SPOOF("BLE Spoof", 0xFFA020F0),
    SOCKET_ANOMALY("Socket Anomaly", 0xFFFFE600)
}

data class SystemSecurityLogEntry(
    val id: String,
    val timestamp: String,
    val rawTimestampEpoch: Long = System.currentTimeMillis(),
    val threatType: LogThreatType,
    val severity: ThreatSeverity,
    val title: String,
    val detail: String,
    val source: String,
    val target: String,
    val automatedActionTaken: String,
    val isActionSuccessful: Boolean = true
)

data class PacketInspectionStats(
    val packetsInspectedTotal: Long = 1845920L,
    val packetsPerSecond: Int = 2450,
    val throughputMbps: Float = 48.6f,
    val anomalousPacketsDropped: Int = 142,
    val activeRulesCount: Int = 384,
    val deepInspectionStatus: String = "ACTIVE (EBPF Kernel Filter)"
)

enum class ProximityDeviceType(val label: String, val iconEmoji: String, val badgeColorHex: Long) {
    BLE_TRACKER("BLE Tracker", "🏷️", 0xFFFF8C00),
    BLE_SPAMMER("BLE Spammer", "🚨", 0xFFFF2A2A),
    BLE_SENSOR("BLE Sensor", "📶", 0xFF00FF66),
    WIFI_ROGUE("Rogue AP", "⚠️", 0xFFFF0055),
    WIFI_LEGIT("Wi-Fi AP", "📡", 0xFF00F0FF),
    IOT_MESH("IoT Mesh", "💡", 0xFF38BDF8),
    SUB_GHZ_RF("Sub-GHz RF", "📻", 0xFFD946EF)
}

enum class ProximityRadarFilter(val label: String) {
    ALL("All Devices"),
    THREATS_ONLY("Threats & Spoofs"),
    BLE_ONLY("BLE Beacons"),
    WIFI_ONLY("Wi-Fi & APs"),
    IOT_ONLY("IoT Nodes")
}

data class ProximitySignalDevice(
    val id: String,
    val name: String,
    val macOrBssid: String,
    val deviceType: ProximityDeviceType,
    val rssiDbm: Int,
    val baseDistanceMeters: Float,
    val relativeBearingDeg: Float,
    val frequencyMhz: Float,
    val protocol: String,
    val isThreat: Boolean,
    val isSpoofed: Boolean,
    val threatSeverity: ThreatSeverity,
    val threatDescription: String,
    val txPowerDbm: Int = -59,
    val signalJitterPercent: Int = 4,
    val lastSeenTimestamp: Long = System.currentTimeMillis()
)

enum class GeospatialThreatType(val label: String, val iconEmoji: String, val badgeColorHex: Long) {
    ROGUE_AP("Rogue Wi-Fi AP", "⚠️", 0xFFFF0055),
    EVIL_TWIN("Evil Twin AP", "👥", 0xFFFF2A2A),
    CAPTIVE_PORTAL("Captive Portal Honeypot", "🪤", 0xFFFF8C00),
    IMSI_CATCHER("Stingray / IMSI Catcher", "🗼", 0xFFFF1744),
    BLE_SPOOFER("BLE Beacon Spoofer", "🏷️", 0xFFA020F0),
    DEAUTH_FLOODER("Deauth Jammer Emitter", "💥", 0xFFFF5252),
    UNENCRYPTED_PROBE("Sniffer Probe Station", "🛰️", 0xFF00F0FF),
    SUB_GHZ_ANOMALY("Sub-GHz RF Hopper", "📻", 0xFFD946EF)
}

enum class HeatmapFilterMode(val label: String, val iconEmoji: String) {
    ALL("All RF Threats", "🌐"),
    ROGUE_APS_ONLY("Rogue APs & Evil Twins", "⚠️"),
    BLE_SPOOFS_ONLY("BLE Spoofers", "🏷️"),
    CELL_IMSI_ONLY("Cellular & IMSI", "🗼"),
    CRITICAL_ONLY("DEFCON 1 Critical", "🚨")
}

enum class MapGridZoomLevel(val label: String, val radiusMeters: Float, val gridStepDeg: Double) {
    TACTICAL("500m Tactical", 500f, 0.0015),
    SECTOR("2km Sector", 2000f, 0.006),
    METRO("10km Metro", 10000f, 0.03),
    REGIONAL("50km Regional", 50000f, 0.15)
}

enum class DefenseMatrixViewMode(val label: String, val iconEmoji: String) {
    RADAR_TOPOLOGY("Hex Defense Radar", "🕸️"),
    GEOSPATIAL_HEATMAP("Geospatial Threat Heatmap", "🛰️"),
    DUAL_SPLIT("Dual Matrix HUD", "⊞")
}

data class GeospatialThreatNode(
    val id: String,
    val name: String,
    val threatType: GeospatialThreatType,
    val bssidOrMac: String,
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Double = 14.5,
    val signalPowerDbm: Int,
    val frequencyMhz: Float,
    val channel: Int? = null,
    val threatSeverity: ThreatSeverity,
    val threatScore: Int,
    val radiusMeters: Float,
    val description: String,
    val defenseRecommendation: String,
    val isQuarantined: Boolean = false,
    val isMitigated: Boolean = false,
    val sectorGridCode: String,
    val lastDetectedEpoch: Long = System.currentTimeMillis()
)


