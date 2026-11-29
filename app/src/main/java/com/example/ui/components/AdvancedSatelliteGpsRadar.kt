package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CrisisAlert
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.system.AnomalyThreatAlert
import com.example.system.SatelliteContact
import com.example.system.SatelliteGpsAnomalyDetector
import com.example.system.ThreatSeverity
import com.example.ui.InshakeViewModel
import com.example.ui.theme.CyberBlack
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberCardSurface
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class SatelliteRadarSubMode(val label: String) {
    RADAR_SWEEP("🎯 RADAR SWEEP"),
    ANOMALY_HOLOGRAPHIC_RADAR("🛸 ANOMALY RADAR"),
    REALTIME_ORBIT_MAP("🗺️ ACTIVE ORBIT MAP"),
    TOPOGRAPHIC_3D_RISK("⛰️ 3D TOPOGRAPHIC RISKS"),
    REAL_DISASTERS_3D("🌊 3D DISASTER & WATER"),
    VISUAL_IDENTIFIER("📸 VISUAL DOSSIER"),
    SKY_VIEWFINDER("🔭 AR SKY POINTER"),
    CONSTELLATION_TABLE("🛰️ CONSTELLATION"),
    SPECTRUM_ANTI_SPOOF("🛡️ SILICON FORENSIC MATRIX"),
    ORBITAL_PASSES("🚀 LEO PASSES"),
    ORBITAL_CONJUNCTION("💥 CARA ORBITAL COLLISION"),
    CCSDS_TELEMETRY("📡 CCSDS TELEMETRY & EW"),
    SPACE_WEATHER_DSCOVR("☀️ SPACE WEATHER (DSCOVR L1)"),
    NTN_LINK_BUDGET("📶 3GPP NTN LINK BUDGET")
}

/**
 * AdvancedSatelliteGpsRadar: Complete tactical GNSS satellite radar interface
 * equipped with real GPS location integration, orbital anomaly detection,
 * optical target identification pictures, AR sky orientation tracking,
 * pulsating Red Alert HUD with target locks, and background system notifications.
 */
