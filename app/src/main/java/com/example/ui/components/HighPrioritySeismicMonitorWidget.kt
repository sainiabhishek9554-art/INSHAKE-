package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system.disaster.RealDisasterTelemetryService
import com.example.system.disaster.RealEarthquakeEvent
import com.example.ui.InshakeViewModel
import com.example.ui.theme.CyberBlack
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * HighPrioritySeismicMonitorWidget:
 * Real-time USGS earthquake feed monitor with an animated glowing red indicator,
 * live GPS-bound vicinity risk telemetry, hypocenter distance metrics, and 3D deck linkage.
 */
@Composable
fun HighPrioritySeismicMonitorWidget(
    viewModel: InshakeViewModel,
    onOpen3dCrustDeck: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val earthquakes by RealDisasterTelemetryService.earthquakes.collectAsState()
    val highPriorityEvent by RealDisasterTelemetryService.highPrioritySeismicAlert.collectAsState()
    val isCriticalSeismic by RealDisasterTelemetryService.isSeismicThreatCritical.collectAsState()
    val vicinityRisk by RealDisasterTelemetryService.vicinityDisasterRisk.collectAsState()
    val isSyncing by RealDisasterTelemetryService.isLoading.collectAsState()
    val lastUsgsEpoch by RealDisasterTelemetryService.lastUsgsSyncEpoch.collectAsState()

    var isExpanded by remember { mutableStateOf(false) }
    var isMinimized by remember { mutableStateOf(false) }

    // Pulsing glowing red indicator animation
    val infiniteTransition = rememberInfiniteTransition(label = "seismic_red_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "red_glow_scale"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "red_glow_alpha"
    )
    val glowBorderColor by infiniteTransition.animateColor(
        initialValue = Color(0xFFFF1744).copy(alpha = 0.4f),
        targetValue = Color(0xFFFF1744),
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_border"
    )

    val activeEvent = highPriorityEvent ?: earthquakes.firstOrNull()

    val formattedSyncTime = remember(lastUsgsEpoch) {
        SimpleDateFormat("HH:mm:ss 'UTC'", Locale.US).format(Date(lastUsgsEpoch))
    }

    if (isMinimized) {
        // MINIMIZED SLEEK HUD BAR (Leaves full back screen visible)
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .clickable { isMinimized = false }
                .testTag("high_priority_seismic_monitor_minimized"),
            shape = RoundedCornerShape(8.dp),
            color = CyberDarkSurface,
            border = BorderStroke(
                1.dp,
                if (isCriticalSeismic) glowBorderColor else Color(0xFFFF1744).copy(alpha = 0.5f)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF33050C).copy(alpha = 0.8f), CyberDarkSurface)
                        )
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    // Pulsing Red Beacon
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .testTag("seismic_glowing_red_beacon_minimized"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .scale(pulseScale)
                                .alpha(pulseAlpha)
                                .background(Color(0xFFFF1744).copy(alpha = 0.35f), CircleShape)
                        )
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(Color(0xFFFF1744), CircleShape)
                        )
                    }

                    Text(
                        text = "USGS SEISMIC",
                        color = Color(0xFFFF5252),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace
                    )

                    if (activeEvent != null) {
                        Surface(
                            shape = RoundedCornerShape(3.dp),
                            color = if (activeEvent.magnitude >= 5.0) Color(0xFFFF1744).copy(alpha = 0.25f) else Color(0xFFFF9100).copy(alpha = 0.2f),
                            border = BorderStroke(0.6.dp, if (activeEvent.magnitude >= 5.0) Color(0xFFFF1744) else Color(0xFFFF9100))
                        ) {
                            Text(
                                text = "M ${String.format(Locale.US, "%.1f", activeEvent.magnitude)}",
                                color = if (activeEvent.magnitude >= 5.0) Color(0xFFFF5252) else NeonAmber,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }

                        Text(
                            text = activeEvent.place,
                            color = CyberTextSecondary,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = {
                            coroutineScope.launch {
                                val loc = viewModel.mapCenter.value
                                RealDisasterTelemetryService.syncRealDisasterData(loc.lat, loc.lon)
                            }
                        },
                        modifier = Modifier
                            .size(26.dp)
                            .testTag("seismic_sync_btn_minimized")
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                color = Color(0xFFFF5252),
                                strokeWidth = 1.5.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh",
                                tint = Color(0xFFFF5252),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = { isMinimized = false },
                        shape = RoundedCornerShape(4.dp),
                        color = Color(0xFFFF1744).copy(alpha = 0.2f),
                        border = BorderStroke(0.8.dp, Color(0xFFFF1744)),
                        modifier = Modifier.testTag("seismic_restore_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "EXPAND",
                                color = Color(0xFFFF8A80),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Expand",
                                tint = Color(0xFFFF8A80),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }
    } else {
        // FULL EXPANDED / STANDARD MONITOR CARD WITH MINIMIZE OPTION
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("high_priority_seismic_monitor_card"),
            shape = RoundedCornerShape(12.dp),
            color = CyberDarkSurface,
            border = BorderStroke(
                1.2.dp,
                if (isCriticalSeismic) glowBorderColor else Color(0xFFFF1744).copy(alpha = 0.65f)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF33050C).copy(alpha = 0.7f),
                                CyberDarkSurface,
                                CyberBlack.copy(alpha = 0.9f)
                            )
                        )
                    )
                    .padding(12.dp)
            ) {
                // Header: Glowing Red Indicator & Title & Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Glowing Red Beacon
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .testTag("seismic_glowing_red_beacon"),
                            contentAlignment = Alignment.Center
                        ) {
                            // Halo Ring
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .scale(pulseScale)
                                    .alpha(pulseAlpha)
                                    .background(Color(0xFFFF1744).copy(alpha = 0.35f), CircleShape)
                            )
                            // Inner Glowing Red Core
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .background(Color(0xFFFF1744), CircleShape)
                                    .border(1.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                            )
                        }

                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "USGS SEISMIC MONITOR",
                                    color = Color(0xFFFF5252),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 0.8.sp
                                )
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = Color(0xFFFF1744).copy(alpha = 0.2f),
                                    border = BorderStroke(0.8.dp, Color(0xFFFF1744))
                                ) {
                                    Text(
                                        text = if (isCriticalSeismic) "HIGH PRIORITY" else "LIVE GRID",
                                        color = Color(0xFFFF8A80),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Real-Time 24h Global USGS Feed • Synced $formattedSyncTime",
                                color = CyberTextSecondary,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    // Controls: Quick Refresh, Expand Quakes List & Minimize Screen
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = {
                                coroutineScope.launch {
                                    val loc = viewModel.mapCenter.value
                                    RealDisasterTelemetryService.syncRealDisasterData(loc.lat, loc.lon)
                                }
                            },
                            modifier = Modifier
                                .size(30.dp)
                                .testTag("seismic_sync_btn")
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = Color(0xFFFF5252),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Refresh USGS",
                                    tint = Color(0xFFFF5252),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = { isExpanded = !isExpanded },
                            modifier = Modifier
                                .size(30.dp)
                                .testTag("seismic_expand_btn")
                        ) {
                            Icon(
                                imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = "Expand Quakes",
                                tint = CyberTextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Surface(
                            onClick = { isMinimized = true },
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFF222834),
                            border = BorderStroke(0.6.dp, CyberCardBorder),
                            modifier = Modifier.testTag("seismic_minimize_btn")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "MINIMIZE",
                                    color = CyberTextSecondary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowUp,
                                    contentDescription = "Minimize Monitor",
                                    tint = CyberTextSecondary,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }

            Spacer(modifier = Modifier.height(8.dp))

            // Main Telemetry Readout
            if (activeEvent != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onOpen3dCrustDeck() }
                        .testTag("active_seismic_event_card"),
                    shape = RoundedCornerShape(8.dp),
                    color = CyberBlack.copy(alpha = 0.6f),
                    border = BorderStroke(0.8.dp, Color(0xFFFF1744).copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Left: Magnitude Badge
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .background(
                                    if (activeEvent.magnitude >= 5.0) Color(0xFFFF1744).copy(alpha = 0.25f)
                                    else Color(0xFFFF9100).copy(alpha = 0.2f),
                                    RoundedCornerShape(6.dp)
                                )
                                .border(
                                    1.dp,
                                    if (activeEvent.magnitude >= 5.0) Color(0xFFFF1744) else Color(0xFFFF9100),
                                    RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "M ${String.format(Locale.US, "%.1f", activeEvent.magnitude)}",
                                color = if (activeEvent.magnitude >= 5.0) Color(0xFFFF5252) else NeonAmber,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = when {
                                    activeEvent.magnitude >= 6.5 -> "SEVERE"
                                    activeEvent.magnitude >= 5.0 -> "STRONG"
                                    activeEvent.magnitude >= 4.0 -> "MODERATE"
                                    else -> "LIGHT"
                                },
                                color = CyberTextSecondary,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        // Center: Epicenter & Depth Details
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeEvent.place,
                                color = CyberTextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(
                                modifier = Modifier.padding(top = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "⚡ Depth: ${String.format(Locale.US, "%.1f", activeEvent.depthKm)} km",
                                    color = CyberTextSecondary,
                                    fontSize = 10.5.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "📍 ${activeEvent.distanceKm.toInt()} km ${getCompassCardinal(activeEvent.bearingDeg)}",
                                    color = NeonCyan,
                                    fontSize = 10.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (activeEvent.hasTsunamiAlert) {
                                Row(
                                    modifier = Modifier.padding(top = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = Color(0xFFFF1744),
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "TSUNAMI ADVISORY ACTIVE FOR THIS BASIN",
                                        color = Color(0xFFFF5252),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }

                        // Right: Navigate to 3D Deck Arrow
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Open 3D Deck",
                            tint = Color(0xFFFF5252),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            } else {
                Text(
                    text = "Awaiting real-time USGS feed packet...",
                    color = CyberTextMuted,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Location-Tracking Vicinity Telemetry Bar
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(0xFF141923),
                border = BorderStroke(0.6.dp, CyberCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = NeonEmerald,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "GPS Vicinity: ${vicinityRisk.seismicRiskLevel}",
                            color = if (vicinityRisk.isCriticalAlertActive) Color(0xFFFF5252) else NeonEmerald,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = NeonCyan.copy(alpha = 0.15f),
                            border = BorderStroke(0.5.dp, NeonCyan.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "💧 ${vicinityRisk.soilSaturationPercent}% Soil Sat",
                                color = NeonCyan,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }

                        Surface(
                            onClick = { onOpen3dCrustDeck() },
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFFFF1744).copy(alpha = 0.2f),
                            border = BorderStroke(0.5.dp, Color(0xFFFF1744)),
                            modifier = Modifier.testTag("btn_3d_disaster_deck_launch")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "3D DECK",
                                    color = Color(0xFFFF8A80),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace
                                )
                                Icon(
                                    imageVector = Icons.Default.Waves,
                                    contentDescription = null,
                                    tint = Color(0xFFFF8A80),
                                    modifier = Modifier.size(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Expanded Recent Global USGS Quakes List
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Text(
                        text = "TOP RECENT USGS SEISMIC READINGS (${earthquakes.size} TOTAL 24H)",
                        color = Color(0xFFFF8A80),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        earthquakes.take(5).forEach { eq ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = CyberBlack.copy(alpha = 0.7f),
                                border = BorderStroke(0.5.dp, CyberCardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "M${String.format(Locale.US, "%.1f", eq.magnitude)}",
                                            color = if (eq.magnitude >= 5.0) Color(0xFFFF5252) else NeonAmber,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Black,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        Text(
                                            text = eq.place,
                                            color = CyberTextPrimary,
                                            fontSize = 10.5.sp,
                                            fontFamily = FontFamily.Monospace,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Text(
                                        text = "${eq.distanceKm.toInt()} km • ${eq.depthKm.toInt()}km deep",
                                        color = CyberTextSecondary,
                                        fontSize = 9.5.sp,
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
}

private fun getCompassCardinal(bearingDeg: Float): String {
    val b = (bearingDeg + 360f) % 360f
    return when {
        b >= 337.5 || b < 22.5 -> "N"
        b >= 22.5 && b < 67.5 -> "NE"
        b >= 67.5 && b < 112.5 -> "E"
        b >= 112.5 && b < 157.5 -> "SE"
        b >= 157.5 && b < 202.5 -> "S"
        b >= 202.5 && b < 247.5 -> "SW"
        b >= 247.5 && b < 292.5 -> "W"
        else -> "NW"
    }
}
