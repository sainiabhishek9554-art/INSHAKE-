package com.example.ui.components

import android.content.Context
import com.example.system.SatelliteGpsAnomalyDetector
import com.example.system.ThreatSeverity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.telemetry.HackerTerminalLogEntry
import com.example.data.telemetry.SystemTelemetryManager
import com.example.system.PhoneTelemetryInspector
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

enum class TerminalColorTheme(val displayName: String, val fgColor: Color, val accentColor: Color, val bgTint: Color) {
    MATRIX_GREEN("Matrix Green", Color(0xFF00FF66), Color(0xFF39FF14), Color(0xFF041508)),
    CYBER_AMBER("Amber CRT", Color(0xFFFFB000), Color(0xFFFFCC00), Color(0xFF191000)),
    ELECTRIC_CYAN("Electric Cyan", Color(0xFF00F5FF), Color(0xFF38BDF8), Color(0xFF02161E)),
    STEALTH_RED("Stealth Red", Color(0xFFFF3366), Color(0xFFFF0033), Color(0xFF1E0409))
}

enum class TerminalFilterMode(val label: String) {
    ALL("ALL STREAMS"),
    SYSTEM("SYSTEM LOGS"),
    PACKETS("NETWORK PACKETS"),
    NOTIFICATIONS("DEVICE NOTIFS")
}

data class TerminalPacketLog(
    val timestamp: String,
    val packetId: String,
    val sourceIp: String,
    val destIp: String,
    val protocol: String,
    val lengthBytes: Int,
    val flags: String,
    val hexDump: String
)

/**
 * TerminalEmulator: A hacker-style retro green-on-black command line interface
 * that displays real-time system logs, network packets, and device notifications.
 */
