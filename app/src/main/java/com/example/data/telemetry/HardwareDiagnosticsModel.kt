package com.example.data.telemetry

/**
 * Data structures for Secure System Diagnostics, Authorized Hardware Debugging,
 * and USB Communication Protocols (Android Open Accessory 2.0 & ADB Tunnel).
 */

data class UsbEndpointTelemetry(
    val endpointNumber: Int,
    val type: String, // "CONTROL", "BULK_IN", "BULK_OUT", "INTERRUPT_IN"
    val address: String, // "0x00", "0x81 (IN)", "0x02 (OUT)"
    val maxPacketSize: Int, // 64, 512, 1024 bytes
    val purpose: String
)

data class UsbHardwareDiagnosticsTelemetry(
    val isConnected: Boolean = true,
    val connectionMode: String = "ADB_FORWARD_TCP", // "ADB_FORWARD_TCP", "AOA_2_0_ACCESSORY", "CDC_ACM_SERIAL", "SIMULATED_BRIDGE"
    val hostPlatform: String = "Windows 11 Pro 64-bit (build 22631)",
    val hostCpuModel: String = "AMD Ryzen / Intel Core (16 Cores)",
    val hostCpuUsagePct: Float = 22.4f,
    val hostRamUsedGb: Double = 14.2,
    val hostRamTotalGb: Double = 32.0,
    val hostDiskFreeGb: Double = 486.0,
    val hostDiskTotalGb: Double = 1024.0,
    val usbVendorId: String = "0x18D1 (Google Inc / Android)",
    val usbProductId: String = "0x4EE2 (ADB & Fastboot Interface)",
    val usbSpeedMode: String = "High-Speed (480 Mbps USB 2.0 PHY)",
    val protocolHandshake: String = "ESTABLISHED • RSA Key Authenticated",
    val latencyMs: Long = 12L,
    val packetsTx: Long = 18450L,
    val packetsRx: Long = 34210L,
    val txRateKbps: Float = 412.5f,
    val rxRateKbps: Float = 1450.8f,
    val adbTunnelPort: Int = 8080,
    val isAoa2Supported: Boolean = true,
    val isCdcSerialActive: Boolean = true,
    val baudRate: Int = 115200,
    val securityEnclaveStatus: String = "HARDWARE_SEALED_OK",
    val endpoints: List<UsbEndpointTelemetry> = listOf(
        UsbEndpointTelemetry(0, "CONTROL", "0x00 (EP0)", 64, "AOA / USB Device Descriptor & Enumeration"),
        UsbEndpointTelemetry(1, "BULK_IN", "0x81 (EP1 IN)", 512, "ADB Stream Ingress Pipe (Host -> Device)"),
        UsbEndpointTelemetry(2, "BULK_OUT", "0x02 (EP2 OUT)", 512, "ADB Stream Egress Pipe (Device -> Host)"),
        UsbEndpointTelemetry(3, "INTERRUPT_IN", "0x83 (EP3 IN)", 64, "Hardware Asynchronous Event Notification")
    ),
    val recentDiagnosticsLog: List<String> = listOf(
        "[+] USB Link Layer Negotiated: High-Speed PHY (480 Mbps)",
        "[+] ADB TCP Port Forwarding validated on tcp:8080",
        "[+] Host Platform Telemetry Polling: ACTIVE (1000ms heartbeat)",
        "[+] RSA 4096-bit Debugger Handshake: VERIFIED SECURE"
    )
)

data class HardwareDiagnosticSnapshot(
    val timestamp: String,
    val deviceModel: String,
    val androidVersion: String,
    val kernelVersion: String,
    val hostPlatform: String,
    val hostCpuUsage: Float,
    val hostRamUsedGb: Double,
    val hostRamTotalGb: Double,
    val usbSpeedMode: String,
    val latencyMs: Long,
    val packetsTx: Long,
    val packetsRx: Long,
    val integrityRating: String = "SECURE_AUTHORIZED_PASS"
)
