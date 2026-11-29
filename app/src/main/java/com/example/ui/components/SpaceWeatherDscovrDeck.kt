package com.example.ui.components

import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.example.system.satellite.SpaceWeatherDscovrEngine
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
import java.util.Locale

@Composable
fun SpaceWeatherDscovrDeck(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val solar by SpaceWeatherDscovrEngine.solarTelemetry.collectAsState()
    val isCmeActive by SpaceWeatherDscovrEngine.isSimulatedCmeActive.collectAsState()

    val infiniteTransition = rememberInfiniteTransition(label = "pulse_storm")
    val stormPulse by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "storm_pulse"
    )

    val isStormSevere = solar.planetaryKpIndex >= 5.0f || solar.bzNanoTesla < -10f
    val stormColor = if (isStormSevere) NeonCoral else NeonEmerald

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("space_weather_dscovr_deck"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. NOAA DSCOVR REAL-TIME L1 SOLAR WIND BANNER
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = if (isStormSevere) Color(0xFF2A0808) else CyberDarkSurface,
            border = BorderStroke(1.5.dp, if (isStormSevere) NeonCoral.copy(alpha = stormPulse) else CyberCardBorder)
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
                                .background(if (isStormSevere) NeonCoral else NeonAmber)
                        )
                        Text(
                            text = "☀️ NOAA DSCOVR (L1 HALO ORBIT)",
                            color = if (isStormSevere) NeonCoral else NeonAmber,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Text(
                        text = if (solar.isLiveNoaaConnected) "LIVE SWPC JSON" else "REAL-TIME MODEL",
                        color = if (solar.isLiveNoaaConnected) NeonEmerald else NeonCyan,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                // Planetary K-Index Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PLANETARY K-INDEX: ${String.format(Locale.US, "%.1f", solar.planetaryKpIndex)} / 9.0",
                        color = stormColor,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = solar.geomagneticScale,
                        color = stormColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                LinearProgressIndicator(
                    progress = { (solar.planetaryKpIndex / 9.0f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = stormColor,
                    trackColor = Color(0xFF1E293B)
                )

                Text(
                    text = "DSCOVR Deep Space Climate Observatory stationed 1,500,000 km Sunward at Lagrange Point 1. Provides early warning of Coronal Mass Ejections (CMEs) and geomagnetic storms.",
                    color = CyberTextSecondary,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    lineHeight = 12.5.sp
                )
            }
        }

        // 2. SOLAR WIND PLASMA METRICS TILES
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
                    text = "🌌 L1 INTERPLANETARY MAGNETIC FIELD & PLASMA",
                    color = NeonCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WeatherTile(
                        title = "IMF Bz (SOUTHWARD)",
                        value = "${String.format(Locale.US, "%.1f", solar.bzNanoTesla)} nT",
                        subtitle = if (solar.bzNanoTesla < -10f) "SEVERE RECONNECTION" else "NOMINAL",
                        color = if (solar.bzNanoTesla < -10f) NeonCoral else NeonCyan,
                        modifier = Modifier.weight(1f)
                    )
                    WeatherTile(
                        title = "SOLAR WIND SPEED",
                        value = "${String.format(Locale.US, "%.0f", solar.solarWindSpeedKmS)} km/s",
                        subtitle = "${String.format(Locale.US, "%.0f", solar.solarWindSpeedKmS * 3600f / 1000f)}k km/h",
                        color = if (solar.solarWindSpeedKmS > 650f) NeonCoral else NeonEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    WeatherTile(
                        title = "PROTON DENSITY",
                        value = "${String.format(Locale.US, "%.1f", solar.protonDensityPerCm3)} p/cm³",
                        subtitle = "${String.format(Locale.US, "%.1f", solar.dynamicPressureNanoPa)} nPa Pres.",
                        color = NeonAmber,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WeatherTile(
                        title = "IONOSPHERIC TEC",
                        value = "${String.format(Locale.US, "%.1f", solar.ionosphericTecUnits)} TECU",
                        subtitle = "Total Electron Cont.",
                        color = NeonPurple,
                        modifier = Modifier.weight(1f)
                    )
                    WeatherTile(
                        title = "GNSS RANGE DRIFT",
                        value = "±${String.format(Locale.US, "%.1f", solar.estimatedGnssRangeErrorM)} m",
                        subtitle = if (solar.estimatedGnssRangeErrorM > 5f) "SEVERE DEGRADATION" else "OPTIMAL L1/L5",
                        color = if (solar.estimatedGnssRangeErrorM > 5f) NeonCoral else NeonEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    WeatherTile(
                        title = "AURORAL OVAL",
                        value = "${String.format(Locale.US, "%.0f", solar.auroraVisibilityLatitudeDeg)}° N/S",
                        subtitle = "Equator Boundary",
                        color = NeonCyan,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 3. CME SIMULATION & NOAA SWPC REFRESH CONTROLS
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
                    text = "⚡ SPACE WEATHER DEFENSE DRILL",
                    color = NeonAmber,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = {
                            viewModel.phoneController.hapticTick()
                            if (isCmeActive) {
                                SpaceWeatherDscovrEngine.clearCmeSimulation()
                                Toast.makeText(context, "CME Solar Flare drill cleared", Toast.LENGTH_SHORT).show()
                            } else {
                                SpaceWeatherDscovrEngine.triggerCmeSolarFlareSimulation()
                                Toast.makeText(context, "CME Carrington-Class Flare Injected (Kp 8.7)", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isCmeActive) NeonEmerald.copy(alpha = 0.2f) else NeonCoral.copy(alpha = 0.2f),
                            contentColor = if (isCmeActive) NeonEmerald else NeonCoral
                        ),
                        border = BorderStroke(1.dp, if (isCmeActive) NeonEmerald else NeonCoral),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.weight(1.2f).height(48.dp)
                    ) {
                        Text(if (isCmeActive) "RESTORE CALM SUN" else "INJECT X-CLASS CME FLARE", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }

                    Button(
                        onClick = {
                            viewModel.phoneController.hapticTick()
                            SpaceWeatherDscovrEngine.fetchLiveNoaaSpaceWeather()
                            Toast.makeText(context, "Polling NOAA SWPC JSON service...", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberBlack,
                            contentColor = NeonCyan
                        ),
                        border = BorderStroke(1.dp, CyberCardBorder),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("REFRESH NOAA", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }
}

@Composable
private fun WeatherTile(title: String, value: String, subtitle: String, color: Color, modifier: Modifier = Modifier) {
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
