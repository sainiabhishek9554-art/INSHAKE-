package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.system.radio.*
import com.example.ui.InshakeViewModel
import com.example.ui.components.CyberCard
import com.example.ui.components.NeonBadge
import com.example.ui.theme.*
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RfSpectrogramScreen(viewModel: InshakeViewModel) {
    var activeSigintTab by remember { mutableStateOf(0) }
    val selectedBand by viewModel.selectedRfBand.collectAsState()
    val rfPeaks by viewModel.rfSignalPeaks.collectAsState()
    val isSigintScanning by viewModel.isSigintScanning.collectAsState()
    val bleSpoofReports by viewModel.bleBeaconSpoofReports.collectAsState()
    val rogueApAlerts by viewModel.rogueApAlerts.collectAsState()

    // SDR Engine Live State
    val sdrState by SdrRadioEngine.liveState.collectAsState()
    val waterfallRows by SdrRadioEngine.waterfallRows.collectAsState()
    val iqPoints by SdrRadioEngine.iqScatter.collectAsState()

    // Visualizer Mode: 0 = Spectrum & Waterfall, 1 = I/Q Constellation & RF Controls
    var visualizerMode by remember { mutableStateOf(0) }
    var showLegacyMeshAnalyzer by remember { mutableStateOf(false) }
    var showManualTuneDialog by remember { mutableStateOf(false) }
    var manualFreqInput by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        onDispose {
            SdrRadioEngine.stopAudio()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("rf_spectrogram_layout"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // SIGINT Suite Subtabs Header
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val tabs = listOf("📡 SDR Receiver & Decoders", "📶 BLE Beacon & Spoof Mapper", "🛡️ Rogue AP Detector")
                items(tabs.size) { idx ->
                    val isSel = activeSigintTab == idx
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                activeSigintTab = idx
                                viewModel.phoneController.hapticTick()
                            }
                            .testTag("sigint_subtab_$idx"),
                        color = if (isSel) NeonCyan.copy(alpha = 0.22f) else CyberDarkSurface,
                        border = BorderStroke(1.dp, if (isSel) NeonCyan else CyberCardBorder)
                    ) {
                        Text(
                            text = tabs[idx],
                            color = if (isSel) NeonCyan else CyberTextSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        when (activeSigintTab) {
            0 -> {
                // ==========================================
                // 1. SDR RECEIVER MAIN HUD & TUNER
                // ==========================================
                item {
                    CyberCard(borderColor = NeonCyan, glowColor = NeonCyan.copy(alpha = 0.12f)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Header: Device & Audio Controls
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (sdrState.activeCarrier != null) NeonEmerald else NeonAmber)
                                    )
                                    Text(
                                        text = "SDR RTL-2832U / HACKRF RECEIVER",
                                        color = NeonCyan,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    // Audio Playback Button
                                    IconButton(
                                        onClick = {
                                            SdrRadioEngine.toggleAudioPlayback()
                                            viewModel.phoneController.hapticTick()
                                        },
                                        modifier = Modifier.size(28.dp).testTag("sdr_audio_toggle")
                                    ) {
                                        Icon(
                                            imageVector = if (sdrState.isAudioPlaying) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                                            contentDescription = "Audio Playback",
                                            tint = if (sdrState.isAudioPlaying) NeonEmerald else CyberTextMuted,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }

                                    // Auto-Scan Sweeper
                                    FilledTonalButton(
                                        onClick = {
                                            SdrRadioEngine.toggleAutoScan()
                                            viewModel.phoneController.hapticTick()
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = if (sdrState.isAutoScanning) NeonCoral.copy(alpha = 0.25f) else CyberDarkSurface
                                        ),
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.height(26.dp)
                                    ) {
                                        Text(
                                            text = if (sdrState.isAutoScanning) "SWEEPING..." else "AUTO-SCAN",
                                            color = if (sdrState.isAutoScanning) NeonCoral else NeonCyan,
                                            fontSize = 9.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // Big Tuner Readout & S-Meter
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = String.format(Locale.US, "%.3f MHz", sdrState.tunedFrequencyMhz),
                                            color = Color.White,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Black,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        Text(
                                            text = sdrState.activeCarrier?.stationName ?: "NO DETECTED CARRIER",
                                            color = if (sdrState.activeCarrier != null) NeonCyan else CyberTextSecondary,
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    // Direct Frequency Input Button
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable {
                                                manualFreqInput = String.format(Locale.US, "%.3f", sdrState.tunedFrequencyMhz)
                                                showManualTuneDialog = true
                                                viewModel.phoneController.hapticTick()
                                            }
                                            .testTag("sdr_manual_tune_button"),
                                        color = CyberDarkSurface,
                                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Direct Frequency Entry",
                                                tint = NeonCyan,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = "ENTRY",
                                                color = NeonCyan,
                                                fontSize = 8.5.sp,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    NeonBadge(
                                        text = sdrState.demodMode.label,
                                        color = NeonAmber
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "SIGNAL: ${String.format(Locale.US, "%.1f", sdrState.signalRssiDbm)} dBm (${sdrState.sMeterScore})",
                                        color = if (sdrState.activeCarrier != null) NeonEmerald else CyberTextSecondary,
                                        fontSize = 9.5.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // S-Meter Bar Visualization
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("S-METER: S1  S3  S5  S7  S9  +20  +40dB", color = CyberTextMuted, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                                    Text("SNR: ${String.format(Locale.US, "%.1f", sdrState.snrDb)} dB", color = NeonCyan, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                }
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(CyberDarkSurface)
                                ) {
                                    val pct = ((sdrState.signalRssiDbm - -110f) / 75f).coerceIn(0.02f, 1.0f)
                                    val barColor = when {
                                        sdrState.signalRssiDbm > -60f -> NeonCoral
                                        sdrState.signalRssiDbm > -80f -> NeonAmber
                                        else -> NeonCyan
                                    }
                                    drawRect(color = barColor, topLeft = Offset.Zero, size = Size(size.width * pct, size.height))
                                }
                            }

                            // Quick Frequency Step Buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val steps = listOf(-1.0f to "-1M", -0.1f to "-100k", -0.0125f to "-12k", 0.0125f to "+12k", 0.1f to "+100k", 1.0f to "+1M")
                                steps.forEach { (delta, label) ->
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(5.dp))
                                            .clickable {
                                                SdrRadioEngine.stepFrequency(delta)
                                                viewModel.phoneController.hapticTick()
                                            },
                                        color = CyberDarkSurface,
                                        border = BorderStroke(1.dp, CyberCardBorder)
                                    ) {
                                        Text(
                                            text = label,
                                            color = NeonCyan,
                                            fontSize = 9.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            // Active Band Frequency Slider
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                val band = sdrState.activeBand
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${band.icon} ${band.title}: ${band.startFreqMhz} - ${band.endFreqMhz} MHz",
                                        color = CyberTextSecondary,
                                        fontSize = 9.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = "BW: ${sdrState.demodMode.bandwidthKhz} kHz",
                                        color = NeonAmber,
                                        fontSize = 9.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }

                                Slider(
                                    value = sdrState.tunedFrequencyMhz.coerceIn(band.startFreqMhz, band.endFreqMhz),
                                    onValueChange = {
                                        SdrRadioEngine.tuneFrequency(it)
                                    },
                                    valueRange = band.startFreqMhz..band.endFreqMhz,
                                    colors = SliderDefaults.colors(
                                        thumbColor = NeonCyan,
                                        activeTrackColor = NeonCyan,
                                        inactiveTrackColor = CyberDarkSurface
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            // Carriers / Transmitters in Current Band Quick-Tap Chips
                            val carriersInCurrentBand = remember(sdrState.activeBand) {
                                SdrRadioEngine.knownCarriers.filter {
                                    it.frequencyMhz >= sdrState.activeBand.startFreqMhz &&
                                    it.frequencyMhz <= sdrState.activeBand.endFreqMhz
                                }
                            }

                            if (carriersInCurrentBand.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "STATIONS & TRANSPONDERS IN BAND (${carriersInCurrentBand.size}):",
                                            color = NeonCyan,
                                            fontSize = 9.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "TAP TO LOCK",
                                            color = CyberTextMuted,
                                            fontSize = 7.5.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }

                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        items(carriersInCurrentBand) { carrier ->
                                            val isLocked = sdrState.activeCarrier?.frequencyMhz == carrier.frequencyMhz
                                            Surface(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .clickable {
                                                        SdrRadioEngine.tuneToCarrier(carrier)
                                                        viewModel.phoneController.hapticTick()
                                                    }
                                                    .testTag("carrier_chip_${carrier.frequencyMhz}"),
                                                color = if (isLocked) NeonEmerald.copy(alpha = 0.22f) else CyberDarkSurface,
                                                border = BorderStroke(1.dp, if (isLocked) NeonEmerald else CyberCardBorder)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(6.dp)
                                                            .clip(CircleShape)
                                                            .background(if (isLocked) NeonEmerald else CyberTextMuted)
                                                    )
                                                    Text(
                                                        text = carrier.stationName,
                                                        color = if (isLocked) NeonEmerald else Color.White,
                                                        fontSize = 9.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = String.format(Locale.US, "%.3fM", carrier.frequencyMhz),
                                                        color = NeonAmber,
                                                        fontSize = 8.5.sp,
                                                        fontFamily = FontFamily.Monospace
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ==========================================
                // 2. SDR FREQUENCY BAND PRESET SELECTOR
                // ==========================================
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "SELECT RF SPECTRUM BAND:",
                            color = NeonAmber,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(SdrBandCategory.values()) { bandCategory ->
                                val isSelected = bandCategory == sdrState.activeBand
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            SdrRadioEngine.selectBand(bandCategory)
                                            viewModel.phoneController.hapticTick()
                                            viewModel.voiceManager.speak("Tuned to ${bandCategory.title}", "en")
                                        }
                                        .testTag("sdr_band_preset_${bandCategory.name}"),
                                    color = if (isSelected) NeonAmber.copy(alpha = 0.22f) else CyberDarkSurface,
                                    border = BorderStroke(1.dp, if (isSelected) NeonAmber else CyberCardBorder)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                    ) {
                                        Text(bandCategory.icon, fontSize = 11.sp)
                                        Column {
                                            Text(
                                                text = bandCategory.title,
                                                color = if (isSelected) NeonAmber else CyberTextPrimary,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = FontFamily.Monospace
                                            )
                                            Text(
                                                text = "${bandCategory.defaultFreqMhz} MHz",
                                                color = CyberTextSecondary,
                                                fontSize = 9.sp,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ==========================================
                // 3. DEMODULATION SCHEME SELECTOR
                // ==========================================
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("DEMODULATION PROTOCOL:", color = NeonEmerald, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            Text(sdrState.demodMode.description, color = CyberTextMuted, fontSize = 9.sp, maxLines = 1)
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(SdrDemodMode.values()) { mode ->
                                val isSelected = mode == sdrState.demodMode
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            SdrRadioEngine.setDemodMode(mode)
                                            viewModel.phoneController.hapticTick()
                                        }
                                        .testTag("sdr_mode_${mode.name}"),
                                    color = if (isSelected) NeonEmerald.copy(alpha = 0.22f) else CyberDarkSurface,
                                    border = BorderStroke(1.dp, if (isSelected) NeonEmerald else CyberCardBorder)
                                ) {
                                    Text(
                                        text = mode.label,
                                        color = if (isSelected) NeonEmerald else CyberTextSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // ==========================================
                // 4. DUAL VISUALIZER ENGINE (WATERFALL VS CONSTELLATION)
                // ==========================================
                item {
                    CyberCard(borderColor = NeonCyan) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // View Switcher Bar
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    val visualizerTabs = listOf("📈 FFT SPECTRUM & WATERFALL", "🌌 I/Q CONSTELLATION & GAIN")
                                    visualizerTabs.forEachIndexed { index, label ->
                                        val isSel = visualizerMode == index
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable {
                                                    visualizerMode = index
                                                    viewModel.phoneController.hapticTick()
                                                },
                                            color = if (isSel) NeonCyan.copy(alpha = 0.2f) else CyberDarkSurface,
                                            border = BorderStroke(1.dp, if (isSel) NeonCyan else CyberCardBorder)
                                        ) {
                                            Text(
                                                text = label,
                                                color = if (isSel) NeonCyan else CyberTextSecondary,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = FontFamily.Monospace,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = if (sdrState.isSquelchOpen) "GATE: OPEN" else "SQUELCHED",
                                    color = if (sdrState.isSquelchOpen) NeonEmerald else NeonCoral,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }

                            if (visualizerMode == 0) {
                                // ------------------------------------
                                // FFT SPECTRUM OSCILLOSCOPE
                                // ------------------------------------
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(75.dp)
                                        .border(1.dp, CyberCardBorder, RoundedCornerShape(6.dp))
                                        .background(CyberBlack)
                                ) {
                                    val w = size.width
                                    val h = size.height
                                    val latestRow = waterfallRows.firstOrNull() ?: List(64) { 0.1f }

                                    // Grid background lines
                                    val gridSteps = 4
                                    for (i in 1..gridSteps) {
                                        val gy = (h / (gridSteps + 1)) * i
                                        drawLine(
                                            color = CyberCardBorder.copy(alpha = 0.35f),
                                            start = Offset(0f, gy),
                                            end = Offset(w, gy),
                                            strokeWidth = 0.8f
                                        )
                                    }

                                    // Spectrum path
                                    val path = Path()
                                    path.moveTo(0f, h - 4f)
                                    val pointsCount = latestRow.size

                                    for (i in 0 until pointsCount) {
                                        val x = (i / (pointsCount - 1).toFloat()) * w
                                        val amp = latestRow[i].coerceIn(0f, 1f)
                                        val y = (h - (amp * (h - 8f)) - 4f).coerceIn(4f, h - 4f)
                                        path.lineTo(x, y)
                                    }
                                    path.lineTo(w, h - 4f)

                                    drawPath(
                                        path = path,
                                        color = NeonCyan.copy(alpha = 0.75f),
                                        style = Stroke(width = 1.8.dp.toPx())
                                    )

                                    // Center Tuned Frequency Marker
                                    val centerX = w / 2f
                                    drawLine(
                                        color = NeonAmber,
                                        start = Offset(centerX, 0f),
                                        end = Offset(centerX, h),
                                        strokeWidth = 2.dp.toPx()
                                    )

                                    // Bandwidth window shaded box around center
                                    val halfBwPx = 18f
                                    drawRect(
                                        color = NeonAmber.copy(alpha = 0.15f),
                                        topLeft = Offset(centerX - halfBwPx, 0f),
                                        size = Size(halfBwPx * 2f, h)
                                    )
                                }

                                // FFT Frequency Calibration Ruler
                                val spanMhz = when (sdrState.demodMode) {
                                    SdrDemodMode.WFM -> 8.0f
                                    SdrDemodMode.ADSB -> 12.0f
                                    SdrDemodMode.ASK, SdrDemodMode.FSK -> 2.5f
                                    else -> 1.0f
                                }
                                val leftFreq = sdrState.tunedFrequencyMhz - (spanMhz / 2f)
                                val rightFreq = sdrState.tunedFrequencyMhz + (spanMhz / 2f)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = String.format(Locale.US, "%.2f M", leftFreq),
                                        color = CyberTextMuted,
                                        fontSize = 7.5.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = String.format(Locale.US, "▼ %.3f MHz (SPAN: %.1f MHz)", sdrState.tunedFrequencyMhz, spanMhz),
                                        color = NeonAmber,
                                        fontSize = 8.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.2f M", rightFreq),
                                        color = CyberTextMuted,
                                        fontSize = 7.5.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }

                                // ------------------------------------
                                // HIGH-DENSITY COLOR WATERFALL GRID
                                // ------------------------------------
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(115.dp)
                                        .border(1.dp, CyberCardBorder, RoundedCornerShape(6.dp))
                                ) {
                                    val rowCount = waterfallRows.size.coerceAtLeast(1)
                                    val colCount = 64
                                    val cellW = size.width / colCount.toFloat()
                                    val cellH = size.height / rowCount.toFloat()

                                    waterfallRows.forEachIndexed { rIdx, rowBins ->
                                        rowBins.forEachIndexed { cIdx, amp ->
                                            val color = when {
                                                amp > 0.82f -> Color(0xFFFF1744).copy(alpha = amp) // Hot Magenta/Red
                                                amp > 0.65f -> NeonCoral.copy(alpha = amp)
                                                amp > 0.45f -> NeonAmber.copy(alpha = amp)
                                                amp > 0.25f -> NeonCyan.copy(alpha = amp)
                                                else -> Color(0xFF0D47A1).copy(alpha = amp * 0.7f)
                                            }
                                            drawRect(
                                                color = color,
                                                topLeft = Offset(cIdx * cellW, rIdx * cellH),
                                                size = Size(cellW + 1f, cellH + 1f)
                                            )
                                        }
                                    }
                                }
                            } else {
                                // ------------------------------------
                                // I/Q CONSTELLATION SCOPE & GAIN CONTROLS
                                // ------------------------------------
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // I/Q Cartesian Canvas
                                    Box(
                                        modifier = Modifier
                                            .size(150.dp)
                                            .border(1.dp, CyberCardBorder, RoundedCornerShape(8.dp))
                                            .background(CyberBlack),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                                            val cx = size.width / 2f
                                            val cy = size.height / 2f
                                            val radius = kotlin.math.min(cx, cy) * 0.9f

                                            // Concentric circles
                                            drawCircle(color = CyberCardBorder.copy(alpha = 0.5f), radius = radius * 0.5f, center = Offset(cx, cy), style = Stroke(0.8f))
                                            drawCircle(color = CyberCardBorder.copy(alpha = 0.7f), radius = radius, center = Offset(cx, cy), style = Stroke(1.0f))

                                            // I & Q Axes
                                            drawLine(color = CyberCardBorder, start = Offset(cx, cy - radius), end = Offset(cx, cy + radius), strokeWidth = 1f)
                                            drawLine(color = CyberCardBorder, start = Offset(cx - radius, cy), end = Offset(cx + radius, cy), strokeWidth = 1f)

                                            // Plot I/Q scatter points
                                            iqPoints.forEach { pt ->
                                                val px = cx + (pt.i * radius)
                                                val py = cy - (pt.q * radius)
                                                drawCircle(
                                                    color = NeonCyan.copy(alpha = 0.85f),
                                                    radius = 2.5f,
                                                    center = Offset(px, py)
                                                )
                                            }
                                        }
                                    }

                                    // RF Gain & Squelch Sliders
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text("RF GAIN & SQUELCH CONTROLS", color = NeonCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)

                                        Column {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("LNA GAIN", color = CyberTextSecondary, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                                                Text("${sdrState.lnaGainDb} dB", color = NeonCyan, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                            }
                                            Slider(
                                                value = sdrState.lnaGainDb.toFloat(),
                                                onValueChange = { SdrRadioEngine.setLnaGain(it.toInt()) },
                                                valueRange = 0f..48f,
                                                colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                                            )
                                        }

                                        Column {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("SQUELCH THRESHOLD", color = CyberTextSecondary, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                                                Text("${sdrState.squelchDbm.toInt()} dBm", color = NeonAmber, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                            }
                                            Slider(
                                                value = sdrState.squelchDbm,
                                                onValueChange = { SdrRadioEngine.setSquelch(it) },
                                                valueRange = -110f..-40f,
                                                colors = SliderDefaults.colors(thumbColor = NeonAmber, activeTrackColor = NeonAmber)
                                            )
                                        }

                                        Column {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("AUDIO VOLUME", color = CyberTextSecondary, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                                                Text("${(sdrState.volume * 100).toInt()}%", color = NeonEmerald, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                            }
                                            Slider(
                                                value = sdrState.volume,
                                                onValueChange = { SdrRadioEngine.setVolume(it) },
                                                valueRange = 0f..1f,
                                                colors = SliderDefaults.colors(thumbColor = NeonEmerald, activeTrackColor = NeonEmerald)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ==========================================
                // 5. LIVE DECODER & PROTOCOL CONSOLE
                // ==========================================
                item {
                    CyberCard(borderColor = NeonEmerald) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(imageVector = Icons.Default.Terminal, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(16.dp))
                                    Text("LIVE STREAM DECODER & TELEMETRY", color = NeonEmerald, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }
                                NeonBadge(
                                    text = if (sdrState.activeCarrier != null) "CARRIER LOCKED" else "SEARCHING",
                                    color = if (sdrState.activeCarrier != null) NeonEmerald else NeonAmber
                                )
                            }

                            // If ADS-B Radar is active, show the interactive Aircraft Transponder Flight Table!
                            if (sdrState.adsbRadarActive && sdrState.adsbFlights.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "MODE-S 1090 MHz TRANSPONDER AIRBORNE RADAR:",
                                        color = NeonAmber,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )

                                    sdrState.adsbFlights.forEach { flight ->
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            color = if (flight.isEmergency) NeonCoral.copy(alpha = 0.15f) else CyberDarkSurface,
                                            shape = RoundedCornerShape(6.dp),
                                            border = BorderStroke(1.dp, if (flight.isEmergency) NeonCoral else CyberCardBorder)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Text(flight.callsign, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                                        if (flight.isEmergency) {
                                                            NeonBadge(text = "SQUAWK 7700 ALERT", color = NeonCoral)
                                                        }
                                                    }
                                                    Text(
                                                        text = "ICAO: 0x${flight.icao24} • SQWK: ${flight.squawk} • HDG: ${flight.headingDeg}°",
                                                        color = CyberTextSecondary,
                                                        fontSize = 8.5.sp,
                                                        fontFamily = FontFamily.Monospace
                                                    )
                                                }

                                                Column(horizontalAlignment = Alignment.End) {
                                                    Text("${flight.altitudeFt} ft", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                                    Text("${flight.speedKts} kts • ${flight.distanceKm} km", color = NeonEmerald, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Raw binary payload HEX stream
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("DEMODULATED HEX PAYLOAD:", color = CyberTextMuted, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = CyberDarkSurface,
                                    shape = RoundedCornerShape(4.dp),
                                    border = BorderStroke(1.dp, CyberCardBorder)
                                ) {
                                    Text(
                                        text = sdrState.hexStream,
                                        color = NeonCyan,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.padding(6.dp),
                                        letterSpacing = 1.sp
                                    )
                                }
                            }

                            // Decoded dynamic context fields
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("DECODED TELEMETRY STREAM:", color = NeonEmerald, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = CyberDarkSurface,
                                    shape = RoundedCornerShape(4.dp),
                                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = sdrState.decodedPayload,
                                        color = if (sdrState.activeCarrier != null) NeonEmerald else CyberTextSecondary,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.padding(6.dp)
                                    )
                                }
                            }

                            // RDS / RBDS RadioText Banner
                            if (sdrState.rdsRadioText.isNotBlank()) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = NeonAmber.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(4.dp),
                                    border = BorderStroke(1.dp, NeonAmber.copy(alpha = 0.35f))
                                ) {
                                    Text(
                                        text = "📡 RDS/METADATA: ${sdrState.rdsRadioText}",
                                        color = NeonAmber,
                                        fontSize = 9.5.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(6.dp)
                                    )
                                }
                            }

                            // Voice synthesized readout button
                            Button(
                                onClick = {
                                    val speech = if (sdrState.activeCarrier != null) {
                                        "${sdrState.activeCarrier?.stationName}. Demodulated data is: ${sdrState.decodedPayload}"
                                    } else {
                                        "No carrier locked at ${String.format(Locale.US, "%.3f", sdrState.tunedFrequencyMhz)} megahertz."
                                    }
                                    viewModel.voiceManager.speak(speech, "en")
                                    viewModel.phoneController.hapticTick()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text("PLAY VOICE DECODED REPORT", color = CyberBlack, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Collapsible Legacy Mesh Analyzer
                item {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showLegacyMeshAnalyzer = !showLegacyMeshAnalyzer }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (showLegacyMeshAnalyzer) "HIDE 2.4/5GHz SYSTEM RADIO MATRIX ▼" else "SHOW 2.4/5GHz SYSTEM RADIO MATRIX ▶",
                                color = CyberTextSecondary,
                                fontSize = 9.5.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        AnimatedVisibility(visible = showLegacyMeshAnalyzer) {
                            LiveRfSpectrumAnalyzerView(
                                selectedBand = selectedBand,
                                peaks = rfPeaks,
                                isScanning = isSigintScanning,
                                onSelectBand = { viewModel.setRfBand(it) },
                                onTriggerScan = { viewModel.scanSigintRadioMesh() }
                            )
                        }
                    }
                }
            }
            1 -> {
                // BLE Beacon Mapper & Spoof Detector
                item {
                    BleBeaconMapperSpoofView(
                        reports = bleSpoofReports,
                        isScanning = isSigintScanning,
                        onRescan = { viewModel.scanSigintRadioMesh() }
                    )
                }
            }
            2 -> {
                // Rogue AP & Evil Twin Detector
                item {
                    RogueApDetectorView(
                        alerts = rogueApAlerts,
                        isScanning = isSigintScanning,
                        onQuarantine = { viewModel.quarantineRogueAp(it) }
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    // Manual Direct Frequency Input Dialog
    if (showManualTuneDialog) {
        AlertDialog(
            onDismissRequest = { showManualTuneDialog = false },
            title = {
                Text(
                    text = "DIRECT FREQUENCY TUNE",
                    color = NeonCyan,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter precise RF frequency in MHz (0.1 - 6000.0 MHz):",
                        color = CyberTextSecondary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )

                    OutlinedTextField(
                        value = manualFreqInput,
                        onValueChange = { manualFreqInput = it },
                        modifier = Modifier.fillMaxWidth().testTag("manual_frequency_textfield"),
                        placeholder = { Text("e.g. 101.1 or 118.7", color = CyberTextMuted, fontSize = 12.sp) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = CyberCardBorder,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        singleLine = true
                    )

                    Text(
                        text = "QUICK TARGET PRESETS:",
                        color = NeonAmber,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )

                    val presets = listOf(
                        "101.1" to "FM Music",
                        "118.7" to "Air SFO",
                        "121.5" to "Guard",
                        "137.1" to "WX Sat",
                        "146.52" to "Ham 2M",
                        "156.8" to "Marine 16",
                        "162.4" to "NOAA WX",
                        "433.92" to "Key Fob",
                        "446.0" to "PMR446",
                        "868.3" to "LoRa",
                        "915.0" to "Smart AMR",
                        "1090.0" to "ADS-B"
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(presets) { (freq, name) ->
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable {
                                        manualFreqInput = freq
                                    },
                                color = CyberDarkSurface,
                                border = BorderStroke(1.dp, CyberCardBorder)
                            ) {
                                Text(
                                    text = "$freq\n($name)",
                                    color = NeonCyan,
                                    fontSize = 7.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = manualFreqInput.toFloatOrNull()
                        if (parsed != null && parsed > 0f) {
                            SdrRadioEngine.tuneFrequency(parsed)
                            viewModel.phoneController.hapticTick()
                        }
                        showManualTuneDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                    modifier = Modifier.testTag("dialog_confirm_tune_button")
                ) {
                    Text("TUNE", color = CyberBlack, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showManualTuneDialog = false }) {
                    Text("CANCEL", color = CyberTextSecondary)
                }
            },
            containerColor = CyberDarkSurface
        )
    }
}
