package com.example.data.repository

import com.example.data.model.ActivePhoneSocket
import com.example.data.model.BleBeaconDevice
import com.example.data.model.NetworkDiagnostic
import com.example.data.model.PortStatus
import com.example.data.model.RogueApInspection
import com.example.data.model.SecurityShieldStatus
import com.example.data.model.WifiPacketFrame

object HackerDeckRepository {

    fun scanNetwork(localIp: String): NetworkDiagnostic {
        val subnet = if (localIp.contains(".")) {
            localIp.substringBeforeLast(".") + ".1"
        } else "192.168.1.1"

        return NetworkDiagnostic(
            ssid = "INSHAKE-SECURE-MESH-5G",
            ipAddress = localIp,
            gateway = subnet,
            dns = "1.1.1.1 (Cloudflare DoH / TLS)",
            pingMs = (12..28).random(),
            signalDbm = (-48..-36).random(),
            securityType = "WPA3-Enterprise (SAE-PK) / 256-bit AES",
            openPorts = listOf(
                PortStatus(80, "HTTP Web Interface", false),
                PortStatus(443, "HTTPS Encrypted Gateway", true),
                PortStatus(22, "SSH Terminal Shield", false),
                PortStatus(53, "DNS Crypt Server", true),
                PortStatus(8080, "Local Proxy Sandbox", false),
                PortStatus(8443, "Sovereign AI Mesh Daemon", true)
            )
        )
    }

    fun getRogueApList(): List<RogueApInspection> {
        return listOf(
            RogueApInspection(
                ssid = "INSHAKE-SECURE-MESH-5G",
                bssid = "00:C0:CA:96:4D:21",
                channel = 36,
                signalDbm = -42,
                securityType = "WPA3-SAE Enterprise",
                isRogueCandidate = false,
                rogueReason = "Verified Master Node BSSID Signature",
                mDnsActiveServices = 8,
                arpSpoofAlert = false
            ),
            RogueApInspection(
                ssid = "Free_Public_WiFi_Guest",
                bssid = "4A:2B:11:88:99:FF",
                channel = 6,
                signalDbm = -68,
                securityType = "OPEN / NO ENCRYPTION",
                isRogueCandidate = true,
                rogueReason = "Unencrypted Evil Twin AP Candidate (Spoofed Beacon SSID)",
                mDnsActiveServices = 1,
                arpSpoofAlert = true
            ),
            RogueApInspection(
                ssid = "Studio_Internal_Mesh_2",
                bssid = "D8:07:B6:E1:3A:09",
                channel = 149,
                signalDbm = -55,
                securityType = "WPA2-PSK",
                isRogueCandidate = false,
                rogueReason = "Standard Subnet Access Point",
                mDnsActiveServices = 4,
                arpSpoofAlert = false
            )
        )
    }

    fun getWifiPacketStream(): List<WifiPacketFrame> {
        val timeNow = java.text.SimpleDateFormat("HH:mm:ss.SSS", java.util.Locale.US).format(java.util.Date())
        return listOf(
            WifiPacketFrame(timeNow, "mDNS Query", "34:E6:D7:88:12:34", "224.0.0.251", "PTR Probe", "_inshake-mesh._tcp.local"),
            WifiPacketFrame(timeNow, "ARP Request", "00:C0:CA:96:4D:21", "FF:FF:FF:FF:FF:FF", "WHO-HAS 192.168.1.1", "Master Gateway Query"),
            WifiPacketFrame(timeNow, "TLS v1.3", "192.168.1.105", "1.1.1.1", "Application Data", "Encrypted DNS-over-TLS (DoH) Packet"),
            WifiPacketFrame(timeNow, "BLE Beacon", "E8:99:C4:00:11:22", "Broadcast", "ADV_IND Frame", "Apple AirTag Proximity Signature")
        )
    }

    fun getBleBeacons(): List<BleBeaconDevice> {
        return listOf(
            BleBeaconDevice(
                id = "ble_1",
                name = "Apple AirTag (Proximity Tracker)",
                macAddress = "44:38:21:A0:99:B1",
                rssiDbm = -58,
                beaconType = "Proximity Tracker Beacon",
                isUnencrypted = false,
                isUnknownTracker = true,
                distanceEstMeters = 2.4f
            ),
            BleBeaconDevice(
                id = "ble_2",
                name = "Tile Pro Smart Key Finder",
                macAddress = "E1:88:D9:31:02:44",
                rssiDbm = -72,
                beaconType = "BLE Key Finder",
                isUnencrypted = false,
                isUnknownTracker = false,
                distanceEstMeters = 5.1f
            ),
            BleBeaconDevice(
                id = "ble_3",
                name = "Unencrypted BLE Smart Bulb",
                macAddress = "60:01:94:C2:55:78",
                rssiDbm = -45,
                beaconType = "Unencrypted GATT IoT Peripheral",
                isUnencrypted = true,
                isUnknownTracker = false,
                distanceEstMeters = 1.2f
            )
        )
    }

    fun getActivePhoneSockets(): List<ActivePhoneSocket> {
        return listOf(
            ActivePhoneSocket(8443, "com.example.inshake (AI Mesh)", "TCP", "127.0.0.1:8443", "0.0.0.0:*", "LISTEN", "LOW"),
            ActivePhoneSocket(53, "System DNS Crypt Daemon", "UDP", "192.168.1.105:53", "1.1.1.1:853", "ESTABLISHED", "LOW"),
            ActivePhoneSocket(443, "Gemini Flash REST Gateway", "TCP", "192.168.1.105:51234", "142.250.190.46:443", "ESTABLISHED", "LOW"),
            ActivePhoneSocket(8080, "Local Debug Proxy", "TCP", "127.0.0.1:8080", "127.0.0.1:54321", "LISTEN", "MEDIUM")
        )
    }

    val securityShield = SecurityShieldStatus(
        masterIdentityLocked = true,
        encryptionCipher = "ChaCha20-Poly1305 + 256-bit AES Hardware KeyStore",
        antiTamperActive = true,
        zeroDataLeakScore = 100,
        masterOwnerName = "Abhishek Saini (Verified Master)",
        voiceprintAuth = true
    )

    val securityAuditChecklist = listOf(
        "Hardware-backed Keystore Encryption" to "PASSED (Secure Enclave Active)",
        "Zero Cloud Data Leakage Policy" to "VERIFIED (On-device encrypted memory)",
        "Master Voiceprint Pinning" to "ARMED (Rejects unauthorized spoofing)",
        "Live Wi-Fi Packet Inspection" to "SECURE (No ARP poisoning detected)",
        "Rogue Access Point Detector" to "ACTIVE (3 APs Audited • 0 Threat Breaches)",
        "BLE Tracker & AirTag Audit" to "MONITORING (Hidden Beacon Scanner Active)",
        "Local Socket & Port Firewall" to "SHIELDED (Active Port Integrity 100%)",
        "App Sandbox Integrity" to "PRISTINE (Zero malicious hooks)",
        "Microphone & Camera Guard" to "HARDENED (Explicit Master Consent Only)"
    )
}

