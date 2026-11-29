package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.InshakeViewModel
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class StreamDisplayMode(val label: String) {
    OSCILLOSCOPE("📈 Oscilloscope"),
    HEX_DUMP("🔢 Raw Hex Dump"),
    JSON_TREE("📄 JSON Stream")
}

@Composable
fun RawDataStreamsDeckView(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier
) {
    val clipboardManager = LocalClipboardManager.current
    val hardware by viewModel.telemetryManager.hardwareTelemetry.collectAsState()
    val cpu by viewModel.telemetryManager.cpuTelemetry.collectAsState()
    val memory by viewModel.telemetryManager.memoryTelemetry.collectAsState()
    val network by viewModel.telemetryManager.networkTelemetry.collectAsState()
    val aiTelemetry by viewModel.telemetryManager.aiTelemetry.collectAsState()

    var isStreamPaused by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var samplingRateHz by remember { mutableIntStateOf(50) }
    var selectedDisplayMode by remember { mutableStateOf(StreamDisplayMode.OSCILLOSCOPE) }
    var selectedChannelFilter by remember { mutableStateOf("ALL") }

    // Waveform history buffers for canvas rendering
    val accelXHistory = remember { mutableStateListOf<Float>() }
    val accelYHistory = remember { mutableStateListOf<Float>() }
    val accelZHistory = remember { mutableStateListOf<Float>() }
    val networkThroughputHistory = remember { mutableStateListOf<Float>() }

    // Hex dump ticker state
    val hexLines = remember { mutableStateListOf<String>() }

    // Stream ingestion coroutine
    LaunchedEffect(isStreamPaused, samplingRateHz) {
        if (isStreamPaused) return@LaunchedEffect

        val intervalMs = (1000L / samplingRateHz).coerceIn(10L, 200L)
        var tick = 0L

        while (isActive) {
            val ax = hardware.accelerometer.first
            val ay = hardware.accelerometer.second
            val az = hardware.accelerometer.third
            val netSpeed = network.rxSpeedKbps

            accelXHistory.add(ax)
            accelYHistory.add(ay)
            accelZHistory.add(az)
            networkThroughputHistory.add(netSpeed)

            if (accelXHistory.size > 80) accelXHistory.removeAt(0)
            if (accelYHistory.size > 80) accelYHistory.removeAt(0)
            if (accelZHistory.size > 80) accelZHistory.removeAt(0)
            if (networkThroughputHistory.size > 80) networkThroughputHistory.removeAt(0)

            // Generate Hex Dump frame
            if (tick % 3 == 0L) {
                val hexOffset = "0x%04X".format((tick * 16) % 0xFFFF)
                val randomBytes = List(16) { "%02X".format(Random.nextInt(0, 256)) }.joinToString(" ")
                val asciiPreview = List(16) { ('.'.code + (it % 10)).toChar() }.joinToString("")
                hexLines.add("$hexOffset  $randomBytes  |$asciiPreview|")
                if (hexLines.size > 25) hexLines.removeAt(0)
            }

            tick++
            delay(intervalMs)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("raw_data_streams_view"),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Stream Control Header Bar
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
                border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(NeonEmerald.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Sensors,
                                    contentDescription = null,
                                    tint = NeonEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "RAW DATA STREAMS ENGINE",
                                    color = NeonEmerald,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = "Real-time telemetry, IMU waveforms & raw packet frames",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 10.sp
                                )
                            }
                        }

                        // Play / Pause / Record Button Group
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    isStreamPaused = !isStreamPaused
                                    viewModel.phoneController.hapticTick()
                                },
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(
                                        if (isStreamPaused) NeonAmber.copy(alpha = 0.2f) else NeonEmerald.copy(alpha = 0.2f),
                                        CircleShape
                                    )
                            ) {
                                Icon(
                                    imageVector = if (isStreamPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                    contentDescription = if (isStreamPaused) "Resume" else "Pause",
                                    tint = if (isStreamPaused) NeonAmber else NeonEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            IconButton(
                                onClick = {
                                    isRecording = !isRecording
                                    viewModel.phoneController.hapticHeavyClick()
                                },
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(
                                        if (isRecording) NeonCoral.copy(alpha = 0.3f) else Color(0xFF1E293B),
                                        CircleShape
                                    )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FiberManualRecord,
                                    contentDescription = "Record Stream",
                                    tint = if (isRecording) NeonCoral else Color(0xFF94A3B8),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Sampling Rate & View Mode Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Sampling Rate Selector
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(text = "RATE:", fontSize = 10.sp, color = Color(0xFF64748B), fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            listOf(10, 50, 100).forEach { rate ->
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = if (samplingRateHz == rate) NeonCyan.copy(alpha = 0.2f) else Color(0xFF1E293B),
                                    border = BorderStroke(1.dp, if (samplingRateHz == rate) NeonCyan else Color(0xFF334155)),
                                    modifier = Modifier.clickable {
                                        samplingRateHz = rate
                                        viewModel.phoneController.hapticTick()
                                    }
                                ) {
                                    Text(
                                        text = "${rate}Hz",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (samplingRateHz == rate) NeonCyan else Color(0xFF94A3B8),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        // Display Mode Chips
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            StreamDisplayMode.entries.forEach { mode ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (selectedDisplayMode == mode) NeonEmerald.copy(alpha = 0.2f) else Color(0xFF1E293B),
                                    border = BorderStroke(1.dp, if (selectedDisplayMode == mode) NeonEmerald else Color(0xFF334155)),
                                    modifier = Modifier.clickable {
                                        selectedDisplayMode = mode
                                        viewModel.phoneController.hapticTick()
                                    }
                                ) {
                                    Text(
                                        text = mode.label,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (selectedDisplayMode == mode) NeonEmerald else Color(0xFFCBD5E1),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Multi-Channel Sensor Telemetry Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SensorChannelCard(
                    title = "ACCELEROMETER",
                    value = "%.2f, %.2f, %.2f".format(hardware.accelerometer.first, hardware.accelerometer.second, hardware.accelerometer.third),
                    unit = "m/s²",
                    color = NeonCyan,
                    modifier = Modifier.weight(1f)
                )
                SensorChannelCard(
                    title = "GYROSCOPE",
                    value = "%.2f, %.2f, %.2f".format(hardware.gyroscope.first, hardware.gyroscope.second, hardware.gyroscope.third),
                    unit = "rad/s",
                    color = NeonPurple,
                    modifier = Modifier.weight(1f)
                )
                SensorChannelCard(
                    title = "LIGHT & BARO",
                    value = "${hardware.ambientLightLux.toInt()} lx",
                    unit = "${hardware.barometerPressureHpa.toInt()} hPa",
                    color = NeonAmber,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 3. Primary Visualizer Canvas based on Selected Mode
        when (selectedDisplayMode) {
            StreamDisplayMode.OSCILLOSCOPE -> {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF070D18)),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "3-AXIS IMU & NETWORK OSCILLOSCOPE",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonCyan,
                                    fontFamily = FontFamily.Monospace
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    LegendBadge("X-AXIS", NeonCyan)
                                    LegendBadge("Y-AXIS", NeonEmerald)
                                    LegendBadge("Z-AXIS", NeonCoral)
                                    LegendBadge("RX NET", NeonAmber)
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Oscilloscope Canvas with Grid and Scrolling Traces
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF030712))
                                    .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(8.dp))
                            ) {
                                val width = size.width
                                val height = size.height
                                val midY = height / 2f

                                // Draw Grid Lines
                                for (i in 1..4) {
                                    val y = height * (i / 5f)
                                    drawLine(
                                        color = Color(0xFF1E293B).copy(alpha = 0.5f),
                                        start = Offset(0f, y),
                                        end = Offset(width, y),
                                        strokeWidth = 1f
                                    )
                                }
                                for (i in 1..9) {
                                    val x = width * (i / 10f)
                                    drawLine(
                                        color = Color(0xFF1E293B).copy(alpha = 0.5f),
                                        start = Offset(x, 0f),
                                        end = Offset(x, height),
                                        strokeWidth = 1f
                                    )
                                }

                                // Center Zero Line
                                drawLine(
                                    color = Color(0xFF334155),
                                    start = Offset(0f, midY),
                                    end = Offset(width, midY),
                                    strokeWidth = 1.5f
                                )

                                // Draw Waveform Path Helper
                                fun drawTrace(history: List<Float>, color: Color, scale: Float) {
                                    if (history.size < 2) return
                                    val path = Path()
                                    val stepX = width / (history.size - 1).coerceAtLeast(1)

                                    history.forEachIndexed { index, value ->
                                        val x = index * stepX
                                        val y = midY - (value * scale).coerceIn(-midY + 10f, midY - 10f)
                                        if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                    }
                                    drawPath(path = path, color = color, style = Stroke(width = 2f))
                                }

                                drawTrace(accelXHistory, NeonCyan, 4.5f)
                                drawTrace(accelYHistory, NeonEmerald, 4.5f)
                                drawTrace(accelZHistory, NeonCoral, 4.5f)
                                drawTrace(networkThroughputHistory.map { it / 100f }, NeonAmber, 1.2f)
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "TIME BASE: 20ms/DIV • SAMPLING: ${samplingRateHz}Hz",
                                    fontSize = 9.sp,
                                    color = Color(0xFF64748B),
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "LIVE BUFFER: ${accelXHistory.size} FRAMES",
                                    fontSize = 9.sp,
                                    color = NeonCyan,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }

            StreamDisplayMode.HEX_DUMP -> {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF030712)),
                        border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "RAW PACKET BYTESTREAM HEX DUMP",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonEmerald,
                                    fontFamily = FontFamily.Monospace
                                )
                                IconButton(
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString(hexLines.joinToString("\n")))
                                        viewModel.phoneController.hapticHeavyClick()
                                    },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.ContentCopy, contentDescription = "Copy Hex", tint = NeonEmerald, modifier = Modifier.size(16.dp))
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF020617), RoundedCornerShape(8.dp))
                                    .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(8.dp))
                                    .padding(10.dp)
                            ) {
                                hexLines.forEach { line ->
                                    Text(
                                        text = line,
                                        fontSize = 9.5.sp,
                                        color = NeonEmerald,
                                        fontFamily = FontFamily.Monospace,
                                        lineHeight = 14.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            StreamDisplayMode.JSON_TREE -> {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
                        border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "STRUCTURED LIVE TELEMETRY PAYLOAD",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonPurple,
                                    fontFamily = FontFamily.Monospace
                                )
                                IconButton(
                                    onClick = {
                                        val sampleJson = """
                                            {
                                              "timestamp_ms": ${System.currentTimeMillis()},
                                              "sensors": {
                                                "accel_x": ${hardware.accelerometer.first},
                                                "accel_y": ${hardware.accelerometer.second},
                                                "accel_z": ${hardware.accelerometer.third},
                                                "lux": ${hardware.ambientLightLux},
                                                "pressure_hpa": ${hardware.barometerPressureHpa}
                                              },
                                              "network": {
                                                "rx_kbps": ${network.rxSpeedKbps},
                                                "tx_kbps": ${network.txSpeedKbps},
                                                "ping_ms": ${network.pingLatencyMs}
                                              },
                                              "ai_engine": {
                                                "token_rate": ${aiTelemetry.tokenThroughputToksPerSec},
                                                "cache_hit_rate": ${aiTelemetry.promptCacheHitRatePercent}%
                                              }
                                            }
                                        """.trimIndent()
                                        clipboardManager.setText(AnnotatedString(sampleJson))
                                        viewModel.phoneController.hapticHeavyClick()
                                    },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.ContentCopy, contentDescription = "Copy JSON", tint = NeonPurple, modifier = Modifier.size(16.dp))
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = """
{
  "timestamp_ms": ${System.currentTimeMillis()},
  "sampling_rate_hz": $samplingRateHz,
  "hardware": {
    "battery_pct": ${hardware.batteryPercent},
    "battery_mv": ${hardware.batteryVoltageMv},
    "temp_c": ${hardware.batteryTemperatureC},
    "accel": [${hardware.accelerometer.first}, ${hardware.accelerometer.second}, ${hardware.accelerometer.third}]
  },
  "compute": {
    "cpu_usage_pct": ${cpu.overallCpuUsage},
    "ram_used_mb": ${memory.heapUsedMb},
    "active_threads": ${cpu.activeThreadCount}
  },
  "network": {
    "iface": "${network.activeInterface}",
    "rx_kbps": ${network.rxSpeedKbps},
    "tx_kbps": ${network.txSpeedKbps},
    "ping_ms": ${network.pingLatencyMs}
  },
  "ai_neural_runtime": {
    "npu_load_pct": ${aiTelemetry.npuLoadPercent},
    "toks_sec": ${aiTelemetry.tokenThroughputToksPerSec},
    "model": "${aiTelemetry.activeModelName}"
  }
}
                                """.trimIndent(),
                                fontSize = 10.sp,
                                color = Color(0xFFE2E8F0),
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SensorChannelCard(
    title: String,
    value: String,
    unit: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF1E293B),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(text = title, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = color, fontFamily = FontFamily.Monospace)
            Spacer(modifier = Modifier.height(3.dp))
            Text(text = value, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, fontFamily = FontFamily.Monospace)
            Text(text = unit, fontSize = 8.5.sp, color = Color(0xFF64748B), fontFamily = FontFamily.Monospace)
        }
    }
}

@Composable
private fun LegendBadge(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(6.dp).background(color, CircleShape))
        Spacer(modifier = Modifier.width(3.dp))
        Text(text = label, fontSize = 8.5.sp, color = color, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
    }
}
