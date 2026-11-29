package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CrisisAlert
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system.satellite.CcsdsTelemetryEwEngine
import com.example.system.satellite.JammingCountermeasureMode
import com.example.system.satellite.ModulationType
import com.example.ui.InshakeViewModel
import com.example.ui.theme.CyberBlack
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPurple
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun CcsdsTelemetryEwDeck(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val housekeeping by CcsdsTelemetryEwEngine.housekeeping.collectAsState()
    val latestFrame by CcsdsTelemetryEwEngine.latestFrame.collectAsState()
    val modulation by CcsdsTelemetryEwEngine.modulation.collectAsState()
    val countermeasure by CcsdsTelemetryEwEngine.countermeasure.collectAsState()
    val iqPoints by CcsdsTelemetryEwEngine.iqPoints.collectAsState()
    val isJammed by CcsdsTelemetryEwEngine.isUplinkJammingActive.collectAsState()

    LaunchedEffect(Unit) {
        while (true) {
            delay(1200)
            CcsdsTelemetryEwEngine.stepSimulation()
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ccsds_telemetry_ew_deck"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. CCSDS AOS / TM PACKET DECODER BANNER
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = if (isJammed && !countermeasure.isSecure) Color(0xFF2B080C) else CyberDarkSurface,
            border = BorderStroke(1.5.dp, if (isJammed && !countermeasure.isSecure) NeonCoral else CyberCardBorder)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(if (isJammed && !countermeasure.isSecure) NeonCoral else NeonCyan)
                        )
                        Text(
                            text = "📡 CCSDS AOS TELEMETRY FRAME DECODER",
                            color = NeonCyan,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = (if (isJammed && !countermeasure.isSecure) NeonCoral else NeonEmerald).copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, if (isJammed && !countermeasure.isSecure) NeonCoral else NeonEmerald)
                    ) {
                        Text(
                            text = latestFrame.reedSolomonStatus,
                            color = if (isJammed && !countermeasure.isSecure) NeonCoral else NeonEmerald,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(6.dp),
                    color = CyberBlack,
                    border = BorderStroke(1.dp, CyberCardBorder)
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("SCID: 0x${latestFrame.spacecraftId.toString(16).uppercase()} | VCID: ${latestFrame.virtualChannelId}", color = CyberTextSecondary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                            Text("MCFC: #${latestFrame.masterFrameCount}", color = NeonAmber, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                        }
                        Text("PAYLOAD RAW: ${latestFrame.payloadHexSnippet}", color = NeonEmerald, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("BER: ${String.format(Locale.US, "%.2e", latestFrame.bitErrorRate)}", color = if (latestFrame.bitErrorRate > 1e-4) NeonCoral else CyberTextSecondary, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                            Text("FEC: Reed-Solomon (255, 223) + LDPC", color = CyberTextSecondary, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }

        // 2. I/Q CONSTELLATION SPECTROGRAM
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = CyberDarkSurface,
            border = BorderStroke(1.dp, CyberCardBorder)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "📶 I/Q CONSTELLATION DIAGRAM",
                        color = NeonEmerald,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    Text(
                        text = modulation.label,
                        color = NeonCyan,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Modulation selector chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val mods = ModulationType.values()
                    items(mods) { mod ->
                        val isSel = modulation == mod
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    viewModel.phoneController.hapticTick()
                                    CcsdsTelemetryEwEngine.setModulation(mod)
                                },
                            color = if (isSel) NeonCyan.copy(alpha = 0.25f) else CyberBlack,
                            border = BorderStroke(1.dp, if (isSel) NeonCyan else CyberCardBorder)
                        ) {
                            Text(
                                text = mod.name,
                                color = if (isSel) NeonCyan else CyberTextSecondary,
                                fontSize = 8.5.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Canvas I/Q Constellation Plot
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(CyberBlack)
                        .border(BorderStroke(1.dp, CyberCardBorder), RoundedCornerShape(8.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val centerX = size.width / 2f
                        val centerY = size.height / 2f
                        val scale = 45.dp.toPx()

                        // Draw I & Q Axis
                        drawLine(Color(0xFF1E293B), Offset(0f, centerY), Offset(size.width, centerY), 1.dp.toPx())
                        drawLine(Color(0xFF1E293B), Offset(centerX, 0f), Offset(centerX, size.height), 1.dp.toPx())

                        // Unit circle
                        drawCircle(
                            color = Color(0xFF1E293B),
                            radius = scale,
                            center = Offset(centerX, centerY),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx())
                        )

                        // Render I/Q scatter points
                        iqPoints.forEach { pt ->
                            val ptX = centerX + pt.i * scale
                            val ptY = centerY - pt.q * scale
                            val dotColor = if (pt.isNoisy) NeonCoral.copy(alpha = 0.8f) else NeonEmerald.copy(alpha = 0.9f)
                            drawCircle(
                                color = dotColor,
                                radius = 2.5.dp.toPx(),
                                center = Offset(ptX, ptY)
                            )
                        }
                    }

                    Text("In-Phase (I)", color = CyberTextSecondary, fontSize = 7.5.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp))
                    Text("Quadrature (Q)", color = CyberTextSecondary, fontSize = 7.5.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.align(Alignment.TopStart).padding(4.dp))
                }
            }
        }

        // 3. SPACECRAFT HOUSEKEEPING SUBSYSTEMS
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = CyberDarkSurface,
            border = BorderStroke(1.dp, CyberCardBorder)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "🛰️ SPACECRAFT BUS & SUBSYSTEMS HEALTH",
                    color = NeonAmber,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HkTile(
                        title = "MAIN BUS",
                        value = "${String.format(Locale.US, "%.1f", housekeeping.busVoltageV)} V",
                        subtitle = "${String.format(Locale.US, "%.0f", housekeeping.solarArrayPowerWatts)} W Solar",
                        color = NeonCyan,
                        modifier = Modifier.weight(1f)
                    )
                    HkTile(
                        title = "BATTERY SOC",
                        value = "${String.format(Locale.US, "%.1f", housekeeping.batterySocPercent)}%",
                        subtitle = "${housekeeping.batteryPackTempC}°C Temp",
                        color = NeonEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    HkTile(
                        title = "ADCS WHEEL 1",
                        value = "${String.format(Locale.US, "%.0f", housekeeping.reactionWheel1Rpm)} RPM",
                        subtitle = if (housekeeping.starTrackerLocked) "STAR LOCK OK" else "SEARCHING",
                        color = NeonPurple,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HkTile(
                        title = "PROPULSION",
                        value = "${housekeeping.hydrazineTankPressureBar} bar",
                        subtitle = "N2H4 Hydrazine",
                        color = NeonAmber,
                        modifier = Modifier.weight(1f)
                    )
                    HkTile(
                        title = "TWTA RF AMP",
                        value = "${String.format(Locale.US, "%.1f", housekeeping.twtaRfAmplifierTempC)}°C",
                        subtitle = "Thermal Safe",
                        color = NeonCyan,
                        modifier = Modifier.weight(1f)
                    )
                    HkTile(
                        title = "PAYLOAD",
                        value = housekeeping.payloadStatus,
                        subtitle = "Transponder Nominal",
                        color = NeonEmerald,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. ELECTRONIC WARFARE (EW) JAMMING DRILL & DEFENSE
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = CyberDarkSurface,
            border = BorderStroke(1.dp, CyberCardBorder)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "⚡ SPACE EW COUNTERMEASURES",
                        color = NeonCoral,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    Text(
                        text = countermeasure.label,
                        color = if (countermeasure.isSecure) NeonEmerald else NeonCoral,
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = {
                            viewModel.phoneController.hapticTick()
                            if (isJammed) {
                                CcsdsTelemetryEwEngine.clearJammingDrill()
                                Toast.makeText(context, "Jamming drill halted", Toast.LENGTH_SHORT).show()
                            } else {
                                CcsdsTelemetryEwEngine.triggerUplinkJammingDrill()
                                Toast.makeText(context, "Space EW Uplink Jamming Barrage Active", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isJammed) NeonEmerald else NeonCoral.copy(alpha = 0.2f),
                            contentColor = if (isJammed) Color.Black else NeonCoral
                        ),
                        border = BorderStroke(1.dp, if (isJammed) NeonEmerald else NeonCoral),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(if (isJammed) "HALT JAMMER" else "INJECT EW JAMMER", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }

                    Button(
                        onClick = {
                            viewModel.phoneController.hapticTick()
                            CcsdsTelemetryEwEngine.setCountermeasure(JammingCountermeasureMode.FAST_FREQUENCY_HOPPING)
                            Toast.makeText(context, "Fast Frequency-Hopping ECCM Engaged", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonEmerald.copy(alpha = 0.2f),
                            contentColor = NeonEmerald
                        ),
                        border = BorderStroke(1.dp, NeonEmerald),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("ENGAGE FREQ-HOP", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }
}

@Composable
private fun HkTile(title: String, value: String, subtitle: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = CyberBlack,
        border = BorderStroke(1.dp, CyberCardBorder)
    ) {
        Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = CyberTextSecondary, fontSize = 7.5.sp, fontFamily = FontFamily.Monospace)
            Text(value, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            Text(subtitle, color = color.copy(alpha = 0.8f), fontSize = 7.sp, fontFamily = FontFamily.Monospace)
        }
    }
}
