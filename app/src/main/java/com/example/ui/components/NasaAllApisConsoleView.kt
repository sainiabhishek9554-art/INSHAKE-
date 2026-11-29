package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.system.space.DonkiSpaceWeatherAlert
import com.example.system.space.EpicEarthImage
import com.example.system.space.JplHorizonsQueryResult
import com.example.system.space.LiveApiExecutionResult
import com.example.system.space.NasaApiEndpointDescriptor
import com.example.system.space.NasaOpenApiHub
import com.example.ui.theme.CyberBlack
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPurple
import kotlinx.coroutines.launch
import java.util.Locale

enum class NasaApiSubView(val title: String, val icon: String) {
    HORIZONS_PROBE("JPL Horizons", "🛰️"),
    EPIC_EARTH("DSCOVR EPIC", "🌍"),
    DONKI_WEATHER("DONKI Space Weather", "⚡"),
    LIVE_API_CONSOLE("API Live Console", "💻")
}

@Composable
fun NasaAllApisConsoleView(
    onHapticFeedback: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    var currentSubView by remember { mutableStateOf(NasaApiSubView.HORIZONS_PROBE) }

    val epicImages by NasaOpenApiHub.epicImages.collectAsState()
    val donkiAlerts by NasaOpenApiHub.donkiAlerts.collectAsState()
    val horizonsResult by NasaOpenApiHub.horizonsResult.collectAsState()
    val executionHistory by NasaOpenApiHub.apiExecutionHistory.collectAsState()
    val isExecuting by NasaOpenApiHub.isExecutingQuery.collectAsState()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBlack)
            .padding(horizontal = 2.dp)
            .testTag("nasa_all_apis_console_view"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // 1. MASTER HUB BANNER
        item {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .background(NeonPurple.copy(alpha = 0.2f), CircleShape)
                                    .border(1.dp, NeonPurple, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Terminal,
                                    contentDescription = null,
                                    tint = NeonPurple,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            Column {
                                Text(
                                    text = "NASA OPEN SCIENTIFIC API MATRIX",
                                    color = NeonPurple,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "7 Open Endpoints Active • Zero Auth Required",
                                    color = CyberTextSecondary,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        // Sync all button
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = NeonEmerald.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, NeonEmerald),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    onHapticFeedback()
                                    coroutineScope.launch {
                                        NasaOpenApiHub.syncAllNasaFeeds()
                                    }
                                }
                                .testTag("sync_all_apis_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isExecuting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(12.dp),
                                        color = NeonEmerald,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Sync",
                                        tint = NeonEmerald,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = "POLL ALL",
                                    color = NeonEmerald,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // API Category Tabs
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(NasaApiSubView.values()) { view ->
                            val isSelected = currentSubView == view
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isSelected) NeonCyan.copy(alpha = 0.25f) else Color(0xFF131A26),
                                border = BorderStroke(1.dp, if (isSelected) NeonCyan else CyberCardBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        currentSubView = view
                                        onHapticFeedback()
                                    }
                                    .testTag("api_subview_${view.name}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(text = view.icon, fontSize = 11.sp)
                                    Text(
                                        text = view.title,
                                        color = if (isSelected) Color.White else CyberTextSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. SUBVIEW ROUTING
        when (currentSubView) {
            NasaApiSubView.HORIZONS_PROBE -> {
                item {
                    JplHorizonsView(
                        result = horizonsResult,
                        isQuerying = isExecuting,
                        onQueryTarget = { targetId ->
                            coroutineScope.launch {
                                NasaOpenApiHub.queryJplHorizonsTarget(targetId)
                            }
                        },
                        onHaptic = onHapticFeedback
                    )
                }
            }
            NasaApiSubView.EPIC_EARTH -> {
                item {
                    EpicEarthFeedView(
                        images = epicImages,
                        isQuerying = isExecuting,
                        onRefresh = {
                            coroutineScope.launch {
                                NasaOpenApiHub.fetchEpicEarth()
                            }
                        },
                        onHaptic = onHapticFeedback
                    )
                }
            }
            NasaApiSubView.DONKI_WEATHER -> {
                item {
                    DonkiSpaceWeatherView(
                        alerts = donkiAlerts,
                        isQuerying = isExecuting,
                        onRefresh = {
                            coroutineScope.launch {
                                NasaOpenApiHub.fetchDonkiWeather()
                            }
                        },
                        onHaptic = onHapticFeedback
                    )
                }
            }
            NasaApiSubView.LIVE_API_CONSOLE -> {
                item {
                    LiveApiConsoleView(
                        endpoints = NasaOpenApiHub.availableEndpoints,
                        history = executionHistory,
                        isExecuting = isExecuting,
                        onExecute = { endpointId, params ->
                            coroutineScope.launch {
                                NasaOpenApiHub.executeCustomEndpoint(endpointId, params)
                            }
                        },
                        onHaptic = onHapticFeedback
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 1. JPL HORIZONS VIEW
// -------------------------------------------------------------------------------------------------
@Composable
private fun JplHorizonsView(
    result: JplHorizonsQueryResult?,
    isQuerying: Boolean,
    onQueryTarget: (String) -> Unit,
    onHaptic: () -> Unit
) {
    val quickTargets = listOf(
        "199" to "Mercury",
        "299" to "Venus",
        "399" to "Earth",
        "499" to "Mars",
        "599" to "Jupiter",
        "699" to "Saturn",
        "999" to "Pluto",
        "C/2023 A3" to "Comet ATLAS"
    )

    var customTargetId by remember { mutableStateOf("499") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = CyberDarkSurface,
            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "JPL HORIZONS SUPERCOMPUTER EPHEMERIDES",
                    color = NeonCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "Query live orbital vectors from ssd.jpl.nasa.gov/api/horizons.api",
                    color = CyberTextSecondary,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Quick Target Selector Chips
                Text(
                    text = "QUICK TARGET CELESTIAL BODIES",
                    color = CyberTextMuted,
                    fontSize = 8.5.sp,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(4.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(quickTargets) { (id, name) ->
                        val isSelected = result?.targetId == id
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (isSelected) NeonCyan.copy(alpha = 0.25f) else Color(0xFF151D2A),
                            border = BorderStroke(1.dp, if (isSelected) NeonCyan else CyberCardBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable {
                                    customTargetId = id
                                    onHaptic()
                                    onQueryTarget(id)
                                }
                        ) {
                            Text(
                                text = "$name (#$id)",
                                color = if (isSelected) Color.White else CyberTextSecondary,
                                fontSize = 9.5.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Custom Target Query Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customTargetId,
                        onValueChange = { customTargetId = it },
                        label = { Text("Target ID / Name", fontSize = 9.sp, color = CyberTextSecondary) },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        textStyle = androidx.compose.ui.text.TextStyle(
                            color = CyberTextPrimary,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = CyberCardBorder
                        ),
                        singleLine = true
                    )

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = NeonCyan.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, NeonCyan),
                        modifier = Modifier
                            .height(52.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                onHaptic()
                                onQueryTarget(customTargetId)
                            }
                            .testTag("execute_horizons_query_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isQuerying) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), color = NeonCyan, strokeWidth = 2.dp)
                            } else {
                                Icon(imageVector = Icons.Default.Send, contentDescription = "Query", tint = NeonCyan, modifier = Modifier.size(14.dp))
                            }
                            Text(text = "QUERY", color = NeonCyan, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }

        // Display JPL Horizons Result Card
        if (result != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF0C1322),
                border = BorderStroke(1.dp, NeonEmerald),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = result.targetName.uppercase(),
                            color = NeonEmerald,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace
                        )
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFF142132),
                            border = BorderStroke(0.6.dp, NeonEmerald)
                        ) {
                            Text(
                                text = "JPL ID: ${result.targetId}",
                                color = NeonEmerald,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = "HELIOCENTRIC DIST", color = CyberTextSecondary, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                            Text(text = "${result.heliocentricDistAu} AU", color = NeonCyan, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                        Column {
                            Text(text = "EARTH DISTANCE", color = CyberTextSecondary, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                            Text(text = "${result.earthDistAu} AU", color = CyberTextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                        Column {
                            Text(text = "LIGHT TRAVEL DELAY", color = CyberTextSecondary, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                            Text(text = "${String.format(Locale.US, "%.1f", result.lightTravelTimeMinutes)} min", color = NeonAmber, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = "ORBIT VELOCITY", color = CyberTextSecondary, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                            Text(text = "${result.velocityKmS} km/s", color = NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                        Column {
                            Text(text = "CELESTIAL RA / DEC", color = CyberTextSecondary, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                            Text(text = "${result.rightAscension} / ${result.declination}", color = CyberTextPrimary, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color(0xFF090D17),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = result.rawSignature,
                            color = CyberTextMuted,
                            fontSize = 8.5.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(6.dp)
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 2. DSCOVR EPIC EARTH VIEW
// -------------------------------------------------------------------------------------------------
@Composable
private fun EpicEarthFeedView(
    images: List<EpicEarthImage>,
    isQuerying: Boolean,
    onRefresh: () -> Unit,
    onHaptic: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = CyberDarkSurface,
            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "DSCOVR EPIC (EARTH CAMERA AT L1)",
                            color = NeonCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Daily true-color 2048px imagery from 1.5 million km out",
                            color = CyberTextSecondary,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    IconButton(
                        onClick = {
                            onHaptic()
                            onRefresh()
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        if (isQuerying) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), color = NeonCyan, strokeWidth = 2.dp)
                        } else {
                            Icon(imageVector = Icons.Default.Refresh, contentDescription = "Refresh", tint = NeonCyan, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Image List
        images.forEach { img ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF0B111F),
                border = BorderStroke(1.dp, Color(0xFF1E2E4A)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .background(Color.Black)
                    ) {
                        AsyncImage(
                            model = img.imageUrl,
                            contentDescription = img.caption,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Top left badge
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = CyberBlack.copy(alpha = 0.8f),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                        ) {
                            Text(
                                text = "L1 ORBIT • ${img.date}",
                                color = NeonCyan,
                                fontSize = 8.5.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        // Bottom right distance
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = CyberBlack.copy(alpha = 0.8f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                        ) {
                            Text(
                                text = "DIST: ${String.format(Locale.US, "%,.0f", img.dscovrDistanceKm)} km",
                                color = NeonEmerald,
                                fontSize = 8.5.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = img.caption,
                            color = CyberTextPrimary,
                            fontSize = 10.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Centroid Coordinates: ${img.latCentroid}° N, ${img.lonCentroid}° E",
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

// -------------------------------------------------------------------------------------------------
// 3. DONKI SPACE WEATHER VIEW
// -------------------------------------------------------------------------------------------------
@Composable
private fun DonkiSpaceWeatherView(
    alerts: List<DonkiSpaceWeatherAlert>,
    isQuerying: Boolean,
    onRefresh: () -> Unit,
    onHaptic: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = CyberDarkSurface,
            border = BorderStroke(1.dp, NeonAmber.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "NASA DONKI SPACE WEATHER NETWORK",
                            color = NeonAmber,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Real-time Solar Flares, CMEs & Geomagnetic Storms",
                            color = CyberTextSecondary,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    IconButton(
                        onClick = {
                            onHaptic()
                            onRefresh()
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        if (isQuerying) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), color = NeonAmber, strokeWidth = 2.dp)
                        } else {
                            Icon(imageVector = Icons.Default.Refresh, contentDescription = "Refresh", tint = NeonAmber, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        alerts.forEach { alert ->
            val accentColor = when (alert.severityLevel) {
                "CRITICAL" -> Color(0xFFFF5252)
                "MODERATE" -> NeonAmber
                else -> NeonCyan
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF111724),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Bolt, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                            Text(
                                text = alert.messageType,
                                color = accentColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = accentColor.copy(alpha = 0.2f),
                            border = BorderStroke(0.6.dp, accentColor)
                        ) {
                            Text(
                                text = alert.severityLevel,
                                color = accentColor,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = alert.summary,
                        color = CyberTextPrimary,
                        fontSize = 10.5.sp,
                        lineHeight = 14.sp,
                        fontFamily = FontFamily.Monospace
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = alert.messageIssueTime,
                            color = CyberTextMuted,
                            fontSize = 8.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = alert.messageId,
                            color = CyberTextSecondary,
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 4. LIVE INTERACTIVE API CONSOLE
// -------------------------------------------------------------------------------------------------
@Composable
private fun LiveApiConsoleView(
    endpoints: List<NasaApiEndpointDescriptor>,
    history: List<LiveApiExecutionResult>,
    isExecuting: Boolean,
    onExecute: (String, Map<String, String>) -> Unit,
    onHaptic: () -> Unit
) {
    var selectedEndpointId by remember { mutableStateOf("apod") }
    val currentEndpoint = remember(selectedEndpointId) {
        endpoints.firstOrNull { it.id == selectedEndpointId } ?: endpoints.first()
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = CyberDarkSurface,
            border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "LIVE NASA OPEN API TERMINAL",
                    color = NeonPurple,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "Select any open scientific endpoint & fire a live HTTP request",
                    color = CyberTextSecondary,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Endpoint Chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(endpoints) { ep ->
                        val isSelected = ep.id == selectedEndpointId
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isSelected) NeonPurple.copy(alpha = 0.3f) else Color(0xFF141926),
                            border = BorderStroke(1.dp, if (isSelected) NeonPurple else CyberCardBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    selectedEndpointId = ep.id
                                    onHaptic()
                                }
                        ) {
                            Text(
                                text = ep.name.take(24),
                                color = if (isSelected) Color.White else CyberTextSecondary,
                                fontSize = 9.5.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Endpoint details
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFF0D131F),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text(
                            text = "URL: ${currentEndpoint.baseUrl}",
                            color = NeonCyan,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = currentEndpoint.description,
                            color = CyberTextSecondary,
                            fontSize = 9.sp,
                            lineHeight = 13.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Execute button
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = NeonPurple.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, NeonPurple),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            onHaptic()
                            onExecute(selectedEndpointId, emptyMap())
                        }
                        .testTag("execute_live_api_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isExecuting) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = NeonPurple, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = if (isExecuting) "CALLING NASA SERVERS..." else "⚡ EXECUTE LIVE GET REQUEST",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // Execution History Log
        if (history.isNotEmpty()) {
            Text(
                text = "EXECUTION AUDIT LOG & RECENT RESPONSES",
                color = CyberTextSecondary,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )

            history.forEach { log ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF090E17),
                    border = BorderStroke(1.dp, if (log.isSuccess) NeonEmerald.copy(alpha = 0.4f) else Color(0xFFFF5252).copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = log.endpointName,
                                color = if (log.isSuccess) NeonEmerald else Color(0xFFFF5252),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "HTTP ${log.statusCode} • ${log.latencyMs}ms",
                                color = CyberTextSecondary,
                                fontSize = 8.5.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = log.requestUrl,
                            color = CyberTextMuted,
                            fontSize = 7.5.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        // Payload snippet
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFF04060A),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = log.rawResponse.take(300),
                                color = CyberTextSecondary,
                                fontSize = 8.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
