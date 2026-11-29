package com.example.ui.screens

import com.example.data.api.GoogleMapsDataService
import com.example.ui.components.RoomStorageManagerDialog
import com.example.data.navigation.PoiCategory
import android.Manifest

import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeMute
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.api.OpenStreetMapNavigationService
import com.example.data.cache.MapTileCacheManager
import com.example.data.cache.MapTileCacheStats
import com.example.data.ml.MlModelMetrics
import com.example.data.model.TraveledPathRecord
import com.example.data.navigation.*
import com.example.ui.InshakeViewModel
import com.example.ui.theme.*
import kotlin.math.*
import com.example.ui.components.holographicScanFloat
import com.example.ui.components.UnifiedPermissionsOnboardingDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NavigationMapScreen(viewModel: InshakeViewModel) {
    val context = LocalContext.current
    val startLoc by viewModel.startLocation.collectAsState()
    val destLoc by viewModel.destinationLocation.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val isSearching by viewModel.isSearching.collectAsState()
    val isCalculatingRoute by viewModel.isCalculatingRoute.collectAsState()
    val activeRoute by viewModel.activeRoute.collectAsState()
    val mapLayerType by viewModel.mapLayerType.collectAsState()
    val navMode by viewModel.navigationMode.collectAsState()
    val mapCenter by viewModel.mapCenter.collectAsState()
    val mapZoom by viewModel.mapZoom.collectAsState()
    val navState by viewModel.activeNavigationState.collectAsState()
    val isVoiceMuted by viewModel.isVoiceMuted.collectAsState()
    val showTrafficLights by viewModel.showTrafficLightsOverlay.collectAsState()
    val showSpeedCameras by viewModel.showSpeedCamerasOverlay.collectAsState()
    val showAmenities by viewModel.showAmenitiesOverlay.collectAsState()
    val showIncidents by viewModel.showIncidentsOverlay.collectAsState()
    val crowdsourcedIncidents by viewModel.crowdsourcedIncidents.collectAsState()
    val isReportDialogOpen by viewModel.isReportDialogOpen.collectAsState()
    val selectedIncident by viewModel.selectedIncident.collectAsState()
    val selectedRoadFeature by viewModel.selectedRoadFeature.collectAsState()

    val alternativeRoutes by viewModel.alternativeRoutes.collectAsState()
    val selectedRouteIndex by viewModel.selectedRouteIndex.collectAsState()
    val selectedVehicleType by viewModel.selectedVehicleType.collectAsState()
    val isHudModeActive by viewModel.isHudModeActive.collectAsState()
    val isHudMirrored by viewModel.isHudMirrored.collectAsState()
    val isTripSharingDialogOpen by viewModel.isTripSharingDialogOpen.collectAsState()
    val tripSharingState by viewModel.tripSharingState.collectAsState()
    val tileCacheStats by viewModel.tileCacheStats.collectAsState()
    val isOfflineTileModeActive by viewModel.isOfflineTileModeActive.collectAsState()
    val isCellularSignalLost by viewModel.isCellularSignalLost.collectAsState()

    val poiSearchQuery by viewModel.poiSearchQuery.collectAsState()
    val selectedPoiCategory by viewModel.selectedPoiCategory.collectAsState()
    val poiSearchResults by viewModel.poiSearchResults.collectAsState()
    val selectedPoi by viewModel.selectedPoi.collectAsState()
    val isPoiSearching by viewModel.isPoiSearching.collectAsState()

    val mlMetrics by viewModel.mlMetrics.collectAsState()
    val traveledPaths by viewModel.traveledPaths.collectAsState()
    var showMlInsightsDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refreshMapTileCacheStats(context)
    }

    var showLayerSelector by remember { mutableStateOf(false) }
    var showTurnByTurnSheet by remember { mutableStateOf(false) }
    var isSearchFocused by remember { mutableStateOf(false) }
    var isSearchingStartLocation by remember { mutableStateOf(false) }
    var isMapToolsExpanded by remember { mutableStateOf(false) }
    var isDirectionWindowOpen by remember { mutableStateOf(false) }
    var isRouteSummaryCardExpanded by remember { mutableStateOf(false) }
    var isHolographicHudVisible by remember { mutableStateOf(false) }
    var showApiKeyDialog by remember { mutableStateOf(false) }
    var showMarkerManagerDialog by remember { mutableStateOf(false) }
    var showRoomStorageDialog by remember { mutableStateOf(false) }
    var showUnifiedPermissionsDialog by remember { mutableStateOf(false) }

    val mapsApiKey by viewModel.mapsApiKey.collectAsState()
    val mapboxApiKey by viewModel.mapboxApiKey.collectAsState()

    val waypoints by viewModel.navigationWaypoints.collectAsState()
    val voiceSearchMarkers by viewModel.voiceSearchMarkers.collectAsState()
    val selectedWaypoint by viewModel.selectedWaypoint.collectAsState()
    val selectedVoiceMarker by viewModel.selectedVoiceMarker.collectAsState()

    val userPreferences by viewModel.userPreferences.collectAsState()
    val commandHistory by viewModel.commandHistory.collectAsState()
    val activeSessions by viewModel.activeSessions.collectAsState()

    val isVoiceListening by viewModel.voiceManager.isListening.collectAsState()
    val recognizedVoiceText by viewModel.voiceManager.recognizedText.collectAsState()
    var lastVoiceFeedback by remember { mutableStateOf("") }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.voiceManager.startListening()
        }
    }

    fun toggleVoiceActivation() {
        if (isVoiceListening) {
            viewModel.voiceManager.stopListening()
        } else {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                viewModel.voiceManager.startListening()
            } else {
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    // Voice Activation Listener Command Processor (e.g. "INSHAKE, start navigation", "INSHAKE, close menu")
    LaunchedEffect(recognizedVoiceText) {
        if (recognizedVoiceText.isNotBlank()) {
            val cmd = recognizedVoiceText.trim().lowercase()

            when {
                // Command 1: Start Navigation (e.g., "INSHAKE, start navigation", "start navigation", "begin navigation", "start nav", "navigate")
                cmd.contains("start navigation") || cmd.contains("start nav") || cmd.contains("begin navigation") || cmd.contains("navigate") || cmd.contains("start route") -> {
                    val currentRoute = activeRoute
                    if (currentRoute != null || navState.isNavigating) {
                        viewModel.startTurnByTurnNavigation()
                        isDirectionWindowOpen = false
                        isRouteSummaryCardExpanded = false
                        lastVoiceFeedback = "🗣️ Voice Command: Starting Navigation"
                        viewModel.voiceManager.speak("Starting navigation now", "en")
                    } else {
                        isDirectionWindowOpen = true
                        isRouteSummaryCardExpanded = true
                        lastVoiceFeedback = "🗣️ Voice Command: Please select destination"
                        viewModel.voiceManager.speak("Please set a destination target first", "en")
                    }
                }

                // Command 2: Close Menu / Hide Window (e.g., "INSHAKE, close menu", "close menu", "hide menu", "close window", "minimize menu", "close direction")
                cmd.contains("close menu") || cmd.contains("hide menu") || cmd.contains("close window") || cmd.contains("minimize menu") || cmd.contains("close direction") || cmd.contains("hide window") || cmd.contains("dismiss menu") -> {
                    isDirectionWindowOpen = false
                    isRouteSummaryCardExpanded = false
                    isMapToolsExpanded = false
                    lastVoiceFeedback = "🗣️ Voice Command: Menu Closed"
                    viewModel.voiceManager.speak("Closing menu window", "en")
                }

                // Command 3: Open Menu (e.g., "INSHAKE, open menu", "open menu", "show menu", "open direction")
                cmd.contains("open menu") || cmd.contains("show menu") || cmd.contains("open direction") || cmd.contains("search destination") -> {
                    isDirectionWindowOpen = true
                    isRouteSummaryCardExpanded = true
                    lastVoiceFeedback = "🗣️ Voice Command: Menu Opened"
                    viewModel.voiceManager.speak("Opening direction menu", "en")
                }

                // Command 4: Stop Navigation (e.g., "INSHAKE, stop navigation", "stop navigation", "cancel navigation")
                cmd.contains("stop navigation") || cmd.contains("cancel navigation") || cmd.contains("end navigation") -> {
                    viewModel.stopNavigation()
                    lastVoiceFeedback = "🗣️ Voice Command: Navigation Stopped"
                    viewModel.voiceManager.speak("Navigation stopped", "en")
                }

                // Command 5: Map View Adjustments (Zoom & Layers)
                cmd.contains("zoom in") -> {
                    viewModel.zoomIn()
                    lastVoiceFeedback = "🗣️ Voice Command: Zoom In"
                }
                cmd.contains("zoom out") -> {
                    viewModel.zoomOut()
                    lastVoiceFeedback = "🗣️ Voice Command: Zoom Out"
                }
                cmd.contains("satellite") -> {
                    viewModel.setMapLayerType(MapLayerType.SATELLITE_HYBRID)
                    lastVoiceFeedback = "🗣️ Voice Command: Satellite View"
                    viewModel.voiceManager.speak("Switched to satellite view", "en")
                }
                cmd.contains("cyber") || cmd.contains("dark map") -> {
                    viewModel.setMapLayerType(MapLayerType.CYBER_DARK)
                    lastVoiceFeedback = "🗣️ Voice Command: Cyber Dark Map"
                    viewModel.voiceManager.speak("Switched to cyber dark map", "en")
                }

                // Voice Search Command for Places & Markers
                cmd.startsWith("search ") || cmd.startsWith("find ") || cmd.contains("search for ") || cmd.contains("where is ") || cmd.contains("voice search ") || cmd.contains("find cafe") || cmd.contains("find gas") || cmd.contains("find hospital") -> {
                    val searchQuery = when {
                        cmd.contains("search for ") -> cmd.substringAfter("search for ")
                        cmd.startsWith("search ") -> cmd.substringAfter("search ")
                        cmd.startsWith("find ") -> cmd.substringAfter("find ")
                        cmd.contains("where is ") -> cmd.substringAfter("where is ")
                        cmd.contains("voice search ") -> cmd.substringAfter("voice search ")
                        else -> cmd
                    }.trim()

                    if (searchQuery.isNotBlank()) {
                        lastVoiceFeedback = "🎙️ Voice Search: \"$searchQuery\""
                        viewModel.executeVoiceSearchCommand(searchQuery)
                    }
                }

                // Clear Voice Markers
                cmd.contains("clear markers") || cmd.contains("clear voice markers") || cmd.contains("hide markers") -> {
                    viewModel.clearVoiceSearchMarkers()
                    lastVoiceFeedback = "🗣️ Voice Command: Voice Markers Cleared"
                    viewModel.voiceManager.speak("Voice search markers cleared", "en")
                }
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "VoicePulse")
    val micPulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "micPulse"
    )

    Box(modifier = Modifier.fillMaxSize().background(CyberBlack)) {
        // ==========================================
        // 1. DYNAMIC INTERACTIVE MAP CANVAS (OSM / SATELLITE TILES)
        // ==========================================
        InteractiveMapViewport(
            center = mapCenter,
            zoom = mapZoom,
            layerType = mapLayerType,
            route = activeRoute,
            navState = navState,
            showTrafficLights = showTrafficLights,
            showSpeedCameras = showSpeedCameras,
            showAmenities = showAmenities,
            showIncidents = showIncidents,
            incidents = crowdsourcedIncidents,
            alternativeRoutes = alternativeRoutes,
            selectedRouteIndex = selectedRouteIndex,
            isOfflineTileModeActive = isOfflineTileModeActive || isCellularSignalLost,
            pois = poiSearchResults,
            selectedPoi = selectedPoi,
            waypoints = waypoints,
            voiceSearchMarkers = voiceSearchMarkers,
            selectedWaypoint = selectedWaypoint,
            selectedVoiceMarker = selectedVoiceMarker,
            onPan = { dx, dy -> viewModel.panMapByPixels(dx, dy) },
            onZoomIn = { viewModel.zoomIn() },
            onZoomOut = { viewModel.zoomOut() },
            onTapLocation = { pt -> viewModel.setMapCenter(pt) },
            onSelectFeature = { feat -> viewModel.selectRoadFeature(feat) },
            onSelectIncident = { inc -> viewModel.selectIncident(inc) },
            onSelectPoi = { poi -> viewModel.selectPoi(poi) },
            onSelectWaypoint = { wp -> viewModel.selectWaypoint(wp) },
            onSelectVoiceMarker = { vm -> viewModel.selectVoiceMarker(vm) }
        )

        // ==========================================
        // CELLULAR SIGNAL LOSS / OFFLINE MAP TILE BANNER
        // ==========================================
        if (isCellularSignalLost || isOfflineTileModeActive) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isCellularSignalLost) NeonCoral.copy(alpha = 0.94f) else CyberDarkSurface.copy(alpha = 0.96f),
                border = BorderStroke(1.5.dp, if (isCellularSignalLost) NeonCoral else NeonCyan),
                shadowElevation = 14.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = if (navState.isNavigating) 120.dp else 135.dp, start = 14.dp, end = 14.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (isCellularSignalLost) Icons.Default.SignalCellularConnectedNoInternet0Bar else Icons.Default.SdStorage,
                            contentDescription = "Signal Status",
                            tint = if (isCellularSignalLost) Color.White else NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (isCellularSignalLost) "CELLULAR SIGNAL LOST • OFFLINE TILE MODE" else "LOCAL TILE CACHE ACTIVE",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = if (isCellularSignalLost) Color.White else NeonCyan,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "Rendering last known map state (${tileCacheStats.totalTilesCount} tiles cached, ${tileCacheStats.formattedSizeMb})",
                                fontSize = 8.5.sp,
                                color = if (isCellularSignalLost) Color.White.copy(alpha = 0.85f) else CyberTextMuted,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                        modifier = Modifier.clickable { viewModel.toggleCellularSignalLoss(context) }
                    ) {
                        Text(
                            text = if (isCellularSignalLost) "RESTORE ⚡" else "SIGNAL LOSS 📶",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // ==========================================
        // 2. TOP SEARCH & ORIGIN / DESTINATION HEADER (WHEN NOT IN ACTIVE TURN HUD)
        // ==========================================
        if (!navState.isNavigating) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isDirectionWindowOpen && !isSearchFocused) {
                    // COMPACT FLOATING SEARCH & DIRECTION ICON BUTTON (MINIMIZED STATE)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = CyberDarkSurface.copy(alpha = 0.96f),
                        border = BorderStroke(1.5.dp, NeonCyan),
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .align(Alignment.Start)
                            .clickable { isDirectionWindowOpen = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search & Directions",
                                tint = NeonCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = destLoc?.name ?: "Search Destination & Directions",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .background(NeonCyan.copy(alpha = 0.2f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Directions,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                } else {
                    // EXPANDED MASTER DIRECTION & SEARCH WINDOW
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CyberDarkSurface.copy(alpha = 0.98f),
                        border = BorderStroke(1.dp, NeonCyan),
                        shadowElevation = 12.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Header Row with Satellite Indicator & Minimize Button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(NeonEmerald, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "CYBERNAV • SEARCH & DIRECTIONS",
                                        color = NeonCyan,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        letterSpacing = 0.5.sp
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (mapLayerType == MapLayerType.SATELLITE_HYBRID) NeonEmerald.copy(alpha = 0.2f) else CyberCardSurface,
                                        border = BorderStroke(1.dp, if (mapLayerType == MapLayerType.SATELLITE_HYBRID) NeonEmerald else CyberCardBorder),
                                        modifier = Modifier.clickable {
                                            viewModel.setMapLayerType(
                                                if (mapLayerType == MapLayerType.SATELLITE_HYBRID) MapLayerType.CYBER_DARK else MapLayerType.SATELLITE_HYBRID
                                            )
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(text = mapLayerType.icon, fontSize = 11.sp)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = mapLayerType.label,
                                                color = if (mapLayerType == MapLayerType.SATELLITE_HYBRID) NeonEmerald else CyberTextSecondary,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = { showLayerSelector = !showLayerSelector },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Layers,
                                            contentDescription = "Map Layers",
                                            tint = NeonCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    // MINIMIZE DIRECTION WINDOW BUTTON
                                    IconButton(
                                        onClick = {
                                            isDirectionWindowOpen = false
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ExpandLess,
                                            contentDescription = "Minimize Directions Window",
                                            tint = NeonCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    // CLOSE / HIDE DIRECTION WINDOW BUTTON
                                    IconButton(
                                        onClick = {
                                            isDirectionWindowOpen = false
                                            isSearchFocused = false
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Hide Directions Window",
                                            tint = CyberTextMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            // Start Location Field
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CyberBlack.copy(alpha = 0.6f))
                                    .border(1.dp, if (isSearchingStartLocation) NeonCyan else CyberCardBorder, RoundedCornerShape(10.dp))
                                    .clickable {
                                        isSearchingStartLocation = true
                                        isSearchFocused = true
                                        viewModel.onSearchQueryChanged("", isForStart = true)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .background(NeonEmerald, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = "START POINT / ORIGIN", fontSize = 8.5.sp, color = CyberTextMuted, fontFamily = FontFamily.Monospace)
                                    Text(
                                        text = startLoc.name,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.detectCurrentGpsLocation() },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MyLocation,
                                        contentDescription = "Sync GPS",
                                        tint = NeonEmerald,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            // Destination Location Field & Swap Button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(CyberBlack.copy(alpha = 0.6f))
                                        .border(1.dp, if (!isSearchingStartLocation && isSearchFocused) NeonCoral else CyberCardBorder, RoundedCornerShape(10.dp))
                                        .clickable {
                                            isSearchingStartLocation = false
                                            isSearchFocused = true
                                            viewModel.onSearchQueryChanged("", isForStart = false)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .background(NeonCoral, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = "DESTINATION TARGET", fontSize = 8.5.sp, color = CyberTextMuted, fontFamily = FontFamily.Monospace)
                                        Text(
                                            text = destLoc?.name ?: "Search Destination...",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (destLoc != null) Color.White else CyberTextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (destLoc != null) {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = "Search",
                                            tint = NeonCoral,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                // Swap Start and Dest Button
                                IconButton(
                                    onClick = { viewModel.swapStartAndDestination() },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(CyberCardSurface, RoundedCornerShape(8.dp))
                                        .border(1.dp, CyberCardBorder, RoundedCornerShape(8.dp))
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SwapVert,
                                        contentDescription = "Swap Locations",
                                        tint = NeonCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            // Navigation Mode Selector (Driving/Car, Motorcycle, Bicycle, Walking, Train)
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                contentPadding = PaddingValues(horizontal = 2.dp)
                            ) {
                                items(NavigationMode.values()) { mode ->
                                    val isSelected = navMode == mode
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSelected) NeonCyan.copy(alpha = 0.2f) else CyberCardSurface,
                                        border = BorderStroke(1.dp, if (isSelected) NeonCyan else CyberCardBorder),
                                        modifier = Modifier
                                            .clickable { viewModel.setNavigationMode(mode) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val icon = when (mode) {
                                                NavigationMode.DRIVING -> Icons.Default.DirectionsCar
                                                NavigationMode.MOTORCYCLE -> Icons.Default.TwoWheeler
                                                NavigationMode.BICYCLE -> Icons.Default.PedalBike
                                                NavigationMode.WALKING -> Icons.Default.DirectionsWalk
                                                NavigationMode.TRAIN -> Icons.Default.DirectionsTransit
                                            }
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = mode.label,
                                                tint = if (isSelected) NeonCyan else CyberTextMuted,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = when (mode) {
                                                    NavigationMode.DRIVING -> "Car"
                                                    NavigationMode.MOTORCYCLE -> "Bike"
                                                    NavigationMode.BICYCLE -> "Cycle"
                                                    NavigationMode.WALKING -> "On Foot"
                                                    NavigationMode.TRAIN -> "Train"
                                                },
                                                fontSize = 11.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) NeonCyan else CyberTextSecondary,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Active Search Input Overlay (When Searching Places)
                if (isSearchFocused) {
                    SearchSuggestionsCard(
                        query = searchQuery,
                        onQueryChange = { viewModel.onSearchQueryChanged(it, isSearchingStartLocation) },
                        isSearching = isSearching,
                        results = searchResults,
                        isStartLocation = isSearchingStartLocation,
                        onSelectResult = { res ->
                            viewModel.selectSearchResult(res)
                            isSearchFocused = false
                            isDirectionWindowOpen = true
                            isRouteSummaryCardExpanded = true
                        },
                        onClose = { isSearchFocused = false }
                    )
                }

                if (activeRoute != null && !isSearchFocused) {
                    // PRE-NAVIGATION ROUTE PREVIEW HUD TOP BANNER (ETA, DISTANCE & TRAFFIC CONGESTION)
                    RoutePreviewHudTopBanner(
                        route = activeRoute!!,
                        navMode = navMode,
                        isDirectionWindowOpen = isDirectionWindowOpen,
                        onStartNavigation = {
                            viewModel.startTurnByTurnNavigation()
                            isDirectionWindowOpen = false
                            isRouteSummaryCardExpanded = false
                        },
                        onExpandRouteOptions = { isRouteSummaryCardExpanded = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // ==========================================
        // 2. CYBER BRAIN HOLOGRAPHIC REAL-TIME TELEMETRY OVERLAY (SPEED, HEADING & ALTITUDE)
        // ==========================================
        CyberHolographicTelemetryOverlay(
            navState = navState,
            isVisible = isHolographicHudVisible,
            modifier = Modifier
                .padding(
                    top = if (navState.isNavigating) 144.dp else if (isDirectionWindowOpen || isSearchFocused) 220.dp else 68.dp,
                    start = 12.dp
                )
                .align(Alignment.TopStart)
        )

        // ==========================================
        // 3. ACTIVE TURN-BY-TURN GUIDANCE HUD / ROUTE PREVIEW TOP BANNER
        // ==========================================
        if (navState.isNavigating) {
            TurnByTurnActiveBanner(
                navState = navState,
                incidents = crowdsourcedIncidents,
                onMuteToggle = { viewModel.toggleVoiceMute() },
                isMuted = isVoiceMuted,
                onStop = { viewModel.stopNavigation() }
            )
        }

        // ==========================================
        // VOICE ACTIVATION COMMAND LISTENER FEEDBACK CHIP / BANNER
        // ==========================================
        if (isVoiceListening || lastVoiceFeedback.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CyberDarkSurface.copy(alpha = 0.95f),
                border = BorderStroke(1.5.dp, if (isVoiceListening) NeonCoral else NeonCyan),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .padding(top = if (!navState.isNavigating && (isDirectionWindowOpen || isSearchFocused)) 220.dp else 66.dp, start = 12.dp, end = 12.dp)
                    .align(Alignment.TopCenter)
                    .clickable { toggleVoiceActivation() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .background(
                                if (isVoiceListening) NeonCoral.copy(alpha = micPulseAlpha) else NeonCyan.copy(alpha = 0.2f),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isVoiceListening) Icons.Default.Mic else Icons.Default.VolumeUp,
                            contentDescription = "Voice Listener",
                            tint = if (isVoiceListening) Color.White else NeonCyan,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = if (isVoiceListening)
                                if (recognizedVoiceText.isNotBlank()) "Listening: \"$recognizedVoiceText\""
                                else "Listening... (Say \"INSHAKE, start navigation\")"
                            else
                                lastVoiceFeedback,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isVoiceListening) NeonCoral else NeonCyan,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Commands: \"INSHAKE, start navigation\" • \"INSHAKE, close menu\"",
                            fontSize = 9.5.sp,
                            color = CyberTextMuted,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // ==========================================
        // 4. FLOATING MAP CONTROLS (RIGHT SIDE)
        // ==========================================
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp, top = 80.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // VOICE ACTIVATION LISTENER BUTTON (MIC TRIGGER)
            FloatingActionButton(
                onClick = { toggleVoiceActivation() },
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                containerColor = if (isVoiceListening) NeonCoral.copy(alpha = micPulseAlpha) else CyberDarkSurface,
                contentColor = if (isVoiceListening) Color.White else NeonCyan
            ) {
                Icon(
                    imageVector = if (isVoiceListening) Icons.Default.Mic else Icons.Default.MicNone,
                    contentDescription = "Voice Activation Listener",
                    modifier = Modifier.size(20.dp)
                )
            }
            // Recenter on Driver / Live GPS
            FloatingActionButton(
                onClick = {
                    viewModel.recenterOnCurrentPosition()
                    viewModel.toggleLiveGpsTracking()
                },
                modifier = Modifier.size(42.dp),
                shape = CircleShape,
                containerColor = if (navState.isGpsLiveTracking) NeonEmerald.copy(alpha = 0.25f) else CyberDarkSurface,
                contentColor = if (navState.isGpsLiveTracking) NeonEmerald else NeonCyan
            ) {
                Icon(
                    imageVector = if (navState.isGpsLiveTracking) Icons.Default.GpsFixed else Icons.Default.Navigation,
                    contentDescription = "Recenter GPS",
                    modifier = Modifier.size(20.dp)
                )
            }

            // Route Overview (Fit Route)
            FloatingActionButton(
                onClick = { viewModel.overviewRoute() },
                modifier = Modifier.size(42.dp),
                shape = CircleShape,
                containerColor = CyberDarkSurface,
                contentColor = NeonEmerald
            ) {
                Icon(imageVector = Icons.Default.FitScreen, contentDescription = "Overview", modifier = Modifier.size(20.dp))
            }

            // Zoom In (+) & Out (-) Compact Pill
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, CyberCardBorder)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(onClick = { viewModel.zoomIn() }, modifier = Modifier.size(36.dp)) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "Zoom In", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Box(modifier = Modifier.width(20.dp).height(1.dp).background(CyberCardBorder))
                    IconButton(onClick = { viewModel.zoomOut() }, modifier = Modifier.size(36.dp)) {
                        Icon(imageVector = Icons.Default.Remove, contentDescription = "Zoom Out", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // MAP TOOLS & OVERLAYS TOGGLE BUTTON
            FloatingActionButton(
                onClick = { isMapToolsExpanded = !isMapToolsExpanded },
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                containerColor = if (isMapToolsExpanded) NeonCyan else CyberDarkSurface,
                contentColor = if (isMapToolsExpanded) CyberBlack else Color.White
            ) {
                Icon(imageVector = if (isMapToolsExpanded) Icons.Default.Close else Icons.Default.Tune, contentDescription = "Map Tools", modifier = Modifier.size(20.dp))
            }

            // EXPANDABLE TOOLS & OVERLAYS PANEL (IN SEQUENCE)
            if (isMapToolsExpanded) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CyberDarkSurface.copy(alpha = 0.98f),
                    border = BorderStroke(1.5.dp, NeonCyan),
                    shadowElevation = 16.dp,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .width(260.dp)
                        .heightIn(max = 440.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(12.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "MAP OPTIONS IN SEQUENCE",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = NeonCyan,
                                fontFamily = FontFamily.Monospace
                            )
                            IconButton(onClick = { isMapToolsExpanded = false }, modifier = Modifier.size(22.dp)) {
                                Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = CyberTextMuted)
                            }
                        }

                        HorizontalDivider(color = CyberCardBorder)

                        // 1. MAP STYLES & REAL WORLD SATELLITE
                        Text(text = "1. REAL WORLD MAP LAYER", fontSize = 9.5.sp, color = CyberTextMuted, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(MapLayerType.values()) { layer ->
                                val isSel = mapLayerType == layer
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSel) NeonCyan.copy(alpha = 0.25f) else CyberCardSurface,
                                    border = BorderStroke(1.dp, if (isSel) NeonCyan else CyberCardBorder),
                                    modifier = Modifier.clickable { viewModel.setMapLayerType(layer) }
                                ) {
                                    Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(text = layer.icon, fontSize = 12.sp)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = layer.label.take(12),
                                            fontSize = 10.sp,
                                            color = if (isSel) NeonCyan else Color.White,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = CyberCardBorder)

                        // 2. LIVE ROUTE OVERLAYS
                        Text(text = "2. LIVE ROAD OVERLAYS", fontSize = 9.5.sp, color = CyberTextMuted, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)

                        // Traffic Signals
                        MapToolOptionRow(
                            icon = Icons.Default.Traffic,
                            iconTint = Color(0xFFFFD600),
                            title = "Traffic Signals",
                            isCheck = showTrafficLights,
                            onToggle = { viewModel.toggleTrafficLightsOverlay() }
                        )

                        // Speed Radars
                        MapToolOptionRow(
                            icon = Icons.Default.Speed,
                            iconTint = NeonCoral,
                            title = "Speed Radars",
                            isCheck = showSpeedCameras,
                            onToggle = { viewModel.toggleSpeedCamerasOverlay() }
                        )

                        // Live Hazards
                        MapToolOptionRow(
                            icon = Icons.Default.Warning,
                            iconTint = Color(0xFFFF5252),
                            title = "Live Road Hazards",
                            isCheck = showIncidents,
                            onToggle = { viewModel.toggleIncidentsOverlay() }
                        )

                        HorizontalDivider(color = CyberCardBorder)

                        // 3. DRIVE & SAFETY TOOLS
                        Text(text = "3. DRIVE & SAFETY TOOLS", fontSize = 9.5.sp, color = CyberTextMuted, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)

                        MapToolOptionRow(
                            icon = Icons.Default.Sensors,
                            iconTint = NeonCyan,
                            title = "Cyber Holographic HUD",
                            isCheck = isHolographicHudVisible,
                            onToggle = { isHolographicHudVisible = !isHolographicHudVisible }
                        )

                        MapToolOptionRow(
                            icon = Icons.Default.Aod,
                            iconTint = NeonCyan,
                            title = "Windshield HUD Mode",
                            isCheck = isHudModeActive,
                            onToggle = { viewModel.toggleHudMode() }
                        )

                        MapToolOptionRow(
                            icon = Icons.Default.ShareLocation,
                            iconTint = NeonEmerald,
                            title = "Share Live Trip",
                            isCheck = tripSharingState.isSharingActive,
                            onToggle = { viewModel.openTripSharingDialog() }
                        )

                        // 4. ML COMMUTE & LEARNED PATHS
                        HorizontalDivider(color = CyberCardBorder)
                        Text(text = "4. ML COMMUTE ENGINE", fontSize = 9.5.sp, color = CyberTextMuted, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF7C4DFF).copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, Color(0xFFB388FF)),
                            modifier = Modifier.fillMaxWidth().clickable { showMlInsightsDialog = true }
                        ) {
                            Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.Psychology, contentDescription = null, tint = Color(0xFFB388FF), modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "ML Commute Insights",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = "${mlMetrics.totalLearnedPaths} Paths • ${mlMetrics.modelAccuracyPercent}% Confidence",
                                        fontSize = 9.sp,
                                        color = Color(0xFFB388FF),
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }

                        // Quick Hazard Report Button
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFFF1744).copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, Color(0xFFFF1744)),
                            modifier = Modifier.fillMaxWidth().clickable { viewModel.openReportDialog() }
                        ) {
                            Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.AddAlert, contentDescription = null, tint = Color(0xFFFF1744), modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Report Live Hazard",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }

        // ==========================================
        // 5. LAYER SELECTOR MODAL / SHEET
        // ==========================================
        if (showLayerSelector) {
            MapLayerSelectionDialog(
                currentLayer = mapLayerType,
                tileCacheStats = tileCacheStats,
                isOfflineTileModeActive = isOfflineTileModeActive,
                isCellularSignalLost = isCellularSignalLost,
                hasActiveRoute = activeRoute != null,
                onSelectLayer = {
                    viewModel.setMapLayerType(it)
                    showLayerSelector = false
                },
                onToggleOfflineMode = { viewModel.toggleOfflineTileMode(context) },
                onToggleSignalLoss = { viewModel.toggleCellularSignalLoss(context) },
                onPrecacheRoute = { viewModel.precacheActiveRouteTiles(context) },
                onClearCache = { viewModel.clearMapTileCache(context) },
                onDismiss = { showLayerSelector = false }
            )
        }

        // ==========================================
        // MAP API KEYS CONFIGURATION DIALOG
        // ==========================================
        if (showApiKeyDialog) {
            MapApiKeysManagerDialog(
                currentGoogleApiKey = mapsApiKey,
                currentMapboxApiKey = mapboxApiKey,
                onSaveGoogleKey = { key -> viewModel.updateMapsApiKey(key) },
                onSaveMapboxKey = { key -> viewModel.updateMapboxApiKey(key) },
                onDismiss = { showApiKeyDialog = false }
            )
        }

        // ==========================================
        // ML COMMUTE INSIGHTS MODAL DIALOG
        // ==========================================

        if (showMlInsightsDialog) {
            MlCommuteInsightsDialog(
                metrics = mlMetrics,
                traveledPaths = traveledPaths,
                onSeedSampleData = { viewModel.seedMlDemonstrationData() },
                onClearHistory = { viewModel.clearMlHistory() },
                onDismiss = { showMlInsightsDialog = false }
            )
        }

        // ==========================================
        // 6. ROAD FEATURE DETAIL CARD (IF TAPPED)
        // ==========================================
        selectedRoadFeature?.let { feature ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, Color(feature.type.iconHex)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = if (navState.isNavigating) 140.dp else 190.dp, start = 16.dp, end = 16.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(Color(feature.type.iconHex).copy(alpha = 0.2f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        val icon = when (feature.type) {
                            RoadFeatureType.TRAFFIC_LIGHT -> Icons.Default.Traffic
                            RoadFeatureType.SPEED_CAMERA -> Icons.Default.Speed
                            RoadFeatureType.TOLL_BOOTH -> Icons.Default.CreditCard
                            RoadFeatureType.FUEL_STATION -> Icons.Default.LocalGasStation
                            RoadFeatureType.EV_CHARGER -> Icons.Default.EvStation
                            RoadFeatureType.HOSPITAL -> Icons.Default.LocalHospital
                            else -> Icons.Default.Warning
                        }
                        Icon(imageVector = icon, contentDescription = null, tint = Color(feature.type.iconHex), modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = feature.type.label.uppercase(), fontSize = 9.sp, color = Color(feature.type.iconHex), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        Text(text = feature.name, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text(text = feature.description, fontSize = 11.sp, color = CyberTextSecondary)
                    }
                    IconButton(onClick = { viewModel.selectRoadFeature(null) }) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = CyberTextMuted)
                    }
                }
            }
        }

        // ==========================================
        // 6B. CROWDSOURCED HAZARD / INCIDENT DETAIL CARD (IF TAPPED)
        // ==========================================
        selectedIncident?.let { incident ->
            CrowdsourcedIncidentDetailCard(
                incident = incident,
                onUpvote = { viewModel.upvoteIncident(incident.id) },
                onDismissIncident = { viewModel.dismissIncident(incident.id) },
                onClose = { viewModel.selectIncident(null) },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = if (navState.isNavigating) 140.dp else 190.dp, start = 16.dp, end = 16.dp)
            )
        }

        // ==========================================
        // 6C. CROWDSOURCED HAZARD REPORTING DIALOG
        // ==========================================
        if (isReportDialogOpen) {
            CrowdsourcedIncidentReportDialog(
                onDismiss = { viewModel.closeReportDialog() },
                onSubmitReport = { type, direction, note ->
                    viewModel.reportIncident(type, direction, note)
                }
            )
        }

        // ==========================================
        // 7. BOTTOM NAVIGATION COCKPIT & ROUTE SUMMARY (WHEN NOT SEARCHING)
        // ==========================================
        if (!isSearchFocused) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                if (navState.isNavigating) {
                    // Active Navigation Driver Cockpit
                    ActiveDriverCockpit(
                        navState = navState,
                        route = activeRoute,
                        onToggleSimulation = { viewModel.toggleSimulationDriver() },
                        onStopNavigation = { viewModel.stopNavigation() },
                        onShowTurnList = { showTurnByTurnSheet = true }
                    )
                } else if (activeRoute != null || isCalculatingRoute || isDirectionWindowOpen) {
                    if (!isRouteSummaryCardExpanded) {
                        // COMPACT FLOATING ROUTE SUMMARY ICON / CHIP (MINIMIZED STATE)
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = CyberDarkSurface.copy(alpha = 0.96f),
                            border = BorderStroke(1.5.dp, NeonEmerald),
                            shadowElevation = 10.dp,
                            modifier = Modifier
                                .padding(bottom = 12.dp, start = 12.dp, end = 12.dp)
                                .align(Alignment.BottomCenter)
                                .clickable { isRouteSummaryCardExpanded = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val modeIcon = when (navMode) {
                                    NavigationMode.DRIVING -> Icons.Default.DirectionsCar
                                    NavigationMode.MOTORCYCLE -> Icons.Default.TwoWheeler
                                    NavigationMode.BICYCLE -> Icons.Default.PedalBike
                                    NavigationMode.WALKING -> Icons.Default.DirectionsWalk
                                    NavigationMode.TRAIN -> Icons.Default.DirectionsTransit
                                }
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .background(NeonCyan.copy(alpha = 0.2f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = modeIcon,
                                        contentDescription = null,
                                        tint = NeonCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f, fill = false)) {
                                    val currentRoute = activeRoute
                                    Text(
                                        text = currentRoute?.destinationName ?: "Route Details & Vehicle Options",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (currentRoute != null)
                                            "ETA ${currentRoute.estimatedArrival} • ${currentRoute.formattedDistance} • ${currentRoute.trafficLevel.label}"
                                        else if (isCalculatingRoute)
                                            "Calculating Route..."
                                        else
                                            "Tap for Car/Bike/Route options",
                                        fontSize = 10.sp,
                                        color = if (currentRoute != null) Color(currentRoute.trafficLevel.colorHex) else NeonEmerald,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                if (activeRoute != null) {
                                    Button(
                                        onClick = {
                                            viewModel.startTurnByTurnNavigation()
                                            isRouteSummaryCardExpanded = false
                                            isDirectionWindowOpen = false
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(30.dp)
                                    ) {
                                        Text(
                                            text = "START ➔",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Black,
                                            color = CyberBlack,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                }

                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .background(NeonCyan.copy(alpha = 0.15f), CircleShape)
                                        .clickable { isRouteSummaryCardExpanded = true },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ExpandLess,
                                        contentDescription = "Expand Route Options",
                                        tint = NeonCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        // Route Overview & Start Navigation Launcher Card
                        RouteSummaryLauncherCard(
                            route = activeRoute,
                            isCalculating = isCalculatingRoute,
                            navMode = navMode,
                            alternativeRoutes = alternativeRoutes,
                            selectedRouteIndex = selectedRouteIndex,
                            selectedVehicleType = selectedVehicleType,
                            onSelectNavMode = { mode -> viewModel.setNavigationMode(mode) },
                            onSelectAlternativeRoute = { idx -> viewModel.selectAlternativeRoute(idx) },
                            onSelectVehicleType = { vType -> viewModel.selectVehicleType(vType) },
                            onStartNavigation = {
                                viewModel.startTurnByTurnNavigation()
                                isDirectionWindowOpen = false
                                isRouteSummaryCardExpanded = false
                            },
                            onShowTurnList = { showTurnByTurnSheet = true },
                            onCloseCard = { isRouteSummaryCardExpanded = false }
                        )
                    }
                } else {
                    // FLOATING BOTTOM QUICK-ACCESS POI DOCK (WHEN MAP IS FREE)
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = CyberDarkSurface.copy(alpha = 0.95f),
                        border = BorderStroke(1.5.dp, CyberCardBorder),
                        shadowElevation = 12.dp,
                        modifier = Modifier
                            .padding(bottom = 16.dp, start = 12.dp, end = 12.dp)
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // POI Category Quick Search Chips Row
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val poiCategories = listOf(
                                    PoiCategory.GAS_STATION to "Fuel ⛽",
                                    PoiCategory.EV_CHARGER to "EV ⚡",
                                    PoiCategory.CAFE to "Cafe ☕",
                                    PoiCategory.RESTAURANT to "Food 🍔",
                                    PoiCategory.PARKING to "Parking 🅿️",
                                    PoiCategory.ATM to "ATM 🏧",
                                    PoiCategory.HOSPITAL to "Medical 🏥"
                                )
                                items(poiCategories) { (catEnum, catLabel) ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = CyberCardSurface,
                                        border = BorderStroke(1.dp, CyberCardBorder),
                                        modifier = Modifier.clickable {
                                            viewModel.selectPoiCategory(catEnum)
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(text = catLabel, fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
                                        }
                                    }
                                }
                            }

                            // Quick Control Action Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Direction Search Button
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = NeonCyan.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, NeonCyan),
                                    modifier = Modifier.clickable {
                                        isDirectionWindowOpen = true
                                        isSearchFocused = true
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "SEARCH DESTINATION",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = NeonCyan,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    // Customizable Waypoints & Voice Markers Manager Button
                                    val totalMarkerCount = waypoints.size + voiceSearchMarkers.size
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (totalMarkerCount > 0) Color(0xFF7C4DFF).copy(alpha = 0.22f) else CyberCardSurface,
                                        border = BorderStroke(1.dp, if (totalMarkerCount > 0) Color(0xFFB388FF) else CyberCardBorder),
                                        modifier = Modifier.clickable { showMarkerManagerDialog = true }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Place,
                                                contentDescription = "Custom Markers",
                                                tint = if (totalMarkerCount > 0) Color(0xFFB388FF) else CyberTextMuted,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "MARKERS ($totalMarkerCount)",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (totalMarkerCount > 0) Color(0xFFB388FF) else CyberTextMuted,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }
                                    }

                                    // Room Storage Manager Button
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFF00E5FF).copy(alpha = 0.18f),
                                        border = BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.6f)),
                                        modifier = Modifier.clickable { showRoomStorageDialog = true }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Storage,
                                                contentDescription = "Room Storage",
                                                tint = Color(0xFF00E5FF),
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "ROOM DB",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF00E5FF),
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }
                                    }

                                    // Unified Protected Permissions Hub Button
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFFFFB800).copy(alpha = 0.18f),
                                        border = BorderStroke(1.dp, Color(0xFFFFB800).copy(alpha = 0.6f)),
                                        modifier = Modifier.clickable { showUnifiedPermissionsDialog = true }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Security,
                                                contentDescription = "Permissions Hub",
                                                tint = Color(0xFFFFB800),
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "PERMS",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFFFB800),
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }
                                    }

                                    // Mapbox & Google Maps API Keys Button
                                    val isAnyKeyActive = mapboxApiKey.isNotBlank() || mapsApiKey.isNotBlank()
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isAnyKeyActive) NeonEmerald.copy(alpha = 0.2f) else CyberCardSurface,
                                        border = BorderStroke(1.dp, if (isAnyKeyActive) NeonEmerald else NeonCoral),
                                        modifier = Modifier.clickable { showApiKeyDialog = true }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.VpnKey,
                                                contentDescription = "API Keys",
                                                tint = if (isAnyKeyActive) NeonEmerald else NeonCoral,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = when {
                                                    mapboxApiKey.isNotBlank() && mapsApiKey.isNotBlank() -> "MAPBOX & GOOGLE"
                                                    mapboxApiKey.isNotBlank() -> "MAPBOX HD"
                                                    mapsApiKey.isNotBlank() -> "G-MAPS"
                                                    else -> "API KEYS"
                                                },
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isAnyKeyActive) NeonEmerald else NeonCoral,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }
                                    }

                                    // Deep Link Open Google Maps App Button
                                    IconButton(
                                        onClick = {
                                            val targetLoc = destLoc
                                            val navUrl = if (targetLoc != null)
                                                "https://www.google.com/maps/dir/?api=1&destination=${targetLoc.lat},${targetLoc.lon}&travelmode=driving"
                                            else
                                                "https://www.google.com/maps"
                                            GoogleMapsDataService.openGoogleMaps(context, navUrl)
                                        },

                                        modifier = Modifier
                                            .size(34.dp)
                                            .background(CyberCardSurface, RoundedCornerShape(10.dp))
                                            .border(1.dp, CyberCardBorder, RoundedCornerShape(10.dp))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.OpenInNew,
                                            contentDescription = "Open Google Maps App",
                                            tint = NeonCyan,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }


        // Selected Holographic POI Details Card Overlay
        selectedPoi?.let { poi ->
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 85.dp)
            ) {
                PoiDetailsCard(
                    poi = poi,
                    onNavigate = { viewModel.setPoiAsDestination(poi) },
                    onDismiss = { viewModel.selectPoi(null) }
                )
            }
        }

        // Night Drive Windshield HUD Overlay
        if (isHudModeActive) {
            NightDriveHudScreen(
                navState = navState,
                isMirrored = isHudMirrored,
                poiSearchQuery = poiSearchQuery,
                selectedPoiCategory = selectedPoiCategory,
                poiSearchResults = poiSearchResults,
                selectedPoi = selectedPoi,
                isPoiSearching = isPoiSearching,
                onPoiQueryChange = { q -> viewModel.searchHudPois(query = q) },
                onSelectPoiCategory = { cat -> viewModel.selectPoiCategory(cat) },
                onSelectPoi = { poi -> viewModel.selectPoi(poi) },
                onSetPoiAsDestination = { poi -> viewModel.setPoiAsDestination(poi) },
                onClearPoiSearch = { viewModel.clearPoiSearch() },
                onToggleMirror = { viewModel.toggleHudMirror() },
                onCloseHud = { viewModel.toggleHudMode() }
            )
        }

        // Live Trip Sharing & Safety Guardians Dialog
        if (isTripSharingDialogOpen) {
            LiveTripSharingDialog(
                tripState = tripSharingState,
                route = activeRoute,
                navState = navState,
                onToggleActive = { viewModel.toggleLiveTripSharing() },
                onDismiss = { viewModel.closeTripSharingDialog() }
            )
        }

        // Mapbox & Google Maps API Keys Manager Dialog
        if (showApiKeyDialog) {
            MapApiKeysManagerDialog(
                currentGoogleApiKey = mapsApiKey,
                currentMapboxApiKey = mapboxApiKey,
                onSaveGoogleKey = { k -> viewModel.updateMapsApiKey(k) },
                onSaveMapboxKey = { k -> viewModel.updateMapboxApiKey(k) },
                onDismiss = { showApiKeyDialog = false }
            )
        }

        // Customizable Map Markers Manager Dialog
        if (showMarkerManagerDialog) {
            CustomizableMarkersManagerDialog(
                waypoints = waypoints,
                voiceMarkers = voiceSearchMarkers,
                onAddWaypoint = { name, loc, col, style ->
                    viewModel.addNavigationWaypoint(name = name, location = loc, customColor = col, pinStyle = style)
                },
                onCustomizeWaypoint = { id, col, style, emoji ->
                    viewModel.customizeWaypointMarker(id = id, color = col, pinStyle = style, emojiTag = emoji)
                },
                onRemoveWaypoint = { id -> viewModel.removeNavigationWaypoint(id) },
                onCustomizeVoiceMarker = { id, col, style ->
                    viewModel.customizeVoiceMarker(id = id, color = col, pinStyle = style)
                },
                onClearVoiceMarkers = { viewModel.clearVoiceSearchMarkers() },
                onDismiss = { showMarkerManagerDialog = false }
            )
        }

        // Room Storage Manager Dialog (User Preferences, Command History & Session Data)
        if (showRoomStorageDialog) {
            RoomStorageManagerDialog(
                userPreferences = userPreferences,
                commandHistory = commandHistory,
                activeSessions = activeSessions,
                onSavePreferences = { prefs -> viewModel.updateUserPreferences(prefs) },
                onClearCommandHistory = { viewModel.clearCommandHistory() },
                onStartNewSession = { title, mode -> viewModel.startNewAssistantSession(title, mode) },
                onArchiveSession = { id -> viewModel.archiveAssistantSession(id) },
                onReExecuteCommand = { cmd -> viewModel.executeVoiceSearchCommand(cmd) },
                onDismiss = { showRoomStorageDialog = false }
            )
        }

        // Unified Protected Permissions Onboarding & Management Hub Dialog
        if (showUnifiedPermissionsDialog) {
            UnifiedPermissionsOnboardingDialog(
                onDismiss = { showUnifiedPermissionsDialog = false },
                onAllPermissionsConfigured = { showUnifiedPermissionsDialog = false }
            )
        }

        // ==========================================
        // 8. TURN-BY-TURN DETAILED STEPS SHEET
        // ==========================================
        if (showTurnByTurnSheet && activeRoute != null) {
            TurnByTurnStepsModal(
                route = activeRoute!!,
                activeStepIndex = navState.currentStepIndex,
                onDismiss = { showTurnByTurnSheet = false }
            )
        }
    }
}

// ==========================================
// INTERACTIVE MAP VIEWPORT CANVAS & COIL TILE ENGINE
// ==========================================

@Composable
fun InteractiveMapViewport(
    center: GeoPoint,
    zoom: Int,
    layerType: MapLayerType,
    route: RouteDetails?,
    navState: ActiveNavigationState,
    showTrafficLights: Boolean,
    showSpeedCameras: Boolean,
    showAmenities: Boolean,
    showIncidents: Boolean = true,
    incidents: List<CrowdsourcedIncident> = emptyList(),
    alternativeRoutes: List<RouteDetails> = emptyList(),
    selectedRouteIndex: Int = 0,
    isOfflineTileModeActive: Boolean = false,
    pois: List<PointOfInterest> = emptyList(),
    selectedPoi: PointOfInterest? = null,
    waypoints: List<NavigationWaypoint> = emptyList(),
    voiceSearchMarkers: List<VoiceSearchResultMarker> = emptyList(),
    selectedWaypoint: NavigationWaypoint? = null,
    selectedVoiceMarker: VoiceSearchResultMarker? = null,
    onPan: (Float, Float) -> Unit,
    onZoomIn: () -> Unit = {},
    onZoomOut: () -> Unit = {},
    onTapLocation: (GeoPoint) -> Unit,
    onSelectFeature: (RoadFeature) -> Unit,
    onSelectIncident: (CrowdsourcedIncident) -> Unit = {},
    onSelectPoi: (PointOfInterest) -> Unit = {},
    onSelectWaypoint: (NavigationWaypoint) -> Unit = {},
    onSelectVoiceMarker: (VoiceSearchResultMarker) -> Unit = {}
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    var gestureScaleAccumulator by remember { mutableFloatStateOf(1f) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(zoom) {
                detectTransformGestures { centroid, pan, zoomScale, rotation ->
                    if (zoomScale != 1f) {
                        gestureScaleAccumulator *= zoomScale
                        if (gestureScaleAccumulator > 1.20f) {
                            onZoomIn()
                            gestureScaleAccumulator = 1f
                        } else if (gestureScaleAccumulator < 0.80f) {
                            onZoomOut()
                            gestureScaleAccumulator = 1f
                        }
                    }
                    if (pan.x != 0f || pan.y != 0f) {
                        onPan(pan.x, pan.y)
                    }
                }
            }
            .pointerInput(zoom, center, incidents, showIncidents, pois, waypoints, voiceSearchMarkers) {
                detectTapGestures(
                    onDoubleTap = {
                        onZoomIn()
                    },
                    onTap = { tapOffset ->
                        val screenW = size.width
                        val screenH = size.height
                        val centerWorldX = OpenStreetMapNavigationService.projectLonToWorldPx(center.lon, zoom)
                        val centerWorldY = OpenStreetMapNavigationService.projectLatToWorldPx(center.lat, zoom)
                        val tapWorldX = centerWorldX + (tapOffset.x - screenW / 2f)
                        val tapWorldY = centerWorldY + (tapOffset.y - screenH / 2f)
                        val clickLon = OpenStreetMapNavigationService.unprojectWorldPxToLon(tapWorldX.toDouble(), zoom)
                        val clickLat = OpenStreetMapNavigationService.unprojectWorldPxToLat(tapWorldY.toDouble(), zoom)
                        val tapPoint = GeoPoint(clickLat, clickLon)

                        // Check if tapped near a Waypoint
                        for (wp in waypoints) {
                            val dist = OpenStreetMapNavigationService.calculateHaversineDistanceKm(tapPoint, wp.location) * 1000.0
                            val thresholdMeters = 35.0 * (1 shl (18 - zoom).coerceIn(1, 6))
                            if (dist <= thresholdMeters) {
                                onSelectWaypoint(wp)
                                return@detectTapGestures
                            }
                        }

                        // Check if tapped near a Voice Search Marker
                        for (vm in voiceSearchMarkers) {
                            val dist = OpenStreetMapNavigationService.calculateHaversineDistanceKm(tapPoint, vm.location) * 1000.0
                            val thresholdMeters = 35.0 * (1 shl (18 - zoom).coerceIn(1, 6))
                            if (dist <= thresholdMeters) {
                                onSelectVoiceMarker(vm)
                                return@detectTapGestures
                            }
                        }

                        // Check if tapped near a POI
                        for (poi in pois) {
                            val dist = OpenStreetMapNavigationService.calculateHaversineDistanceKm(tapPoint, poi.location) * 1000.0
                            val thresholdMeters = 35.0 * (1 shl (18 - zoom).coerceIn(1, 6))
                            if (dist <= thresholdMeters) {
                                onSelectPoi(poi)
                                return@detectTapGestures
                            }
                        }

                        // Check if tapped near an incident
                        if (showIncidents) {
                            for (inc in incidents) {
                                val dist = OpenStreetMapNavigationService.calculateHaversineDistanceKm(tapPoint, inc.location) * 1000.0
                                val thresholdMeters = 30.0 * (1 shl (18 - zoom).coerceIn(1, 6))
                                if (dist <= thresholdMeters) {
                                    onSelectIncident(inc)
                                    return@detectTapGestures
                                }
                            }
                        }

                        onTapLocation(tapPoint)
                    }
                )
            }
    ) {
        val screenW = constraints.maxWidth.toFloat()
        val screenH = constraints.maxHeight.toFloat()

        val centerWorldX = OpenStreetMapNavigationService.projectLonToWorldPx(center.lon, zoom)
        val centerWorldY = OpenStreetMapNavigationService.projectLatToWorldPx(center.lat, zoom)

        val minWorldX = centerWorldX - screenW / 2.0
        val maxWorldX = centerWorldX + screenW / 2.0
        val minWorldY = centerWorldY - screenH / 2.0
        val maxWorldY = centerWorldY + screenH / 2.0

        val minTileX = floor(minWorldX / 256.0).toInt() - 1
        val maxTileX = ceil(maxWorldX / 256.0).toInt() + 1
        val minTileY = floor(minWorldY / 256.0).toInt() - 1
        val maxTileY = ceil(maxWorldY / 256.0).toInt() + 1
        val maxTilesInZoom = 1 shl zoom

        // 1. Render Map Tiles Grid seamlessly across entire screen
        Box(modifier = Modifier.fillMaxSize()) {
            for (tileY in minTileY..maxTileY) {
                if (tileY in 0 until maxTilesInZoom) {
                    for (tileX in minTileX..maxTileX) {
                        val normTileX = ((tileX % maxTilesInZoom) + maxTilesInZoom) % maxTilesInZoom
                        val tileScreenX = (tileX * 256.0 - centerWorldX + screenW / 2.0).roundToInt()
                        val tileScreenY = (tileY * 256.0 - centerWorldY + screenH / 2.0).roundToInt()
                        val tileUrl = OpenStreetMapNavigationService.getTileUrl(zoom, normTileX, tileY, layerType)
                        val tileImageReq = remember(tileUrl, isOfflineTileModeActive, layerType, zoom, normTileX, tileY) {
                            MapTileCacheManager.buildTileImageRequest(
                                context = context,
                                tileUrl = tileUrl,
                                layerType = layerType,
                                zoom = zoom,
                                x = normTileX,
                                y = tileY,
                                isForceOffline = isOfflineTileModeActive
                            )
                        }

                        AsyncImage(
                            model = tileImageReq,
                            contentDescription = "Map Tile",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier
                                .offset { IntOffset(tileScreenX, tileScreenY) }
                                .size(with(density) { 256.toDp() })
                        )
                    }
                }
            }
        }

        // 2. Custom Cyber Canvas for Vectors, Polylines, Markers, and Traffic Overlays
        Canvas(modifier = Modifier.fillMaxSize()) {
            fun projectToScreen(point: GeoPoint): Offset {
                val ptWorldX = OpenStreetMapNavigationService.projectLonToWorldPx(point.lon, zoom)
                val ptWorldY = OpenStreetMapNavigationService.projectLatToWorldPx(point.lat, zoom)
                val sx = (ptWorldX - centerWorldX + screenW / 2.0).toFloat()
                val sy = (ptWorldY - centerWorldY + screenH / 2.0).toFloat()
                return Offset(sx, sy)
            }

            // Draw Alternative Non-Selected Routes First
            if (alternativeRoutes.size > 1 && !navState.isNavigating) {
                alternativeRoutes.forEachIndexed { idx, altRoute ->
                    if (idx != selectedRouteIndex && altRoute.polyline.size > 1) {
                        val altPath = Path()
                        val firstPt = projectToScreen(altRoute.polyline[0])
                        altPath.moveTo(firstPt.x, firstPt.y)
                        for (i in 1 until altRoute.polyline.size) {
                            val pt = projectToScreen(altRoute.polyline[i])
                            altPath.lineTo(pt.x, pt.y)
                        }

                        // If this alternative route is ML recommended, draw subtle purple aura
                        if (altRoute.isRecommendedByMl) {
                            drawPath(
                                path = altPath,
                                color = Color(0xFF7C4DFF).copy(alpha = 0.40f),
                                style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }

                        val altColor = Color(altRoute.routeType.badgeColorHex)
                        drawPath(
                            path = altPath,
                            color = altColor.copy(alpha = 0.60f),
                            style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }
            }

            // Draw Active Selected Route Polyline
            route?.let { r ->
                if (r.polyline.size > 1) {
                    val path = Path()
                    val firstPt = projectToScreen(r.polyline[0])
                    path.moveTo(firstPt.x, firstPt.y)

                    for (i in 1 until r.polyline.size) {
                        val pt = projectToScreen(r.polyline[i])
                        path.lineTo(pt.x, pt.y)
                    }

                    // Extra Machine Learning Recommended Aura (Violet / Purple glow)
                    if (r.isRecommendedByMl) {
                        drawPath(
                            path = path,
                            color = Color(0xFF7C4DFF).copy(alpha = 0.50f),
                            style = Stroke(width = 22.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }

                    // Outer Route Glow
                    drawPath(
                        path = path,
                        color = NeonCyan.copy(alpha = 0.35f),
                        style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    // Inner Route Core Line (Color coded by traffic congestion)
                    val trafficColor = when (r.trafficLevel) {
                        TrafficCongestionLevel.CLEAR_FLOW -> NeonCyan
                        TrafficCongestionLevel.MODERATE_TRAFFIC -> NeonAmber
                        TrafficCongestionLevel.HEAVY_CONGESTION -> NeonCoral
                        TrafficCongestionLevel.SEVERE_DELAY -> Color(0xFFFF1744)
                    }

                    drawPath(
                        path = path,
                        color = trafficColor,
                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                // Draw Start Location Pin
                val startScreen = projectToScreen(r.startPoint)
                drawCircle(
                    color = NeonEmerald.copy(alpha = 0.3f),
                    radius = 18.dp.toPx(),
                    center = startScreen
                )
                drawCircle(
                    color = NeonEmerald,
                    radius = 8.dp.toPx(),
                    center = startScreen
                )
                drawCircle(
                    color = Color.White,
                    radius = 4.dp.toPx(),
                    center = startScreen
                )

                // Draw Destination Target Pin
                val destScreen = projectToScreen(r.destinationPoint)
                drawCircle(
                    color = NeonCoral.copy(alpha = 0.35f),
                    radius = 22.dp.toPx(),
                    center = destScreen
                )
                drawCircle(
                    color = NeonCoral,
                    radius = 10.dp.toPx(),
                    center = destScreen
                )
                drawCircle(
                    color = Color.White,
                    radius = 4.dp.toPx(),
                    center = destScreen
                )

                // Draw Traffic Lights Along Route
                if (showTrafficLights) {
                    r.trafficLights.forEach { tl ->
                        val screen = projectToScreen(tl.location)
                        drawCircle(
                            color = Color(0xFFFFD600),
                            radius = 6.dp.toPx(),
                            center = screen
                        )
                        drawCircle(
                            color = Color.Black,
                            radius = 2.5.dp.toPx(),
                            center = screen
                        )
                    }
                }

                // Draw Speed Cameras Along Route
                if (showSpeedCameras) {
                    r.speedCameras.forEach { sc ->
                        val screen = projectToScreen(sc.location)
                        drawCircle(
                            color = NeonCoral,
                            radius = 6.dp.toPx(),
                            center = screen
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 2.dp.toPx(),
                            center = screen
                        )
                    }
                }

                // Draw Fuel & EV Charging Stations Along Route
                if (showAmenities) {
                    r.amenities.forEach { am ->
                        val screen = projectToScreen(am.location)
                        drawCircle(
                            color = if (am.type == RoadFeatureType.EV_CHARGER) NeonEmerald else Color(0xFFFF9100),
                            radius = 5.dp.toPx(),
                            center = screen
                        )
                    }
                }
            }

            // Draw Crowdsourced Live Road Incidents & Hazards
            if (showIncidents) {
                incidents.forEach { inc ->
                    val screen = projectToScreen(inc.location)
                    val incColor = Color(inc.type.colorHex)

                    // Outer Danger Pulse Halo
                    drawCircle(
                        color = incColor.copy(alpha = 0.28f),
                        radius = 18.dp.toPx(),
                        center = screen
                    )
                    // Mid Hazard Ring
                    drawCircle(
                        color = incColor,
                        radius = 9.dp.toPx(),
                        center = screen
                    )
                    // Inner Dot
                    drawCircle(
                        color = Color.White,
                        radius = 3.5.dp.toPx(),
                        center = screen
                    )
                }
            }

            // Draw Holographic Points of Interest (POIs) - Vertical Lasers & Glowing Pods
            pois.forEach { poi ->
                val screen = projectToScreen(poi.location)
                val isSelected = (poi.id == selectedPoi?.id)
                val categoryColor = Color(poi.category.badgeColorHex)

                // Ground Pulsing Ring
                val ringRadius = if (isSelected) 28.dp.toPx() else 18.dp.toPx()
                drawCircle(
                    color = categoryColor.copy(alpha = if (isSelected) 0.50f else 0.22f),
                    radius = ringRadius,
                    center = screen
                )

                // Vertical Holographic Laser Line
                val beamHeight = if (isSelected) 36.dp.toPx() else 24.dp.toPx()
                drawLine(
                    color = categoryColor,
                    start = screen,
                    end = Offset(screen.x, screen.y - beamHeight),
                    strokeWidth = if (isSelected) 3.5.dp.toPx() else 2.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Floating Diamond Pod Base
                val podCenter = Offset(screen.x, screen.y - beamHeight)
                drawCircle(
                    color = categoryColor,
                    radius = if (isSelected) 14.dp.toPx() else 10.dp.toPx(),
                    center = podCenter
                )
                drawCircle(
                    color = Color.Black,
                    radius = if (isSelected) 10.dp.toPx() else 7.dp.toPx(),
                    center = podCenter
                )
                drawCircle(
                    color = Color.White,
                    radius = if (isSelected) 5.dp.toPx() else 3.dp.toPx(),
                    center = podCenter
                )
            }

            // Draw Customizable Navigation Waypoint Markers
            waypoints.forEach { wp ->
                val screen = projectToScreen(wp.location)
                val isSelected = (wp.id == selectedWaypoint?.id)
                val markerColor = Color(wp.customColor.colorHex)

                // Ground Pulsing Halo
                drawCircle(
                    color = markerColor.copy(alpha = if (isSelected) 0.55f else 0.28f),
                    radius = if (isSelected) 30.dp.toPx() else 20.dp.toPx(),
                    center = screen
                )

                // Pin Graphic based on Pin Style
                when (wp.pinStyle) {
                    MarkerPinStyle.HOLOGRAM_BEAM -> {
                        val beamH = if (isSelected) 42.dp.toPx() else 30.dp.toPx()
                        drawLine(
                            color = markerColor,
                            start = screen,
                            end = Offset(screen.x, screen.y - beamH),
                            strokeWidth = if (isSelected) 4.dp.toPx() else 2.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        val headCenter = Offset(screen.x, screen.y - beamH)
                        drawCircle(color = markerColor, radius = if (isSelected) 14.dp.toPx() else 10.dp.toPx(), center = headCenter)
                        drawCircle(color = Color.Black, radius = if (isSelected) 10.dp.toPx() else 7.dp.toPx(), center = headCenter)
                        drawCircle(color = Color.White, radius = if (isSelected) 5.dp.toPx() else 3.5.dp.toPx(), center = headCenter)
                    }
                    MarkerPinStyle.GLOWING_POD -> {
                        val podH = if (isSelected) 36.dp.toPx() else 26.dp.toPx()
                        val podCenter = Offset(screen.x, screen.y - podH)
                        drawCircle(color = markerColor.copy(alpha = 0.4f), radius = if (isSelected) 18.dp.toPx() else 12.dp.toPx(), center = podCenter)
                        drawCircle(color = markerColor, radius = if (isSelected) 12.dp.toPx() else 8.dp.toPx(), center = podCenter)
                        drawCircle(color = Color.White, radius = if (isSelected) 6.dp.toPx() else 4.dp.toPx(), center = podCenter)
                    }
                    MarkerPinStyle.CYBER_FLAG -> {
                        val flagH = if (isSelected) 45.dp.toPx() else 32.dp.toPx()
                        drawLine(color = markerColor, start = screen, end = Offset(screen.x, screen.y - flagH), strokeWidth = 3.dp.toPx())
                        val flagPath = Path().apply {
                            moveTo(screen.x, screen.y - flagH)
                            lineTo(screen.x + 18.dp.toPx(), screen.y - flagH + 8.dp.toPx())
                            lineTo(screen.x, screen.y - flagH + 16.dp.toPx())
                            close()
                        }
                        drawPath(path = flagPath, color = markerColor)
                    }
                    MarkerPinStyle.VOICE_PULSE -> {
                        drawCircle(color = markerColor.copy(alpha = 0.35f), radius = if (isSelected) 24.dp.toPx() else 16.dp.toPx(), center = screen)
                        drawCircle(color = markerColor, radius = if (isSelected) 12.dp.toPx() else 8.dp.toPx(), center = screen)
                        drawCircle(color = Color.White, radius = 4.dp.toPx(), center = screen)
                    }
                    MarkerPinStyle.TARGET_CROSSHAIR -> {
                        val r = if (isSelected) 18.dp.toPx() else 12.dp.toPx()
                        drawCircle(color = markerColor, radius = r, style = Stroke(width = 2.5.dp.toPx()), center = screen)
                        drawLine(color = markerColor, start = Offset(screen.x - r - 6.dp.toPx(), screen.y), end = Offset(screen.x + r + 6.dp.toPx(), screen.y), strokeWidth = 2.dp.toPx())
                        drawLine(color = markerColor, start = Offset(screen.x, screen.y - r - 6.dp.toPx()), end = Offset(screen.x, screen.y + r + 6.dp.toPx()), strokeWidth = 2.dp.toPx())
                    }
                    MarkerPinStyle.SHIELD_PIN -> {
                        val shieldH = if (isSelected) 38.dp.toPx() else 26.dp.toPx()
                        val shieldCenter = Offset(screen.x, screen.y - shieldH)
                        drawCircle(color = markerColor, radius = if (isSelected) 14.dp.toPx() else 10.dp.toPx(), center = shieldCenter)
                        drawCircle(color = Color.Black, radius = if (isSelected) 9.dp.toPx() else 6.dp.toPx(), center = shieldCenter)
                    }
                }
            }

            // Draw Voice Search Command Result Markers
            voiceSearchMarkers.forEach { vm ->
                val screen = projectToScreen(vm.location)
                val isSelected = (vm.id == selectedVoiceMarker?.id)
                val vmColor = Color(vm.customColor.colorHex)

                // Pulsing Outer Mic Wave
                drawCircle(
                    color = vmColor.copy(alpha = if (isSelected) 0.55f else 0.32f),
                    radius = if (isSelected) 32.dp.toPx() else 22.dp.toPx(),
                    center = screen
                )
                drawCircle(
                    color = vmColor,
                    radius = if (isSelected) 14.dp.toPx() else 10.dp.toPx(),
                    center = screen
                )
                drawCircle(
                    color = Color.White,
                    radius = if (isSelected) 6.dp.toPx() else 4.dp.toPx(),
                    center = screen
                )

                val beamH = if (isSelected) 40.dp.toPx() else 28.dp.toPx()
                drawLine(
                    color = vmColor,
                    start = screen,
                    end = Offset(screen.x, screen.y - beamH),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Draw Live Driver / Vehicle Position (Active Heading Pulse)
            val driverScreen = projectToScreen(navState.currentPosition)
            // Pulse Ring
            drawCircle(
                color = NeonCyan.copy(alpha = 0.25f),
                radius = 26.dp.toPx(),
                center = driverScreen
            )
            // Vehicle Pin
            drawCircle(
                color = NeonCyan,
                radius = 11.dp.toPx(),
                center = driverScreen
            )
            drawCircle(
                color = Color.White,
                radius = 5.dp.toPx(),
                center = driverScreen
            )
        }

        // 3. Overlay Composable Holographic Waypoint Labels Floating On Map Surface
        waypoints.forEach { wp ->
            val ptWorldX = OpenStreetMapNavigationService.projectLonToWorldPx(wp.location.lon, zoom)
            val ptWorldY = OpenStreetMapNavigationService.projectLatToWorldPx(wp.location.lat, zoom)
            val sx = (ptWorldX - centerWorldX + screenW / 2.0).toFloat()
            val sy = (ptWorldY - centerWorldY + screenH / 2.0).toFloat()

            if (sx >= -100f && sx <= screenW + 100f && sy >= -100f && sy <= screenH + 100f) {
                val isSelected = (wp.id == selectedWaypoint?.id)
                val markerColor = Color(wp.customColor.colorHex)
                val beamOffsetPx = with(density) { (if (isSelected) 42.dp else 30.dp).toPx() }

                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (sx - 65.dp.toPx()).roundToInt(),
                                (sy - beamOffsetPx - 34.dp.toPx()).roundToInt()
                            )
                        }
                        .clickable { onSelectWaypoint(wp) }
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) CyberDarkSurface else Color.Black.copy(alpha = 0.90f),
                        border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) NeonCyan else markerColor),
                        shadowElevation = if (isSelected) 10.dp else 4.dp
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = wp.emojiTag,
                                fontSize = if (isSelected) 14.sp else 11.sp
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = wp.name,
                                        fontSize = if (isSelected) 10.5.sp else 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (wp.isStart) "START" else if (wp.isDestination) "DEST" else "#${wp.orderIndex}",
                                        fontSize = 7.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = markerColor,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier
                                            .background(markerColor.copy(alpha = 0.2f), RoundedCornerShape(3.dp))
                                            .padding(horizontal = 3.dp, vertical = 1.dp)
                                    )
                                }
                                Text(
                                    text = wp.pinStyle.label,
                                    fontSize = 7.5.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = CyberTextMuted,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Overlay Composable Holographic Voice Search Labels Floating On Map Surface
        voiceSearchMarkers.forEach { vm ->
            val ptWorldX = OpenStreetMapNavigationService.projectLonToWorldPx(vm.location.lon, zoom)
            val ptWorldY = OpenStreetMapNavigationService.projectLatToWorldPx(vm.location.lat, zoom)
            val sx = (ptWorldX - centerWorldX + screenW / 2.0).toFloat()
            val sy = (ptWorldY - centerWorldY + screenH / 2.0).toFloat()

            if (sx >= -100f && sx <= screenW + 100f && sy >= -100f && sy <= screenH + 100f) {
                val isSelected = (vm.id == selectedVoiceMarker?.id)
                val vmColor = Color(vm.customColor.colorHex)
                val beamOffsetPx = with(density) { (if (isSelected) 42.dp else 28.dp).toPx() }

                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (sx - 70.dp.toPx()).roundToInt(),
                                (sy - beamOffsetPx - 36.dp.toPx()).roundToInt()
                            )
                        }
                        .clickable { onSelectVoiceMarker(vm) }
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) CyberDarkSurface else Color.Black.copy(alpha = 0.90f),
                        border = BorderStroke(if (isSelected) 2.dp else 1.5.dp, if (isSelected) NeonCyan else vmColor),
                        shadowElevation = if (isSelected) 10.dp else 4.dp
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = vm.emoji,
                                fontSize = if (isSelected) 14.sp else 11.sp
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = vm.title,
                                        fontSize = if (isSelected) 10.5.sp else 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "VOICE",
                                        fontSize = 7.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = vmColor,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier
                                            .background(vmColor.copy(alpha = 0.22f), RoundedCornerShape(3.dp))
                                            .padding(horizontal = 3.dp, vertical = 1.dp)
                                    )
                                }
                                Text(
                                    text = "\"${vm.queryText}\"",
                                    fontSize = 7.5.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = NeonCyan,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Overlay Composable Holographic POI Labels Floating On Map
        pois.forEach { poi ->
            val ptWorldX = OpenStreetMapNavigationService.projectLonToWorldPx(poi.location.lon, zoom)
            val ptWorldY = OpenStreetMapNavigationService.projectLatToWorldPx(poi.location.lat, zoom)
            val sx = (ptWorldX - centerWorldX + screenW / 2.0).toFloat()
            val sy = (ptWorldY - centerWorldY + screenH / 2.0).toFloat()

            if (sx >= -80f && sx <= screenW + 80f && sy >= -80f && sy <= screenH + 80f) {
                val isSelected = (poi.id == selectedPoi?.id)
                val categoryColor = Color(poi.category.badgeColorHex)
                val beamOffsetPx = with(density) { (if (isSelected) 40.dp else 26.dp).toPx() }

                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (sx - 60.dp.toPx()).roundToInt(),
                                (sy - beamOffsetPx - 32.dp.toPx()).roundToInt()
                            )
                        }
                        .clickable { onSelectPoi(poi) }
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) CyberDarkSurface else Color.Black.copy(alpha = 0.88f),
                        border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) NeonCyan else categoryColor),
                        shadowElevation = if (isSelected) 10.dp else 4.dp
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = poi.category.emoji,
                                fontSize = if (isSelected) 14.sp else 11.sp
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Column {
                                Text(
                                    text = poi.name,
                                    fontSize = if (isSelected) 10.5.sp else 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = poi.formattedDistance,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = categoryColor,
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

// ==========================================
// ACTIVE TURN-BY-TURN TOP BANNER
// ==========================================

@Composable
fun TurnByTurnActiveBanner(
    navState: ActiveNavigationState,
    incidents: List<CrowdsourcedIncident> = emptyList(),
    onMuteToggle: () -> Unit,
    isMuted: Boolean,
    onStop: () -> Unit
) {
    // Find closest upcoming incident within 800m
    val upcomingIncident = remember(navState.currentPosition, incidents) {
        incidents.mapNotNull { inc ->
            val dist = OpenStreetMapNavigationService.calculateHaversineDistanceKm(navState.currentPosition, inc.location) * 1000.0
            if (dist in 30.0..800.0) Pair(inc, dist) else null
        }.minByOrNull { it.second }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF0F1A24).copy(alpha = 0.96f),
        border = BorderStroke(1.5.dp, NeonCyan),
        shadowElevation = 12.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Large Turn Maneuver Icon Box
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(NeonCyan, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    val icon = when (navState.nextManeuver?.iconType) {
                        ManeuverIconType.TURN_RIGHT -> Icons.AutoMirrored.Filled.ArrowForward
                        ManeuverIconType.TURN_LEFT -> Icons.AutoMirrored.Filled.ArrowBack
                        ManeuverIconType.SLIGHT_RIGHT -> Icons.Default.TurnSlightRight
                        ManeuverIconType.SLIGHT_LEFT -> Icons.Default.TurnSlightLeft
                        ManeuverIconType.SHARP_RIGHT -> Icons.Default.TurnSharpRight
                        ManeuverIconType.SHARP_LEFT -> Icons.Default.TurnSharpLeft
                        ManeuverIconType.U_TURN -> Icons.Default.Refresh
                        ManeuverIconType.ROUNDABOUT -> Icons.Default.RotateRight
                        ManeuverIconType.DESTINATION -> Icons.Default.Place
                        else -> Icons.Default.Straight
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = "Turn Direction",
                        tint = CyberBlack,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                // Distance & Street Instruction
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (navState.distanceToNextTurnMeters >= 1000) {
                            String.format(java.util.Locale.US, "IN %.1f KM", navState.distanceToNextTurnMeters / 1000.0)
                        } else {
                            "IN ${navState.distanceToNextTurnMeters.toInt()} M"
                        },
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = NeonCyan,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = navState.nextManeuver?.instruction ?: "Proceed on highway",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Sound / Mute Toggle & Exit
                Row {
                    IconButton(
                        onClick = onMuteToggle,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeMute else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Voice Guidance",
                            tint = if (isMuted) CyberTextMuted else NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onStop,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Exit Navigation",
                            tint = NeonCoral,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Proximity Traffic Alert Pill (if traffic light upcoming)
            if (navState.upcomingTrafficLightDistanceMeters != null && navState.upcomingTrafficLightDistanceMeters < 800.0) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF332A00), RoundedCornerShape(8.dp))
                        .border(1.dp, Color(0xFFFFD600), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Traffic,
                        contentDescription = "Traffic Light Signal",
                        tint = Color(0xFFFFD600),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "CAUTION: Traffic Signal Junction in ${navState.upcomingTrafficLightDistanceMeters.toInt()}m",
                        color = Color(0xFFFFD600),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            // Proximity Crowdsourced Live Incident Hazard Alert (Police, Accident, Flooding, Jam, etc.)
            upcomingIncident?.let { (inc, distMeters) ->
                val incColor = Color(inc.type.colorHex)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(incColor.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                        .border(1.dp, incColor, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = inc.type.iconEmoji, fontSize = 14.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "LIVE HAZARD: ${inc.type.title.uppercase()} in ${distMeters.toInt()}m (${inc.direction.label})",
                        color = incColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// ==========================================
// ACTIVE DRIVER COCKPIT (BOTTOM SPEEDOMETER & ETA)
// ==========================================

@Composable
fun ActiveDriverCockpit(
    navState: ActiveNavigationState,
    route: RouteDetails?,
    onToggleSimulation: () -> Unit,
    onStopNavigation: () -> Unit,
    onShowTurnList: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = CyberDarkSurface.copy(alpha = 0.98f),
        border = BorderStroke(1.dp, CyberCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Drag Handle
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(CyberCardBorder)
                    .align(Alignment.CenterHorizontally)
            )

            // Header Row: Destination Name & Route Summary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(imageVector = Icons.Default.Place, contentDescription = null, tint = NeonCoral, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = route?.destinationName ?: "Destination",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "Via ${route?.summaryRoads ?: "Route"}",
                    fontSize = 11.sp,
                    color = CyberTextMuted,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Speedometer & Telemetry Gauge Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Speed Indicator Box
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "${navState.currentSpeedKmh}",
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Black,
                        color = NeonCyan,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        Text(text = "KM/H", fontSize = 10.sp, color = CyberTextMuted, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFF1E293B),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                        ) {
                            Text(
                                text = "LIMIT ${navState.speedLimitKmh}",
                                fontSize = 9.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                // ETA & Remaining Distance / Duration
                val cleanDistStr = if (navState.remainingDistanceKm >= 1.0) {
                    String.format(java.util.Locale.US, "%.1f km", navState.remainingDistanceKm)
                } else {
                    "${(navState.remainingDistanceKm * 1000).toInt()} m"
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "ETA ${route?.estimatedArrival ?: "--:--"}",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        fontFamily = FontFamily.Monospace
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${navState.remainingDurationMinutes.toInt()} min",
                            color = NeonEmerald,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(text = " • ", color = CyberTextMuted)
                        Text(
                            text = cleanDistStr,
                            color = NeonCyan,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            // Next Maneuver Highlight Pill (if available)
            navState.nextManeuver?.let { maneuver ->
                val icon = getManeuverIcon(maneuver.iconType)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF0F261E),
                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = icon, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "NEXT: In ${navState.distanceToNextTurnMeters.toInt()}m ${maneuver.instruction}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Progress along route bar
            LinearProgressIndicator(
                progress = { navState.progressAlongRoutePercent / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = NeonCyan,
                trackColor = CyberCardBorder
            )

            // Action Buttons Row (Auto-Drive Sim, Turn Steps, End)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Auto-Drive Sim Play/Pause Button
                Button(
                    onClick = onToggleSimulation,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (navState.isSimulationRunning) NeonAmber.copy(alpha = 0.2f) else NeonCyan.copy(alpha = 0.2f)
                    ),
                    border = BorderStroke(1.dp, if (navState.isSimulationRunning) NeonAmber else NeonCyan),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Icon(
                        imageVector = if (navState.isSimulationRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Simulate Drive",
                        tint = if (navState.isSimulationRunning) NeonAmber else NeonCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (navState.isSimulationRunning) "PAUSE GPS" else "RESUME GPS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (navState.isSimulationRunning) NeonAmber else NeonCyan,
                        fontFamily = FontFamily.Monospace
                    )
                }

                // Detailed Turns List Button
                OutlinedButton(
                    onClick = onShowTurnList,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CyberCardBorder),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Icon(imageVector = Icons.Default.List, contentDescription = "Turn Steps", tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ALL TURNS", fontSize = 11.sp, color = Color.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }

                // Stop / Cancel Button
                IconButton(
                    onClick = onStopNavigation,
                    modifier = Modifier
                        .size(44.dp)
                        .background(Color(0xFF330A12), RoundedCornerShape(10.dp))
                        .border(1.dp, NeonCoral, RoundedCornerShape(10.dp))
                ) {
                    Icon(imageVector = Icons.Default.Stop, contentDescription = "Stop", tint = NeonCoral, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}

// ==========================================
// ROUTE SUMMARY LAUNCHER CARD (PRE-DRIVE OVERVIEW)
// ==========================================

@Composable
fun RouteSummaryLauncherCard(
    route: RouteDetails?,
    isCalculating: Boolean,
    navMode: NavigationMode,
    alternativeRoutes: List<RouteDetails> = emptyList(),
    selectedRouteIndex: Int = 0,
    selectedVehicleType: VehicleType = VehicleType.PETROL,
    onSelectNavMode: (NavigationMode) -> Unit = {},
    onSelectAlternativeRoute: (Int) -> Unit = {},
    onSelectVehicleType: (VehicleType) -> Unit = {},
    onStartNavigation: () -> Unit,
    onShowTurnList: () -> Unit,
    onCloseCard: () -> Unit = {}
) {
    Surface(
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = CyberDarkSurface.copy(alpha = 0.98f),
        border = BorderStroke(1.dp, CyberCardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 450.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header Row with Drag Handle, Title & Minimize Icon Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(CyberCardBorder)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "ROUTE OPTIONS & VEHICLES",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonCyan,
                        fontFamily = FontFamily.Monospace
                    )
                }

                IconButton(
                    onClick = onCloseCard,
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = "Minimize Window",
                        tint = CyberTextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // 1. TRAVEL MODE SELECTOR (Car, Bike, Cycle, Foot, Transit) - Always accessible!
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(NavigationMode.values()) { mode ->
                    val isSelected = navMode == mode
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) NeonCyan.copy(alpha = 0.25f) else CyberCardSurface,
                        border = BorderStroke(1.dp, if (isSelected) NeonCyan else CyberCardBorder),
                        modifier = Modifier.clickable { onSelectNavMode(mode) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val icon = when (mode) {
                                NavigationMode.DRIVING -> Icons.Default.DirectionsCar
                                NavigationMode.MOTORCYCLE -> Icons.Default.TwoWheeler
                                NavigationMode.BICYCLE -> Icons.Default.PedalBike
                                NavigationMode.WALKING -> Icons.Default.DirectionsWalk
                                NavigationMode.TRAIN -> Icons.Default.DirectionsTransit
                            }
                            Icon(
                                imageVector = icon,
                                contentDescription = mode.label,
                                tint = if (isSelected) NeonCyan else CyberTextMuted,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = when (mode) {
                                    NavigationMode.DRIVING -> "Car"
                                    NavigationMode.MOTORCYCLE -> "Bike"
                                    NavigationMode.BICYCLE -> "Cycle"
                                    NavigationMode.WALKING -> "Foot"
                                    NavigationMode.TRAIN -> "Transit"
                                },
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Black else FontWeight.Normal,
                                color = if (isSelected) NeonCyan else CyberTextSecondary,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }

            if (isCalculating) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = NeonCyan, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Calculating Route Options via OSRM Engine...",
                        color = NeonCyan,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            } else if (route != null) {
                // Middle Scrollable Area for Route Metrics & Comparison
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Hero Trip Header
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CyberCardSurface,
                        border = BorderStroke(1.dp, CyberCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(imageVector = Icons.Default.Place, contentDescription = null, tint = NeonCoral, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = route.destinationName,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(route.trafficLevel.colorHex).copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, Color(route.trafficLevel.colorHex))
                                ) {
                                    Text(
                                        text = route.trafficLevel.label,
                                        color = Color(route.trafficLevel.colorHex),
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }

                                          Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Row(verticalAlignment = Alignment.Bottom) {
                                        Text(
                                            text = route.formattedDuration,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Black,
                                            color = NeonEmerald,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "(${route.formattedDistance})",
                                            fontSize = 14.sp,
                                            color = NeonCyan,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                    Text(
                                        text = "Via ${route.summaryRoads}",
                                        fontSize = 11.sp,
                                        color = CyberTextMuted,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.White.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, CyberCardBorder)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalAlignment = Alignment.End
                                    ) {
                                        Text(
                                            text = "EST. ARRIVAL",
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = CyberTextMuted,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        Text(
                                            text = "ETA ${route.estimatedArrival}",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Black,
                                            color = Color.White,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        Text(
                                            text = route.trafficDelayText,
                                            fontSize = 9.sp,
                                            color = Color(route.trafficLevel.colorHex),
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Multi-Route Options & Fuel/EV Range Estimator
                    if (alternativeRoutes.isNotEmpty()) {
                        MultiRouteComparisonPanel(
                            alternativeRoutes = alternativeRoutes,
                            selectedIndex = selectedRouteIndex,
                            selectedVehicleType = selectedVehicleType,
                            onSelectRoute = onSelectAlternativeRoute,
                            onSelectVehicle = onSelectVehicleType
                        )
                    }

                    // Route Infrastructure Badges
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RouteMetricPill(icon = Icons.Default.Traffic, label = "${route.trafficLights.size} Signals", tint = Color(0xFFFFD600), modifier = Modifier.weight(1f))
                        RouteMetricPill(icon = Icons.Default.Speed, label = "${route.speedCameras.size} Radars", tint = NeonCoral, modifier = Modifier.weight(1f))
                        RouteMetricPill(icon = Icons.Default.CreditCard, label = "Tolls: ₹${route.estimatedTollCostINR}", tint = NeonCyan, modifier = Modifier.weight(1f))
                        RouteMetricPill(icon = Icons.Default.EvStation, label = "${route.amenities.size} Fuel/EV", tint = NeonEmerald, modifier = Modifier.weight(1f))
                    }
                }

                // Sticky Bottom Action Row (START NAVIGATION & TURNS)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onStartNavigation,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .testTag("start_navigation_button")
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Navigation, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "START NAVIGATION",
                            color = CyberBlack,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    OutlinedButton(
                        onClick = onShowTurnList,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CyberCardBorder),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(imageVector = Icons.Default.AltRoute, contentDescription = "Turn Steps", tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("TURNS", color = Color.White, fontSize = 11.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Text(
                    text = "Select origin and destination to calculate route.",
                    color = CyberTextMuted,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                )
            }
        }
    }
}

@Composable
fun RouteMetricPill(
    icon: ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = CyberCardSurface,
        border = BorderStroke(1.dp, CyberCardBorder),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(12.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = label, color = Color.White, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
        }
    }
}

// ==========================================
// SEARCH & AUTOCOMPLETE SUGGESTIONS CARD
// ==========================================

@Composable
fun SearchSuggestionsCard(
    query: String,
    onQueryChange: (String) -> Unit,
    isSearching: Boolean,
    results: List<LocationSearchResult>,
    isStartLocation: Boolean,
    onSelectResult: (LocationSearchResult) -> Unit,
    onClose: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CyberDarkSurface,
        border = BorderStroke(1.dp, NeonCyan),
        shadowElevation = 16.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Search Input Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text(
                            text = if (isStartLocation) "Search start location..." else "Search destination, landmark, city...",
                            color = CyberTextMuted,
                            fontSize = 13.sp
                        )
                    },
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = NeonCyan)
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(imageVector = Icons.Default.Close, contentDescription = "Clear", tint = CyberTextMuted)
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = CyberCardBorder,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = NeonCyan
                    ),
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(onClick = onClose) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Loading state or Results List
            if (isSearching) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = NeonCyan, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Searching OpenStreetMap Nominatim...", color = CyberTextMuted, fontSize = 11.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(results) { res ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSelectResult(res) }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(CyberCardSurface, CircleShape)
                                    .border(1.dp, CyberCardBorder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (res.category.contains("Monument", true) || res.category.contains("Heritage", true)) Icons.Default.AccountBalance else Icons.Default.Place,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = res.name, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                Text(
                                    text = res.addressShort.ifBlank { res.displayName },
                                    fontSize = 11.sp,
                                    color = CyberTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = CyberBlack,
                                border = BorderStroke(1.dp, CyberCardBorder)
                            ) {
                                Text(
                                    text = res.category,
                                    fontSize = 8.5.sp,
                                    color = NeonEmerald,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// MAP LAYER SELECTION MODAL
// ==========================================

@Composable
fun MapLayerSelectionDialog(
    currentLayer: MapLayerType,
    tileCacheStats: MapTileCacheStats,
    isOfflineTileModeActive: Boolean,
    isCellularSignalLost: Boolean,
    hasActiveRoute: Boolean,
    onSelectLayer: (MapLayerType) -> Unit,
    onToggleOfflineMode: () -> Unit,
    onToggleSignalLoss: () -> Unit,
    onPrecacheRoute: () -> Unit,
    onClearCache: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CyberDarkSurface,
        border = BorderStroke(1.dp, CyberCardBorder),
        shadowElevation = 24.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SELECT MAP RENDERING LAYER",
                    color = NeonCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = CyberTextMuted)
                }
            }

            MapLayerType.values().forEach { layer ->
                val isSelected = currentLayer == layer
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) NeonCyan.copy(alpha = 0.15f) else CyberCardSurface,
                    border = BorderStroke(1.dp, if (isSelected) NeonCyan else CyberCardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectLayer(layer) }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = layer.icon, fontSize = 24.sp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = layer.label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (isSelected) NeonCyan else Color.White)
                            Text(text = layer.description, fontSize = 11.sp, color = CyberTextSecondary)
                        }
                        if (isSelected) {
                            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = "Selected", tint = NeonCyan, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            HorizontalDivider(color = CyberCardBorder, modifier = Modifier.padding(vertical = 4.dp))

            // ==========================================
            // LOCAL MAP TILE CACHE & SIGNAL ENGINE SECTION
            // ==========================================
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.SdStorage, contentDescription = "Tile Storage", tint = NeonEmerald, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "LOCAL MAP TILE CACHE Engine",
                        color = NeonEmerald,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = NeonEmerald.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, NeonEmerald)
                ) {
                    Text(
                        text = "${tileCacheStats.totalTilesCount} tiles • ${tileCacheStats.formattedSizeMb}",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonEmerald,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            // Pre-cache progress indicator if running
            if (tileCacheStats.isPreloadingActive) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CyberCardSurface, RoundedCornerShape(8.dp))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = tileCacheStats.preloadStatusText,
                        fontSize = 9.sp,
                        color = NeonCyan,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    LinearProgressIndicator(
                        progress = { tileCacheStats.preloadProgressPercent / 100f },
                        color = NeonCyan,
                        trackColor = CyberCardBorder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                    )
                }
            }

            // Tile Cache Action Buttons Grid
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (hasActiveRoute) {
                    Button(
                        onClick = onPrecacheRoute,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                        shape = RoundedCornerShape(10.dp),
                        enabled = !tileCacheStats.isPreloadingActive,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(imageVector = Icons.Default.CloudDownload, contentDescription = "Precache Route", modifier = Modifier.size(16.dp), tint = CyberBlack)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (tileCacheStats.isPreloadingActive) "PRE-CACHING ROUTE TILES..." else "PRE-CACHE ACTIVE ROUTE TILES",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = CyberBlack,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Toggle Force Offline Mode
                    OutlinedButton(
                        onClick = onToggleOfflineMode,
                        border = BorderStroke(1.dp, if (isOfflineTileModeActive) NeonCyan else CyberCardBorder),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isOfflineTileModeActive) NeonCyan.copy(alpha = 0.2f) else Color.Transparent
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (isOfflineTileModeActive) "OFFLINE TILE MODE: ON" else "OFFLINE MODE: OFF",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isOfflineTileModeActive) NeonCyan else CyberTextSecondary,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    // Toggle Cellular Signal Loss Simulation
                    OutlinedButton(
                        onClick = onToggleSignalLoss,
                        border = BorderStroke(1.dp, if (isCellularSignalLost) NeonCoral else CyberCardBorder),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isCellularSignalLost) NeonCoral.copy(alpha = 0.2f) else Color.Transparent
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (isCellularSignalLost) "SIGNAL LOST: ON 📶" else "SIMULATE SIGNAL LOSS",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isCellularSignalLost) NeonCoral else CyberTextSecondary,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Clear Tile Cache
                TextButton(
                    onClick = onClearCache,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Icon(imageVector = Icons.Default.DeleteSweep, contentDescription = "Clear Cache", tint = NeonCoral, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "CLEAR LOCAL MAP TILE CACHE",
                        fontSize = 9.sp,
                        color = NeonCoral,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// ==========================================
// TURN-BY-TURN ALL STEPS MODAL
// ==========================================

@Composable
fun TurnByTurnStepsModal(
    route: RouteDetails,
    activeStepIndex: Int,
    onDismiss: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = CyberDarkSurface,
        border = BorderStroke(1.dp, CyberCardBorder),
        shadowElevation = 24.dp,
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.75f)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "TURN-BY-TURN ROUTE NAVIGATION",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonCyan,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "${route.formattedDuration} • ${route.formattedDistance} • ${route.maneuvers.size} Turns",
                        fontSize = 11.sp,
                        color = CyberTextSecondary
                    )
                }

                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(route.maneuvers) { step ->
                    val isCurrent = step.stepIndex == activeStepIndex
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isCurrent) NeonCyan.copy(alpha = 0.15f) else CyberCardSurface,
                        border = BorderStroke(1.dp, if (isCurrent) NeonCyan else CyberCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(if (isCurrent) NeonCyan else CyberBlack, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                val icon = when (step.iconType) {
                                    ManeuverIconType.TURN_RIGHT -> Icons.AutoMirrored.Filled.ArrowForward
                                    ManeuverIconType.TURN_LEFT -> Icons.AutoMirrored.Filled.ArrowBack
                                    ManeuverIconType.SLIGHT_RIGHT -> Icons.Default.TurnSlightRight
                                    ManeuverIconType.SLIGHT_LEFT -> Icons.Default.TurnSlightLeft
                                    ManeuverIconType.SHARP_RIGHT -> Icons.Default.TurnSharpRight
                                    ManeuverIconType.SHARP_LEFT -> Icons.Default.TurnSharpLeft
                                    ManeuverIconType.U_TURN -> Icons.Default.Refresh
                                    ManeuverIconType.ROUNDABOUT -> Icons.Default.RotateRight
                                    ManeuverIconType.DESTINATION -> Icons.Default.Place
                                    else -> Icons.Default.Straight
                                }
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (isCurrent) CyberBlack else NeonCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = step.instruction,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isCurrent) Color.White else CyberTextSecondary
                                )
                                Text(
                                    text = step.streetName,
                                    fontSize = 11.sp,
                                    color = CyberTextMuted
                                )
                            }

                            Text(
                                text = step.formattedDistance,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeonEmerald,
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
// CROWDSOURCED HAZARD DETAIL CARD
// ==========================================

@Composable
fun CrowdsourcedIncidentDetailCard(
    incident: CrowdsourcedIncident,
    onUpvote: () -> Unit,
    onDismissIncident: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val incidentColor = Color(incident.type.colorHex)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CyberDarkSurface.copy(alpha = 0.98f),
        border = BorderStroke(1.5.dp, incidentColor),
        shadowElevation = 14.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: Icon, Title, Direction, Close Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(incidentColor.copy(alpha = 0.2f), CircleShape)
                        .border(1.dp, incidentColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = incident.type.iconEmoji, fontSize = 20.sp)
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = incident.type.title.uppercase(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = incidentColor,
                            fontFamily = FontFamily.Monospace
                        )
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = incidentColor.copy(alpha = 0.25f)
                        ) {
                            Text(
                                text = incident.direction.label,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = incident.roadName,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = CyberTextMuted)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Description / Hazard Details
            Text(
                text = incident.description,
                fontSize = 12.sp,
                color = CyberTextSecondary
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Submitter & Verification Info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Reported by ${incident.reportedBy}",
                    fontSize = 10.sp,
                    color = CyberTextMuted,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "${incident.upvotes} Driver Confirmations",
                    fontSize = 10.sp,
                    color = NeonEmerald,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onUpvote,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = incidentColor.copy(alpha = 0.25f)),
                    border = BorderStroke(1.dp, incidentColor),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.ThumbUp,
                        contentDescription = "Confirm",
                        tint = incidentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "STILL THERE (${incident.upvotes})",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onDismissIncident,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CyberCardBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Cleared",
                        tint = CyberTextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "CLEARED / NOT HERE",
                        color = CyberTextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// ==========================================
// CROWDSOURCED INCIDENT REPORTING DIALOG
// ==========================================

@Composable
fun CrowdsourcedIncidentReportDialog(
    onDismiss: () -> Unit,
    onSubmitReport: (IncidentType, IncidentDirection, String) -> Unit
) {
    var selectedType by remember { mutableStateOf(IncidentType.POLICE_RADAR) }
    var selectedDirection by remember { mutableStateOf(IncidentDirection.MY_SIDE) }
    var noteText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberDarkSurface,
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(Color(0xFFFF1744).copy(alpha = 0.2f), CircleShape)
                        .border(1.dp, Color(0xFFFF1744), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AddAlert,
                        contentDescription = "Report Hazard",
                        tint = Color(0xFFFF1744),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "REPORT LIVE ROAD HAZARD",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "Broadcast alert to all nearby drivers",
                        fontSize = 11.sp,
                        color = CyberTextMuted
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "1. SELECT INCIDENT TYPE",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonCyan,
                    fontFamily = FontFamily.Monospace
                )

                // Grid of Hazard Incident Types
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(IncidentType.values()) { type ->
                        val isSelected = selectedType == type
                        val typeColor = Color(type.colorHex)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) typeColor.copy(alpha = 0.2f) else CyberCardSurface,
                            border = BorderStroke(1.dp, if (isSelected) typeColor else CyberCardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedType = type }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = type.iconEmoji, fontSize = 20.sp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = type.title,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) typeColor else Color.White
                                    )
                                    Text(
                                        text = type.subtitle,
                                        fontSize = 10.5.sp,
                                        color = CyberTextMuted
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = typeColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Direction Options
                Text(
                    text = "2. WHICH SIDE OF THE ROAD?",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonCyan,
                    fontFamily = FontFamily.Monospace
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IncidentDirection.values().forEach { dir ->
                        val isDirSelected = selectedDirection == dir
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isDirSelected) NeonCyan.copy(alpha = 0.2f) else CyberCardSurface,
                            border = BorderStroke(1.dp, if (isDirSelected) NeonCyan else CyberCardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedDirection = dir }
                        ) {
                            Text(
                                text = dir.label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDirSelected) NeonCyan else CyberTextSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }

                // Optional Custom Note
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    placeholder = { Text("Add details (e.g. Left lane blocked, heavy water)", fontSize = 11.sp, color = CyberTextMuted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = CyberCardBorder,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmitReport(selectedType, selectedDirection, noteText) },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(selectedType.colorHex)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.Send,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "BROADCAST ALERT NOW",
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = Color.White
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "CANCEL",
                    color = CyberTextMuted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
            }
        }
    )
}

// ==========================================
// MANEUVER ICON HELPER
// ==========================================

fun getManeuverIcon(iconType: ManeuverIconType?): ImageVector {
    return when (iconType) {
        ManeuverIconType.TURN_RIGHT -> Icons.AutoMirrored.Filled.ArrowForward
        ManeuverIconType.TURN_LEFT -> Icons.AutoMirrored.Filled.ArrowBack
        ManeuverIconType.SLIGHT_RIGHT -> Icons.Default.TurnSlightRight
        ManeuverIconType.SLIGHT_LEFT -> Icons.Default.TurnSlightLeft
        ManeuverIconType.SHARP_RIGHT -> Icons.Default.TurnSharpRight
        ManeuverIconType.SHARP_LEFT -> Icons.Default.TurnSharpLeft
        ManeuverIconType.U_TURN -> Icons.Default.Refresh
        ManeuverIconType.ROUNDABOUT -> Icons.Default.RotateRight
        ManeuverIconType.DESTINATION -> Icons.Default.Place
        else -> Icons.Default.Straight
    }
}

// ==========================================
// HOLOGRAPHIC POINT OF INTEREST (POI) CARD
// ==========================================

@Composable
fun PoiDetailsCard(
    poi: PointOfInterest,
    onNavigate: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CyberDarkSurface,
        border = BorderStroke(1.5.dp, Color(poi.category.badgeColorHex)),
        shadowElevation = 16.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = Color(poi.category.badgeColorHex).copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, Color(poi.category.badgeColorHex)),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = poi.category.emoji, fontSize = 18.sp)
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = poi.name,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${poi.category.label} • ${poi.formattedDistance}",
                            fontSize = 11.sp,
                            color = Color(poi.category.badgeColorHex),
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = CyberTextMuted)
                }
            }

            Text(
                text = poi.address,
                fontSize = 11.sp,
                color = CyberTextSecondary,
                fontFamily = FontFamily.Monospace,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Star, contentDescription = "Rating", tint = NeonAmber, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "${poi.rating} ★", fontSize = 11.sp, color = NeonAmber, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (poi.isOpenNow) "OPEN 24/7 • NOW" else "CLOSED",
                        fontSize = 10.sp,
                        color = if (poi.isOpenNow) NeonEmerald else NeonCoral,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Button(
                    onClick = onNavigate,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(imageVector = Icons.Default.Navigation, contentDescription = "Navigate", tint = CyberBlack, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ROUTE HERE 🧭",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = CyberBlack,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

// ==========================================
// NIGHT DRIVE WINDSHIELD HEADS-UP DISPLAY (HUD MODE)
// ==========================================

@Composable
fun NightDriveHudScreen(
    navState: ActiveNavigationState,
    isMirrored: Boolean,
    poiSearchQuery: String,
    selectedPoiCategory: PoiCategory?,
    poiSearchResults: List<PointOfInterest>,
    selectedPoi: PointOfInterest?,
    isPoiSearching: Boolean,
    onPoiQueryChange: (String) -> Unit,
    onSelectPoiCategory: (PoiCategory?) -> Unit,
    onSelectPoi: (PointOfInterest?) -> Unit,
    onSetPoiAsDestination: (PointOfInterest) -> Unit,
    onClearPoiSearch: () -> Unit,
    onToggleMirror: () -> Unit,
    onCloseHud: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(12.dp)
    ) {
        // Mirrored or Normal HUD Content Box
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 70.dp)
                .graphicsLayer {
                    scaleX = if (isMirrored) -1f else 1f
                }
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Speedometer & Limit
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = "${navState.currentSpeedKmh}",
                            fontSize = 64.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF00E5FF),
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "KM/H",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF00E5FF).copy(alpha = 0.7f),
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    // Speed limit badge
                    Surface(
                        shape = CircleShape,
                        color = Color.Black,
                        border = BorderStroke(4.dp, Color(0xFFFF1744)),
                        modifier = Modifier.size(58.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${navState.speedLimitKmh}",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                // ==========================================
                // HUD POI SEARCH BAR & CATEGORY QUICK CHIPS
                // ==========================================
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0F172A), RoundedCornerShape(16.dp))
                        .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Search Bar Input
                    OutlinedTextField(
                        value = poiSearchQuery,
                        onValueChange = onPoiQueryChange,
                        placeholder = {
                            Text(
                                text = "Search POIs: Gas ⛽, Cafe ☕, EV ⚡...",
                                fontSize = 11.sp,
                                color = Color.Gray,
                                fontFamily = FontFamily.Monospace
                            )
                        },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Search, contentDescription = "Search", tint = Color(0xFF00E5FF), modifier = Modifier.size(18.dp))
                        },
                        trailingIcon = {
                            if (poiSearchQuery.isNotBlank() || selectedPoiCategory != null) {
                                IconButton(onClick = onClearPoiSearch) {
                                    Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear", tint = Color(0xFFFF5252), modifier = Modifier.size(16.dp))
                                }
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF00E5FF),
                            unfocusedBorderColor = Color(0xFF1E293B),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color.Black,
                            unfocusedContainerColor = Color.Black
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    )

                    // Category Chips Row
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(PoiCategory.entries) { cat ->
                            val isSel = (selectedPoiCategory == cat)
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (isSel) Color(cat.badgeColorHex) else Color(0xFF1E293B),
                                border = BorderStroke(1.dp, Color(cat.badgeColorHex)),
                                modifier = Modifier.clickable {
                                    onSelectPoiCategory(if (isSel) null else cat)
                                }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(text = cat.emoji, fontSize = 12.sp)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = cat.label,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSel) Color.Black else Color.White,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }
                    }

                    // POI Results List
                    if (poiSearchResults.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "NEARBY HOLOGRAPHIC POIS (${poiSearchResults.size})",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF00E5FF),
                                fontFamily = FontFamily.Monospace
                            )
                            if (isPoiSearching) {
                                CircularProgressIndicator(
                                    color = Color(0xFF00E5FF),
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(poiSearchResults) { poi ->
                                val isSelected = (poi.id == selectedPoi?.id)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) Color(0xFF00E5FF).copy(alpha = 0.25f) else Color(0xFF020617),
                                    border = BorderStroke(1.dp, Color(poi.category.badgeColorHex)),
                                    modifier = Modifier
                                        .width(180.dp)
                                        .clickable { onSelectPoi(poi) }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(text = poi.category.emoji, fontSize = 12.sp)
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = poi.name,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    fontFamily = FontFamily.Monospace,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = poi.formattedDistance,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(poi.category.badgeColorHex),
                                                fontFamily = FontFamily.Monospace
                                            )

                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = Color(0xFF00E5FF),
                                                modifier = Modifier.clickable { onSetPoiAsDestination(poi) }
                                            ) {
                                                Text(
                                                    text = "ROUTE 🧭",
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = Color.Black,
                                                    fontFamily = FontFamily.Monospace,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Center Turn Arrow & Distance to Turn
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    val maneuver = navState.nextManeuver
                    val icon = maneuver?.let { getManeuverIcon(it.iconType) } ?: Icons.Default.Navigation
                    val turnDistStr = if (navState.distanceToNextTurnMeters >= 1000) {
                        String.format(java.util.Locale.US, "%.1f km", navState.distanceToNextTurnMeters / 1000.0)
                    } else {
                        "${navState.distanceToNextTurnMeters.toInt()} m"
                    }

                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color(0xFF00E676),
                        modifier = Modifier.size(90.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = turnDistStr,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF00E676),
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = (maneuver?.instruction ?: "Proceed on Route").uppercase(),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Bottom ETA & Remaining Distance
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF121212), RoundedCornerShape(14.dp))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = String.format(java.util.Locale.US, "%.1f km", navState.remainingDistanceKm),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFD600),
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "REMAINING",
                            fontSize = 9.sp,
                            color = Color.Gray,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Box(
                        modifier = Modifier
                            .height(24.dp)
                            .width(1.dp)
                            .background(Color.DarkGray)
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${navState.remainingDurationMinutes.toInt()} MIN",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF00E5FF),
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "ESTIMATED TIME",
                            fontSize = 9.sp,
                            color = Color.Gray,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // Floating Control Bar (Not Mirrored so driver can toggle/read controls cleanly)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onToggleMirror,
                colors = ButtonDefaults.buttonColors(containerColor = if (isMirrored) Color(0xFF00E5FF) else Color(0xFF222222)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Flip,
                    contentDescription = null,
                    tint = if (isMirrored) Color.Black else Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isMirrored) "MIRRORED (WINDSHIELD)" else "NORMAL HUD",
                    color = if (isMirrored) Color.Black else Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }

            IconButton(
                onClick = onCloseHud,
                modifier = Modifier
                    .size(48.dp)
                    .background(Color(0xFFFF1744), RoundedCornerShape(12.dp))
            ) {
                Icon(imageVector = Icons.Default.Close, contentDescription = "Exit HUD", tint = Color.White)
            }
        }
    }
}

// ==========================================
// MULTI-ROUTE COMPARISON & FUEL / EV CALCULATOR
// ==========================================

@Composable
fun MultiRouteComparisonPanel(
    alternativeRoutes: List<RouteDetails>,
    selectedIndex: Int,
    selectedVehicleType: VehicleType,
    onSelectRoute: (Int) -> Unit,
    onSelectVehicle: (VehicleType) -> Unit
) {
    if (alternativeRoutes.isEmpty()) return

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Section Title
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ALTERNATIVE ROUTES & TOLLS",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = CyberTextMuted,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.sp
            )
            Text(
                text = "${alternativeRoutes.size} Options",
                fontSize = 10.sp,
                color = NeonCyan,
                fontFamily = FontFamily.Monospace
            )
        }

        // Multi-Route Options Cards (Horizontal Row)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            itemsIndexed(alternativeRoutes) { idx, route ->
                val isSelected = idx == selectedIndex
                val badgeColor = if (route.isRecommendedByMl) Color(0xFFB388FF) else Color(route.routeType.badgeColorHex)

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) {
                        if (route.isRecommendedByMl) Color(0xFF7C4DFF).copy(alpha = 0.25f) else badgeColor.copy(alpha = 0.15f)
                    } else CyberDarkSurface,
                    border = BorderStroke(
                        width = if (isSelected || route.isRecommendedByMl) 2.dp else 1.dp,
                        color = if (route.isRecommendedByMl) Color(0xFFB388FF) else if (isSelected) badgeColor else CyberCardBorder
                    ),
                    modifier = Modifier
                        .width(if (route.isRecommendedByMl) 200.dp else 180.dp)
                        .clickable { onSelectRoute(idx) }
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (route.isRecommendedByMl) {
                                    Icon(
                                        imageVector = Icons.Default.Psychology,
                                        contentDescription = null,
                                        tint = Color(0xFFB388FF),
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                }
                                Text(
                                    text = if (route.isRecommendedByMl) "ML RECOMMENDED" else route.tagLabel.uppercase(),
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (route.isRecommendedByMl) Color(0xFFB388FF) else badgeColor,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            if (isSelected) {
                                Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = badgeColor, modifier = Modifier.size(14.dp))
                            }
                        }

                        if (route.isRecommendedByMl) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color(0xFF7C4DFF).copy(alpha = 0.20f),
                                border = BorderStroke(0.5.dp, Color(0xFFB388FF).copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = "${(route.mlConfidenceScore * 100).toInt()}% ML CONFIDENCE",
                                    fontSize = 7.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFB388FF),
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = route.formattedDuration,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "ETA ${route.estimatedArrival}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeonEmerald,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Text(
                            text = "${route.formattedDistance} • ${route.trafficLevel.label}",
                            fontSize = 9.5.sp,
                            color = Color(route.trafficLevel.colorHex),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val tollText = if (route.estimatedTollCostINR > 0) "Toll: ₹${route.estimatedTollCostINR}" else "NO TOLLS"
                            Text(
                                text = tollText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (route.estimatedTollCostINR > 0) NeonCoral else NeonEmerald,
                                fontFamily = FontFamily.Monospace
                            )

                            Text(
                                text = "+${route.elevationGainMeters}m",
                                fontSize = 9.5.sp,
                                color = CyberTextMuted,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }

        // Selected ML Recommendation Reason Banner (if active route is ML recommended)
        val activeSelectedRoute = alternativeRoutes.getOrNull(selectedIndex) ?: alternativeRoutes.first()
        if (activeSelectedRoute.isRecommendedByMl && activeSelectedRoute.mlRecommendationReason.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF7C4DFF).copy(alpha = 0.18f),
                border = BorderStroke(1.dp, Color(0xFFB388FF).copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "ML Insights",
                        tint = Color(0xFFB388FF),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = activeSelectedRoute.mlRecommendationReason,
                        fontSize = 10.sp,
                        color = Color.White,
                        fontFamily = FontFamily.Monospace,
                        lineHeight = 14.sp
                    )
                }
            }
        }

        // Vehicle & Energy Calculator Card
        val selectedRoute = alternativeRoutes.getOrNull(selectedIndex) ?: alternativeRoutes.first()
        val energyEst = selectedRoute.calculateEnergyEstimate(selectedVehicleType)

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = CyberCardSurface,
            border = BorderStroke(1.dp, CyberCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "FUEL & EV ESTIMATOR",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonCyan,
                        fontFamily = FontFamily.Monospace
                    )

                    // Vehicle Type Selector Pills
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        VehicleType.values().forEach { vType ->
                            val isVSelected = selectedVehicleType == vType
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isVSelected) NeonCyan.copy(alpha = 0.2f) else CyberDarkSurface,
                                border = BorderStroke(1.dp, if (isVSelected) NeonCyan else CyberCardBorder),
                                modifier = Modifier.clickable { onSelectVehicle(vType) }
                            ) {
                                Text(
                                    text = "${vType.emoji} ${vType.name}",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isVSelected) NeonCyan else CyberTextMuted,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${energyEst.vehicleEmoji} ${energyEst.primaryConsumptionText}",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = energyEst.details,
                            fontSize = 9.5.sp,
                            color = CyberTextMuted
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Est. Cost: ₹${energyEst.estimatedCostINR}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonEmerald,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "+ ₹${selectedRoute.estimatedTollCostINR} Tolls",
                            fontSize = 9.5.sp,
                            color = if (selectedRoute.estimatedTollCostINR > 0) NeonCoral else CyberTextMuted,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}

// ==========================================
// LIVE TRIP SHARING & SAFETY GUARDIANS DIALOG
// ==========================================

@Composable
fun LiveTripSharingDialog(
    tripState: TripSharingState,
    route: RouteDetails?,
    navState: ActiveNavigationState,
    onToggleActive: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val destName = route?.destinationName ?: "Destination"
    val etaStr = route?.formattedDuration ?: "${navState.remainingDurationMinutes.toInt()} min"
    val trackingUrl = "https://ais-dev-qgtm5e2vwdffrvhebxlxtf-422980283250.asia-southeast1.run.app/track?tripId=${tripState.shareId}&lat=${navState.currentPosition.lat}&lon=${navState.currentPosition.lon}"
    val shareText = "🚗 Live Navigation Alert:\nI am navigating to $destName.\nETA: $etaStr (${String.format(java.util.Locale.US, "%.1f", navState.remainingDistanceKm)} km left).\nTrack my real-time position here: $trackingUrl"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberDarkSurface,
        titleContentColor = Color.White,
        shape = RoundedCornerShape(18.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Default.ShareLocation, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text("Live Trip Sharing & Guardians", fontSize = 15.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Broadcast real-time location updates, active route, and estimated arrival time to trusted contacts.",
                    fontSize = 11.sp,
                    color = CyberTextSecondary
                )

                // Share Link Box
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CyberCardSurface,
                    border = BorderStroke(1.dp, CyberCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("LIVE TRACKING LINK", fontSize = 9.sp, color = CyberTextMuted, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = trackingUrl,
                            fontSize = 10.5.sp,
                            color = NeonCyan,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Trusted Contacts List
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("TRUSTED SAFETY GUARDIANS", fontSize = 9.sp, color = CyberTextMuted, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    tripState.sharedContacts.forEach { contact ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CyberCardSurface, RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = contact, fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
                            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // Action Buttons: Copy & Share SMS
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            val clip = android.content.ClipData.newPlainText("Live Trip Tracking Link", trackingUrl)
                            clipboard.setPrimaryClip(clip)
                            android.widget.Toast.makeText(context, "Tracking Link Copied!", android.widget.Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, NeonCyan),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("COPY LINK", fontSize = 10.5.sp, color = NeonCyan, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            val sendIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(android.content.Intent.EXTRA_TEXT, shareText)
                            }
                            val shareIntent = android.content.Intent.createChooser(sendIntent, "Share Live Trip Link")
                            context.startActivity(shareIntent)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(imageVector = Icons.Default.Send, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("SHARE SMS", fontSize = 10.5.sp, color = CyberBlack, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CyberCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("DONE", color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
            }
        }
    )
}

@Composable
fun MapToolOptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    title: String,
    isCheck: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isCheck) iconTint.copy(alpha = 0.15f) else CyberCardSurface,
        border = BorderStroke(1.dp, if (isCheck) iconTint else CyberCardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(imageVector = icon, contentDescription = title, tint = if (isCheck) iconTint else CyberTextMuted, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    fontSize = 11.sp,
                    fontWeight = if (isCheck) FontWeight.Bold else FontWeight.Normal,
                    color = if (isCheck) Color.White else CyberTextSecondary,
                    fontFamily = FontFamily.Monospace
                )
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isCheck) iconTint else CyberDarkSurface,
                border = BorderStroke(1.dp, if (isCheck) iconTint else CyberCardBorder),
                modifier = Modifier.size(24.dp, 14.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = if (isCheck) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Box(
                        modifier = Modifier
                            .padding(2.dp)
                            .size(10.dp)
                            .background(if (isCheck) Color.White else CyberTextMuted, CircleShape)
                    )
                }
            }
        }
    }
}

// ==========================================
// REAL-TIME CYBER BRAIN HOLOGRAPHIC TELEMETRY OVERLAY
// (SPEED, HEADING, ALTITUDE & COMPASS GYRO)
// ==========================================

@Composable
fun CyberHolographicTelemetryOverlay(
    navState: ActiveNavigationState,
    isVisible: Boolean,
    modifier: Modifier = Modifier
) {
    if (!isVisible) return

    var isExpanded by remember { mutableStateOf(true) }

    // Animated Heading Angle for smooth rotation
    val animatedHeading by animateFloatAsState(
        targetValue = navState.currentHeadingDeg,
        animationSpec = tween(durationMillis = 350, easing = LinearOutSlowInEasing),
        label = "HeadingAngle"
    )

    // Animated Speed value
    val animatedSpeed by animateIntAsState(
        targetValue = navState.currentSpeedKmh,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "SpeedGauge"
    )

    // Holographic Cyber Pulse Glow
    val infiniteTransition = rememberInfiniteTransition(label = "HoloGlow")
    val holoAlpha by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "HoloAlpha"
    )

    val cardinalDir = getCardinalDirection(navState.currentHeadingDeg)
    val isOverSpeed = navState.currentSpeedKmh > navState.speedLimitKmh && navState.speedLimitKmh > 0
    val accentColor = if (isOverSpeed) NeonCoral else NeonCyan

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CyberBlack.copy(alpha = 0.88f),
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = holoAlpha)),
        shadowElevation = 14.dp,
        modifier = modifier
            .widthIn(max = if (isExpanded) 280.dp else 210.dp)
            .holographicScanFloat()
            .clickable { isExpanded = !isExpanded }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    // Holographic cyber reticle corner ticks
                    val strokeW = 2.dp.toPx()
                    val cornerLen = 9.dp.toPx()
                    val c = accentColor.copy(alpha = 0.7f)

                    // Top-Left corner
                    drawLine(c, Offset(0f, 0f), Offset(cornerLen, 0f), strokeW)
                    drawLine(c, Offset(0f, 0f), Offset(0f, cornerLen), strokeW)

                    // Top-Right corner
                    drawLine(c, Offset(size.width, 0f), Offset(size.width - cornerLen, 0f), strokeW)
                    drawLine(c, Offset(size.width, 0f), Offset(size.width, cornerLen), strokeW)

                    // Bottom-Left corner
                    drawLine(c, Offset(0f, size.height), Offset(cornerLen, size.height), strokeW)
                    drawLine(c, Offset(0f, size.height), Offset(0f, size.height - cornerLen), strokeW)

                    // Bottom-Right corner
                    drawLine(c, Offset(size.width, size.height), Offset(size.width - cornerLen, size.height), strokeW)
                    drawLine(c, Offset(size.width, size.height), Offset(size.width, size.height - cornerLen), strokeW)
                }
                .padding(9.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                // Header Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(accentColor, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "CYBER BRAIN HUD // TELEMETRY",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                            color = accentColor,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 0.5.sp
                        )
                    }

                    Icon(
                        imageVector = if (isExpanded) Icons.Default.UnfoldLess else Icons.Default.UnfoldMore,
                        contentDescription = "Toggle HUD Size",
                        tint = CyberTextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                }

                if (isExpanded) {
                    // MAIN HUD READOUT MATRIX (SPEED | COMPASS | ALTITUDE)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 1. SPEED DIGITAL HUD METRIC
                        Column(modifier = Modifier.weight(1.1f)) {
                            Text(
                                text = "VELOCITY",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = CyberTextMuted,
                                fontFamily = FontFamily.Monospace
                            )
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "$animatedSpeed",
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (isOverSpeed) NeonCoral else Color.White,
                                    fontFamily = FontFamily.Monospace
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "KM/H",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                            }
                            // Speed Progress Gauge Bar
                            val speedRatio = (navState.currentSpeedKmh.toFloat() / max(100f, navState.speedLimitKmh.toFloat())).coerceIn(0f, 1f)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.5.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(CyberCardBorder)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(speedRatio)
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(NeonCyan, if (isOverSpeed) NeonCoral else NeonEmerald)
                                            )
                                        )
                                )
                            }
                            Text(
                                text = "LIMIT ${navState.speedLimitKmh} KM/H",
                                fontSize = 7.5.sp,
                                color = CyberTextMuted,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // 2. ROTATING HOLOGRAPHIC COMPASS DIAL
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "BEARING",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = CyberTextMuted,
                                fontFamily = FontFamily.Monospace
                            )
                            Box(
                                modifier = Modifier.size(50.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val center = Offset(size.width / 2f, size.height / 2f)
                                    val radius = size.width / 2f - 3.dp.toPx()

                                    // Outer compass circle ring
                                    drawCircle(
                                        color = accentColor.copy(alpha = 0.35f),
                                        radius = radius,
                                        style = Stroke(width = 1.5.dp.toPx())
                                    )

                                    // Rotate compass dial ticks based on animatedHeading
                                    withTransform({
                                        rotate(-animatedHeading, pivot = center)
                                    }) {
                                        for (deg in 0 until 360 step 45) {
                                            val rad = Math.toRadians(deg.toDouble())
                                            val startR = radius - (if (deg % 90 == 0) 6.dp.toPx() else 3.dp.toPx())
                                            val start = Offset(
                                                (center.x + startR * sin(rad)).toFloat(),
                                                (center.y - startR * cos(rad)).toFloat()
                                            )
                                            val end = Offset(
                                                (center.x + radius * sin(rad)).toFloat(),
                                                (center.y - radius * cos(rad)).toFloat()
                                            )
                                            drawLine(
                                                color = if (deg == 0) NeonCoral else accentColor.copy(alpha = 0.65f),
                                                start = start,
                                                end = end,
                                                strokeWidth = if (deg == 0) 2.5.dp.toPx() else 1.2.dp.toPx()
                                            )
                                        }
                                    }

                                    // Center North indicator needle
                                    drawCircle(color = accentColor, radius = 2.5.dp.toPx())
                                }

                                Text(
                                    text = cardinalDir,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Text(
                                text = "${animatedHeading.toInt()}° $cardinalDir",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // 3. ALTITUDE DIGITAL ALTIMETER METRIC
                        Column(
                            horizontalAlignment = Alignment.End,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "ALTITUDE",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = CyberTextMuted,
                                fontFamily = FontFamily.Monospace
                            )
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = String.format(java.util.Locale.US, "%.0f", navState.altitudeMeters),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Black,
                                    color = NeonEmerald,
                                    fontFamily = FontFamily.Monospace
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = "M",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonEmerald,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(bottom = 3.dp)
                                )
                            }
                            Text(
                                text = "MSL ELEV",
                                fontSize = 7.5.sp,
                                color = CyberTextMuted,
                                fontFamily = FontFamily.Monospace
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(top = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Terrain,
                                    contentDescription = null,
                                    tint = NeonEmerald,
                                    modifier = Modifier.size(10.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = "SENSOR FIX",
                                    fontSize = 7.5.sp,
                                    color = NeonEmerald,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }

                    // HOLOGRAPHIC FOOTER (COORDINATES & LOCK STATUS)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CyberCardSurface.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "POS: ${String.format(java.util.Locale.US, "%.4f", navState.currentPosition.lat)}°, ${String.format(java.util.Locale.US, "%.4f", navState.currentPosition.lon)}°",
                            fontSize = 7.5.sp,
                            color = CyberTextSecondary,
                            fontFamily = FontFamily.Monospace
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(4.dp).background(NeonEmerald, CircleShape))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = navState.gpsProviderStatus.uppercase(),
                                fontSize = 7.5.sp,
                                color = NeonEmerald,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    // MINIMIZED COMPACT HOLOGRAPHIC HUD CHIP
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "⚡ $animatedSpeed KM/H",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Black,
                                color = if (isOverSpeed) NeonCoral else Color.White,
                                fontFamily = FontFamily.Monospace
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "• ${animatedHeading.toInt()}° $cardinalDir",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                fontFamily = FontFamily.Monospace
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "• ${String.format(java.util.Locale.US, "%.0f", navState.altitudeMeters)}m",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeonEmerald,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }
    }
}

