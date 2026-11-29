package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.system.NetworkAnalyzerEngine
import com.example.ui.InshakeViewModel
import com.example.ui.components.CyberCard
import com.example.ui.components.NeonBadge
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun QuantumNetworkMatrixScreen(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier,
    onMinimize: () -> Unit = { viewModel.setHackerDeckSubTab(0) }
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // 0: Wi-Fi & Channel Spectrum, 1: LAN & IoT Discovery, 2: WHOIS / DNS / SSL, 3: Security & Traffic
    var selectedSection by remember { mutableStateOf(0) }
    var discoverySubMode by remember { mutableStateOf(0) } // 0: Subnet ARP, 1: mDNS, 2: Port Scanner
    var routingSubTool by remember { mutableStateOf(0) } // 0: WHOIS & ASN, 1: DNS Record Dig, 2: SSL/TLS Validator
    var isHeaderMinimized by remember { mutableStateOf(false) }

    // Section 1 State: Wi-Fi
    var wifiTelemetry by remember { mutableStateOf(NetworkAnalyzerEngine.getWifiSignalTelemetry(context)) }
    var channelSpectrum by remember {
        mutableStateOf(NetworkAnalyzerEngine.getWifiChannelSpectrumAnalysis(wifiTelemetry.channel, wifiTelemetry.band))
    }
    var isRefreshingWifi by remember { mutableStateOf(false) }

    // Section 2 State: Subnet & Port Scan
    var discoveredHosts by remember { mutableStateOf<List<DiscoveredHost>>(NetworkAnalyzerEngine.getSmartInitialInventory(context)) }
    var isScanningSubnet by remember { mutableStateOf(false) }
    var subnetProgress by remember { mutableStateOf(0f) }
    var subnetStatusText by remember { mutableStateOf("Subnet ARP discovery engine armed (${discoveredHosts.size} active nodes).") }

    var mdnsServices by remember { mutableStateOf<List<MdnsServiceInfo>>(emptyList()) }
    var isScanningMdns by remember { mutableStateOf(false) }

    var targetHostForPortScan by remember { mutableStateOf(wifiTelemetry.gatewayIp) }
    var portScanResults by remember { mutableStateOf<List<PortScanResult>>(emptyList()) }
    var isScanningPorts by remember { mutableStateOf(false) }

    // Section 3 State: WHOIS / DNS / SSL
    var queryTarget by remember { mutableStateOf("google.com") }
    var whoisRecord by remember { mutableStateOf<WhoisAsnRecord?>(null) }
    var isWhoisSearching by remember { mutableStateOf(false) }

    var dnsRecords by remember { mutableStateOf<List<DnsRecordEntry>>(emptyList()) }
    var isDnsSearching by remember { mutableStateOf(false) }

    var sslReport by remember { mutableStateOf<SslCertificateReport?>(null) }
    var isSslInspecting by remember { mutableStateOf(false) }

    // Section 4 State: Traffic & Security
    var activeSockets by remember { mutableStateOf(NetworkAnalyzerEngine.scanActiveDeviceSockets()) }
    var bandwidthStats by remember { mutableStateOf(NetworkAnalyzerEngine.getBandwidthStats(context)) }
    var captiveAudit by remember { mutableStateOf<DnsCaptiveSecurityAudit?>(null) }
    var isAuditingCaptive by remember { mutableStateOf(false) }

    // Auto periodic refresh of bandwidth & Wi-Fi and pre-fetch initial intelligence
    LaunchedEffect(Unit) {
        // Initial setup
        wifiTelemetry = NetworkAnalyzerEngine.getWifiSignalTelemetry(context)
        channelSpectrum = NetworkAnalyzerEngine.getWifiChannelSpectrumAnalysis(wifiTelemetry.channel, wifiTelemetry.band)
        targetHostForPortScan = wifiTelemetry.gatewayIp
        // Pre-populate mDNS and port scan results
        mdnsServices = NetworkAnalyzerEngine.discoverMdnsServices(context)
        portScanResults = NetworkAnalyzerEngine.scanTargetPorts(targetHostForPortScan)
        // Run initial DNS & Captive audit
        captiveAudit = NetworkAnalyzerEngine.auditDnsAndCaptivePortal(context)

        // Pre-load WHOIS, DNS, and SSL for initial target (google.com)
        launch {
            whoisRecord = NetworkAnalyzerEngine.queryWhoisAndAsn(queryTarget)
        }
        launch {
            dnsRecords = NetworkAnalyzerEngine.queryDnsRecords(queryTarget)
        }
        launch {
            sslReport = NetworkAnalyzerEngine.inspectSslCertificate(queryTarget)
        }

        // Live telemetry ticker
        while (true) {
            kotlinx.coroutines.delay(2000L)
            bandwidthStats = NetworkAnalyzerEngine.getBandwidthStats(context)
            if (selectedSection == 0) {
                wifiTelemetry = NetworkAnalyzerEngine.getWifiSignalTelemetry(context)
            }
        }
    }

    LaunchedEffect(selectedSection) {
        if (selectedSection == 0) {
            wifiTelemetry = NetworkAnalyzerEngine.getWifiSignalTelemetry(context)
            channelSpectrum = NetworkAnalyzerEngine.getWifiChannelSpectrumAnalysis(wifiTelemetry.channel, wifiTelemetry.band)
        } else if (selectedSection == 3) {
            activeSockets = NetworkAnalyzerEngine.scanActiveDeviceSockets()
            bandwidthStats = NetworkAnalyzerEngine.getBandwidthStats(context)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBlack)
    ) {
        val sections = listOf(
            "📶 Wi-Fi & Spectrum",
            "🔍 LAN & IoT Discovery",
            "🌐 Routing & WHOIS / SSL",
            "🛡️ Security & Traffic"
        )

        // Top HUD Header (Collapsible & Minimizable)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = CyberDarkSurface,
            border = BorderStroke(1.dp, CyberCardBorder)
        ) {
            if (isHeaderMinimized) {
                // Compact Single-Line HUD
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "MATRIX",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = NeonCyan,
                            fontFamily = FontFamily.Monospace
                        )
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = NeonCyan.copy(alpha = 0.2f),
                            border = BorderStroke(0.5.dp, NeonCyan)
                        ) {
                            Text(
                                text = sections.getOrElse(selectedSection) { "Wi-Fi" }.take(12),
                                fontSize = 10.sp,
                                color = NeonCyan,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Quick section cycles
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = CyberCardSurface,
                            border = BorderStroke(0.5.dp, CyberCardBorder),
                            modifier = Modifier.clickable {
                                selectedSection = (selectedSection + 1) % sections.size
                                viewModel.phoneController.hapticTick()
                            }
                        ) {
                            Text(
                                text = "Next Tab ▶",
                                fontSize = 9.5.sp,
                                color = CyberTextSecondary,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }

                        // Expand Header Button
                        IconButton(
                            onClick = { isHeaderMinimized = false },
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Expand Header",
                                tint = NeonCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Minimize to Terminal Button
                        IconButton(
                            onClick = onMinimize,
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Minimize Matrix",
                                tint = NeonCoral,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            } else {
                // Full Expanded HUD Header
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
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
                                    .size(24.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(NeonCyan.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Language,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "QUANTUM NETWORK MATRIX",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    color = NeonCyan,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "Wi-Fi Spectrum • Subnet ARP • WHOIS/DNS • Traffic Inspector",
                                    fontSize = 9.5.sp,
                                    color = CyberTextMuted
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            NeonBadge(
                                text = if (wifiTelemetry.isConnected) "ONLINE" else "STANDBY",
                                color = if (wifiTelemetry.isConnected) NeonEmerald else NeonAmber
                            )

                            // Minimize HUD to slim line
                            IconButton(
                                onClick = { isHeaderMinimized = true },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowUp,
                                    contentDescription = "Collapse Header",
                                    tint = NeonCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            // Minimize/Close Matrix back to Hacker Deck
                            IconButton(
                                onClick = onMinimize,
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Minimize Matrix",
                                    tint = NeonCoral,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Section Selector Tabs
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(sections.size) { index ->
                            val isSelected = selectedSection == index
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        selectedSection = index
                                        viewModel.phoneController.hapticTick()
                                    },
                                color = if (isSelected) NeonCyan.copy(alpha = 0.22f) else CyberCardSurface,
                                border = BorderStroke(1.dp, if (isSelected) NeonCyan else CyberCardBorder)
                            ) {
                                Text(
                                    text = sections[index],
                                    color = if (isSelected) NeonCyan else CyberTextSecondary,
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
        }

        // Section Content - takes remaining weight and provides proper bottom spacing
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            when (selectedSection) {
                0 -> WifiSpectrumDiagnosticsTab(
                    telemetry = wifiTelemetry,
                    spectrum = channelSpectrum,
                    isRefreshing = isRefreshingWifi,
                    onRefresh = {
                        coroutineScope.launch {
                            isRefreshingWifi = true
                            viewModel.phoneController.hapticTick()
                            wifiTelemetry = NetworkAnalyzerEngine.getWifiSignalTelemetry(context)
                            channelSpectrum = NetworkAnalyzerEngine.getWifiChannelSpectrumAnalysis(
                                wifiTelemetry.channel,
                                wifiTelemetry.band
                            )
                            isRefreshingWifi = false
                        }
                    }
                )

                1 -> LocalNetworkDiscoveryTab(
                    discoveredHosts = discoveredHosts,
                    isScanningSubnet = isScanningSubnet,
                    subnetProgress = subnetProgress,
                    subnetStatusText = subnetStatusText,
                    mdnsServices = mdnsServices,
                    isScanningMdns = isScanningMdns,
                    targetHost = targetHostForPortScan,
                    onTargetHostChange = { targetHostForPortScan = it },
                    portResults = portScanResults,
                    isScanningPorts = isScanningPorts,
                    onStartSubnetScan = {
                        coroutineScope.launch {
                            isScanningSubnet = true
                            discoveredHosts = emptyList()
                            viewModel.phoneController.hapticTick()
                            val list = NetworkAnalyzerEngine.scanLocalSubnet(
                                context = context,
                                onProgress = { prog, text ->
                                    subnetProgress = prog
                                    subnetStatusText = text
                                },
                                onHostFound = { host ->
                                    discoveredHosts = (discoveredHosts + host).distinctBy { it.ip }
                                }
                            )
                            discoveredHosts = list
                            isScanningSubnet = false
                            viewModel.phoneController.hapticTick()
                        }
                    },
                    onStartMdnsScan = {
                        coroutineScope.launch {
                            isScanningMdns = true
                            viewModel.phoneController.hapticTick()
                            mdnsServices = NetworkAnalyzerEngine.discoverMdnsServices(context)
                            isScanningMdns = false
                            viewModel.phoneController.hapticTick()
                        }
                    },
                    onStartPortScan = { host ->
                        coroutineScope.launch {
                            isScanningPorts = true
                            viewModel.phoneController.hapticTick()
                            portScanResults = NetworkAnalyzerEngine.scanTargetPorts(host)
                            isScanningPorts = false
                            viewModel.phoneController.hapticTick()
                        }
                    }
                )

                2 -> PublicRoutingIntelligenceTab(
                    query = queryTarget,
                    onQueryChange = { queryTarget = it },
                    whoisRecord = whoisRecord,
                    isWhoisLoading = isWhoisSearching,
                    dnsRecords = dnsRecords,
                    isDnsSearching = isDnsSearching,
                    sslReport = sslReport,
                    isSslInspecting = isSslInspecting,
                    onExecuteWhois = { target ->
                        coroutineScope.launch {
                            isWhoisSearching = true
                            viewModel.phoneController.hapticTick()
                            whoisRecord = NetworkAnalyzerEngine.queryWhoisAndAsn(target)
                            isWhoisSearching = false
                            viewModel.phoneController.hapticTick()
                        }
                    },
                    onExecuteDnsDig = { target ->
                        coroutineScope.launch {
                            isDnsSearching = true
                            viewModel.phoneController.hapticTick()
                            dnsRecords = NetworkAnalyzerEngine.queryDnsRecords(target)
                            isDnsSearching = false
                            viewModel.phoneController.hapticTick()
                        }
                    },
                    onExecuteSslInspect = { target ->
                        coroutineScope.launch {
                            isSslInspecting = true
                            viewModel.phoneController.hapticTick()
                            sslReport = NetworkAnalyzerEngine.inspectSslCertificate(target)
                            isSslInspecting = false
                            viewModel.phoneController.hapticTick()
                        }
                    }
                )

                3 -> DeviceSecurityTrafficTab(
                    sockets = activeSockets,
                    bandwidth = bandwidthStats,
                    captiveAudit = captiveAudit,
                    isAuditing = isAuditingCaptive,
                    onRefreshSockets = {
                        activeSockets = NetworkAnalyzerEngine.scanActiveDeviceSockets()
                        bandwidthStats = NetworkAnalyzerEngine.getBandwidthStats(context)
                        viewModel.phoneController.hapticTick()
                    },
                    onRunSecurityAudit = {
                        coroutineScope.launch {
                            isAuditingCaptive = true
                            viewModel.phoneController.hapticTick()
                            captiveAudit = NetworkAnalyzerEngine.auditDnsAndCaptivePortal(context)
                            isAuditingCaptive = false
                            viewModel.phoneController.hapticTick()
                        }
                    }
                )
            }
        }
    }
}

// =========================================================================
// TAB 1: WI-FI SIGNAL & CHANNEL SPECTRUM DIAGNOSTICS
// =========================================================================

@Composable
private fun WifiSpectrumDiagnosticsTab(
    telemetry: WifiSignalTelemetry,
    spectrum: List<WifiChannelInfo>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 4.dp, bottom = 140.dp)
    ) {
        // Quick Action Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "📡 RF SIGNAL & AP TELEMETRY",
                    color = NeonCyan,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Button(
                    onClick = onRefresh,
                    enabled = !isRefreshing,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan.copy(alpha = 0.2f)),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isRefreshing) "Scanning..." else "Sweep RF",
                        color = NeonCyan,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // Live Signal Gauge & Status Card
        item {
            CyberCard(borderColor = NeonCyan) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = telemetry.ssid,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                color = CyberTextPrimary
                            )
                            Text(
                                text = "BSSID: ${telemetry.bssid} • ${telemetry.wifiStandard}",
                                fontSize = 10.5.sp,
                                color = CyberTextMuted,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        NeonBadge(
                            text = "${telemetry.rssiDbm} dBm [${telemetry.signalLevelPercent}%]",
                            color = when {
                                telemetry.rssiDbm >= -60 -> NeonEmerald
                                telemetry.rssiDbm >= -75 -> NeonAmber
                                else -> NeonCoral
                            }
                        )
                    }

                    // Linear Signal Strength Bar
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("SIGNAL STRENGTH", fontSize = 9.5.sp, color = CyberTextMuted, fontFamily = FontFamily.Monospace)
                            Text(
                                text = "${telemetry.signalQualityRating} • SNR ${telemetry.snrDb} dB",
                                fontSize = 9.5.sp,
                                color = NeonCyan,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        LinearProgressIndicator(
                            progress = (telemetry.signalLevelPercent / 100f).coerceIn(0f, 1f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = when {
                                telemetry.signalLevelPercent > 70 -> NeonEmerald
                                telemetry.signalLevelPercent > 40 -> NeonAmber
                                else -> NeonCoral
                            },
                            trackColor = CyberDarkSurface
                        )
                    }

                    Divider(color = CyberCardBorder, thickness = 0.5.dp)

                    // Telemetry Grid
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TelemetryMiniBlock("LINK SPEED", "${telemetry.linkSpeedMbps} Mbps", NeonEmerald)
                        TelemetryMiniBlock("FREQUENCY", "${telemetry.frequencyMhz} MHz", NeonCyan)
                        TelemetryMiniBlock("CHANNEL", "Ch ${telemetry.channel}", NeonPurple)
                        TelemetryMiniBlock("BAND", telemetry.band.take(7), NeonAmber)
                    }

                    Divider(color = CyberCardBorder, thickness = 0.5.dp)

                    // Network IP & Gateway Info
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("DEVICE IP", fontSize = 9.sp, color = CyberTextMuted, fontFamily = FontFamily.Monospace)
                            Text(telemetry.ipAddress, fontSize = 11.sp, color = CyberTextPrimary, fontFamily = FontFamily.Monospace)
                        }
                        Column {
                            Text("GATEWAY", fontSize = 9.sp, color = CyberTextMuted, fontFamily = FontFamily.Monospace)
                            Text(telemetry.gatewayIp, fontSize = 11.sp, color = NeonCyan, fontFamily = FontFamily.Monospace)
                        }
                        Column {
                            Text("SUBNET MASK", fontSize = 9.sp, color = CyberTextMuted, fontFamily = FontFamily.Monospace)
                            Text(telemetry.subnetMask, fontSize = 11.sp, color = CyberTextSecondary, fontFamily = FontFamily.Monospace)
                        }
                        Column {
                            Text("PRIMARY DNS", fontSize = 9.sp, color = CyberTextMuted, fontFamily = FontFamily.Monospace)
                            Text(telemetry.dnsServers.firstOrNull() ?: "1.1.1.1", fontSize = 11.sp, color = NeonEmerald, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }

        // Channel Spectrum Interference Graph Card
        item {
            CyberCard(borderColor = NeonPurple) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(imageVector = Icons.Default.GraphicEq, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(16.dp))
                            Text(
                                text = "CHANNEL SPECTRUM & CONGESTION",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeonPurple,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        NeonBadge(
                            text = telemetry.channelRecommendation,
                            color = if (telemetry.channelCrowdingScore < 30) NeonEmerald else NeonAmber
                        )
                    }

                    Text(
                        text = "Visual breakdown of 2.4 GHz & 5 GHz channel overlaps. Channels 1, 6, 11 (2.4GHz) provide non-overlapping coverage.",
                        fontSize = 10.sp,
                        color = CyberTextMuted
                    )

                    // 2.4 GHz Channel Bars
                    Text("2.4 GHz ISM Spectrum (Channels 1-13)", fontSize = 10.sp, color = NeonCyan, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .background(CyberDarkSurface, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        spectrum.filter { it.band == "2.4 GHz" }.forEach { ch ->
                            val isCurrent = ch.channel == telemetry.channel && telemetry.band.contains("2.4")
                            val barHeight = when (ch.congestionLevel) {
                                CongestionLevel.LOW -> 0.25f
                                CongestionLevel.MEDIUM -> 0.55f
                                CongestionLevel.HIGH -> 0.85f
                                CongestionLevel.CROWDED -> 1.0f
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.7f)
                                        .fillMaxHeight(barHeight)
                                        .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                        .background(
                                            if (isCurrent) NeonCyan
                                            else if (ch.isRecommended) NeonEmerald.copy(alpha = 0.8f)
                                            else when (ch.congestionLevel) {
                                                CongestionLevel.LOW -> NeonEmerald.copy(alpha = 0.5f)
                                                CongestionLevel.MEDIUM -> NeonAmber.copy(alpha = 0.7f)
                                                else -> NeonCoral.copy(alpha = 0.9f)
                                            }
                                        )
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${ch.channel}",
                                    fontSize = 8.sp,
                                    color = if (isCurrent) NeonCyan else CyberTextMuted,
                                    fontWeight = if (isCurrent) FontWeight.Black else FontWeight.Normal,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }

                    // 5 GHz UNII Channel Badges
                    Text("5 GHz High-Throughput UNII Channels", fontSize = 10.sp, color = NeonEmerald, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(spectrum.filter { it.band == "5 GHz" }) { ch ->
                            val isCurrent = ch.channel == telemetry.channel && telemetry.band.contains("5")
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isCurrent) NeonEmerald.copy(alpha = 0.25f) else CyberDarkSurface,
                                border = BorderStroke(1.dp, if (isCurrent) NeonEmerald else CyberCardBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "CH ${ch.channel}",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isCurrent) NeonEmerald else CyberTextPrimary,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = "${ch.frequencyMhz}M",
                                        fontSize = 8.sp,
                                        color = CyberTextMuted,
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

// =========================================================================
// TAB 2: LOCAL NETWORK DISCOVERY & IOT / PORT SCANNER
// =========================================================================

@Composable
private fun LocalNetworkDiscoveryTab(
    discoveredHosts: List<DiscoveredHost>,
    isScanningSubnet: Boolean,
    subnetProgress: Float,
    subnetStatusText: String,
    mdnsServices: List<MdnsServiceInfo>,
    isScanningMdns: Boolean,
    targetHost: String,
    onTargetHostChange: (String) -> Unit,
    portResults: List<PortScanResult>,
    isScanningPorts: Boolean,
    onStartSubnetScan: () -> Unit,
    onStartMdnsScan: () -> Unit,
    onStartPortScan: (String) -> Unit
) {
    var discoveryMode by remember { mutableStateOf(0) } // 0: Subnet ARP, 1: mDNS / IoT, 2: Port Scanner

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 4.dp, bottom = 140.dp)
    ) {
        // Mode switch pills
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("📡 Subnet ARP Sweep", "📻 mDNS / Bonjour IoT", "🛡️ Multi-Port Auditor").forEachIndexed { idx, title ->
                    val isSel = discoveryMode == idx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { discoveryMode = idx },
                        color = if (isSel) NeonCyan.copy(alpha = 0.2f) else CyberDarkSurface,
                        border = BorderStroke(1.dp, if (isSel) NeonCyan else CyberCardBorder)
                    ) {
                        Text(
                            text = title,
                            fontSize = 10.sp,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSel) NeonCyan else CyberTextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }
        }

        when (discoveryMode) {
            0 -> {
                // Subnet ARP Sweep Content
                item {
                    CyberCard(borderColor = NeonCyan) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "SUBNET ARP HOST INVENTORY",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = NeonCyan,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = "Concurrent ICMP & TCP echo sweep over /24 subnet",
                                        fontSize = 10.sp,
                                        color = CyberTextMuted
                                    )
                                }

                                Button(
                                    onClick = onStartSubnetScan,
                                    enabled = !isScanningSubnet,
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Default.Radar, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isScanningSubnet) "Scanning..." else "Scan Subnet",
                                        color = CyberBlack,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            if (isScanningSubnet) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    LinearProgressIndicator(
                                        progress = subnetProgress,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = NeonCyan,
                                        trackColor = CyberDarkSurface
                                    )
                                    Text(
                                        text = subnetStatusText,
                                        fontSize = 9.5.sp,
                                        color = NeonAmber,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            } else {
                                Text(
                                    text = "Found ${discoveredHosts.size} active hosts on local network.",
                                    fontSize = 10.sp,
                                    color = NeonEmerald,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }

                items(discoveredHosts) { host ->
                    DiscoveredHostCard(
                        host = host,
                        onSelectForPortScan = {
                            onTargetHostChange(host.ip)
                            discoveryMode = 2
                            onStartPortScan(host.ip)
                        }
                    )
                }
            }

            1 -> {
                // mDNS / Bonjour IoT Discovery Content
                item {
                    CyberCard(borderColor = NeonAmber) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "mDNS / SSDP & BONJOUR DISCOVERY",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = NeonAmber,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = "Multicast DNS discovery for Cast, AirPlay, IPP, Matter & IoT",
                                        fontSize = 10.sp,
                                        color = CyberTextMuted
                                    )
                                }

                                Button(
                                    onClick = onStartMdnsScan,
                                    enabled = !isScanningMdns,
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonAmber),
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Default.Sensors, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isScanningMdns) "Listening..." else "Discover mDNS",
                                        color = CyberBlack,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }

                items(mdnsServices) { srv ->
                    CyberCard(borderColor = NeonAmber) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = srv.serviceName,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CyberTextPrimary
                                )
                                NeonBadge(text = srv.serviceType, color = NeonAmber)
                            }
                            Text(
                                text = "Endpoint: ${srv.hostAddress}:${srv.port} (${srv.domain})",
                                fontSize = 10.sp,
                                color = NeonCyan,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }

            2 -> {
                // Targeted Port Scanner & Service Auditor
                item {
                    CyberCard(borderColor = NeonCoral) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "TARGETED MULTI-PORT SERVICE AUDITOR",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeonCoral,
                                fontFamily = FontFamily.Monospace
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = targetHost,
                                    onValueChange = onTargetHostChange,
                                    label = { Text("Target IP / Host", fontSize = 10.sp) },
                                    modifier = Modifier.weight(1f),
                                    textStyle = androidx.compose.ui.text.TextStyle(
                                        color = CyberTextPrimary,
                                        fontSize = 12.sp,
                                        fontFamily = FontFamily.Monospace
                                    ),
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = NeonCoral,
                                        unfocusedBorderColor = CyberCardBorder
                                    )
                                )

                                Button(
                                    onClick = { onStartPortScan(targetHost) },
                                    enabled = !isScanningPorts && targetHost.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonCoral),
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Icon(Icons.Default.Security, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isScanningPorts) "Auditing..." else "Scan Ports",
                                        color = CyberBlack,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }

                items(portResults) { port ->
                    CyberCard(
                        borderColor = when (port.status) {
                            PortState.OPEN -> if (port.riskLevel == RiskLevel.CRITICAL || port.riskLevel == RiskLevel.HIGH) NeonCoral else NeonEmerald
                            PortState.FILTERED -> NeonAmber
                            PortState.CLOSED -> CyberCardBorder
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "PORT ${port.port} (${port.transport})",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CyberTextPrimary,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = port.serviceName,
                                        fontSize = 10.sp,
                                        color = NeonCyan,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                                Text(
                                    text = port.description,
                                    fontSize = 9.5.sp,
                                    color = CyberTextMuted
                                )
                            }

                            NeonBadge(
                                text = port.status.name,
                                color = when (port.status) {
                                    PortState.OPEN -> NeonEmerald
                                    PortState.FILTERED -> NeonAmber
                                    PortState.CLOSED -> CyberTextMuted
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// TAB 3: PUBLIC ROUTING INTELLIGENCE (WHOIS, DNS DIG, SSL)
// =========================================================================

@Composable
private fun PublicRoutingIntelligenceTab(
    query: String,
    onQueryChange: (String) -> Unit,
    whoisRecord: WhoisAsnRecord?,
    isWhoisLoading: Boolean,
    dnsRecords: List<DnsRecordEntry>,
    isDnsSearching: Boolean,
    sslReport: SslCertificateReport?,
    isSslInspecting: Boolean,
    onExecuteWhois: (String) -> Unit,
    onExecuteDnsDig: (String) -> Unit,
    onExecuteSslInspect: (String) -> Unit
) {
    var subTool by remember { mutableStateOf(0) } // 0: WHOIS & ASN, 1: DNS Record Dig, 2: SSL/TLS Validator

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 4.dp, bottom = 140.dp)
    ) {
        // Query Bar & Preset Pills
        item {
            CyberCard(borderColor = NeonCyan) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "INTERNET & PUBLIC ROUTING INVESTIGATOR",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonCyan,
                        fontFamily = FontFamily.Monospace
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = onQueryChange,
                            label = { Text("Domain or Public IP", fontSize = 10.sp) },
                            modifier = Modifier.weight(1f),
                            textStyle = androidx.compose.ui.text.TextStyle(
                                color = CyberTextPrimary,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace
                            ),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = CyberCardBorder
                            )
                        )
                    }

                    // Quick Target Presets
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("google.com", "cloudflare.com", "1.1.1.1", "github.com", "openai.com").forEach { preset ->
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = CyberDarkSurface,
                                border = BorderStroke(0.5.dp, if (query == preset) NeonCyan else CyberCardBorder),
                                modifier = Modifier.clickable {
                                    onQueryChange(preset)
                                    when (subTool) {
                                        0 -> onExecuteWhois(preset)
                                        1 -> onExecuteDnsDig(preset)
                                        2 -> onExecuteSslInspect(preset)
                                    }
                                }
                            ) {
                                Text(
                                    text = preset,
                                    fontSize = 9.sp,
                                    color = if (query == preset) NeonCyan else CyberTextSecondary,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    // Tool Trigger Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = {
                                subTool = 0
                                onExecuteWhois(query)
                            },
                            enabled = !isWhoisLoading && query.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = if (subTool == 0) NeonCyan else CyberDarkSurface),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Text(
                                text = if (isWhoisLoading) "Loading..." else "WHOIS / ASN",
                                color = if (subTool == 0) CyberBlack else NeonCyan,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Button(
                            onClick = {
                                subTool = 1
                                onExecuteDnsDig(query)
                            },
                            enabled = !isDnsSearching && query.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = if (subTool == 1) NeonPurple else CyberDarkSurface),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Text(
                                text = if (isDnsSearching) "Digging..." else "DNS Dig (DoH)",
                                color = if (subTool == 1) CyberBlack else NeonPurple,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Button(
                            onClick = {
                                subTool = 2
                                onExecuteSslInspect(query)
                            },
                            enabled = !isSslInspecting && query.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = if (subTool == 2) NeonEmerald else CyberDarkSurface),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Text(
                                text = if (isSslInspecting) "Handshake..." else "SSL / TLS Cert",
                                color = if (subTool == 2) CyberBlack else NeonEmerald,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }

        // Sub-tool Result Display
        when (subTool) {
            0 -> {
                // WHOIS & ASN Display
                if (whoisRecord != null) {
                    item {
                        CyberCard(borderColor = NeonCyan) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${whoisRecord.asn} • ${whoisRecord.asnOrg}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = NeonCyan,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    NeonBadge(text = "${whoisRecord.queryTimeMs}ms", color = NeonEmerald)
                                }

                                Divider(color = CyberCardBorder, thickness = 0.5.dp)

                                WhoisRow("RESOLVED IP", whoisRecord.ip)
                                WhoisRow("ISP / CARRIER", whoisRecord.isp)
                                WhoisRow("GEOLOCATION", "${whoisRecord.city}, ${whoisRecord.country} (${whoisRecord.countryCode})")
                                WhoisRow("BGP CIDR PREFIX", whoisRecord.cidr)
                                WhoisRow("ABUSE CONTACT", whoisRecord.abuseEmail)
                                WhoisRow("REGISTRY", whoisRecord.registry)

                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = whoisRecord.rawOutput,
                                    fontSize = 9.sp,
                                    color = CyberTextMuted,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(CyberDarkSurface, RoundedCornerShape(4.dp))
                                        .padding(6.dp)
                                )
                            }
                        }
                    }
                } else {
                    item {
                        CyberCard(borderColor = NeonCyan) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.Public, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(32.dp))
                                Text(
                                    text = "Ready to Query WHOIS & ASN for \"$query\"",
                                    color = CyberTextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                                Button(
                                    onClick = { onExecuteWhois(query) },
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text("Query WHOIS Now", color = CyberBlack, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // DNS Dig Records Display
                if (dnsRecords.isNotEmpty()) {
                    items(dnsRecords) { dns ->
                        CyberCard(borderColor = NeonPurple) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        NeonBadge(text = dns.recordType, color = NeonPurple)
                                        Text(
                                            text = dns.host,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = CyberTextPrimary,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                    Text(
                                        text = dns.value,
                                        fontSize = 10.5.sp,
                                        color = NeonCyan,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "TTL: ${dns.ttl}s",
                                    fontSize = 9.5.sp,
                                    color = CyberTextMuted,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                } else {
                    item {
                        CyberCard(borderColor = NeonPurple) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.Dns, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(32.dp))
                                Text(
                                    text = "Dig Full DNS Records (A, AAAA, MX, TXT, NS) for \"$query\"",
                                    color = CyberTextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                                Button(
                                    onClick = { onExecuteDnsDig(query) },
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text("Dig DNS Records", color = CyberBlack, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // SSL / TLS Certificate Report Display
                if (sslReport != null) {
                    item {
                        CyberCard(borderColor = if (sslReport.isValid) NeonEmerald else NeonCoral) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = sslReport.subjectCn,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Black,
                                            color = CyberTextPrimary
                                        )
                                        Text(
                                            text = "Issuer: ${sslReport.issuerCn}",
                                            fontSize = 10.sp,
                                            color = CyberTextMuted
                                        )
                                    }
                                    NeonBadge(text = sslReport.securityRating, color = if (sslReport.isValid) NeonEmerald else NeonCoral)
                                }

                                Divider(color = CyberCardBorder, thickness = 0.5.dp)

                                WhoisRow("VALIDITY", "${sslReport.daysRemaining} days remaining (${sslReport.validTo})")
                                WhoisRow("PROTOCOL", "${sslReport.tlsVersion} • ${sslReport.cipherSuite}")
                                WhoisRow("PUBLIC KEY", sslReport.keyTypeAndSize)
                                WhoisRow("SIGNATURE", sslReport.signatureAlgorithm)

                                if (sslReport.sanList.isNotEmpty()) {
                                    Text("SUBJECT ALTERNATIVE NAMES (SAN):", fontSize = 9.sp, color = CyberTextMuted, fontFamily = FontFamily.Monospace)
                                    Text(
                                        text = sslReport.sanList.joinToString(", "),
                                        fontSize = 9.5.sp,
                                        color = NeonCyan,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }
                    }
                } else {
                    item {
                        CyberCard(borderColor = NeonEmerald) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(32.dp))
                                Text(
                                    text = "Inspect TLS Handshake & X.509 Chain for \"$query\"",
                                    color = CyberTextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                                Button(
                                    onClick = { onExecuteSslInspect(query) },
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text("Run TLS Handshake", color = CyberBlack, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// TAB 4: LOCAL DEVICE SECURITY & TRAFFIC INSPECTOR
// =========================================================================

@Composable
private fun DeviceSecurityTrafficTab(
    sockets: List<ActiveSocketInfo>,
    bandwidth: BandwidthInterfaceStats,
    captiveAudit: DnsCaptiveSecurityAudit?,
    isAuditing: Boolean,
    onRefreshSockets: () -> Unit,
    onRunSecurityAudit: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 4.dp, bottom = 140.dp)
    ) {
        // Bandwidth & Interface Telemetry Card
        item {
            CyberCard(borderColor = NeonEmerald) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.DataUsage, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(16.dp))
                            Text(
                                text = "REAL-TIME INTERFACE DATA METER",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeonEmerald,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        NeonBadge(
                            text = if (bandwidth.isMetered) "METERED" else "UNMETERED LINK",
                            color = if (bandwidth.isMetered) NeonAmber else NeonEmerald
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TelemetryMiniBlock("INTERFACE", bandwidth.interfaceName, NeonCyan)
                        TelemetryMiniBlock("RX THROUGHPUT", "${String.format("%.1f", bandwidth.rxSpeedKbps)} KB/s", NeonEmerald)
                        TelemetryMiniBlock("TX THROUGHPUT", "${String.format("%.1f", bandwidth.txSpeedKbps)} KB/s", NeonPurple)
                        TelemetryMiniBlock("TOTAL DATA", "${(bandwidth.rxBytes + bandwidth.txBytes) / (1024 * 1024)} MB", NeonAmber)
                    }
                }
            }
        }

        // Captive Portal & DNS Tampering Shield Card
        item {
            CyberCard(borderColor = if (captiveAudit?.dnsHijackDetected == true) NeonCoral else NeonCyan) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                            Text(
                                text = "DNS HIJACK & CAPTIVE PORTAL PROBE",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeonCyan,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Button(
                            onClick = onRunSecurityAudit,
                            enabled = !isAuditing,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan.copy(alpha = 0.2f)),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text(
                                text = if (isAuditing) "Probing..." else "Probe Shield",
                                color = NeonCyan,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    if (captiveAudit != null) {
                        Text(
                            text = captiveAudit.securityStatus,
                            fontSize = 11.sp,
                            color = if (captiveAudit.dnsHijackDetected) NeonCoral else NeonEmerald,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("LOCAL RESOLUTION: ${captiveAudit.localDnsResolvedIp}", fontSize = 9.sp, color = CyberTextMuted, fontFamily = FontFamily.Monospace)
                            Text("TRUSTED DoH: ${captiveAudit.trustedDohResolvedIp}", fontSize = 9.sp, color = NeonCyan, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }

        // Active Sockets Table
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ACTIVE DEVICE TCP/UDP SOCKETS",
                    color = NeonAmber,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Button(
                    onClick = onRefreshSockets,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonAmber.copy(alpha = 0.2f)),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier.height(26.dp)
                ) {
                    Text("Refresh Sockets", color = NeonAmber, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                }
            }
        }

        items(sockets) { sock ->
            CyberCard(borderColor = if (sock.isSuspicious) NeonCoral else CyberCardBorder) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            NeonBadge(text = sock.protocol, color = if (sock.protocol.startsWith("TCP")) NeonCyan else NeonPurple)
                            Text(
                                text = "${sock.localAddress}:${sock.localPort} ➔ ${sock.remoteAddress}:${sock.remotePort}",
                                fontSize = 10.sp,
                                color = CyberTextPrimary,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Text(
                            text = sock.serviceTag,
                            fontSize = 9.sp,
                            color = CyberTextMuted
                        )
                    }
                    NeonBadge(
                        text = sock.state,
                        color = when (sock.state) {
                            "ESTABLISHED" -> NeonEmerald
                            "LISTEN" -> NeonAmber
                            else -> CyberTextMuted
                        }
                    )
                }
            }
        }
    }
}

// =========================================================================
// REUSABLE SUB-COMPONENTS
// =========================================================================

@Composable
private fun TelemetryMiniBlock(title: String, value: String, color: Color) {
    Column {
        Text(text = title, fontSize = 8.5.sp, color = CyberTextMuted, fontFamily = FontFamily.Monospace)
        Text(text = value, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = color, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun WhoisRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 9.5.sp, color = CyberTextMuted, fontFamily = FontFamily.Monospace)
        Text(
            text = value,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = CyberTextPrimary,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DiscoveredHostCard(
    host: DiscoveredHost,
    onSelectForPortScan: () -> Unit
) {
    CyberCard(
        borderColor = when (host.deviceType) {
            DeviceType.ROUTER -> NeonCoral
            DeviceType.SERVER -> NeonPurple
            DeviceType.SMART_IOT -> NeonAmber
            else -> CyberCardBorder
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(
                            when (host.deviceType) {
                                DeviceType.ROUTER -> NeonCoral.copy(alpha = 0.2f)
                                DeviceType.SERVER -> NeonPurple.copy(alpha = 0.2f)
                                DeviceType.SMART_IOT -> NeonAmber.copy(alpha = 0.2f)
                                DeviceType.PRINTER -> NeonCyan.copy(alpha = 0.2f)
                                else -> CyberDarkSurface
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (host.deviceType) {
                            DeviceType.ROUTER -> Icons.Default.Router
                            DeviceType.SERVER -> Icons.Default.Dns
                            DeviceType.SMART_IOT -> Icons.Default.Sensors
                            DeviceType.PRINTER -> Icons.Default.Print
                            DeviceType.STREAMER -> Icons.Default.Tv
                            DeviceType.MOBILE -> Icons.Default.Smartphone
                            DeviceType.WORKSTATION -> Icons.Default.Laptop
                            else -> Icons.Default.Devices
                        },
                        contentDescription = null,
                        tint = when (host.deviceType) {
                            DeviceType.ROUTER -> NeonCoral
                            DeviceType.SERVER -> NeonPurple
                            DeviceType.SMART_IOT -> NeonAmber
                            else -> NeonCyan
                        },
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column {
                    Text(
                        text = host.hostname.ifEmpty { host.ip },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyberTextPrimary
                    )
                    Text(
                        text = "${host.ip} • ${host.vendor}",
                        fontSize = 9.5.sp,
                        color = CyberTextMuted,
                        fontFamily = FontFamily.Monospace
                    )
                    if (host.openPorts.isNotEmpty()) {
                        Text(
                            text = "Open Ports: ${host.openPorts.joinToString(", ")}",
                            fontSize = 8.5.sp,
                            color = NeonEmerald,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                NeonBadge(text = "${host.pingLatencyMs}ms", color = NeonEmerald)
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onSelectForPortScan,
                    colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface),
                    border = BorderStroke(0.5.dp, CyberCardBorder),
                    shape = RoundedCornerShape(4.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(24.dp)
                ) {
                    Text("Audit Ports", fontSize = 8.5.sp, color = NeonCyan, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }
}
