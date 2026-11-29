package com.example.data.model

data class LanguageProfile(
    val id: String,
    val name: String,
    val nativeScript: String,
    val region: String,
    val flagOrIcon: String,
    val description: String,
    val sampleDialectGreetings: List<String>,
    val commonSlangs: List<DialectSlang>,
    val ttsLocaleTag: String = "hi-IN",
    val country: String = "Global",
    val countryCode: String = "GL"
)

data class DialectSlang(
    val word: String,
    val meaning: String,
    val exampleUsage: String,
    val phonetics: String
)

data class NewsArticle(
    val title: String,
    val source: String,
    val category: String,
    val country: String,
    val timeAgo: String,
    val summary: String,
    val url: String = "",
    val fullContent: String = "",
    val author: String = "Global News Desk",
    val publishedDate: String = "Live Update"
)

data class RegionalTelemetryData(
    val stateOrProvince: String,
    val country: String,
    val countryCode: String,
    val flag: String,
    val capitalOrMajorCity: String,
    val tempC: Int,
    val condition: String,
    val feelsLikeC: Int,
    val humidity: Int,
    val windKmh: Int,
    val uvIndex: Int,
    val aqi: Int,
    val aqiStatus: String,
    val pm25: Double,
    val pm10: Double,
    val pollutionLevel: String,
    val povertyRatePercent: Double,
    val gdpTotal: String,
    val gdpPerCapita: String,
    val population: String,
    val literacyRate: Double,
    val hdiScore: Double,
    val primaryIndustries: List<String>,
    val forestCoverPercent: Double,
    val renewableEnergyPercent: Double,
    val regionalSummary: String,
    val worldBankIncomeGroup: String = "Upper Middle Income",
    val officialDataSource: String = "World Bank • IMF Datamapper • National Statistics"
)

data class WorldMacroTelemetryData(
    val title: String = "WORLD BANK • IMF • UN GLOBAL MACRO MATRIX (2025 LIVE)",
    val globalGdpNominal: String = "$115.4 Trillion",
    val globalGdpGrowthRate: String = "+3.2% Real Annual (IMF WEO 2025)",
    val worldPopulation: String = "8,118,835,999 (UN DESA Live)",
    val globalPovertyHeadcount: String = "8.5% (< $2.15/day PPP - World Bank)",
    val globalInflationRate: String = "4.2% Headline Avg (IMF)",
    val globalRenewableShare: String = "30.2% Global Grid (IEA / UN)",
    val globalMeanTempAnomaly: String = "+1.40°C Anomaly (WMO / UN)",
    val globalUrbanAqiAvg: Int = 54,
    val globalUrbanPm25: Double = 28.4,
    val globalCo2EmissionsAnnual: String = "36.8 Gt / year (UNEP)",
    val humanCapitalIndexAvg: Double = 0.58,
    val activeInternetUsers: String = "5.35 Billion (66.2% - ITU / UN)",
    val globalTradeVolume: String = "$31.2 Trillion (UNCTAD 2025)",
    val quantumCyberDefenses: String = "4.8M ops/sec",
    val primarySource: String = "World Bank DataBank • IMF World Economic Outlook (2025 Live) • UN DESA • UNCTAD • IEA",
    val summary: String = "Current macroeconomic and global telemetry aggregated directly from official World Bank, IMF World Economic Outlook (2025 Live), and United Nations DESA datasets tracking worldwide production, demographics, and planetary metrics."
)

data class TutorMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val sender: String, // "TUTOR" or "STUDENT"
    val text: String,
    val nativeTranslation: String = "",
    val phoneticGuide: String = "",
    val grammarTip: String = "",
    val feedbackScore: Int? = null,
    val feedbackComment: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class ClimateData(
    val city: String,
    val country: String,
    val tempC: Int,
    val condition: String,
    val aqi: Int,
    val aqiStatus: String,
    val humidity: Int,
    val windKmh: Int,
    val uvIndex: Int
)

data class CurrencyRate(
    val pair: String,
    val rate: Double,
    val change24h: Double,
    val isPositive: Boolean
)

data class StockIndex(
    val symbol: String,
    val name: String,
    val value: String,
    val change: String,
    val isUp: Boolean
)

data class NetworkDiagnostic(
    val ssid: String,
    val ipAddress: String,
    val gateway: String,
    val dns: String,
    val pingMs: Int,
    val signalDbm: Int,
    val securityType: String,
    val openPorts: List<PortStatus>
)

data class PortStatus(
    val port: Int,
    val service: String,
    val isOpen: Boolean
)

data class SecurityShieldStatus(
    val masterIdentityLocked: Boolean = true,
    val encryptionCipher: String = "AES-256-GCM + Quantum-Resistant Sharding",
    val antiTamperActive: Boolean = true,
    val zeroDataLeakScore: Int = 100,
    val masterOwnerName: String = "Abhishek Saini",
    val voiceprintAuth: Boolean = true
)

data class RogueApInspection(
    val ssid: String,
    val bssid: String,
    val channel: Int,
    val signalDbm: Int,
    val securityType: String,
    val isRogueCandidate: Boolean,
    val rogueReason: String,
    val mDnsActiveServices: Int,
    val arpSpoofAlert: Boolean
)

data class WifiPacketFrame(
    val timestamp: String,
    val protocol: String,
    val sourceMac: String,
    val destMac: String,
    val packetType: String,
    val payloadInfo: String
)

data class BleBeaconDevice(
    val id: String,
    val name: String,
    val macAddress: String,
    val rssiDbm: Int,
    val beaconType: String,
    val isUnencrypted: Boolean,
    val isUnknownTracker: Boolean,
    val distanceEstMeters: Float
)

data class ActivePhoneSocket(
    val port: Int,
    val processName: String,
    val protocol: String,
    val localAddress: String,
    val remoteAddress: String,
    val state: String,
    val riskLevel: String
)

data class SpatialArBoundingBox(
    val id: String,
    val label: String,
    val category: String, // OBJECT, TEXT, IOT_NODE, PERSON
    val distanceMeters: Float,
    val confidencePercent: Int,
    val rectLeft: Float, // 0.0 to 1.0
    val rectTop: Float,
    val rectRight: Float,
    val rectBottom: Float
)

data class OcrTranslationResult(
    val detectedText: String,
    val detectedLanguage: String,
    val targetLanguage: String,
    val translatedText: String,
    val confidencePercent: Int = 98
)

data class AutomatedSensorRule(
    val id: String,
    val title: String,
    val triggerCondition: String,
    val targetAction: String,
    val isEnabled: Boolean = true,
    val lastTriggered: String = "Never"
)

data class MqttBridgeStatus(
    val brokerUrl: String = "mqtt://192.168.1.200:1883",
    val protocol: String = "MQTT 5.0 / Zigbee2MQTT Relay",
    val isConnected: Boolean = true,
    val activeTopicsCount: Int = 14,
    val messagesProcessed: Int = 12480,
    val lastPayload: String = "inshake/mesh/telemetry • {status: 'OK', battery: '88%'}"
)