fun getCardinalDirection(headingDeg: Float): String {
    val normalized = (headingDeg % 360 + 360) % 360
    return when {
        normalized >= 337.5 || normalized < 22.5 -> "N"
        normalized >= 22.5 && normalized < 67.5 -> "NE"
        normalized >= 67.5 && normalized < 112.5 -> "E"
        normalized >= 112.5 && normalized < 157.5 -> "SE"
        normalized >= 157.5 && normalized < 202.5 -> "S"
        normalized >= 202.5 && normalized < 247.5 -> "SW"
        normalized >= 247.5 && normalized < 292.5 -> "W"
        normalized >= 292.5 && normalized < 337.5 -> "NW"
        else -> "N"
    }
}

// ==========================================
// PRE-NAVIGATION ROUTE PREVIEW HUD TOP BANNER
// (ETA, DISTANCE, TRAFFIC CONGESTION & DELAY READOUT)
// ==========================================
@Composable
fun RoutePreviewHudTopBanner(
    route: RouteDetails,
    navMode: NavigationMode,
    isDirectionWindowOpen: Boolean,
    onStartNavigation: () -> Unit,
    onExpandRouteOptions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val trafficColor = Color(route.trafficLevel.colorHex)
    val modeEmoji = when (navMode) {
        NavigationMode.DRIVING -> "🚘"
        NavigationMode.MOTORCYCLE -> "🏍️"
        NavigationMode.BICYCLE -> "🚲"
        NavigationMode.WALKING -> "🚶"
        NavigationMode.TRAIN -> "🚆"
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CyberDarkSurface.copy(alpha = 0.96f),
        border = BorderStroke(1.5.dp, trafficColor),
        shadowElevation = 16.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header Row: HUD badge + Travel mode + Traffic pill + Start button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(trafficColor, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ROUTE PREVIEW HUD $modeEmoji",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = NeonCyan,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.5.sp
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (route.isRecommendedByMl) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF7C4DFF).copy(alpha = 0.25f),
                            border = BorderStroke(1.dp, Color(0xFFB388FF))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Psychology,
                                    contentDescription = null,
                                    tint = Color(0xFFB388FF),
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "ML RECOMMENDED • ${(route.mlConfidenceScore * 100).toInt()}%",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFFB388FF),
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }

                    // Traffic Congestion Level Badge
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = trafficColor.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, trafficColor)
                    ) {
                        Text(
                            text = route.trafficLevel.label.uppercase(),
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                            color = trafficColor,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = onStartNavigation,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text(
                            text = "START ➔",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = CyberBlack,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            HorizontalDivider(color = CyberCardBorder.copy(alpha = 0.6f))

            // Main Telemetry Readout Grid: ETA | DISTANCE & TIME | TRAFFIC DELAY
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. ETA (ESTIMATED TIME OF ARRIVAL)
                Column(modifier = Modifier.weight(1.1f)) {
                    Text(
                        text = "EST. ARRIVAL (ETA)",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyberTextMuted,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = route.estimatedArrival,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "${route.formattedDuration} total time",
                        fontSize = 8.5.sp,
                        color = NeonEmerald,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(38.dp)
                        .background(CyberCardBorder)
                )

                // 2. TOTAL DISTANCE & ROUTE
                Column(
                    modifier = Modifier
                        .weight(1.1f)
                        .padding(horizontal = 6.dp)
                ) {
                    Text(
                        text = "DISTANCE",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyberTextMuted,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = route.formattedDistance,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Black,
                        color = NeonCyan,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "Via ${route.summaryRoads}",
                        fontSize = 8.5.sp,
                        color = CyberTextSecondary,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(38.dp)
                        .background(CyberCardBorder)
                )

                // 3. TRAFFIC CONGESTION & ESTIMATED DELAY
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.weight(1.2f)
                ) {
                    Text(
                        text = "TRAFFIC DELAY",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyberTextMuted,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = if (route.trafficDelayMinutes > 0) "+${route.trafficDelayMinutes} MIN" else "0 MIN",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Black,
                        color = trafficColor,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = route.trafficDelayText,
                        fontSize = 8.5.sp,
                        color = trafficColor,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Visual Traffic Congestion Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(CyberCardSurface)
            ) {
                val clearWeight = when (route.trafficLevel) {
                    TrafficCongestionLevel.CLEAR_FLOW -> 1.0f
                    TrafficCongestionLevel.MODERATE_TRAFFIC -> 0.7f
                    TrafficCongestionLevel.HEAVY_CONGESTION -> 0.4f
                    TrafficCongestionLevel.SEVERE_DELAY -> 0.2f
                }
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(clearWeight)
                        .background(NeonEmerald)
                )
                if (clearWeight < 1.0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(1.0f - clearWeight)
                            .background(trafficColor)
                    )
                }
            }

            // Footer bar with destination & details link
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "To: ${route.destinationName}",
                    fontSize = 9.sp,
                    color = CyberTextSecondary,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = "ROUTE OPTIONS ⚙",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonCyan,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .clickable { onExpandRouteOptions() }
                        .padding(start = 6.dp)
                )
            }
        }
    }
}