@Composable
fun AdvancedSatelliteGpsRadar(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()

    // State from SatelliteGpsAnomalyDetector
    val liveTelemetry by SatelliteGpsAnomalyDetector.liveTelemetry.collectAsState()
    val contacts by SatelliteGpsAnomalyDetector.satelliteContacts.collectAsState()
    val activeThreat by SatelliteGpsAnomalyDetector.activeThreatAlert.collectAsState()
    val phoneOrientation by SatelliteGpsAnomalyDetector.phoneOrientation.collectAsState()

    var selectedSubMode by remember { mutableStateOf(SatelliteRadarSubMode.RADAR_SWEEP) }
    var selectedContact by remember { mutableStateOf<SatelliteContact?>(null) }
    var isAutoAnomalyScanEnabled by remember { mutableStateOf(true) }
    var isVoiceAlertsEnabled by remember { mutableStateOf(true) }

    // Location Permission Launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            SatelliteGpsAnomalyDetector.initLocationServices(context)
            Toast.makeText(context, "Hardware GPS Satellite Link Established", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        SatelliteGpsAnomalyDetector.initLocationServices(context)
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.POST_NOTIFICATIONS
                )
            )
        }
    }

    // Radar continuous sweep rotation
    val infiniteTransition = rememberInfiniteTransition(label = "radar_sweep_anim")
    val radarAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(3500, easing = LinearEasing)
        ),
        label = "radar_angle"
    )

    // Red alert strobe pulse
    val redAlertPulse by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "red_alert_strobe"
    )

    // Periodic Anomaly Detection Engine Simulation
    LaunchedEffect(isAutoAnomalyScanEnabled) {
        if (!isAutoAnomalyScanEnabled) return@LaunchedEffect
        while (true) {
            delay(22000) // Periodic sweep
            if (activeThreat == null && Random.nextFloat() > 0.50f) {
                val alert = SatelliteGpsAnomalyDetector.triggerUnknownAnomalyDetection(context, ThreatSeverity.CRITICAL)
                viewModel.phoneController.hapticTick()
                if (isVoiceAlertsEnabled) {
                    viewModel.voiceManager.speak("Red Alert. Unknown orbital contact detected at bearing ${alert.contact.azimuthDeg.toInt()} degrees.", "en")
                }
            }
        }
    }

    // Voice announcement when a new threat triggers
    LaunchedEffect(activeThreat) {
        val threat = activeThreat
        if (threat != null && isVoiceAlertsEnabled) {
            viewModel.voiceManager.speak("Attention. Red Alert. Unknown target ${threat.contact.classification} locked on radar.", "en")
        }
    }

    val isUnderRedAlert = activeThreat != null
    val currentAccentColor = if (isUnderRedAlert) NeonCoral else NeonCyan
    val currentBorderColor = if (isUnderRedAlert) NeonCoral.copy(alpha = redAlertPulse) else CyberCardBorder

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("advanced_satellite_gps_radar"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. RED ALERT TOP BANNER (Visible when Unknown Contact is Detected)
        if (isUnderRedAlert && activeThreat != null) {
            val alert = activeThreat!!
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .testTag("red_alert_banner"),
                color = Color(0xFF2A0008),
                border = BorderStroke(2.dp, NeonCoral.copy(alpha = redAlertPulse))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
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
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(NeonCoral.copy(alpha = redAlertPulse))
                            )
                            Text(
                                text = "🚨 CRITICAL RED ALERT: UNKNOWN ENTITY DETECTED",
                                color = NeonCoral,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        IconButton(
                            onClick = {
                                SatelliteGpsAnomalyDetector.dismissActiveThreat()
                                selectedContact = null
                                Toast.makeText(context, "Airspace Secured • Threat Dismissed", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = "Dismiss Threat",
                                tint = NeonCoral,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Target Picture Thumbnail & Intel summary
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = alert.contact.imageResId),
                            contentDescription = "Target Optical Reconnaissance Picture",
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, NeonCoral, RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CONTACT: ${alert.contact.classification}",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "• OPTICAL: ${alert.contact.opticalShape}",
                                color = NeonCoral,
                                fontSize = 9.5.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "• MAG: ${alert.contact.visualMagnitude}",
                                color = NeonAmber,
                                fontSize = 9.5.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "• BEARING: ${alert.contact.azimuthDeg.toInt()}° | ELEV: ${alert.contact.elevationDeg.toInt()}° | ${String.format(Locale.US, "%.1f", alert.contact.estimatedDistanceKm)}km",
                                color = CyberTextPrimary,
                                fontSize = 9.5.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Tactical Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = {
                                SatelliteGpsAnomalyDetector.passContact(alert.contact.id, "USER VERIFIED SAFE / KNOWN")
                                selectedContact = null
                                Toast.makeText(context, "✅ TARGET PASSED: Whitelisted as Friendly Entity", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1.1f).height(36.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("PASS IF KNOWN", color = CyberBlack, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                selectedContact = alert.contact
                                selectedSubMode = SatelliteRadarSubMode.SKY_VIEWFINDER
                                Toast.makeText(context, "AR Sky Reticle Armed: Point Phone At Sky", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f).height(36.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCoral)
                        ) {
                            Icon(Icons.Default.Explore, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("TRACK SKY", color = CyberBlack, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                selectedContact = alert.contact
                            },
                            modifier = Modifier.weight(0.9f).height(36.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface),
                            border = BorderStroke(1.dp, NeonCoral)
                        ) {
                            Icon(Icons.Default.Visibility, contentDescription = null, tint = NeonCoral, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("DOSSIER", color = NeonCoral, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 2. SUB-MODE NAVIGATION TABS
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(SatelliteRadarSubMode.values()) { mode ->
                val isSelected = selectedSubMode == mode
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { selectedSubMode = mode },
                    color = if (isSelected) currentAccentColor.copy(alpha = 0.25f) else CyberDarkSurface,
                    border = BorderStroke(1.dp, if (isSelected) currentAccentColor else CyberCardBorder)
                ) {
                    Text(
                        text = mode.label,
                        color = if (isSelected) currentAccentColor else CyberTextSecondary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // 3. SUB-MODE CONTENT CONTAINER
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (selectedSubMode) {
                SatelliteRadarSubMode.RADAR_SWEEP -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 28.dp)
                    ) {
                        // Quick Hero Card to Launch Real-Time Satellite Map
                        item {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedSubMode = SatelliteRadarSubMode.REALTIME_ORBIT_MAP }
                                    .testTag("hero_launch_sat_map"),
                                shape = RoundedCornerShape(10.dp),
                                color = CyberBlack,
                                border = BorderStroke(1.2.dp, NeonCyan)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(NeonCyan.copy(alpha = 0.2f), CyberDarkSurface)
                                            )
                                        )
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SatelliteAlt,
                                            contentDescription = null,
                                            tint = NeonCyan,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "REAL-TIME SATELLITE MAP SURFACE",
                                                color = NeonCyan,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = FontFamily.Monospace
                                            )
                                            Text(
                                                text = "Live WGS84 ground tracks, footprints & day/night terminator",
                                                color = CyberTextSecondary,
                                                fontSize = 9.sp,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = NeonCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // 2. RADAR & GNSS TELEMETRY MAIN CARD
                        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = if (isUnderRedAlert) Color(0xFF140206) else CyberDarkSurface,
                border = BorderStroke(1.5.dp, currentBorderColor)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Title Bar with GNSS Status
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (isUnderRedAlert) Icons.Default.CrisisAlert else Icons.Default.Radar,
                                contentDescription = "Satellite Radar",
                                tint = currentAccentColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (isUnderRedAlert) "RED ALERT AIRSPACE RADAR" else "TACTICAL GNSS SATELLITE RADAR",
                                color = currentAccentColor,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        // Constellation Locked Badge
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isUnderRedAlert) NeonCoral.copy(alpha = 0.2f) else NeonEmerald.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, if (isUnderRedAlert) NeonCoral else NeonEmerald)
                        ) {
                            Text(
                                text = if (isUnderRedAlert) "!! UNKNOWN TARGET LOCK !!" else "${contacts.size} SATS TRACKED",
                                color = if (isUnderRedAlert) NeonCoral else NeonEmerald,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // TACTICAL RADAR CANVAS SCREEN
                    Box(
                        modifier = Modifier
                            .size(260.dp)
                            .clip(CircleShape)
                            .background(CyberBlack)
                            .border(2.dp, currentAccentColor.copy(alpha = if (isUnderRedAlert) redAlertPulse else 0.8f), CircleShape)
                            .testTag("satellite_radar_canvas"),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val center = Offset(size.width / 2, size.height / 2)
                            val radius = size.width / 2

                            // 1. Tactical Range Concentric Rings
                            drawCircle(color = currentAccentColor.copy(alpha = 0.15f), radius = radius * 0.25f, style = Stroke(1.2f))
                            drawCircle(color = currentAccentColor.copy(alpha = 0.25f), radius = radius * 0.50f, style = Stroke(1.2f))
                            drawCircle(color = currentAccentColor.copy(alpha = 0.35f), radius = radius * 0.75f, style = Stroke(1.2f))
                            drawCircle(color = currentAccentColor.copy(alpha = 0.60f), radius = radius * 0.96f, style = Stroke(2f))

                            // 2. Cardinal Crosshairs & 45-degree diagonals
                            val crosshairColor = currentAccentColor.copy(alpha = 0.3f)
                            drawLine(color = crosshairColor, start = Offset(0f, center.y), end = Offset(size.width, center.y), strokeWidth = 1f)
                            drawLine(color = crosshairColor, start = Offset(center.x, 0f), end = Offset(center.x, size.height), strokeWidth = 1f)

                            // 3. Sweeping Radar Beam with phosphor decay
                            rotate(radarAngle, pivot = center) {
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        0.0f to currentAccentColor.copy(alpha = if (isUnderRedAlert) 0.6f else 0.45f),
                                        0.20f to Color.Transparent,
                                        1.0f to Color.Transparent
                                    ),
                                    startAngle = 0f,
                                    sweepAngle = 75f,
                                    useCenter = true,
                                    topLeft = Offset(0f, 0f),
                                    size = size
                                )
                            }

                            // 4. Plot Satellite & Unknown Entity Blips onto Polar Coordinates
                            contacts.forEach { contact ->
                                val azimuthRad = Math.toRadians(contact.azimuthDeg.toDouble() - 90.0)
                                val normalizedDist = ((90f - contact.elevationDeg.coerceIn(0f, 90f)) / 90f) * (radius * 0.88f)
                                val x = (center.x + normalizedDist * cos(azimuthRad)).toFloat()
                                val y = (center.y + normalizedDist * sin(azimuthRad)).toFloat()

                                if (contact.isUnknown) {
                                    // UNKNOWN ENTITY BLIP: Pulsing Red Reticle & Crosshair
                                    val pulseRadius = (6.dp.toPx() + (redAlertPulse * 6.dp.toPx()))
                                    drawCircle(
                                        color = NeonCoral.copy(alpha = redAlertPulse),
                                        radius = pulseRadius,
                                        center = Offset(x, y),
                                        style = Stroke(2.dp.toPx())
                                    )
                                    drawCircle(
                                        color = NeonCoral,
                                        radius = 4.dp.toPx(),
                                        center = Offset(x, y)
                                    )
                                    drawRect(
                                        color = NeonCoral,
                                        topLeft = Offset(x - 8.dp.toPx(), y - 8.dp.toPx()),
                                        size = androidx.compose.ui.geometry.Size(16.dp.toPx(), 16.dp.toPx()),
                                        style = Stroke(1.dp.toPx())
                                    )
                                } else {
                                    val blipColor = when (contact.constellation) {
                                        "GPS" -> NeonEmerald
                                        "GLONASS" -> NeonAmber
                                        "GALILEO" -> NeonCyan
                                        "BEIDOU" -> NeonCoral
                                        "STARLINK" -> Color(0xFF38BDF8)
                                        else -> NeonEmerald
                                    }
                                    drawCircle(
                                        color = blipColor,
                                        radius = 3.5.dp.toPx(),
                                        center = Offset(x, y)
                                    )
                                }
                            }
                        }

                        // Center Device Position Reticle
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.MyLocation,
                                contentDescription = "Device GPS Center",
                                tint = if (isUnderRedAlert) NeonCoral else NeonCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "L1/L5 FIX",
                                color = if (isUnderRedAlert) NeonCoral else NeonCyan,
                                fontSize = 8.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Degree Markings on Radar Rim
                        Box(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                            Text("000° N", color = currentAccentColor, fontSize = 9.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.align(Alignment.TopCenter))
                            Text("090° E", color = currentAccentColor, fontSize = 9.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.align(Alignment.CenterEnd))
                            Text("180° S", color = currentAccentColor, fontSize = 9.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.align(Alignment.BottomCenter))
                            Text("270° W", color = currentAccentColor, fontSize = 9.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.align(Alignment.CenterStart))
                        }
                    }

                    // RADAR QUICK ACTION CONTROLS
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val alert = SatelliteGpsAnomalyDetector.triggerUnknownAnomalyDetection(context, ThreatSeverity.CRITICAL)
                                selectedContact = alert.contact
                                viewModel.phoneController.hapticTick()
                                Toast.makeText(context, "Radar Ping Dispatched: Target Anomaly Captured!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .testTag("scan_unknowns_btn"),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = if (isUnderRedAlert) NeonCoral else NeonCyan)
                        ) {
                            Icon(Icons.Default.Radar, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("SCAN FOR UNKNOWNS", color = CyberBlack, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                SatelliteGpsAnomalyDetector.initLocationServices(context)
                                viewModel.phoneController.hapticTick()
                                Toast.makeText(context, "Hardware GNSS Polled: Lat ${liveTelemetry.latitude}°, Lon ${liveTelemetry.longitude}°", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface),
                            border = BorderStroke(1.dp, currentAccentColor)
                        ) {
                            Icon(Icons.Default.GpsFixed, contentDescription = null, tint = currentAccentColor, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("SYNC REAL GPS", color = currentAccentColor, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Auto Detection & Voice Warning Switches
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = CyberBlack,
                        border = BorderStroke(1.dp, CyberCardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(16.dp))
                                Column {
                                    Text("AUTO-ALERT NOTIFICATIONS", color = CyberTextPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                    Text("Pushes status bar alert when unknown appears", color = CyberTextSecondary, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                                }
                            }
                            Switch(
                                checked = isAutoAnomalyScanEnabled,
                                onCheckedChange = { isAutoAnomalyScanEnabled = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = NeonEmerald, checkedTrackColor = NeonEmerald.copy(alpha = 0.3f))
                            )
                        }
                    }
                }
            }
        }

        // 3. TARGET INSPECTION MODAL / CARD (Triggered when user clicks a contact)
        if (selectedContact != null) {
            item {
                val contact = selectedContact!!
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = CyberBlack,
                    border = BorderStroke(1.5.dp, if (contact.isUnknown) NeonCoral else NeonCyan)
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
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, tint = if (contact.isUnknown) NeonCoral else NeonCyan, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "TARGET OPTICAL DOSSIER: ${contact.id}",
                                    color = if (contact.isUnknown) NeonCoral else NeonCyan,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            IconButton(onClick = { selectedContact = null }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = CyberTextSecondary, modifier = Modifier.size(16.dp))
                            }
                        }

                        // Real Target Picture Card with Optical HUD Overlay
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(170.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, if (contact.isUnknown) NeonCoral else NeonCyan, RoundedCornerShape(8.dp))
                        ) {
                            Image(
                                painter = painterResource(id = contact.imageResId),
                                contentDescription = "Optical Reconnaissance Photograph",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )

                            // Tactical Telemetry HUD overlay on picture
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color(0x99000000), Color(0xEE000000))
                                        )
                                    )
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = "CLASSIFICATION: ${contact.classification.uppercase()}",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.align(Alignment.BottomStart)
                                )
                                Text(
                                    text = "REGISTRY: ${contact.noradId}",
                                    color = NeonAmber,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.align(Alignment.TopEnd)
                                )
                            }
                        }

                        // Detailed Target Data Grid
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            RadarTelemetryRow("Optical Geometry:", contact.opticalShape, CyberTextPrimary)
                            RadarTelemetryRow("Visual Magnitude:", contact.visualMagnitude, NeonAmber)
                            RadarTelemetryRow("Radar Cross-Section (RCS):", contact.radarCrossSectionM2, NeonCyan)
                            RadarTelemetryRow("RF Carrier Spectrum:", contact.spectralProfile, NeonEmerald)
                            RadarTelemetryRow("Target Direction:", "Azimuth ${contact.azimuthDeg.toInt()}° • Elevation ${contact.elevationDeg.toInt()}°", if (contact.isUnknown) NeonCoral else NeonCyan)
                            RadarTelemetryRow("Range to Target:", "${String.format(Locale.US, "%.1f", contact.estimatedDistanceKm)} km (Doppler: ${contact.dopplerShiftHz} Hz)", CyberTextPrimary)
                        }

                        // Real-World Spotting & Detection Guide Box
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(6.dp),
                            color = CyberDarkSurface,
                            border = BorderStroke(1.dp, CyberCardBorder)
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text("HOW TO SPOT / DETECT IN REAL SKY:", color = NeonAmber, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                Text(contact.detectionGuide, color = CyberTextPrimary, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                            }
                        }

                        // AR Sky Pointer & Pass Actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (contact.isUnknown) {
                                Button(
                                    onClick = {
                                        SatelliteGpsAnomalyDetector.passContact(contact.id, "USER VERIFIED SAFE")
                                        selectedContact = null
                                        Toast.makeText(context, "✅ TARGET PASSED: Marked as Known / Safe", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.weight(1f).height(36.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald)
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("PASS (I KNOW THIS)", color = CyberBlack, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Button(
                                onClick = {
                                    selectedSubMode = SatelliteRadarSubMode.SKY_VIEWFINDER
                                },
                                modifier = Modifier.weight(1.2f).height(36.dp),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = if (contact.isUnknown) NeonCoral else NeonCyan)
                            ) {
                                Icon(Icons.Default.Explore, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("TRACK IN AR SKY", color = CyberBlack, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

                        // Geodetic Telemetry Card
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = CyberDarkSurface,
                                border = BorderStroke(1.dp, CyberCardBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "REAL-TIME GEODETIC TELEMETRY (WGS84):",
                                        color = NeonCyan,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )

                                    RadarTelemetryRow("Master Latitude:", "${liveTelemetry.latitude}° N", NeonCyan)
                                    RadarTelemetryRow("Master Longitude:", "${liveTelemetry.longitude}° E", NeonCyan)
                                    RadarTelemetryRow("MSL Altitude:", "${String.format(Locale.US, "%.1f", liveTelemetry.altitudeMeters)} Meters", CyberTextPrimary)
                                    RadarTelemetryRow("Ground Speed:", "${String.format(Locale.US, "%.1f", liveTelemetry.speedKmh)} km/h • Bearing: ${liveTelemetry.bearingDeg.toInt()}°", CyberTextPrimary)
                                    RadarTelemetryRow("Positional Dilution (HDOP):", "${liveTelemetry.hdop} (Optimal Geometry)", NeonEmerald)
                                    RadarTelemetryRow("Fix Accuracy:", "± ${String.format(Locale.US, "%.1f", liveTelemetry.accuracyMeters)} Meters", NeonEmerald)
                                    RadarTelemetryRow("Hardware Provider:", liveTelemetry.provider, CyberTextSecondary)

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Button(
                                        onClick = {
                                            val report = SatelliteGpsAnomalyDetector.getEphemerisExportReport()
                                            clipboard.setText(AnnotatedString(report))
                                            Toast.makeText(context, "Full Ephemeris & Radar TLE Log Copied", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.fillMaxWidth().height(36.dp),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = CyberBlack),
                                        border = BorderStroke(1.dp, NeonCyan)
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("EXPORT SATELLITE EPHEMERIS & TLE LOG", color = NeonCyan, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                SatelliteRadarSubMode.ANOMALY_HOLOGRAPHIC_RADAR -> {
                    HolographicAnomalyRadarView(
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                SatelliteRadarSubMode.REALTIME_ORBIT_MAP -> {
                    RealTimeSatelliteMapDeck(
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize(),
                        onNavigateToSkyPointer = { _, _ ->
                            selectedSubMode = SatelliteRadarSubMode.SKY_VIEWFINDER
                        }
                    )
                }

                SatelliteRadarSubMode.TOPOGRAPHIC_3D_RISK -> {
                    Topographic3dRiskDeck(
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                SatelliteRadarSubMode.REAL_DISASTERS_3D -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DisasterTelemetry3dDeck(modifier = Modifier.fillMaxWidth())
                    }
                }

                SatelliteRadarSubMode.ORBITAL_CONJUNCTION -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OrbitalConjunctionDeck(
                            viewModel = viewModel,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                SatelliteRadarSubMode.CCSDS_TELEMETRY -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CcsdsTelemetryEwDeck(
                            viewModel = viewModel,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                SatelliteRadarSubMode.SPACE_WEATHER_DSCOVR -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SpaceWeatherDscovrDeck(
                            viewModel = viewModel,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                SatelliteRadarSubMode.NTN_LINK_BUDGET -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NtnLinkBudgetDeck(
                            viewModel = viewModel,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                SatelliteRadarSubMode.SPECTRUM_ANTI_SPOOF -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GnssForensicMatrixDeck(
                            viewModel = viewModel,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                SatelliteRadarSubMode.VISUAL_IDENTIFIER -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 28.dp)
                    ) {
                        // High-Tech Visual Target Gallery & Optical Dossier
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "OPTICAL & THERMAL TARGET SIGNATURE CATALOG:",
                                    color = NeonCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )

                                contacts.forEach { contact ->
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedContact = contact },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (contact.isUnknown) Color(0xFF1F0307) else CyberDarkSurface,
                                        border = BorderStroke(1.dp, if (contact.isUnknown) NeonCoral else CyberCardBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Image(
                                                painter = painterResource(id = contact.imageResId),
                                                contentDescription = "Target Picture",
                                                modifier = Modifier
                                                    .size(68.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .border(1.dp, if (contact.isUnknown) NeonCoral else NeonCyan, RoundedCornerShape(6.dp)),
                                                contentScale = ContentScale.Crop
                                            )

                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(contact.id, color = if (contact.isUnknown) NeonCoral else NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                                    if (contact.isUnknown) {
                                                        Surface(
                                                            modifier = Modifier.clickable {
                                                                SatelliteGpsAnomalyDetector.passContact(contact.id, "USER VERIFIED SAFE")
                                                                Toast.makeText(context, "✅ Contact ${contact.id} passed & whitelisted", Toast.LENGTH_SHORT).show()
                                                            },
                                                            shape = RoundedCornerShape(4.dp),
                                                            color = NeonEmerald.copy(alpha = 0.2f),
                                                            border = BorderStroke(1.dp, NeonEmerald)
                                                        ) {
                                                            Text(
                                                                text = "PASS IF KNOWN",
                                                                color = NeonEmerald,
                                                                fontSize = 8.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                fontFamily = FontFamily.Monospace,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    } else {
                                                        Text(contact.constellation, color = NeonEmerald, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                                    }
                                                }
                                                Text(contact.classification, color = CyberTextPrimary, fontSize = 9.5.sp, fontWeight = FontWeight.Medium, fontFamily = FontFamily.Monospace)
                                                Text("• Optical: ${contact.opticalShape}", color = CyberTextSecondary, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                                                Text("• Bearing: ${contact.azimuthDeg.toInt()}° @ ${contact.elevationDeg.toInt()}° Elev", color = NeonAmber, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                SatelliteRadarSubMode.SKY_VIEWFINDER -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 28.dp)
                    ) {
                        // Real Phone Sensor-Assisted AR Sky Pointer
                        item {
                            val target = selectedContact ?: contacts.firstOrNull { it.isUnknown } ?: contacts.firstOrNull()
                            val orientation = phoneOrientation

                            val aziDelta = if (target != null) {
                                val d = target.azimuthDeg - orientation.compassAzimuthDeg
                                if (d > 180f) d - 360f else if (d < -180f) d + 360f else d
                            } else 0f

                            val elevDelta = if (target != null) {
                                target.elevationDeg - orientation.elevationPitchDeg
                            } else 0f

                            val isLocked = target != null && abs(aziDelta) < 15f && abs(elevDelta) < 15f

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = CyberBlack,
                                border = BorderStroke(1.5.dp, if (isLocked) NeonEmerald else if (target?.isUnknown == true) NeonCoral else NeonCyan)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "🔭 REAL-TIME AR SENSOR SKY VIEWFINDER",
                                        color = if (isLocked) NeonEmerald else NeonCyan,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )

                                    Text(
                                        text = "Point your phone at the sky to track target coordinates in real-time.",
                                        color = CyberTextSecondary,
                                        fontSize = 9.5.sp,
                                        fontFamily = FontFamily.Monospace
                                    )

                                    // Interactive Viewfinder Reticle Box
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(220.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFF040C12))
                                            .border(1.dp, if (isLocked) NeonEmerald else CyberCardBorder, RoundedCornerShape(8.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val center = Offset(size.width / 2, size.height / 2)
                                            val reticleColor = if (isLocked) NeonEmerald else NeonCyan

                                            // Viewfinder Crosshairs
                                            drawLine(reticleColor.copy(alpha = 0.4f), Offset(center.x - 40.dp.toPx(), center.y), Offset(center.x + 40.dp.toPx(), center.y), 1.5f)
                                            drawLine(reticleColor.copy(alpha = 0.4f), Offset(center.x, center.y - 40.dp.toPx()), Offset(center.x, center.y + 40.dp.toPx()), 1.5f)
                                            drawCircle(reticleColor.copy(alpha = 0.25f), radius = 60.dp.toPx(), center = center, style = Stroke(1.2f))

                                            // If target is in FOV, draw target indicator box shifted by delta
                                            if (target != null) {
                                                val offsetX = center.x + (aziDelta * 6.dp.toPx()).coerceIn(-size.width * 0.45f, size.width * 0.45f)
                                                val offsetY = center.y - (elevDelta * 6.dp.toPx()).coerceIn(-size.height * 0.45f, size.height * 0.45f)

                                                val targetColor = if (isLocked) NeonEmerald else if (target.isUnknown) NeonCoral else NeonCyan
                                                drawCircle(targetColor, radius = 5.dp.toPx(), center = Offset(offsetX, offsetY))
                                                drawRect(
                                                    color = targetColor,
                                                    topLeft = Offset(offsetX - 14.dp.toPx(), offsetY - 14.dp.toPx()),
                                                    size = androidx.compose.ui.geometry.Size(28.dp.toPx(), 28.dp.toPx()),
                                                    style = Stroke(1.5.dp.toPx())
                                                )
                                            }
                                        }

                                        // Overlay Text inside Viewfinder
                                        Column(
                                            modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                                        ) {
                                            Text("COMPASS AZI: ${orientation.compassAzimuthDeg.toInt()}°", color = NeonCyan, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                                            Text("SKY PITCH: ${orientation.elevationPitchDeg.toInt()}°", color = NeonCyan, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                                        }

                                        if (target != null) {
                                            Column(
                                                modifier = Modifier.align(Alignment.BottomCenter).padding(8.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                if (isLocked) {
                                                    Surface(
                                                        shape = RoundedCornerShape(4.dp),
                                                        color = NeonEmerald.copy(alpha = 0.2f),
                                                        border = BorderStroke(1.dp, NeonEmerald)
                                                    ) {
                                                        Text(
                                                            text = "🎯 TARGET LOCKED IN OPTICAL SIGHT",
                                                            color = NeonEmerald,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            fontFamily = FontFamily.Monospace,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                } else {
                                                    val panDir = if (aziDelta > 0) "PAN RIGHT ${aziDelta.toInt()}°" else "PAN LEFT ${abs(aziDelta).toInt()}°"
                                                    val tiltDir = if (elevDelta > 0) "TILT UP ${elevDelta.toInt()}°" else "TILT DOWN ${abs(elevDelta).toInt()}°"
                                                    Text(
                                                        text = "GUIDANCE: $panDir • $tiltDir",
                                                        color = NeonAmber,
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = FontFamily.Monospace
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (target != null) {
                                        RadarTelemetryRow("Tracked Target:", "${target.classification} (${target.id})", if (target.isUnknown) NeonCoral else NeonCyan)
                                        RadarTelemetryRow("Target Coordinates:", "Azi ${target.azimuthDeg.toInt()}° • Elev ${target.elevationDeg.toInt()}° • Mag: ${target.visualMagnitude}", CyberTextPrimary)
                                        RadarTelemetryRow("Visual Appearance:", target.opticalShape, NeonAmber)
                                    }
                                }
                            }
                        }
                    }
                }

                SatelliteRadarSubMode.CONSTELLATION_TABLE -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 28.dp)
                    ) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = CyberDarkSurface,
                                border = BorderStroke(1.dp, CyberCardBorder)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "LOCKED GNSS & LEO SATELLITE CONSTELLATIONS:",
                                        color = NeonEmerald,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(CyberBlack, RoundedCornerShape(4.dp))
                                            .padding(horizontal = 6.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("ID / CONSTEL", color = NeonCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1.2f))
                                        Text("AZI / ELEV", color = NeonCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
                                        Text("FREQ / SNR", color = NeonCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1.2f))
                                        Text("STATUS", color = NeonCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(0.8f))
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        contacts.forEach { contact ->
                                            val isRowThreat = contact.isUnknown
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { selectedContact = contact },
                                                color = if (isRowThreat) Color(0xFF2A0008) else CyberBlack,
                                                shape = RoundedCornerShape(4.dp),
                                                border = BorderStroke(1.dp, if (isRowThreat) NeonCoral else CyberCardBorder)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1.2f)) {
                                                        Text(contact.id, color = if (isRowThreat) NeonCoral else CyberTextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                                        Text(contact.constellation, color = CyberTextSecondary, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                                                    }
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text("${contact.azimuthDeg.toInt()}° / ${contact.elevationDeg.toInt()}°", color = CyberTextPrimary, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                                                    }
                                                    Column(modifier = Modifier.weight(1.2f)) {
                                                        Text("${contact.frequencyMhz}M", color = NeonAmber, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                                                        Text("${contact.snrDbHz} dB-Hz", color = NeonEmerald, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                                                    }
                                                    Box(modifier = Modifier.weight(0.8f), contentAlignment = Alignment.CenterEnd) {
                                                        Text(
                                                            text = if (isRowThreat) "!! UNK !!" else "LOCKED",
                                                            color = if (isRowThreat) NeonCoral else NeonEmerald,
                                                            fontSize = 9.sp,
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
                }

                SatelliteRadarSubMode.ORBITAL_PASSES -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 28.dp)
                    ) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = CyberDarkSurface,
                                border = BorderStroke(1.dp, CyberCardBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "UPCOMING TACTICAL ORBITAL PASSES:",
                                        color = NeonAmber,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )

                                    val orbitalPasses = listOf(
                                        Triple("ISS (ZARYA)", "Max Elev: 78° • Alt: 418km", "In 14m 22s (Mag -3.2)"),
                                        Triple("STARLINK-G7-12 TRAIN", "Max Elev: 62° • Alt: 540km", "In 42m 10s (Mag +1.8)"),
                                        Triple("TIANGONG SPACE STATION", "Max Elev: 45° • Alt: 389km", "In 1h 18m (Mag -1.5)"),
                                        Triple("NOAA-19 WEATHER SAT", "Max Elev: 84° • Freq: 137.1MHz", "In 2h 04m (APT Live Downlink)")
                                    )

                                    orbitalPasses.forEach { pass ->
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(6.dp),
                                            color = CyberBlack,
                                            border = BorderStroke(1.dp, CyberCardBorder)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Text(pass.first, color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                                    Text(pass.second, color = CyberTextSecondary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                                                }
                                                Text(pass.third, color = NeonAmber, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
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
    }
}

@Composable
fun RadarTelemetryRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = CyberTextSecondary, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
        Text(value, color = valueColor, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
    }
}

