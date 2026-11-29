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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Satellite
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.system.space.ApodItem
import com.example.system.space.DeepSpaceProbeTelemetry
import com.example.system.space.MarsRoverPhoto
import com.example.system.space.MarsWeatherReport
import com.example.system.space.NasaOpenTelemetryService
import com.example.system.space.NearEarthAsteroid
import com.example.system.space.PlanetaryAudioTrack
import com.example.ui.InshakeViewModel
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sin

enum class SpaceExplorerSubTab(val label: String, val icon: String) {
    D3_3D_ORRERY("🌌 3D D3 Solar System", "3D-D3"),
    SOLAR_SYSTEM_ORRERY("🪐 Live Solar System", "SOLAR"),
    ALL_NASA_APIS("💻 All NASA APIs", "APIS"),
    APOD_OBSERVATORY("🔭 APOD Cosmos", "APOD"),
    MARS_ROVERS("🔴 Mars Rovers", "MARS"),
    NEO_ASTEROIDS("☄️ Asteroids / NEO", "NEO"),
    DSN_PROBES("📡 Deep Space Array", "DSN"),
    PLANETARY_AUDIO("🎵 Planetary Waves", "AUDIO")
}

@Composable
fun DeepSpacePlanetaryExplorer(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val apod by NasaOpenTelemetryService.apodState.collectAsState()
    val marsPhotos by NasaOpenTelemetryService.marsPhotos.collectAsState()
    val marsWeather by NasaOpenTelemetryService.marsWeather.collectAsState()
    val neoAsteroids by NasaOpenTelemetryService.neoAsteroids.collectAsState()
    val probes by NasaOpenTelemetryService.deepSpaceProbes.collectAsState()
    val isSyncing by NasaOpenTelemetryService.isLoading.collectAsState()
    val lastSync by NasaOpenTelemetryService.lastSyncTime.collectAsState()
    val activeAudioId by NasaOpenTelemetryService.activeAudioPlaying.collectAsState()

    var currentSubTab by remember { mutableStateOf(SpaceExplorerSubTab.D3_3D_ORRERY) }
    var isSolarFullscreen by remember { mutableStateOf(false) }

    // Stop audio on dispose
    DisposableEffect(Unit) {
        onDispose {
            NasaOpenTelemetryService.stopPlanetaryAudio()
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "space_glow_pulse")
    val cosmicPulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cosmic_pulse"
    )
    val starGlowColor by infiniteTransition.animateColor(
        initialValue = NeonCyan.copy(alpha = 0.4f),
        targetValue = NeonPurple.copy(alpha = 0.8f),
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "star_glow"
    )

    val formattedSyncTime = remember(lastSync) {
        SimpleDateFormat("HH:mm:ss 'UTC'", Locale.US).format(Date(lastSync))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBlack)
            .testTag("deep_space_planetary_explorer")
    ) {
        // 1. TOP HEADER BANNER & SUB-TABS (hidden when in 3D fullscreen mode for immersive full-screen display)
        if (!isSolarFullscreen || currentSubTab != SpaceExplorerSubTab.D3_3D_ORRERY) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, starGlowColor)
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF0F0B26).copy(alpha = 0.95f),
                                CyberDarkSurface,
                                CyberBlack.copy(alpha = 0.9f)
                            )
                        )
                    )
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .background(Color(0xFF1E143F), CircleShape)
                                .border(1.2.dp, NeonPurple, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.RocketLaunch,
                                contentDescription = null,
                                tint = NeonPurple,
                                modifier = Modifier
                                    .size(16.dp)
                                    .scale(cosmicPulse)
                            )
                        }

                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "NASA & DEEP SPACE EXPLORER",
                                    color = NeonCyan,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 0.8.sp
                                )
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = NeonPurple.copy(alpha = 0.25f),
                                    border = BorderStroke(0.8.dp, NeonPurple)
                                ) {
                                    Text(
                                        text = "OPEN SCIENCE",
                                        color = Color(0xFFD1C4E9),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Public Scientific Telemetry & Space Audio • Synced $formattedSyncTime",
                                color = CyberTextSecondary,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    // Sync button
                    IconButton(
                        onClick = {
                            coroutineScope.launch {
                                NasaOpenTelemetryService.syncLiveNasaData()
                            }
                        },
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("nasa_sync_btn")
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = NeonCyan,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh Feeds",
                                tint = NeonCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Mode Selector Tabs
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(SpaceExplorerSubTab.values()) { tab ->
                        val isSelected = currentSubTab == tab
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    currentSubTab = tab
                                    viewModel.phoneController.hapticTick()
                                }
                                .testTag("space_tab_${tab.name}"),
                            shape = RoundedCornerShape(6.dp),
                            color = if (isSelected) NeonPurple.copy(alpha = 0.25f) else Color(0xFF141A28),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) NeonPurple else CyberCardBorder
                            )
                        ) {
                            Text(
                                text = tab.label,
                                color = if (isSelected) Color.White else CyberTextSecondary,
                                fontSize = 10.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // 2. MAIN SUB-TAB CONTENT
        Box(modifier = Modifier.fillMaxSize()) {
            when (currentSubTab) {
                SpaceExplorerSubTab.D3_3D_ORRERY -> D3SolarSystem3DView(
                    onHapticFeedback = { viewModel.phoneController.hapticTick() },
                    isFullscreen = isSolarFullscreen,
                    onToggleFullscreen = { isSolarFullscreen = it }
                )
                SpaceExplorerSubTab.SOLAR_SYSTEM_ORRERY -> LiveSolarSystemOrreryView(
                    onHapticFeedback = { viewModel.phoneController.hapticTick() }
                )
                SpaceExplorerSubTab.ALL_NASA_APIS -> NasaAllApisConsoleView(
                    onHapticFeedback = { viewModel.phoneController.hapticTick() }
                )
                SpaceExplorerSubTab.APOD_OBSERVATORY -> ApodObservatoryView(apod = apod)
                SpaceExplorerSubTab.MARS_ROVERS -> MarsRoversView(photos = marsPhotos, weather = marsWeather)
                SpaceExplorerSubTab.NEO_ASTEROIDS -> NeoAsteroidTrackerView(asteroids = neoAsteroids)
                SpaceExplorerSubTab.DSN_PROBES -> DeepSpaceNetworkProbesView(probes = probes)
                SpaceExplorerSubTab.PLANETARY_AUDIO -> PlanetaryAudioWavesView(
                    tracks = NasaOpenTelemetryService.planetaryAudioList,
                    activeAudioId = activeAudioId,
                    onPlay = { track -> NasaOpenTelemetryService.playPlanetaryAudio(track) },
                    onStop = { NasaOpenTelemetryService.stopPlanetaryAudio() }
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 1. APOD OBSERVATORY VIEW
// -------------------------------------------------------------------------------------------------
@Composable
private fun ApodObservatoryView(apod: ApodItem?) {
    if (apod == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = NeonCyan)
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            // Main Hero Image Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("apod_hero_card"),
                shape = RoundedCornerShape(10.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, CyberCardBorder)
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                            .background(CyberBlack)
                    ) {
                        AsyncImage(
                            model = apod.url,
                            contentDescription = apod.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Date Tag Overlay
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp),
                            shape = RoundedCornerShape(4.dp),
                            color = CyberBlack.copy(alpha = 0.8f),
                            border = BorderStroke(0.6.dp, NeonCyan)
                        ) {
                            Text(
                                text = "📅 ${apod.date}",
                                color = NeonCyan,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }

                        // Bottom Gradient
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(60.dp)
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, CyberBlack.copy(alpha = 0.85f))
                                    )
                                )
                        )
                    }

                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = apod.title,
                            color = CyberTextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black
                        )
                        if (!apod.copyright.isNullOrBlank()) {
                            Text(
                                text = "Credit: ${apod.copyright}",
                                color = NeonAmber,
                                fontSize = 10.5.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = apod.explanation,
                            color = CyberTextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                }
            }
        }

        item {
            // Mission Note
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF141724),
                border = BorderStroke(0.6.dp, NeonPurple.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = NeonPurple,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "APOD imagery is provided publicly through NASA Open API & Goddard Space Flight Center astrophysics repository.",
                        color = CyberTextSecondary,
                        fontSize = 10.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 2. MARS ROVERS & JEZERO CRATER METEOROLOGY VIEW
// -------------------------------------------------------------------------------------------------
@Composable
private fun MarsRoversView(
    photos: List<MarsRoverPhoto>,
    weather: MarsWeatherReport?
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Weather HUD
        if (weather != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF261208),
                    border = BorderStroke(1.dp, Color(0xFFFF5722)),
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
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .background(Color(0xFFFF5722), CircleShape)
                                )
                                Text(
                                    text = "${weather.roverName.uppercase()} METEOROLOGY",
                                    color = Color(0xFFFF8A65),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Text(
                                text = "SOL ${weather.sol}",
                                color = NeonAmber,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(text = "TEMPERATURE SWING", color = CyberTextSecondary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                                Text(
                                    text = "${weather.minTempC.toInt()}°C to ${weather.maxTempC.toInt()}°C",
                                    color = CyberTextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Column {
                                Text(text = "ATMOSPHERIC PRESSURE", color = CyberTextSecondary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                                Text(
                                    text = "${weather.pressureHpa} hPa (0.7% Earth)",
                                    color = NeonCyan,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Column {
                                Text(text = "WIND SPEED", color = CyberTextSecondary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                                Text(
                                    text = "${weather.windSpeedKph} km/h",
                                    color = NeonEmerald,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Season: ${weather.atmosphericSeason} • UV: ${weather.uvIndex}",
                            color = CyberTextSecondary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "SURFACE RAW CAMERAS & SCIENCE INSTRUMENTS",
                color = Color(0xFFFF8A65),
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace
            )
        }

        items(photos) { photo ->
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = CyberDarkSurface,
                border = BorderStroke(0.8.dp, CyberCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .background(Color(0xFF1B110B))
                    ) {
                        AsyncImage(
                            model = photo.imgSrc,
                            contentDescription = photo.cameraFullName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )

                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(6.dp),
                            shape = RoundedCornerShape(4.dp),
                            color = CyberBlack.copy(alpha = 0.85f),
                            border = BorderStroke(0.5.dp, Color(0xFFFF7043))
                        ) {
                            Text(
                                text = "${photo.roverName} • Sol ${photo.sol} • ${photo.cameraName}",
                                color = Color(0xFFFFAB91),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = photo.cameraFullName,
                            color = CyberTextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Acquired on Earth Date: ${photo.earthDate} • Mars Science Laboratory / Mars 2020",
                            color = CyberTextSecondary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 3. NEAR-EARTH ASTEROIDS (NEO / CNEOS TRACKER) VIEW
// -------------------------------------------------------------------------------------------------
@Composable
private fun NeoAsteroidTrackerView(asteroids: List<NearEarthAsteroid>) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF1C130E),
                border = BorderStroke(0.8.dp, NeonAmber),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Explore,
                        contentDescription = null,
                        tint = NeonAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "NASA CNEOS Center for Near-Earth Object Studies telemetry tracking high-velocity asteroids within orbital proximity to Earth.",
                        color = CyberTextSecondary,
                        fontSize = 10.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        items(asteroids) { ast ->
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = CyberDarkSurface,
                border = BorderStroke(
                    1.dp,
                    if (ast.isPotentiallyHazardous) Color(0xFFFF1744).copy(alpha = 0.8f) else CyberCardBorder
                ),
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
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = ast.name,
                                color = CyberTextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (ast.isPotentiallyHazardous) Color(0xFFFF1744).copy(alpha = 0.2f) else NeonEmerald.copy(alpha = 0.15f),
                            border = BorderStroke(
                                0.8.dp,
                                if (ast.isPotentiallyHazardous) Color(0xFFFF1744) else NeonEmerald
                            )
                        ) {
                            Text(
                                text = if (ast.isPotentiallyHazardous) "POTENTIALLY HAZARDOUS" else "NOMINAL TRAJECTORY",
                                color = if (ast.isPotentiallyHazardous) Color(0xFFFF5252) else NeonEmerald,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = "ESTIMATED DIAMETER", color = CyberTextSecondary, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                            Text(
                                text = "${ast.estimatedDiameterMetersMin.toInt()}m - ${ast.estimatedDiameterMetersMax.toInt()}m",
                                color = NeonAmber,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Column {
                            Text(text = "CLOSE APPROACH", color = CyberTextSecondary, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                            Text(
                                text = ast.closeApproachDate,
                                color = CyberTextPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Column {
                            Text(text = "RELATIVE VELOCITY", color = CyberTextSecondary, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                            Text(
                                text = "${String.format(Locale.US, "%.1f", ast.relativeVelocityKmS)} km/s",
                                color = NeonCyan,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Miss Distance: ${String.format(Locale.US, "%,.0f", ast.missDistanceKm)} km (${String.format(Locale.US, "%.2f", ast.missDistanceLunarDistances)} Lunar Distances)",
                        color = CyberTextSecondary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 4. DEEP SPACE NETWORK & INTERPLANETARY PROBES VIEW
// -------------------------------------------------------------------------------------------------
@Composable
private fun DeepSpaceNetworkProbesView(probes: List<DeepSpaceProbeTelemetry>) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF0F1E2A),
                border = BorderStroke(0.8.dp, NeonCyan),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Sensors,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "NASA Deep Space Network (DSN) antenna array in Goldstone (CA), Madrid (Spain), and Canberra (Australia) maintaining continuous links with deep space missions.",
                        color = CyberTextSecondary,
                        fontSize = 10.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        items(probes) { probe ->
            Surface(
                shape = RoundedCornerShape(8.dp),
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
                                text = probe.probeName,
                                color = NeonCyan,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = probe.destination,
                                color = CyberTextSecondary,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = NeonEmerald.copy(alpha = 0.2f),
                            border = BorderStroke(0.8.dp, NeonEmerald)
                        ) {
                            Text(
                                text = probe.operationalStatus,
                                color = NeonEmerald,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = "DISTANCE (AU / KM)", color = CyberTextSecondary, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                            Text(
                                text = "${probe.distanceAu} AU",
                                color = CyberTextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Column {
                            Text(text = "ROUNDTRIP LIGHT TIME", color = CyberTextSecondary, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                            Text(
                                text = if (probe.lightTravelTimeHours < 1.0) "${(probe.lightTravelTimeHours * 60).toInt()} min" else "${String.format(Locale.US, "%.2f", probe.lightTravelTimeHours)} hours",
                                color = NeonAmber,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Column {
                            Text(text = "HELIOCENTRIC VELOCITY", color = CyberTextSecondary, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                            Text(
                                text = "${probe.velocityRelativeSunKmS} km/s",
                                color = NeonPurple,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "📡 DSN Link: ${probe.dsnAntennaLinked}",
                            color = CyberTextSecondary,
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Power: ${probe.signalPowerDbm} dBm • ${probe.downlinkFrequencyGhz} GHz",
                            color = NeonCyan,
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 5. PLANETARY AUDIO WAVES & RADIO SYNTHESIZER VIEW
// -------------------------------------------------------------------------------------------------
@Composable
private fun PlanetaryAudioWavesView(
    tracks: List<PlanetaryAudioTrack>,
    activeAudioId: String?,
    onPlay: (PlanetaryAudioTrack) -> Unit,
    onStop: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "audio_oscilloscope")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            // Oscilloscope Preview Card
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF0F1A1B),
                border = BorderStroke(1.dp, NeonEmerald),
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
                            Icon(
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = null,
                                tint = NeonEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "SPACE RADIO WAVE SYNTHESIZER",
                                color = NeonEmerald,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        if (activeAudioId != null) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = NeonEmerald.copy(alpha = 0.25f),
                                border = BorderStroke(0.6.dp, NeonEmerald)
                            ) {
                                Text(
                                    text = "STREAMING SOUND",
                                    color = NeonEmerald,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Animated Oscilloscope Canvas
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .background(CyberBlack, RoundedCornerShape(6.dp))
                            .border(0.6.dp, CyberCardBorder, RoundedCornerShape(6.dp))
                    ) {
                        val width = size.width
                        val height = size.height
                        val midY = height / 2f

                        // Grid lines
                        drawLine(
                            color = Color(0xFF1B3322),
                            start = Offset(0f, midY),
                            end = Offset(width, midY),
                            strokeWidth = 1f
                        )

                        val path = Path()
                        val isPlaying = activeAudioId != null
                        val points = 80
                        for (i in 0..points) {
                            val x = i * (width / points)
                            val normalizedX = i.toFloat() / points
                            val freq = if (isPlaying) 6f else 2f
                            val amp = if (isPlaying) (height * 0.35f) else (height * 0.08f)
                            val y = midY + sin(normalizedX * freq * Math.PI.toFloat() + wavePhase) * amp

                            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }

                        drawPath(
                            path = path,
                            color = if (isPlaying) NeonEmerald else CyberTextMuted,
                            style = Stroke(width = 2f)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Electromagnetic plasma & radio emissions converted to audible acoustic frequencies via sonification algorithms.",
                        color = CyberTextSecondary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        items(tracks) { track ->
            val isPlaying = activeAudioId == track.id
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isPlaying) Color(0xFF132B25) else CyberDarkSurface,
                border = BorderStroke(
                    1.dp,
                    if (isPlaying) NeonEmerald else CyberCardBorder
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = track.name,
                                color = if (isPlaying) NeonEmerald else CyberTextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Text(
                            text = "Source: ${track.sourceBody} • ${track.instrument}",
                            color = CyberTextSecondary,
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = track.description,
                            color = CyberTextMuted,
                            fontSize = 10.sp,
                            lineHeight = 14.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            if (isPlaying) onStop() else onPlay(track)
                        },
                        modifier = Modifier
                            .size(36.dp)
                            .background(
                                if (isPlaying) NeonEmerald else NeonPurple.copy(alpha = 0.2f),
                                CircleShape
                            )
                            .testTag("btn_play_audio_${track.id}")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Stop" else "Play",
                            tint = if (isPlaying) CyberBlack else NeonPurple,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
