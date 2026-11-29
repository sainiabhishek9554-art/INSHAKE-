package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system.satellite.FrequencyBand
import com.example.system.satellite.NtnLinkBudgetEngine
import com.example.system.satellite.SatelliteOrbitClass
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
import java.util.Locale

@Composable
fun NtnLinkBudgetDeck(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val orbit by NtnLinkBudgetEngine.selectedOrbit.collectAsState()
    val band by NtnLinkBudgetEngine.selectedBand.collectAsState()
    val elevation by NtnLinkBudgetEngine.elevationAngleDeg.collectAsState()
    val rain by NtnLinkBudgetEngine.isSevereRainstorm.collectAsState()
    val linkCalc by NtnLinkBudgetEngine.linkResult.collectAsState()
    val sosPackets by NtnLinkBudgetEngine.recentSosPackets.collectAsState()

    var customSosMessage by remember { mutableStateOf("MAYDAY: SATELLITE RELAY REQUIRED") }

    val linkClosed = linkCalc.ebN0MarginDb > 0f
    val linkColor = if (linkClosed) NeonEmerald else NeonCoral

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ntn_link_budget_deck"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. 3GPP REL-17 NTN LINK CLOSURE BANNER
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = if (!linkClosed) Color(0xFF28080A) else CyberDarkSurface,
            border = BorderStroke(1.5.dp, if (!linkClosed) NeonCoral else CyberCardBorder)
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
                                .background(linkColor)
                        )
                        Text(
                            text = "📶 3GPP NTN LINK BUDGET (REL-17)",
                            color = NeonCyan,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = linkColor.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, linkColor)
                    ) {
                        Text(
                            text = linkCalc.linkMarginStatus,
                            color = linkColor,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = "Free Space Path Loss: ${String.format(Locale.US, "%.1f", linkCalc.freeSpacePathLossDb)} dB | Atmospheric: ${String.format(Locale.US, "%.1f", linkCalc.atmosphericGasLossDb + linkCalc.rainAttenuationDb)} dB | Total Attenuation: ${String.format(Locale.US, "%.1f", linkCalc.totalPathLossDb)} dB",
                    color = CyberTextSecondary,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace
                )

                // Margin bar
                LinearProgressIndicator(
                    progress = { ((linkCalc.ebN0MarginDb + 10f) / 25f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = linkColor,
                    trackColor = Color(0xFF1E293B)
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("C/N0: ${String.format(Locale.US, "%.1f", linkCalc.carrierToNoiseRatioCn0DbHz)} dB-Hz", color = NeonCyan, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                    Text("Eb/N0 Margin: ${String.format(Locale.US, "%.1f", linkCalc.ebN0MarginDb)} dB", color = linkColor, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    Text("Handset Tx: 23 dBm (200mW)", color = CyberTextSecondary, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                }
            }
        }

        // 2. ORBIT & FREQUENCY CONFIGURATION CONTROLS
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
                    text = "⚙️ SATELLITE ORBIT & FREQUENCY BAND",
                    color = NeonAmber,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )

                // Orbit selection chips
                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(SatelliteOrbitClass.values()) { orb ->
                        val isSel = orb == orbit
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    viewModel.phoneController.hapticTick()
                                    NtnLinkBudgetEngine.updateParameters(orb, band, elevation, rain)
                                },
                            color = if (isSel) NeonCyan.copy(alpha = 0.25f) else CyberBlack,
                            border = BorderStroke(1.dp, if (isSel) NeonCyan else CyberCardBorder)
                        ) {
                            Text(
                                text = orb.label,
                                color = if (isSel) NeonCyan else CyberTextSecondary,
                                fontSize = 8.5.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Band selection chips
                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(FrequencyBand.values()) { b ->
                        val isSel = b == band
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    viewModel.phoneController.hapticTick()
                                    NtnLinkBudgetEngine.updateParameters(orbit, b, elevation, rain)
                                },
                            color = if (isSel) NeonEmerald.copy(alpha = 0.25f) else CyberBlack,
                            border = BorderStroke(1.dp, if (isSel) NeonEmerald else CyberCardBorder)
                        ) {
                            Text(
                                text = b.label,
                                color = if (isSel) NeonEmerald else CyberTextSecondary,
                                fontSize = 8.5.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Elevation Slider
                Column {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("SATELLITE ELEVATION ANGLE:", color = CyberTextSecondary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                        Text("${String.format(Locale.US, "%.0f", elevation)}°", color = NeonCyan, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                    Slider(
                        value = elevation,
                        onValueChange = {
                            NtnLinkBudgetEngine.updateParameters(orbit, band, it, rain)
                        },
                        valueRange = 10f..90f,
                        colors = SliderDefaults.colors(
                            thumbColor = NeonCyan,
                            activeTrackColor = NeonCyan,
                            inactiveTrackColor = Color(0xFF1E293B)
                        )
                    )
                }

                // Severe Rain Storm Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("SEVERE RAIN ATTENUATION (ITU-R P.618):", color = CyberTextPrimary, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                        Text("Simulates heavy tropical precipitation fade", color = CyberTextSecondary, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                    }
                    Switch(
                        checked = rain,
                        onCheckedChange = {
                            viewModel.phoneController.hapticTick()
                            NtnLinkBudgetEngine.updateParameters(orbit, band, elevation, it)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = NeonCoral,
                            checkedTrackColor = NeonCoral.copy(alpha = 0.4f),
                            uncheckedThumbColor = CyberTextSecondary,
                            uncheckedTrackColor = CyberBlack
                        )
                    )
                }
            }
        }

        // 3. TACTICAL DIRECT-TO-SATELLITE SOS BURST TRANSMITTER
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
                    text = "🚨 TACTICAL D2D EMERGENCY BURST TRANSMITTER",
                    color = NeonCoral,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )

                OutlinedTextField(
                    value = customSosMessage,
                    onValueChange = { customSosMessage = it },
                    label = { Text("BURST PAYLOAD MESSAGE", fontSize = 8.5.sp, fontFamily = FontFamily.Monospace) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = CyberTextPrimary,
                        unfocusedTextColor = CyberTextPrimary,
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = CyberCardBorder
                    ),
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                )

                Button(
                    onClick = {
                        viewModel.phoneController.hapticTick()
                        val telemetry = com.example.system.SatelliteGpsAnomalyDetector.liveTelemetry.value
                        val lat = if (telemetry.latitude != 0.0) telemetry.latitude else 37.7749
                        val lon = if (telemetry.longitude != 0.0) telemetry.longitude else -122.4194
                        val alt = if (telemetry.altitudeMeters != 0.0) telemetry.altitudeMeters else 48.0

                        val pkt = NtnLinkBudgetEngine.transmitTacticalSosPacket(
                            lat = lat,
                            lon = lon,
                            altitude = alt,
                            defcon = "DEFCON-1",
                            msg = customSosMessage
                        )
                        Toast.makeText(context, "Tactical D2D burst transmitted (Payload: ${pkt.compressedPayloadHex})", Toast.LENGTH_LONG).show()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (linkClosed) NeonEmerald else NeonCoral,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("TRANSMIT 3GPP NTN SATELLITE BURST", fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }

                // Recent Transmitted Burst Packets
                if (sosPackets.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("TRANSMITTED BURST FRAMES:", color = CyberTextSecondary, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                        sosPackets.take(3).forEach { pkt ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(4.dp),
                                color = CyberBlack,
                                border = BorderStroke(0.8.dp, CyberCardBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("[#${pkt.sequenceNumber}] ${pkt.timestamp} | ${pkt.defconStatus}", color = NeonAmber, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                                        Text("HEX: ${pkt.compressedPayloadHex} | HASH: ${pkt.cryptographicHashHex}", color = NeonCyan, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                                    }
                                    Text(
                                        text = if (pkt.uplinkSuccessAck) "ACK OK" else "FAILED",
                                        color = if (pkt.uplinkSuccessAck) NeonEmerald else NeonCoral,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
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
