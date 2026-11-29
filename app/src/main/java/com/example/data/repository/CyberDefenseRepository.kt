package com.example.data.repository

import com.example.data.model.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

object CyberDefenseRepository {

    private fun getCurrentTimestamp(): String {
        return SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())
    }

    fun getInitialHeuristicThreats(): List<HeuristicThreatItem> {
        val now = getCurrentTimestamp()
        return listOf(
            HeuristicThreatItem(
                id = "threat_sock_1",
                title = "Unauthorized Reverse Shell Port Binding",
                category = ThreatCategory.UNAUTHORIZED_SOCKET,
                severity = ThreatSeverity.CRITICAL,
                description = "Unidentified daemon listening on 0.0.0.0:4444 with established egress socket to unknown external IP 198.51.100.42.",
                sourceAddress = "127.0.0.1:4444",
                targetInterface = "wlan0 (Outbound UDP)",
                timestamp = now,
                isMitigated = false,
                mitigationAction = "Force terminate socket & bind iptables DROP rule",
                confidenceScore = 96
            ),
            HeuristicThreatItem(
                id = "threat_handshake_1",
                title = "WPA2 4-Way Handshake Sniffing & Deauth Flood",
                category = ThreatCategory.WIFI_HANDSHAKE_TAMPER,
                severity = ThreatSeverity.HIGH,
                description = "802.11 Deauthentication burst (42 frames/sec) detected on BSSID 4A:2B:11:88:99:FF targeting current subnet to force EAPOL re-authentication.",
                sourceAddress = "4A:2B:11:88:99:FF",
                targetInterface = "wlan0 (Monitor Mode)",
                timestamp = now,
                isMitigated = false,
                mitigationAction = "Enforce 802.11w Protected Management Frames (PMF) & ignore deauth",
                confidenceScore = 91
            ),
            HeuristicThreatItem(
                id = "threat_traffic_1",
                title = "Anomalous Background Outbound Data Burst",
                category = ThreatCategory.TRAFFIC_SPIKE,
                severity = ThreatSeverity.HIGH,
                description = "Unprompted traffic burst of 1,850 Kbps over raw UDP packet stream during idle screen state. Baseline expected: < 64 Kbps.",
                sourceAddress = "192.168.1.108:52119",
                targetInterface = "rmnet_data0 / Cellular",
                timestamp = now,
                isMitigated = false,
                mitigationAction = "Engage Stealth Radio Quarantine & flush active socket cache",
                confidenceScore = 88
            ),
            HeuristicThreatItem(
                id = "threat_beacon_1",
                title = "Cloned Proximity Beacon Signature Anomaly",
                category = ThreatCategory.BEACON_SPOOF,
                severity = ThreatSeverity.MEDIUM,
                description = "BLE beacon advertising Apple AirTag Proximity Payload with randomized rotating MAC frequency exceeding 18 shifts/minute.",
                sourceAddress = "7A:12:F4:EE:33:11",
                targetInterface = "bluetooth0 (BLE Advertisements)",
                timestamp = now,
                isMitigated = false,
                mitigationAction = "Blacklist spoofed MAC payload in BLE spatial filter",
                confidenceScore = 84
            ),
            HeuristicThreatItem(
                id = "threat_rogue_1",
                title = "Evil Twin Rogue AP with BSSID Duplication",
                category = ThreatCategory.ROGUE_AP,
                severity = ThreatSeverity.HIGH,
                description = "Open network broadcasting SSID 'INSHAKE-SECURE-MESH-5G' on Channel 6 with unencrypted beacon frames. Legitimate mesh is WPA3 Enterprise on Channel 36.",
                sourceAddress = "BSSID 4A:2B:11:88:99:FF",
                targetInterface = "wlan0 (Beacon Frame Auditor)",
                timestamp = now,
                isMitigated = false,
                mitigationAction = "Block connection candidate & deploy rogue AP warning alert",
                confidenceScore = 98
            )
        )
    }

    fun computeDefconLevel(threats: List<HeuristicThreatItem>): DefconLevel {
        val unmitigated = threats.filter { !it.isMitigated }
        val hasCritical = unmitigated.any { it.severity == ThreatSeverity.CRITICAL }
        val highCount = unmitigated.count { it.severity == ThreatSeverity.HIGH }
        val totalUnmitigated = unmitigated.size

        return when {
            hasCritical || highCount >= 2 -> DefconLevel.DEFCON_1
            highCount >= 1 || totalUnmitigated >= 3 -> DefconLevel.DEFCON_2
            totalUnmitigated >= 2 -> DefconLevel.DEFCON_3
            totalUnmitigated >= 1 -> DefconLevel.DEFCON_4
            else -> DefconLevel.DEFCON_5
        }
    }

    fun getDefenseMatrixNodes(threats: List<HeuristicThreatItem>): List<DefenseMatrixNode> {
        val unmitigated = threats.filter { !it.isMitigated }

        val socketThreats = unmitigated.count { it.category == ThreatCategory.UNAUTHORIZED_SOCKET }
        val handshakeThreats = unmitigated.count { it.category == ThreatCategory.WIFI_HANDSHAKE_TAMPER }
        val trafficThreats = unmitigated.count { it.category == ThreatCategory.TRAFFIC_SPIKE }
        val beaconThreats = unmitigated.count { it.category == ThreatCategory.BEACON_SPOOF }
        val rogueThreats = unmitigated.count { it.category == ThreatCategory.ROGUE_AP }

        return listOf(
            DefenseMatrixNode(
                id = "node_socket",
                name = "SOCKET FIREWALL SENTRY",
                status = if (socketThreats > 0) "WARNING" else "HARDENED",
                integrityPercent = if (socketThreats > 0) 65 else 100,
                anomalyCount = socketThreats,
                metricSummary = if (socketThreats > 0) "1 Rogue port 4444 flagged" else "All 6 listening ports pristine"
            ),
            DefenseMatrixNode(
                id = "node_handshake",
                name = "WI-FI 802.11w HANDSHAKE GUARD",
                status = if (handshakeThreats > 0) "WARNING" else "HARDENED",
                integrityPercent = if (handshakeThreats > 0) 72 else 100,
                anomalyCount = handshakeThreats,
                metricSummary = if (handshakeThreats > 0) "Deauth burst mitigated" else "PMF encryption active"
            ),
            DefenseMatrixNode(
                id = "node_traffic",
                name = "TRAFFIC SPIKE HEURISTIC ENGINE",
                status = if (trafficThreats > 0) "WARNING" else "HARDENED",
                integrityPercent = if (trafficThreats > 0) 68 else 100,
                anomalyCount = trafficThreats,
                metricSummary = if (trafficThreats > 0) "1,850 Kbps egress spike flagged" else "Baseline 64 Kbps stable"
            ),
            DefenseMatrixNode(
                id = "node_beacon",
                name = "BLE BEACON SENTRY & RADAR",
                status = if (beaconThreats > 0) "MONITORING" else "HARDENED",
                integrityPercent = if (beaconThreats > 0) 84 else 100,
                anomalyCount = beaconThreats,
                metricSummary = if (beaconThreats > 0) "1 Spoofed AirTag detected" else "12 Local beacons mapped"
            ),
            DefenseMatrixNode(
                id = "node_rogue_ap",
                name = "ROGUE AP EVIL TWIN SHIELD",
                status = if (rogueThreats > 0) "ALERT" else "HARDENED",
                integrityPercent = if (rogueThreats > 0) 55 else 100,
                anomalyCount = rogueThreats,
                metricSummary = if (rogueThreats > 0) "Evil twin BSSID 4A:2B:11:88 quarantined" else "Mesh verified"
            ),
            DefenseMatrixNode(
                id = "node_crypto",
                name = "SOVEREIGN ENCLAVE KEYGUARD",
                status = "HARDENED",
                integrityPercent = 100,
                anomalyCount = 0,
                metricSummary = "Hardware Keystore AES-256 armed"
            )
        )
    }

    fun calculateRssiDistance(rssiDbm: Int, measuredPowerDbm: Int = -59, nPathLoss: Float = 2.4f): Float {
        val exponent = (measuredPowerDbm - rssiDbm) / (10.0f * nPathLoss)
        val dist = 10.0f.pow(exponent)
        return (dist * 10).roundToInt() / 10.0f
    }

    fun getBleBeaconSpoofReports(): List<BleBeaconSpoofReport> {
        return listOf(
            BleBeaconSpoofReport(
                id = "ble_spoof_1",
                name = "Apple AirTag (Spoofed Clone)",
                macAddress = "44:38:21:A0:99:B1",
                rssiDbm = -54,
                beaconType = "FindMy Proximity Tracker",
                isSpoofed = true,
                spoofIndicators = listOf(
                    "Cloned Public Key Advertisement",
                    "Rapid MAC Rotation (22 changes/min)",
                    "Zero Battery Status Telemetry Byte"
                ),
                radarAngleDeg = 45f,
                calculatedDistanceM = calculateRssiDistance(-54),
                threatRating = ThreatSeverity.HIGH
            ),
            BleBeaconSpoofReport(
                id = "ble_spoof_2",
                name = "Flipper Zero / ESP32 BLE Spammer",
                macAddress = "DE:AD:BE:EF:00:42",
                rssiDbm = -48,
                beaconType = "SwiftPair / FastPair Flood Frame",
                isSpoofed = true,
                spoofIndicators = listOf(
                    "High Frequency ADV_IND Flood (50 pkts/s)",
                    "Invalid Manufacturer ID 0xFFFF",
                    "Nearby Device Pop-up Attack Vector"
                ),
                radarAngleDeg = 135f,
                calculatedDistanceM = calculateRssiDistance(-48),
                threatRating = ThreatSeverity.CRITICAL
            ),
            BleBeaconSpoofReport(
                id = "ble_legit_1",
                name = "Tile Pro Key Tracker",
                macAddress = "E1:88:D9:31:02:44",
                rssiDbm = -72,
                beaconType = "Legitimate BLE Key Finder",
                isSpoofed = false,
                spoofIndicators = emptyList(),
                radarAngleDeg = 210f,
                calculatedDistanceM = calculateRssiDistance(-72),
                threatRating = ThreatSeverity.LOW
            ),
            BleBeaconSpoofReport(
                id = "ble_legit_2",
                name = "Nordic nRF52 Sensor Node",
                macAddress = "F4:CE:36:A1:09:12",
                rssiDbm = -65,
                beaconType = "Environmental GATT Sensor",
                isSpoofed = false,
                spoofIndicators = emptyList(),
                radarAngleDeg = 315f,
                calculatedDistanceM = calculateRssiDistance(-65),
                threatRating = ThreatSeverity.LOW
            )
        )
    }

    fun getRogueApAlerts(): List<RogueApAlert> {
        return listOf(
            RogueApAlert(
                id = "rogue_1",
                ssid = "INSHAKE-SECURE-MESH-5G",
                bssid = "4A:2B:11:88:99:FF",
                channel = 6,
                signalDbm = -44,
                securityType = "OPEN / NO ENCRYPTION (CAPTIVE TRAP)",
                isEvilTwin = true,
                isCaptivePortalTrap = true,
                isBssDuplicate = true,
                targetLegitSsid = "INSHAKE-SECURE-MESH-5G",
                legitBssid = "00:C0:CA:96:4D:21",
                riskScore = 98,
                isQuarantined = false,
                alertDetails = "CRITICAL: Detected exact SSID match of authorized mesh on Channel 6 with zero encryption! Captive portal redirect detected harvesting credentials."
            ),
            RogueApAlert(
                id = "rogue_2",
                ssid = "Free_Airport_HighSpeed_WiFi",
                bssid = "88:12:4E:90:AB:12",
                channel = 11,
                signalDbm = -58,
                securityType = "OPEN (Pineapple Honeypot)",
                isEvilTwin = false,
                isCaptivePortalTrap = true,
                isBssDuplicate = false,
                targetLegitSsid = "",
                legitBssid = "",
                riskScore = 85,
                isQuarantined = false,
                alertDetails = "Captive portal redirect detected to unverified HTTP login page (MITM vulnerability)."
            ),
            RogueApAlert(
                id = "rogue_3",
                ssid = "INSHAKE-SECURE-MESH-5G",
                bssid = "00:C0:CA:96:4D:21",
                channel = 36,
                signalDbm = -42,
                securityType = "WPA3-SAE Enterprise (Master Authenticated)",
                isEvilTwin = false,
                isCaptivePortalTrap = false,
                isBssDuplicate = false,
                targetLegitSsid = "INSHAKE-SECURE-MESH-5G",
                legitBssid = "00:C0:CA:96:4D:21",
                riskScore = 0,
                isQuarantined = false,
                alertDetails = "AUTHENTICATED MASTER NODE: Verified cryptographic beacon signature."
            )
        )
    }

    fun getSignalPeaksForBand(band: RfBandType): List<RfSignalPeak> {
        return when (band) {
            RfBandType.BLE_2_4_GHZ -> listOf(
                RfSignalPeak(2402.0f, -48f, "Adv Ch 37 (AirTag Beacon)", band, "BLE ADV_IND"),
                RfSignalPeak(2426.0f, -54f, "Adv Ch 38 (Tile Pro Tracker)", band, "BLE ADV_NONCONN"),
                RfSignalPeak(2480.0f, -42f, "Adv Ch 39 (ESP32 Flood)", band, "BLE SCAN_RSP"),
                RfSignalPeak(2440.0f, -62f, "Data Ch 17 (Heart Rate GATT)", band, "BLE CONNECT_REQ")
            )
            RfBandType.WIFI_2_4_GHZ -> listOf(
                RfSignalPeak(2412.0f, -44f, "Wi-Fi Ch 1 (Evil Twin Fake Beacon)", band, "802.11b/g/n"),
                RfSignalPeak(2437.0f, -68f, "Wi-Fi Ch 6 (Pineapple Honeypot)", band, "802.11g/n"),
                RfSignalPeak(2462.0f, -52f, "Wi-Fi Ch 11 (Guest Subnet Mesh)", band, "802.11n/ax")
            )
            RfBandType.WIFI_5_GHZ -> listOf(
                RfSignalPeak(5180.0f, -38f, "UNII-1 Ch 36 (Master Mesh 5G)", band, "802.11ax WPA3"),
                RfSignalPeak(5240.0f, -64f, "UNII-1 Ch 48 (IoT High-Speed Node)", band, "802.11ac"),
                RfSignalPeak(5745.0f, -72f, "UNII-3 Ch 149 (Backhaul Trunk)", band, "802.11ax 80MHz")
            )
            RfBandType.CELLULAR_LTE_5G -> listOf(
                RfSignalPeak(1800.0f, -78f, "LTE Band 3 (Downlink Carrier)", band, "4G LTE-A (20 MHz)"),
                RfSignalPeak(2100.0f, -74f, "LTE Band 1 (VoLTE Protected)", band, "4G LTE (15 MHz)"),
                RfSignalPeak(3500.0f, -62f, "5G NR n78 (Sub-6 Beamforming)", band, "5G NR TDD (100 MHz)")
            )
            RfBandType.SUB_GHZ_ISM -> listOf(
                RfSignalPeak(433.92f, -52f, "Car Key Fob Rolling Code", band, "ASK 433.92 MHz"),
                RfSignalPeak(868.30f, -68f, "Smart Weather Node Telemetry", band, "FSK 868.30 MHz"),
                RfSignalPeak(915.00f, -59f, "LoRa Utility Smart Meter", band, "OOK 915.00 MHz")
            )
        }
    }

    fun getInitialSystemSecurityLogs(): List<SystemSecurityLogEntry> {
        val now = System.currentTimeMillis()
        val sdf = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
        return listOf(
            SystemSecurityLogEntry(
                id = "log_sec_01",
                timestamp = sdf.format(Date(now - 12000)),
                rawTimestampEpoch = now - 12000,
                threatType = LogThreatType.IDS_INTRUSION,
                severity = ThreatSeverity.CRITICAL,
                title = "Reverse Shell Socket Hijack Attempt",
                detail = "Unidentified daemon attempted raw TCP bind on 0.0.0.0:4444 targeting egress IP 198.51.100.42.",
                source = "127.0.0.1:4444 (Unknown PID)",
                target = "wlan0 -> 198.51.100.42:8080",
                automatedActionTaken = "IDS eBPF Filter: Connection refused & iptables DROP rule applied",
                isActionSuccessful = true
            ),
            SystemSecurityLogEntry(
                id = "log_sec_02",
                timestamp = sdf.format(Date(now - 34000)),
                rawTimestampEpoch = now - 34000,
                threatType = LogThreatType.SIGNAL_SPIKE,
                severity = ThreatSeverity.HIGH,
                title = "Suspicious High-Throughput UDP Traffic Spike",
                detail = "Unprompted egress traffic surged to 1,850 Kbps over raw UDP packet stream during idle screen state.",
                source = "192.168.1.108:52119",
                target = "rmnet_data0 / Cellular",
                automatedActionTaken = "Adaptive Bandwidth Rate-Limiter Throttled stream to 32 Kbps",
                isActionSuccessful = true
            ),
            SystemSecurityLogEntry(
                id = "log_sec_03",
                timestamp = sdf.format(Date(now - 78000)),
                rawTimestampEpoch = now - 78000,
                threatType = LogThreatType.ROGUE_AP,
                severity = ThreatSeverity.HIGH,
                title = "Evil Twin Rogue AP Beacon Broadcast",
                detail = "Unencrypted duplicate SSID 'INSHAKE-SECURE-MESH-5G' detected on Channel 6 with harvest captive portal.",
                source = "BSSID 4A:2B:11:88:99:FF",
                target = "wlan0 (Beacon Auditor)",
                automatedActionTaken = "Suppressed 802.11 candidate association & alerted user",
                isActionSuccessful = true
            ),
            SystemSecurityLogEntry(
                id = "log_sec_04",
                timestamp = sdf.format(Date(now - 125000)),
                rawTimestampEpoch = now - 125000,
                threatType = LogThreatType.BEACON_SPOOF,
                severity = ThreatSeverity.MEDIUM,
                title = "High-Rate BLE AirTag Payload Flood",
                detail = "Nearby transmitter flooding ADV_IND packets with rotating randomized MACs (22 shifts/min).",
                source = "MAC 44:38:21:A0:99:B1",
                target = "bluetooth0 (GATT Radar)",
                automatedActionTaken = "Spatial RSSI proximity filter engaged & payload blacklisted",
                isActionSuccessful = true
            ),
            SystemSecurityLogEntry(
                id = "log_sec_05",
                timestamp = sdf.format(Date(now - 190000)),
                rawTimestampEpoch = now - 190000,
                threatType = LogThreatType.DEFENSE_ACTION,
                severity = ThreatSeverity.LOW,
                title = "Automated Protected Management Frames (PMF) Hardening",
                detail = "802.11w PMF cryptographic keys rotated across all active Wi-Fi virtual interfaces.",
                source = "Sovereign Crypto Engine",
                target = "wlan0 kernel netdev",
                automatedActionTaken = "PMF Required bit enforced for all EAPOL handshakes",
                isActionSuccessful = true
            ),
            SystemSecurityLogEntry(
                id = "log_sec_06",
                timestamp = sdf.format(Date(now - 280000)),
                rawTimestampEpoch = now - 280000,
                threatType = LogThreatType.SOCKET_ANOMALY,
                severity = ThreatSeverity.MEDIUM,
                title = "Unsolicited Inbound SYN Probe Port Scan",
                detail = "Rapid TCP SYN scan across ports 21, 22, 80, 443, 8080 from subnet host 192.168.1.145.",
                source = "192.168.1.145",
                target = "Local Socket Pool",
                automatedActionTaken = "SYN cookies activated & host isolated in subnet quarantine",
                isActionSuccessful = true
            )
        )
    }

    fun getInitialPacketInspectionStats(): PacketInspectionStats {
        return PacketInspectionStats(
            packetsInspectedTotal = 1948210L,
            packetsPerSecond = 2450,
            throughputMbps = 48.6f,
            anomalousPacketsDropped = 142,
            activeRulesCount = 384,
            deepInspectionStatus = "ACTIVE (EBPF Kernel Filter)"
        )
    }

    fun getInitialProximityDevices(): List<ProximitySignalDevice> {
        return listOf(
            ProximitySignalDevice(
                id = "prox_dev_1",
                name = "Apple AirTag (FindMy Proximity)",
                macOrBssid = "44:38:21:A0:99:B1",
                deviceType = ProximityDeviceType.BLE_TRACKER,
                rssiDbm = -54,
                baseDistanceMeters = 1.4f,
                relativeBearingDeg = 38f,
                frequencyMhz = 2402f,
                protocol = "BLE 5.3 (ADV_IND)",
                isThreat = true,
                isSpoofed = true,
                threatSeverity = ThreatSeverity.HIGH,
                threatDescription = "Suspicious rotating public key; rapid advertising burst indicative of tracker clone.",
                txPowerDbm = -59,
                signalJitterPercent = 6
            ),
            ProximitySignalDevice(
                id = "prox_dev_2",
                name = "Flipper Zero / ESP32 RF Flood",
                macOrBssid = "DE:AD:BE:EF:00:42",
                deviceType = ProximityDeviceType.BLE_SPAMMER,
                rssiDbm = -42,
                baseDistanceMeters = 0.8f,
                relativeBearingDeg = 125f,
                frequencyMhz = 2426f,
                protocol = "BLE SwiftPair Flood",
                isThreat = true,
                isSpoofed = true,
                threatSeverity = ThreatSeverity.CRITICAL,
                threatDescription = "High-frequency pairing request flood (55 pkts/s) attempting UI notification denial-of-service.",
                txPowerDbm = -50,
                signalJitterPercent = 12
            ),
            ProximitySignalDevice(
                id = "prox_dev_3",
                name = "INSHAKE Rogue Evil Twin AP",
                macOrBssid = "4A:2B:11:88:99:FF",
                deviceType = ProximityDeviceType.WIFI_ROGUE,
                rssiDbm = -48,
                baseDistanceMeters = 1.1f,
                relativeBearingDeg = 215f,
                frequencyMhz = 2437f,
                protocol = "Wi-Fi 802.11ax (Ch 6 Open)",
                isThreat = true,
                isSpoofed = true,
                threatSeverity = ThreatSeverity.HIGH,
                threatDescription = "Open SSID mimicking trusted mesh network with captive DNS interception portal.",
                txPowerDbm = -40,
                signalJitterPercent = 8
            ),
            ProximitySignalDevice(
                id = "prox_dev_4",
                name = "Tile Pro Smart Key Finder",
                macOrBssid = "E1:88:D9:31:02:44",
                deviceType = ProximityDeviceType.BLE_TRACKER,
                rssiDbm = -72,
                baseDistanceMeters = 4.8f,
                relativeBearingDeg = 300f,
                frequencyMhz = 2480f,
                protocol = "BLE GATT KeyFinder",
                isThreat = false,
                isSpoofed = false,
                threatSeverity = ThreatSeverity.LOW,
                threatDescription = "Standard personal key tracker beacon with consistent GATT attributes.",
                txPowerDbm = -65,
                signalJitterPercent = 3
            ),
            ProximitySignalDevice(
                id = "prox_dev_5",
                name = "Sovereign Mesh Gateway (Ch 36)",
                macOrBssid = "00:C0:CA:96:4D:21",
                deviceType = ProximityDeviceType.WIFI_LEGIT,
                rssiDbm = -44,
                baseDistanceMeters = 0.9f,
                relativeBearingDeg = 15f,
                frequencyMhz = 5180f,
                protocol = "Wi-Fi 6 WPA3-SAE",
                isThreat = false,
                isSpoofed = false,
                threatSeverity = ThreatSeverity.LOW,
                threatDescription = "Verified legitimate mesh node with 802.11w PMF handshake protection active.",
                txPowerDbm = -35,
                signalJitterPercent = 2
            ),
            ProximitySignalDevice(
                id = "prox_dev_6",
                name = "Nordic nRF52 BLE Environmental Sensor",
                macOrBssid = "F4:CE:36:A1:09:12",
                deviceType = ProximityDeviceType.BLE_SENSOR,
                rssiDbm = -66,
                baseDistanceMeters = 3.6f,
                relativeBearingDeg = 82f,
                frequencyMhz = 2414f,
                protocol = "BLE Sensor GATT",
                isThreat = false,
                isSpoofed = false,
                threatSeverity = ThreatSeverity.LOW,
                threatDescription = "Local telemetry telemetry broadcaster for ambient temperature & pressure.",
                txPowerDbm = -60,
                signalJitterPercent = 4
            ),
            ProximitySignalDevice(
                id = "prox_dev_7",
                name = "Smart Living Room IoT Relay",
                macOrBssid = "68:C6:3A:41:22:90",
                deviceType = ProximityDeviceType.IOT_MESH,
                rssiDbm = -58,
                baseDistanceMeters = 2.1f,
                relativeBearingDeg = 168f,
                frequencyMhz = 2442f,
                protocol = "mDNS / CoAP Mesh",
                isThreat = false,
                isSpoofed = false,
                threatSeverity = ThreatSeverity.LOW,
                threatDescription = "Encrypted local smart relay node communicating over localized mDNS socket.",
                txPowerDbm = -55,
                signalJitterPercent = 5
            ),
            ProximitySignalDevice(
                id = "prox_dev_8",
                name = "Sub-GHz ISM Telemetry Emitter",
                macOrBssid = "ISM:433:88:B0",
                deviceType = ProximityDeviceType.SUB_GHZ_RF,
                rssiDbm = -78,
                baseDistanceMeters = 7.4f,
                relativeBearingDeg = 265f,
                frequencyMhz = 433.92f,
                protocol = "FSK / ASK 433.92 MHz",
                isThreat = false,
                isSpoofed = false,
                threatSeverity = ThreatSeverity.LOW,
                threatDescription = "Automated smart meter / weather station burst transmitter.",
                txPowerDbm = -70,
                signalJitterPercent = 9
            )
        )
    }

    fun sweepProximityDevices(currentList: List<ProximitySignalDevice>): List<ProximitySignalDevice> {
        return currentList.map { dev ->
            val rssiJitter = Random.nextInt(-3, 4)
            val newRssi = (dev.rssiDbm + rssiJitter).coerceIn(-95, -35)
            val newDist = calculateRssiDistance(newRssi, dev.txPowerDbm)
            val bearingShift = (Random.nextFloat() * 4f - 2f)
            val newBearing = (dev.relativeBearingDeg + bearingShift + 360f) % 360f
            dev.copy(
                rssiDbm = newRssi,
                baseDistanceMeters = newDist,
                relativeBearingDeg = newBearing,
                signalJitterPercent = Random.nextInt(2, 14),
                lastSeenTimestamp = System.currentTimeMillis()
            )
        }
    }

    fun getInitialGeospatialThreats(baseCenterLat: Double = 37.7749, baseCenterLon: Double = -122.4194): List<GeospatialThreatNode> {
        return listOf(
            GeospatialThreatNode(
                id = "geo_threat_1",
                name = "INSHAKE-SECURE-MESH-5G (Evil Twin)",
                threatType = GeospatialThreatType.EVIL_TWIN,
                bssidOrMac = "4A:2B:11:88:99:FF",
                latitude = baseCenterLat + 0.00182,
                longitude = baseCenterLon + 0.00215,
                altitudeMeters = 18.2,
                signalPowerDbm = -44,
                frequencyMhz = 2437.0f,
                channel = 6,
                threatSeverity = ThreatSeverity.CRITICAL,
                threatScore = 98,
                radiusMeters = 120f,
                description = "Unencrypted duplicate BSSID beacon transmitting cloned SSID. Captive portal harvesting active credentials.",
                defenseRecommendation = "Activate IEEE 802.11w PMF, firewall MAC frame egress, quarantine candidate.",
                isQuarantined = false,
                isMitigated = false,
                sectorGridCode = "GRID-NW-042"
            ),
            GeospatialThreatNode(
                id = "geo_threat_2",
                name = "Free_Airport_HighSpeed_WiFi (Honeypot)",
                threatType = GeospatialThreatType.CAPTIVE_PORTAL,
                bssidOrMac = "88:12:4E:90:AB:12",
                latitude = baseCenterLat - 0.00245,
                longitude = baseCenterLon + 0.00340,
                altitudeMeters = 12.0,
                signalPowerDbm = -58,
                frequencyMhz = 2462.0f,
                channel = 11,
                threatSeverity = ThreatSeverity.HIGH,
                threatScore = 85,
                radiusMeters = 180f,
                description = "WiFi Pineapple honeypot running Karma auto-responder and SSL stripping proxy on port 8080.",
                defenseRecommendation = "Drop DNS redirect packets and isolate untrusted AP route.",
                isQuarantined = false,
                isMitigated = false,
                sectorGridCode = "GRID-SE-109"
            ),
            GeospatialThreatNode(
                id = "geo_threat_3",
                name = "CELL-IMSI-STINGRAY-09 (Rogue Cell Tower)",
                threatType = GeospatialThreatType.IMSI_CATCHER,
                bssidOrMac = "MCC:310 MNC:410 CID:4921",
                latitude = baseCenterLat + 0.00412,
                longitude = baseCenterLon - 0.00290,
                altitudeMeters = 45.0,
                signalPowerDbm = -52,
                frequencyMhz = 1850.2f,
                channel = 512,
                threatSeverity = ThreatSeverity.CRITICAL,
                threatScore = 99,
                radiusMeters = 380f,
                description = "Fake 2G/LTE Base Station forcing mobile fallback to unencrypted A5/1 cipher. Intercepting SMS OTPs.",
                defenseRecommendation = "Disable 2G/GSM fallback in Radio HAL and enforce LTE/5G Standalone SA.",
                isQuarantined = false,
                isMitigated = false,
                sectorGridCode = "GRID-NW-771"
            ),
            GeospatialThreatNode(
                id = "geo_threat_4",
                name = "AirTag_Clone_Spoof_9X (Proximity Tracker)",
                threatType = GeospatialThreatType.BLE_SPOOFER,
                bssidOrMac = "7A:12:F4:EE:33:11",
                latitude = baseCenterLat - 0.00115,
                longitude = baseCenterLon - 0.00140,
                altitudeMeters = 8.5,
                signalPowerDbm = -62,
                frequencyMhz = 2402.0f,
                channel = 37,
                threatSeverity = ThreatSeverity.MEDIUM,
                threatScore = 74,
                radiusMeters = 45f,
                description = "Spoofed Apple FindMy payload with rapid rolling public keys mimicking covert stalker hardware.",
                defenseRecommendation = "Suppress GATT advertising ingestion & record spatial path trace.",
                isQuarantined = false,
                isMitigated = false,
                sectorGridCode = "GRID-SW-015"
            ),
            GeospatialThreatNode(
                id = "geo_threat_5",
                name = "DEAUTH-STORM-NODE-3 (Jammer)",
                threatType = GeospatialThreatType.DEAUTH_FLOODER,
                bssidOrMac = "B8:27:EB:AA:33:77",
                latitude = baseCenterLat + 0.00290,
                longitude = baseCenterLon + 0.00085,
                altitudeMeters = 15.0,
                signalPowerDbm = -48,
                frequencyMhz = 2412.0f,
                channel = 1,
                threatSeverity = ThreatSeverity.HIGH,
                threatScore = 92,
                radiusMeters = 110f,
                description = "High-rate 802.11 management deauth frame broadcaster targeting connected client MAC hashes.",
                defenseRecommendation = "Engage channel hopping stealth and ignore unauthenticated disassociation frames.",
                isQuarantined = false,
                isMitigated = false,
                sectorGridCode = "GRID-NE-304"
            ),
            GeospatialThreatNode(
                id = "geo_threat_6",
                name = "SUB-GHZ-RF-433-HOPPER (Covert Transceiver)",
                threatType = GeospatialThreatType.SUB_GHZ_ANOMALY,
                bssidOrMac = "ISM:433:88:B0",
                latitude = baseCenterLat - 0.00380,
                longitude = baseCenterLon - 0.00410,
                altitudeMeters = 6.0,
                signalPowerDbm = -71,
                frequencyMhz = 433.92f,
                channel = null,
                threatSeverity = ThreatSeverity.MEDIUM,
                threatScore = 68,
                radiusMeters = 200f,
                description = "Unregistered Sub-GHz rolling code sniffer and replay burst generator on ISM band.",
                defenseRecommendation = "Deploy RF noise threshold gate and mask sub-GHz pairing interfaces.",
                isQuarantined = false,
                isMitigated = false,
                sectorGridCode = "GRID-SW-882"
            ),
            GeospatialThreatNode(
                id = "geo_threat_7",
                name = "STARBUCKS_GUEST_LOGIN (Evil Twin Rogue AP)",
                threatType = GeospatialThreatType.ROGUE_AP,
                bssidOrMac = "02:1A:11:77:FF:22",
                latitude = baseCenterLat + 0.00095,
                longitude = baseCenterLon - 0.00310,
                altitudeMeters = 11.5,
                signalPowerDbm = -59,
                frequencyMhz = 5180.0f,
                channel = 36,
                threatSeverity = ThreatSeverity.HIGH,
                threatScore = 88,
                radiusMeters = 95f,
                description = "Rogue AP advertising popular commercial guest portal with spoofed SSL certificates.",
                defenseRecommendation = "Block auto-association and blackhole captive DNS lookups.",
                isQuarantined = false,
                isMitigated = false,
                sectorGridCode = "GRID-NW-118"
            ),
            GeospatialThreatNode(
                id = "geo_threat_8",
                name = "PROBE-SNIFFER-NODE-4 (Covert Monitor)",
                threatType = GeospatialThreatType.UNENCRYPTED_PROBE,
                bssidOrMac = "DC:A6:32:44:99:01",
                latitude = baseCenterLat + 0.00340,
                longitude = baseCenterLon + 0.00480,
                altitudeMeters = 22.0,
                signalPowerDbm = -66,
                frequencyMhz = 5220.0f,
                channel = 44,
                threatSeverity = ThreatSeverity.LOW,
                threatScore = 54,
                radiusMeters = 140f,
                description = "Passive wireless frame capture station harvesting client probe requests and MAC addresses.",
                defenseRecommendation = "Enable continuous MAC randomization and dummy probe fuzzing.",
                isQuarantined = false,
                isMitigated = false,
                sectorGridCode = "GRID-NE-602"
            )
        )
    }

    fun sweepGeospatialThreats(
        currentList: List<GeospatialThreatNode>,
        baseCenterLat: Double,
        baseCenterLon: Double
    ): List<GeospatialThreatNode> {
        return currentList.map { node ->
            val rssiJitter = Random.nextInt(-3, 4)
            val newRssi = (node.signalPowerDbm + rssiJitter).coerceIn(-95, -35)
            val latJitter = (Random.nextDouble() - 0.5) * 0.0001
            val lonJitter = (Random.nextDouble() - 0.5) * 0.0001
            node.copy(
                signalPowerDbm = newRssi,
                latitude = node.latitude + latJitter,
                longitude = node.longitude + lonJitter,
                lastDetectedEpoch = System.currentTimeMillis()
            )
        }
    }

    fun quarantineGeospatialThreat(
        threatId: String,
        currentList: List<GeospatialThreatNode>
    ): List<GeospatialThreatNode> {
        return currentList.map { node ->
            if (node.id == threatId) {
                node.copy(isQuarantined = !node.isQuarantined, isMitigated = true)
            } else {
                node
            }
        }
    }
}