// ==========================================
// ML COMMUTE & LEARNED PATHS INSIGHTS DIALOG
// ==========================================
@Composable
fun MlCommuteInsightsDialog(
    metrics: MlModelMetrics,
    traveledPaths: List<TraveledPathRecord>,
    onSeedSampleData: () -> Unit,
    onClearHistory: () -> Unit,
    onDismiss: () -> Unit
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CyberDarkSurface.copy(alpha = 0.98f),
            border = BorderStroke(1.5.dp, Color(0xFFB388FF)),
            shadowElevation = 24.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 600.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(Color(0xFF7C4DFF).copy(alpha = 0.25f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Psychology,
                                contentDescription = null,
                                tint = Color(0xFFB388FF),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "ML ROUTE ENGINE",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "Learns frequent corridors & habits",
                                fontSize = 9.5.sp,
                                color = Color(0xFFB388FF),
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = CyberTextMuted)
                    }
                }

                HorizontalDivider(color = CyberCardBorder)

                // ML Summary Metric Cards Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CyberCardSurface,
                        border = BorderStroke(1.dp, CyberCardBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(text = "ACCURACY", fontSize = 8.5.sp, color = CyberTextMuted, fontFamily = FontFamily.Monospace)
                            Text(
                                text = "${metrics.modelAccuracyPercent}%",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                color = NeonEmerald,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(text = "Confidence Level", fontSize = 8.sp, color = CyberTextSecondary)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CyberCardSurface,
                        border = BorderStroke(1.dp, CyberCardBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(text = "LEARNED", fontSize = 8.5.sp, color = CyberTextMuted, fontFamily = FontFamily.Monospace)
                            Text(
                                text = "${metrics.totalLearnedPaths}",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFFB388FF),
                                fontFamily = FontFamily.Monospace
                            )
                            Text(text = "Corridor Patterns", fontSize = 8.sp, color = CyberTextSecondary)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CyberCardSurface,
                        border = BorderStroke(1.dp, CyberCardBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(text = "SAVED", fontSize = 8.5.sp, color = CyberTextMuted, fontFamily = FontFamily.Monospace)
                            Text(
                                text = "${String.format(java.util.Locale.US, "%.1f", metrics.fuelSavedLiters)}L",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                color = NeonCyan,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(text = "Est. Fuel Savings", fontSize = 8.sp, color = CyberTextSecondary)
                        }
                    }
                }

                // Frequent Corridor Pill
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF7C4DFF).copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, Color(0xFF7C4DFF).copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Timeline,
                            contentDescription = null,
                            tint = Color(0xFFB388FF),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "TOP COMMUTE CORRIDOR • ${metrics.currentContextLabel.uppercase()}",
                                fontSize = 8.5.sp,
                                color = CyberTextMuted,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = metrics.topFrequentRouteName,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                // Learned Corridors List Title
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "LEARNED COMMUTE HISTORY (${traveledPaths.size})",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyberTextMuted,
                        fontFamily = FontFamily.Monospace
                    )
                }

                if (traveledPaths.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CyberCardSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No navigation trips recorded yet.",
                                fontSize = 11.sp,
                                color = CyberTextSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = onSeedSampleData,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C4DFF)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "Load Demonstration Commute Data",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        traveledPaths.take(5).forEach { path ->
                            val dayStr = when (path.dayOfWeek) {
                                1 -> "Sun"
                                2 -> "Mon"
                                3 -> "Tue"
                                4 -> "Wed"
                                5 -> "Thu"
                                6 -> "Fri"
                                7 -> "Sat"
                                else -> "All"
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CyberCardSurface,
                                border = BorderStroke(1.dp, CyberCardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = path.routeSummary.take(28),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = Color(0xFF7C4DFF).copy(alpha = 0.25f)
                                        ) {
                                            Text(
                                                text = "${path.travelCount}× Driven",
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFB388FF),
                                                fontFamily = FontFamily.Monospace,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${path.startName} ➔ ${path.destinationName}",
                                            fontSize = 9.sp,
                                            color = CyberTextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "$dayStr @ ${path.hourOfDay}:00",
                                            fontSize = 9.sp,
                                            color = NeonCyan,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = CyberCardBorder)

                // Actions Footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onClearHistory) {
                        Text(text = "Reset ML Data", fontSize = 10.sp, color = NeonCoral, fontFamily = FontFamily.Monospace)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onSeedSampleData,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, Color(0xFF7C4DFF))
                        ) {
                            Text(text = "Seed Data", fontSize = 10.sp, color = Color(0xFFB388FF), fontFamily = FontFamily.Monospace)
                        }

                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(text = "Done", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = CyberBlack, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MapApiKeysManagerDialog(
    currentGoogleApiKey: String,
    currentMapboxApiKey: String,
    onSaveGoogleKey: (String) -> Unit,
    onSaveMapboxKey: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var inputGoogleKey by remember { mutableStateOf(currentGoogleApiKey) }
    var inputMapboxKey by remember { mutableStateOf(currentMapboxApiKey) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberDarkSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.VpnKey,
                    contentDescription = null,
                    tint = NeonCyan,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "MAP API KEYS MANAGER",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonCyan,
                    fontFamily = FontFamily.Monospace
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // Mapbox Key Section
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "MAPBOX ACCESS TOKEN (RECOMMENDED FREE)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonEmerald,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "100% FREE TIER",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonEmerald,
                            modifier = Modifier
                                .background(NeonEmerald.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = "Paste your Mapbox token (pk.eyJ1...) for free HD Satellite, Navigation Night, Streets v12 tiles and Mapbox Live Directions API (50,000 free tiles/month).",
                        fontSize = 10.5.sp,
                        color = Color.White
                    )

                    OutlinedTextField(
                        value = inputMapboxKey,
                        onValueChange = { inputMapboxKey = it },
                        label = { Text("Mapbox Public Token (pk.eyJ1...)", fontSize = 10.sp, color = CyberTextMuted) },
                        placeholder = { Text("pk.eyJ1...", fontSize = 10.sp, color = CyberTextMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonEmerald,
                            unfocusedBorderColor = CyberCardBorder,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Divider(color = CyberCardBorder)

                // Google Maps Key Section
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "GOOGLE MAPS API KEY (OPTIONAL)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonCyan,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "Google Maps API key (AIzaSy...) for Google Places search and Google Directions API.",
                        fontSize = 10.5.sp,
                        color = Color.White
                    )

                    OutlinedTextField(
                        value = inputGoogleKey,
                        onValueChange = { inputGoogleKey = it },
                        label = { Text("Google Maps API Key (AIzaSy...)", fontSize = 10.sp, color = CyberTextMuted) },
                        placeholder = { Text("AIzaSy...", fontSize = 10.sp, color = CyberTextMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = CyberCardBorder,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSaveMapboxKey(inputMapboxKey)
                    onSaveGoogleKey(inputGoogleKey)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald)
            ) {
                Text("SAVE & ACTIVATE KEYS", color = CyberBlack, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = CyberTextMuted, fontSize = 11.sp)
            }
        }
    )
}

// ==========================================
// CUSTOMIZABLE MAP MARKERS MANAGER DIALOG
// ==========================================

@Composable
fun CustomizableMarkersManagerDialog(
    waypoints: List<NavigationWaypoint>,
    voiceMarkers: List<VoiceSearchResultMarker>,
    onAddWaypoint: (String, GeoPoint, MarkerColorOption, MarkerPinStyle) -> Unit,
    onCustomizeWaypoint: (String, MarkerColorOption, MarkerPinStyle, String) -> Unit,
    onRemoveWaypoint: (String) -> Unit,
    onCustomizeVoiceMarker: (String, MarkerColorOption, MarkerPinStyle) -> Unit,
    onClearVoiceMarkers: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Waypoints, 1: Voice Markers

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.border(1.5.dp, Color(0xFFB388FF), RoundedCornerShape(16.dp)),
        containerColor = CyberDarkSurface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Place, contentDescription = null, tint = Color(0xFFB388FF))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "CUSTOM MAP MARKERS",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontFamily = FontFamily.Monospace
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = CyberTextMuted)
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Tab Row
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = CyberCardSurface,
                    contentColor = NeonCyan
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("WAYPOINTS (${waypoints.size})", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("VOICE RESULTS (${voiceMarkers.size})", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace) }
                    )
                }

                if (selectedTab == 0) {
                    // WAYPOINTS LIST
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (waypoints.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = CyberCardSurface,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "No active waypoints. Tap locations on map or speak voice commands like \"search cafe\" to generate customizable markers.",
                                        fontSize = 10.5.sp,
                                        color = CyberTextMuted,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        } else {
                            items(waypoints) { wp ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = CyberCardSurface,
                                    border = BorderStroke(1.dp, Color(wp.customColor.colorHex).copy(alpha = 0.6f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(text = wp.emojiTag, fontSize = 16.sp)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = wp.name,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    fontFamily = FontFamily.Monospace
                                                )
                                            }
                                            IconButton(
                                                onClick = { onRemoveWaypoint(wp.id) },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(imageVector = Icons.Default.Delete, contentDescription = "Remove", tint = NeonCoral, modifier = Modifier.size(16.dp))
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(6.dp))

                                        // Marker Color Picker
                                        Text(text = "COLOR PALETTE", fontSize = 8.sp, color = CyberTextMuted, fontFamily = FontFamily.Monospace)
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.horizontalScroll(rememberScrollState())
                                        ) {
                                            MarkerColorOption.entries.forEach { colOpt ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .background(Color(colOpt.colorHex), CircleShape)
                                                        .border(
                                                            width = if (wp.customColor == colOpt) 2.dp else 0.dp,
                                                            color = Color.White,
                                                            shape = CircleShape
                                                        )
                                                        .clickable {
                                                            onCustomizeWaypoint(wp.id, colOpt, wp.pinStyle, wp.emojiTag)
                                                        }
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(6.dp))

                                        // Pin Style Chips
                                        Text(text = "PIN STYLE", fontSize = 8.sp, color = CyberTextMuted, fontFamily = FontFamily.Monospace)
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.horizontalScroll(rememberScrollState())
                                        ) {
                                            MarkerPinStyle.entries.forEach { style ->
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = if (wp.pinStyle == style) Color(wp.customColor.colorHex).copy(alpha = 0.25f) else CyberDarkSurface,
                                                    border = BorderStroke(1.dp, if (wp.pinStyle == style) Color(wp.customColor.colorHex) else CyberCardBorder),
                                                    modifier = Modifier.clickable {
                                                        onCustomizeWaypoint(wp.id, wp.customColor, style, wp.emojiTag)
                                                    }
                                                ) {
                                                    Text(
                                                        text = style.label,
                                                        fontSize = 8.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (wp.pinStyle == style) Color.White else CyberTextMuted,
                                                        fontFamily = FontFamily.Monospace,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // VOICE MARKERS LIST
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (voiceMarkers.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = CyberCardSurface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "No active voice search markers.",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Activate voice control and say \"search [location]\" to generate markers.",
                                        fontSize = 10.sp,
                                        color = CyberTextMuted
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = onClearVoiceMarkers) {
                                    Text("CLEAR ALL VOICE MARKERS", fontSize = 9.sp, color = NeonCoral, fontFamily = FontFamily.Monospace)
                                }
                            }

                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 240.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(voiceMarkers) { vm ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = CyberCardSurface,
                                        border = BorderStroke(1.dp, Color(vm.customColor.colorHex)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(text = vm.emoji, fontSize = 16.sp)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Column {
                                                    Text(text = vm.title, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                                    Text(text = "Voice command: \"${vm.queryText}\"", fontSize = 8.5.sp, color = NeonCyan)
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(6.dp))

                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                MarkerColorOption.entries.forEach { colOpt ->
                                                    Box(
                                                        modifier = Modifier
                                                            .size(20.dp)
                                                            .background(Color(colOpt.colorHex), CircleShape)
                                                            .border(
                                                                width = if (vm.customColor == colOpt) 2.dp else 0.dp,
                                                                color = Color.White,
                                                                shape = CircleShape
                                                            )
                                                            .clickable {
                                                                onCustomizeVoiceMarker(vm.id, colOpt, vm.pinStyle)
                                                            }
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
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C4DFF))
            ) {
                Text("DONE", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
        }
    )
}