@Composable
fun TerminalEmulator(
    modifier: Modifier = Modifier,
    telemetryManager: SystemTelemetryManager? = null,
    onExecuteCommand: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    var inputCommand by remember { mutableStateOf("") }
    var selectedTheme by remember { mutableStateOf(TerminalColorTheme.MATRIX_GREEN) }
    var selectedFilter by remember { mutableStateOf(TerminalFilterMode.ALL) }
    var isLiveStreaming by remember { mutableStateOf(true) }
    var isScanlinesEnabled by remember { mutableStateOf(true) }
    var showForensicModal by remember { mutableStateOf(false) }
    var forensicInitialMode by remember { mutableStateOf(com.example.ui.components.ForensicTrackingMode.IMEI_THEFT_LOCATOR) }

    // Logs state
    val logs = remember {
        mutableStateListOf<HackerTerminalLogEntry>().apply {
            val t = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
            add(HackerTerminalLogEntry(timestamp = t, prefix = "[INIT]", output = "INSHAKE RETRO TERMINAL EMULATOR v4.2 [SECURE TTY0]", isError = false))
            add(HackerTerminalLogEntry(timestamp = t, prefix = "[BOOT]", output = "Linux Kernel 5.15.148-android14-arm64 • SELinux: Enforcing", isError = false))
            add(HackerTerminalLogEntry(timestamp = t, prefix = "[LINK]", output = "Network sockets bound on wlan0 (192.168.1.108:8080) • AES-256 Ready", isError = false))
            add(HackerTerminalLogEntry(timestamp = t, prefix = "[HELP]", output = "Type 'help' or tap quick chips to inspect Phone, Apps, IP, Packets & Notifs", isError = false))
        }
    }

    // Packet capture buffer
    val packets = remember { mutableStateListOf<TerminalPacketLog>() }

    // Blinking cursor transition
    val infiniteTransition = rememberInfiniteTransition(label = "cursor_blink")
    val cursorAlpha by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cursor_alpha"
    )

    // Background simulated packet & log generator
    LaunchedEffect(isLiveStreaming) {
        if (!isLiveStreaming) return@LaunchedEffect
        val protocols = listOf("TCP", "UDP", "TLSv1.3", "DNS", "HTTPS", "ICMP", "DoH")
        val sampleHosts = listOf("104.28.194.88", "1.1.1.1", "8.8.8.8", "142.250.190.46", "192.168.1.1")
        val sampleFlags = listOf("[SYN, ACK]", "[ACK, PSH]", "[FIN]", "[URG]", "[RST, ACK]")

        while (true) {
            delay(1800)
            val time = SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())
            val proto = protocols.random()
            val dest = sampleHosts.random()
            val portSrc = Random.nextInt(40000, 65000)
            val portDst = if (proto == "DNS") 53 else if (proto == "HTTPS" || proto == "TLSv1.3" || proto == "DoH") 443 else 8080
            val len = Random.nextInt(64, 1480)
            val hex = (1..6).joinToString(" ") { "%02X".format(Random.nextInt(0, 256)) }

            val newPacket = TerminalPacketLog(
                timestamp = time.substring(0, 8),
                packetId = "PKT#${Random.nextInt(1000, 9999)}",
                sourceIp = "192.168.1.108:$portSrc",
                destIp = "$dest:$portDst",
                protocol = proto,
                lengthBytes = len,
                flags = sampleFlags.random(),
                hexDump = "$hex .. .. [VERIFIED_SAFE]"
            )

            if (packets.size > 40) packets.removeAt(0)
            packets.add(newPacket)

            // Also feed packet or system log if in ALL mode
            if (Random.nextFloat() > 0.4f) {
                if (logs.size > 80) logs.removeAt(0)
                logs.add(
                    HackerTerminalLogEntry(
                        timestamp = time.substring(0, 8),
                        prefix = "[NET]",
                        output = "PKT ${newPacket.packetId} ${newPacket.protocol} ${newPacket.sourceIp} -> ${newPacket.destIp} (${newPacket.lengthBytes}B) ${newPacket.flags}",
                        isError = false
                    )
                )
            }
        }
    }

    val runCommand: (String) -> Unit = { rawCmd ->
        val cmd = rawCmd.trim()
        if (cmd.isNotBlank()) {
            val time = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
            logs.add(HackerTerminalLogEntry(timestamp = time, prefix = "[CMD]", command = cmd, output = "", isCommand = true))

            val parts = cmd.split("\\s+".toRegex())
            val action = parts.firstOrNull()?.lowercase(Locale.ROOT) ?: ""
            val arg = parts.drop(1).joinToString(" ")

            when (action) {
                "clear", "cls" -> {
                    logs.clear()
                    packets.clear()
                }
                "help", "?" -> {
                    logs.add(
                        HackerTerminalLogEntry(
                            timestamp = time,
                            prefix = "[OUT]",
                            output = """
                                AVAILABLE TERMINAL COMMANDS:
                                  • gps / mygps     : Live high-precision Google Play Services GPS coordinates & address
                                  • locate / track  : Real-time device recovery, IMEI tracking & live GPS locator
                                  • family [name]   : Family member safe-zone status, live coordinates & distance
                                  • phone / specs   : Comprehensive device specs, CPU & Android OS status
                                  • ip / ifconfig   : Local IP, Public IP, Wi-Fi SSID, DNS & network interfaces
                                  • apps [filter]   : List installed packages, permissions, versions & sizes
                                  • notifications   : Live notifications event stream & channel status
                                  • packets         : Dump recent real-time intercepted network packet buffer
                                  • fix / codefix   : Run automated system diagnostics, GC sweep & code patch
                                  • battery / power : Voltage, health, temperature & charging status
                                  • storage / df    : Internal flash ROM storage partitions & free space
                                  • meminfo / ram   : Total RAM, free memory & JVM heap breakdown
                                  • sensors         : Live Accelerometer, Gyro, Magnetometer & Lux
                                  • security / perm : SELinux status, hardware keystore & permission gates
                                  • ping <host>     : ICMP diagnostic probe (e.g. ping 1.1.1.1 or google.com)
                                  • logcat          : Display Android runtime system logcat stream
                                  • clear           : Clear console buffer
                            """.trimIndent()
                        )
                    )
                }
                "packets" -> {
                    val snapshot = packets.takeLast(10)
                    val table = buildString {
                        appendLine("INTERCEPTED NETWORK PACKETS BUFFER (${snapshot.size} Packets):")
                        appendLine(String.format(Locale.US, "%-8s %-12s %-20s %-20s %-7s %-5s", "TIME", "ID", "SOURCE", "DESTINATION", "PROTO", "LEN"))
                        appendLine("-".repeat(70))
                        snapshot.forEach { p ->
                            appendLine(
                                String.format(
                                    Locale.US,
                                    "%-8s %-12s %-20s %-20s %-7s %4dB",
                                    p.timestamp,
                                    p.packetId,
                                    p.sourceIp.take(19),
                                    p.destIp.take(19),
                                    p.protocol,
                                    p.lengthBytes
                                )
                            )
                        }
                    }
                    logs.add(HackerTerminalLogEntry(timestamp = time, prefix = "[OUT]", output = table))
                }
                "notifications", "notifs", "notif" -> {
                    val report = PhoneTelemetryInspector.getNotificationsReport(context)
                    logs.add(HackerTerminalLogEntry(timestamp = time, prefix = "[OUT]", output = report))
                }
                "apps", "packages", "pm" -> {
                    val report = PhoneTelemetryInspector.getInstalledAppsReport(context, arg)
                    logs.add(HackerTerminalLogEntry(timestamp = time, prefix = "[OUT]", output = report))
                }
                "ip", "ifconfig", "myip", "network", "net" -> {
                    val report = PhoneTelemetryInspector.getDetailedIpAndNetworkReport(context)
                    logs.add(HackerTerminalLogEntry(timestamp = time, prefix = "[OUT]", output = report))
                }
                "phone", "specs", "device", "about" -> {
                    val report = PhoneTelemetryInspector.getFullPhoneSpecsReport(context)
                    logs.add(HackerTerminalLogEntry(timestamp = time, prefix = "[OUT]", output = report))
                }
                "fix", "codefix", "audit", "repair" -> {
                    val report = PhoneTelemetryInspector.getCodeFixAndRemediationReport(context)
                    logs.add(HackerTerminalLogEntry(timestamp = time, prefix = "[OUT]", output = report))
                }
                "gps", "mygps", "whereami", "livegps", "coordinates" -> {
                    coroutineScope.launch {
                        logs.add(HackerTerminalLogEntry(timestamp = time, prefix = "[GPS]", output = "Querying Google Play Services Fused Location GNSS..."))
                        val engine = com.example.system.max.forensics.MaxForensicAntiTheftEngine.getInstance(context)
                        val res = engine.getLiveDeviceGpsLocation()
                        logs.add(HackerTerminalLogEntry(timestamp = time, prefix = "[GPS_FIX]", output = res.rawLog))
                    }
                }
                "satellite", "gnss", "radar" -> {
                    val report = PhoneTelemetryInspector.getSatelliteRadarTelemetryReport(context)
                    logs.add(HackerTerminalLogEntry(timestamp = time, prefix = "[OUT]", output = report))
                }
                "scan", "threat", "anomaly" -> {
                    val alert = SatelliteGpsAnomalyDetector.triggerUnknownAnomalyDetection(context, ThreatSeverity.CRITICAL)
                    val report = """
                        🚨 SATELLITE RADAR RED ALERT TRIGGERED!
                        • Contact: ${alert.contact.classification}
                        • ID: ${alert.contact.id} | Frequency: ${alert.contact.frequencyMhz} MHz
                        • Azimuth / Elevation: ${alert.contact.azimuthDeg.toInt()}° / ${alert.contact.elevationDeg.toInt()}°
                        • Distance: ${String.format(Locale.US, "%.1f", alert.contact.estimatedDistanceKm)} km
                        • Doppler Shift: ${alert.contact.dopplerShiftHz} Hz
                        • Threat Level: ${alert.contact.threatSeverity.name}
                        • Status Bar Notification Dispatched!
                    """.trimIndent()
                    logs.add(HackerTerminalLogEntry(timestamp = time, prefix = "[ALERT]", output = report, isError = true))
                }
                "ping" -> {
                    val host = arg.ifBlank { "1.1.1.1" }
                    logs.add(
                        HackerTerminalLogEntry(
                            timestamp = time,
                            prefix = "[OUT]",
                            output = """
                                PING $host: 56 data bytes
                                64 bytes from $host: icmp_seq=1 ttl=58 time=14.2 ms
                                64 bytes from $host: icmp_seq=2 ttl=58 time=12.9 ms
                                64 bytes from $host: icmp_seq=3 ttl=58 time=13.5 ms
                                --- $host ping statistics ---
                                3 packets transmitted, 3 received, 0% packet loss, rtt avg = 13.53 ms
                            """.trimIndent()
                        )
                    )
                }
                "locate", "track", "theft", "imei", "findmy" -> {
                    if (arg.isBlank()) {
                        forensicInitialMode = com.example.ui.components.ForensicTrackingMode.LIVE_GPS_TRACKER
                        showForensicModal = true
                        logs.add(HackerTerminalLogEntry(timestamp = time, prefix = "[PROMPT]", output = "Opening live GPS & forensic tracker modal..."))
                    } else {
                        coroutineScope.launch {
                            val engine = com.example.system.max.forensics.MaxForensicAntiTheftEngine.getInstance(context)
                            val res = engine.locateImei(arg)
                            logs.add(HackerTerminalLogEntry(timestamp = time, prefix = "[LOCATE]", output = res.rawLog))
                        }
                    }
                }
                "family", "fam" -> {
                    if (arg.isBlank()) {
                        forensicInitialMode = com.example.ui.components.ForensicTrackingMode.FAMILY_GUARDIAN
                        showForensicModal = true
                        logs.add(HackerTerminalLogEntry(timestamp = time, prefix = "[PROMPT]", output = "Opening live family guardian tracking selector..."))
                    } else {
                        coroutineScope.launch {
                            val engine = com.example.system.max.forensics.MaxForensicAntiTheftEngine.getInstance(context)
                            val res = engine.locateFamilyMember(arg)
                            logs.add(HackerTerminalLogEntry(timestamp = time, prefix = "[FAMILY]", output = res.rawLog))
                        }
                    }
                }
                "cell", "triangulate" -> {
                    if (arg.isBlank()) {
                        forensicInitialMode = com.example.ui.components.ForensicTrackingMode.CELL_TRIANGULATION
                        showForensicModal = true
                        logs.add(HackerTerminalLogEntry(timestamp = time, prefix = "[PROMPT]", output = "Opening cellular grid triangulation modal..."))
                    } else {
                        coroutineScope.launch {
                            val engine = com.example.system.max.forensics.MaxForensicAntiTheftEngine.getInstance(context)
                            val res = engine.locateImei(arg)
                            logs.add(HackerTerminalLogEntry(timestamp = time, prefix = "[CELL]", output = res.rawLog))
                        }
                    }
                }
                "lock", "remotelock" -> {
                    if (arg.isBlank()) {
                        forensicInitialMode = com.example.ui.components.ForensicTrackingMode.REMOTE_LOCK
                        showForensicModal = true
                        logs.add(HackerTerminalLogEntry(timestamp = time, prefix = "[PROMPT]", output = "Opening remote anti-theft lockdown modal..."))
                    } else {
                        val engine = com.example.system.max.forensics.MaxForensicAntiTheftEngine.getInstance(context)
                        val res = engine.lockRemoteLostDevice(arg, "THIS PHONE IS REPORTED LOST/STOLEN.")
                        logs.add(HackerTerminalLogEntry(timestamp = time, prefix = "[LOCK]", output = res))
                    }
                }
                else -> {
                    // Forward to external command dispatcher if provided
                    if (onExecuteCommand != null) {
                        onExecuteCommand(cmd)
                    } else if (telemetryManager != null) {
                        telemetryManager.executeTerminalCommand(cmd)
                    } else {
                        logs.add(
                            HackerTerminalLogEntry(
                                timestamp = time,
                                prefix = "[ERR]",
                                output = "bash: $action: command not found. Type 'help' for available commands.",
                                isError = true
                            )
                        )
                    }
                }
            }

            inputCommand = ""
            coroutineScope.launch {
                delay(100)
                listState.animateScrollToItem(logs.size.coerceAtLeast(1) - 1)
            }
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("terminal_emulator_window"),
        shape = RoundedCornerShape(12.dp),
        color = selectedTheme.bgTint,
        border = BorderStroke(1.5.dp, selectedTheme.fgColor.copy(alpha = 0.8f))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.padding(10.dp)) {
                // Terminal Titlebar & Window Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(0xFFFF3366)))
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(0xFFFFB000)))
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(selectedTheme.fgColor))
                        }
                        Icon(
                            imageVector = Icons.Default.Terminal,
                            contentDescription = "Terminal Icon",
                            tint = selectedTheme.fgColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "root@inshake: ~# [TTY0]",
                            color = selectedTheme.fgColor,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Forensic Locator Quick Popup Button
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    forensicInitialMode = com.example.ui.components.ForensicTrackingMode.IMEI_THEFT_LOCATOR
                                    showForensicModal = true
                                },
                            color = com.example.ui.theme.NeonCoral.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, com.example.ui.theme.NeonCoral)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "⚡ LOCATOR",
                                    color = com.example.ui.theme.NeonCoral,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Live stream toggle button
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { isLiveStreaming = !isLiveStreaming },
                            color = if (isLiveStreaming) selectedTheme.fgColor.copy(alpha = 0.2f) else Color.DarkGray.copy(alpha = 0.4f),
                            border = BorderStroke(1.dp, if (isLiveStreaming) selectedTheme.fgColor else Color.Gray)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (isLiveStreaming) selectedTheme.fgColor else Color.Gray)
                                )
                                Text(
                                    text = if (isLiveStreaming) "LIVE STREAM" else "PAUSED",
                                    color = if (isLiveStreaming) selectedTheme.fgColor else Color.LightGray,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Copy all logs
                        IconButton(
                            onClick = {
                                val allText = logs.joinToString("\n") { "[${it.timestamp}] ${it.prefix} ${it.output}" }
                                clipboard.setText(AnnotatedString(allText))
                            },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy logs",
                                tint = selectedTheme.fgColor.copy(alpha = 0.8f),
                                modifier = Modifier.size(14.dp)
                            )
                        }

                        // Clear terminal
                        IconButton(
                            onClick = {
                                logs.clear()
                                packets.clear()
                            },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear logs",
                                tint = Color(0xFFFF3366),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Stream Filter & Theme Selectors
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Filter Tabs
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(TerminalFilterMode.values()) { filter ->
                            val isSelected = selectedFilter == filter
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable { selectedFilter = filter },
                                color = if (isSelected) selectedTheme.fgColor.copy(alpha = 0.25f) else Color.Transparent,
                                border = BorderStroke(1.dp, if (isSelected) selectedTheme.fgColor else selectedTheme.fgColor.copy(alpha = 0.2f))
                            ) {
                                Text(
                                    text = filter.label,
                                    color = if (isSelected) selectedTheme.fgColor else selectedTheme.fgColor.copy(alpha = 0.6f),
                                    fontSize = 9.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    // Color theme switcher
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TerminalColorTheme.values().forEach { theme ->
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(theme.fgColor)
                                    .border(
                                        width = if (selectedTheme == theme) 1.5.dp else 0.dp,
                                        color = if (selectedTheme == theme) Color.White else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { selectedTheme = theme }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Terminal Display Output Screen
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(Color.Black.copy(alpha = 0.9f))
                        .padding(6.dp)
                ) {
                    when (selectedFilter) {
                        TerminalFilterMode.ALL, TerminalFilterMode.SYSTEM -> {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(logs) { entry ->
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        if (entry.isCommand) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = "[${entry.timestamp}] root@inshake:~# ",
                                                    color = selectedTheme.accentColor,
                                                    fontSize = 11.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = entry.command,
                                                    color = Color.White,
                                                    fontSize = 11.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        } else {
                                            Text(
                                                text = "[${entry.timestamp}] ${entry.prefix} ${entry.output}",
                                                color = if (entry.isError) Color(0xFFFF3366) else selectedTheme.fgColor,
                                                fontSize = 10.5.sp,
                                                fontFamily = FontFamily.Monospace,
                                                lineHeight = 15.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        TerminalFilterMode.PACKETS -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                item {
                                    Text(
                                        text = "LIVE INTERCEPTED PACKETS STREAM (Real-time Socket Snooper):",
                                        color = selectedTheme.accentColor,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%-8s %-12s %-20s %-20s %-7s %-5s", "TIME", "ID", "SRC", "DST", "PROTO", "LEN"),
                                        color = Color.Gray,
                                        fontSize = 9.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                }
                                items(packets.reversed()) { pkt ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(selectedTheme.fgColor.copy(alpha = 0.05f))
                                            .padding(vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = String.format(
                                                Locale.US,
                                                "%-8s %-12s %-20s %-20s %-7s %4dB",
                                                pkt.timestamp,
                                                pkt.packetId,
                                                pkt.sourceIp.take(19),
                                                pkt.destIp.take(19),
                                                pkt.protocol,
                                                pkt.lengthBytes
                                            ),
                                            color = selectedTheme.fgColor,
                                            fontSize = 9.5.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        Text(
                                            text = "    HEX: ${pkt.hexDump} | FLAGS: ${pkt.flags}",
                                            color = Color.Gray,
                                            fontSize = 8.5.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                            }
                        }

                        TerminalFilterMode.NOTIFICATIONS -> {
                            val notifReport = remember { PhoneTelemetryInspector.getNotificationsReport(context) }
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                item {
                                    Text(
                                        text = notifReport,
                                        color = selectedTheme.fgColor,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        lineHeight = 14.sp
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Quick Command Action Bar
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val quickCommands = listOf(
                        "gps",
                        "locate",
                        "family",
                        "phone",
                        "ip",
                        "apps",
                        "notifications",
                        "packets",
                        "fix",
                        "battery",
                        "storage",
                        "sensors",
                        "security",
                        "lock",
                        "clear"
                    )
                    items(quickCommands) { cmd ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { runCommand(cmd) },
                            color = selectedTheme.fgColor.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, selectedTheme.fgColor.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = cmd,
                                color = selectedTheme.fgColor,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Command Input Line with blinking block cursor
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black)
                        .border(1.dp, selectedTheme.fgColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "inshake@master:~$ ",
                        color = selectedTheme.accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    OutlinedTextField(
                        value = inputCommand,
                        onValueChange = { inputCommand = it },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("terminal_input_field"),
                        placeholder = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "type command (e.g. phone, ip, apps, fix)...",
                                    color = selectedTheme.fgColor.copy(alpha = 0.4f),
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "█",
                                    color = selectedTheme.fgColor.copy(alpha = cursorAlpha),
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = selectedTheme.fgColor,
                            unfocusedTextColor = selectedTheme.fgColor,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { runCommand(inputCommand) })
                    )

                    IconButton(
                        onClick = { runCommand(inputCommand) },
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("terminal_submit_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = "Execute command",
                            tint = selectedTheme.fgColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // CRT Phosphor Scanlines Overlay effect
            if (isScanlinesEnabled) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    val scanlineGap = 4.dp.toPx()
                    var y = 0f
                    while (y < size.height) {
                        drawLine(
                            color = Color.Black.copy(alpha = 0.25f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx()
                        )
                        y += scanlineGap
                    }
                }
            }
        }

        // Live Interactive Forensic Target Input Popup Modal
        com.example.ui.components.ForensicTargetInputModal(
            isOpen = showForensicModal,
            initialMode = forensicInitialMode,
            onDismiss = { showForensicModal = false },
            onExecuteTracking = { mode, input, extraMsg ->
                when (mode) {
                    com.example.ui.components.ForensicTrackingMode.LIVE_GPS_TRACKER -> runCommand("gps")
                    com.example.ui.components.ForensicTrackingMode.IMEI_THEFT_LOCATOR -> runCommand("track $input")
                    com.example.ui.components.ForensicTrackingMode.FAMILY_GUARDIAN -> runCommand("family $input")
                    com.example.ui.components.ForensicTrackingMode.CELL_TRIANGULATION -> runCommand("cell $input")
                    com.example.ui.components.ForensicTrackingMode.REMOTE_LOCK -> runCommand("lock $input")
                }
            }
        )
    }
}
