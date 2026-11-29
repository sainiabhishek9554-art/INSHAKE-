package com.example.data.model

data class WifiSignalTelemetry(
    val ssid: String = "Unknown",
    val bssid: String = "00:00:00:00:00:00",
    val rssiDbm: Int = -127,
    val signalLevelPercent: Int = 0,
    val frequencyMhz: Int = 0,
    val channel: Int = 0,
    val band: String = "Unknown",
    val linkSpeedMbps: Int = 0,
    val wifiStandard: String = "Wi-Fi",
    val ipAddress: String = "0.0.0.0",
    val subnetMask: String = "255.255.255.0",
    val gatewayIp: String = "0.0.0.0",
    val dnsServers: List<String> = emptyList(),
    val dhcpServer: String = "0.0.0.0",
    val isConnected: Boolean = false,
    val channelCrowdingScore: Int = 15,
    val channelRecommendation: String = "Optimal",
    val signalQualityRating: String = "EXCELLENT",
    val snrDb: Int = 42
)

data class WifiChannelInfo(
    val channel: Int,
    val frequencyMhz: Int,
    val band: String,
    val activeApCount: Int = 0,
    val congestionLevel: CongestionLevel = CongestionLevel.LOW,
    val isRecommended: Boolean = false
)

enum class CongestionLevel {
    LOW, MEDIUM, HIGH, CROWDED
}

data class DiscoveredHost(
    val ip: String,
    val hostname: String = "",
    val macAddress: String = "N/A",
    val vendor: String = "Unknown Vendor",
    val pingLatencyMs: Long = 0,
    val isReachable: Boolean = true,
    val deviceType: DeviceType = DeviceType.UNKNOWN,
    val openPorts: List<Int> = emptyList()
)

enum class DeviceType {
    ROUTER, WORKSTATION, MOBILE, SERVER, PRINTER, SMART_IOT, STREAMER, UNKNOWN
}

data class MdnsServiceInfo(
    val serviceName: String,
    val serviceType: String,
    val hostAddress: String,
    val port: Int,
    val domain: String = "local.",
    val attributes: Map<String, String> = emptyMap()
)

data class PortScanResult(
    val port: Int,
    val serviceName: String,
    val transport: String = "TCP",
    val status: PortState,
    val riskLevel: RiskLevel = RiskLevel.SAFE,
    val description: String = ""
)

enum class PortState {
    OPEN, CLOSED, FILTERED
}

enum class RiskLevel {
    SAFE, INFO, LOW, MEDIUM, HIGH, CRITICAL
}

data class WhoisAsnRecord(
    val query: String,
    val ip: String = "",
    val asn: String = "",
    val asnOrg: String = "",
    val hostname: String = "",
    val isp: String = "",
    val city: String = "",
    val region: String = "",
    val country: String = "",
    val countryCode: String = "",
    val cidr: String = "",
    val abuseEmail: String = "",
    val registry: String = "",
    val reverseDns: String = "",
    val queryTimeMs: Long = 0,
    val isSuccess: Boolean = true,
    val rawOutput: String = ""
)

data class DnsRecordEntry(
    val recordType: String,
    val host: String,
    val value: String,
    val ttl: Long = 300,
    val priority: Int = 0,
    val status: String = "NOERROR"
)

data class SslCertificateReport(
    val domain: String,
    val port: Int = 443,
    val isValid: Boolean = true,
    val subjectCn: String = "",
    val subjectOrg: String = "",
    val issuerCn: String = "",
    val issuerOrg: String = "",
    val validFrom: String = "",
    val validTo: String = "",
    val daysRemaining: Long = 0,
    val signatureAlgorithm: String = "",
    val keyTypeAndSize: String = "",
    val sanList: List<String> = emptyList(),
    val tlsVersion: String = "",
    val cipherSuite: String = "",
    val isSelfSigned: Boolean = false,
    val isExpired: Boolean = false,
    val securityRating: String = "A+"
)

data class ActiveSocketInfo(
    val protocol: String,
    val localAddress: String,
    val localPort: Int,
    val remoteAddress: String,
    val remotePort: Int,
    val state: String,
    val isSuspicious: Boolean = false,
    val serviceTag: String = ""
)

data class BandwidthInterfaceStats(
    val rxBytes: Long = 0,
    val txBytes: Long = 0,
    val rxSpeedKbps: Double = 0.0,
    val txSpeedKbps: Double = 0.0,
    val interfaceName: String = "wlan0",
    val isWifi: Boolean = true,
    val isCellular: Boolean = false,
    val isVpnActive: Boolean = false,
    val isMetered: Boolean = false,
    val isInternetValidated: Boolean = true
)

data class DnsCaptiveSecurityAudit(
    val captivePortalDetected: Boolean = false,
    val captiveRedirectUrl: String? = null,
    val dnsHijackDetected: Boolean = false,
    val localDnsResolvedIp: String = "",
    val trustedDohResolvedIp: String = "",
    val probeLatencyMs: Long = 0,
    val tamperingScore: Int = 0,
    val securityStatus: String = "CLEAN (Encrypted Direct Route)",
    val isDnsSecSupported: Boolean = true
)
