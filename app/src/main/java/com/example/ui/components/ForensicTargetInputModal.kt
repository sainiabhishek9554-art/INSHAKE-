package com.example.ui.components

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.system.max.forensics.MaxForensicAntiTheftEngine
import com.example.system.max.forensics.MaxPlayServicesLocationProvider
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
import com.example.ui.theme.NeonPurple
import kotlinx.coroutines.launch

enum class ForensicTrackingMode(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val accentColor: Color) {
    LIVE_GPS_TRACKER("Live Device GPS", Icons.Default.GpsFixed, NeonCyan),
    IMEI_THEFT_LOCATOR("IMEI Device Records", Icons.Default.PhoneAndroid, NeonCoral),
    FAMILY_GUARDIAN("Family Safe-Zone", Icons.Default.People, NeonEmerald),
    CELL_TRIANGULATION("Cell Tower Triangulate", Icons.Default.CellTower, NeonCyan),
    REMOTE_LOCK("Remote Anti-Theft Lock", Icons.Default.Lock, NeonAmber)
}

@Composable
fun ForensicTargetInputModal(
    isOpen: Boolean,
    initialMode: ForensicTrackingMode = ForensicTrackingMode.LIVE_GPS_TRACKER,
    onDismiss: () -> Unit,
    onExecuteTracking: (mode: ForensicTrackingMode, targetInput: String, extraMessage: String) -> Unit
) {
    if (!isOpen) return

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var selectedMode by remember { mutableStateOf(initialMode) }
    var targetInputText by remember { mutableStateOf("") }
    var customLockMessage by remember { mutableStateOf("THIS PHONE IS REPORTED LOST/STOLEN. PLEASE RETURN TO OWNER.") }

    var isAddingCustomRecord by remember { mutableStateOf(false) }
    var customNameInput by remember { mutableStateOf("") }
    var customAddressInput by remember { mutableStateOf("") }
    var customLatInput by remember { mutableStateOf("28.6139") }
    var customLonInput by remember { mutableStateOf("77.2090") }

    var isFetchingLiveGps by remember { mutableStateOf(false) }
    var acquiredLiveGps by remember { mutableStateOf<MaxPlayServicesLocationProvider.LiveGpsData?>(null) }

    val forensicEngine = remember { MaxForensicAntiTheftEngine.getInstance(context) }
    val locationProvider = remember { MaxPlayServicesLocationProvider(context) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(20.dp))
                .border(
                    BorderStroke(
                        1.5.dp,
                        Brush.linearGradient(listOf(selectedMode.accentColor, NeonPurple, selectedMode.accentColor))
                    ),
                    RoundedCornerShape(20.dp)
                ),
            color = CyberDarkSurface.copy(alpha = 0.98f)
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(selectedMode.accentColor.copy(alpha = 0.2f))
                                .border(1.dp, selectedMode.accentColor, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = selectedMode.icon,
                                contentDescription = null,
                                tint = selectedMode.accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "ACCURATE GPS & FORENSIC LOCATOR",
                                color = selectedMode.accentColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = "Google Play Services GNSS • IMEI • Family Safety",
                                color = CyberTextSecondary,
                                fontSize = 8.5.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = CyberTextSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Mode Selector Tabs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ForensicTrackingMode.values().forEach { mode ->
                        val isSelected = selectedMode == mode
                        Surface(
                            onClick = {
                                selectedMode = mode
                                isAddingCustomRecord = false
                                if (mode == ForensicTrackingMode.FAMILY_GUARDIAN && targetInputText.isBlank()) {
                                    targetInputText = "Aryan"
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) mode.accentColor.copy(alpha = 0.22f) else CyberBlack,
                            border = BorderStroke(1.dp, if (isSelected) mode.accentColor else CyberCardBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = mode.icon,
                                    contentDescription = mode.label,
                                    tint = if (isSelected) mode.accentColor else CyberTextMuted,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = when (mode) {
                                        ForensicTrackingMode.LIVE_GPS_TRACKER -> "LIVE GPS"
                                        ForensicTrackingMode.IMEI_THEFT_LOCATOR -> "DEVICES"
                                        ForensicTrackingMode.FAMILY_GUARDIAN -> "FAMILY"
                                        ForensicTrackingMode.CELL_TRIANGULATION -> "CELL GRID"
                                        ForensicTrackingMode.REMOTE_LOCK -> "LOCK"
                                    },
                                    color = if (isSelected) mode.accentColor else CyberTextMuted,
                                    fontSize = 7.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Live GPS Google Play Services Telemetry Panel
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = NeonCyan.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.GpsFixed, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "LIVE SATELLITE GPS ACQUISITION",
                                    color = NeonCyan,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }

                            Button(
                                onClick = {
                                    coroutineScope.launch {
                                        isFetchingLiveGps = true
                                        val gps = locationProvider.getLiveLocation()
                                        acquiredLiveGps = gps
                                        if (gps != null) {
                                            customLatInput = "%.6f".format(gps.latitude)
                                            customLonInput = "%.6f".format(gps.longitude)
                                            customAddressInput = gps.addressLine
                                            Toast.makeText(context, "Real GPS acquired: ${gps.city}", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, "Location permission required for hardware GPS", Toast.LENGTH_LONG).show()
                                        }
                                        isFetchingLiveGps = false
                                    }
                                },
                                shape = RoundedCornerShape(6.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                                modifier = Modifier.height(28.dp)
                            ) {
                                if (isFetchingLiveGps) {
                                    CircularProgressIndicator(color = CyberBlack, modifier = Modifier.size(12.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Default.Refresh, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("ACQUIRE GPS", color = CyberBlack, fontSize = 8.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }

                        if (acquiredLiveGps != null) {
                            val gps = acquiredLiveGps!!
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "• COORD: %.6f, %.6f (±%.1fm)".format(gps.latitude, gps.longitude, gps.accuracyMeters),
                                color = CyberTextPrimary,
                                fontSize = 8.5.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "• ADDRESS: ${gps.addressLine}",
                                color = NeonEmerald,
                                fontSize = 8.5.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    onClick = {
                                        try {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(gps.mapsUrl)).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            context.startActivity(intent)
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Cannot launch maps", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    shape = RoundedCornerShape(4.dp),
                                    color = NeonCyan.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, NeonCyan)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Map, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(10.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("OPEN IN GOOGLE MAPS", color = NeonCyan, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Official Recovery Quick Bridge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = { forensicEngine.openGoogleFindMyDevice() },
                        shape = RoundedCornerShape(8.dp),
                        color = NeonCyan.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Default.OpenInBrowser, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Find My Device", color = NeonCyan, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                    }

                    Surface(
                        onClick = { forensicEngine.openCeirPortal() },
                        shape = RoundedCornerShape(8.dp),
                        color = NeonEmerald.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.6f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("CEIR IMEI Portal", color = NeonEmerald, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Input Bar with Direct Paste
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (selectedMode) {
                            ForensicTrackingMode.LIVE_GPS_TRACKER -> "DEVICE TARGET / SATELLITE GNSS:"
                            ForensicTrackingMode.IMEI_THEFT_LOCATOR -> "ENTER TARGET IMEI (15 DIGITS):"
                            ForensicTrackingMode.FAMILY_GUARDIAN -> "FAMILY MEMBER NAME / PHONE:"
                            ForensicTrackingMode.CELL_TRIANGULATION -> "ENTER CELL TOWER CID / LAC:"
                            ForensicTrackingMode.REMOTE_LOCK -> "TARGET IMEI TO LOCK:"
                        },
                        color = selectedMode.accentColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    Surface(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val item = clipboard.primaryClip?.getItemAt(0)
                            val text = item?.text?.toString() ?: ""
                            if (text.isNotBlank()) {
                                targetInputText = text.trim()
                                Toast.makeText(context, "Pasted from clipboard!", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Clipboard empty", Toast.LENGTH_SHORT).show()
                            }
                        },
                        shape = RoundedCornerShape(6.dp),
                        color = selectedMode.accentColor.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, selectedMode.accentColor)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.ContentPaste, contentDescription = "Paste", tint = selectedMode.accentColor, modifier = Modifier.size(12.dp))
                            Text("PASTE", color = selectedMode.accentColor, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = targetInputText,
                    onValueChange = { targetInputText = it },
                    placeholder = {
                        Text(
                            text = when (selectedMode) {
                                ForensicTrackingMode.LIVE_GPS_TRACKER -> "Current Device (or custom target)"
                                ForensicTrackingMode.IMEI_THEFT_LOCATOR -> "e.g. 358901234567890"
                                ForensicTrackingMode.FAMILY_GUARDIAN -> "e.g. Aryan / Mom / +91 9876543210"
                                ForensicTrackingMode.CELL_TRIANGULATION -> "e.g. CID: 40582 LAC: 1204"
                                ForensicTrackingMode.REMOTE_LOCK -> "e.g. 358901234567890"
                            },
                            color = CyberTextMuted,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = selectedMode.accentColor,
                        unfocusedBorderColor = CyberCardBorder,
                        focusedTextColor = CyberTextPrimary,
                        unfocusedTextColor = CyberTextPrimary,
                        cursorColor = selectedMode.accentColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("forensic_target_input_field"),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Toggle Add Custom Device Form
                Surface(
                    onClick = { isAddingCustomRecord = !isAddingCustomRecord },
                    shape = RoundedCornerShape(6.dp),
                    color = CyberBlack,
                    border = BorderStroke(1.dp, if (isAddingCustomRecord) NeonAmber else CyberCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isAddingCustomRecord) "▼ HIDE CUSTOM GPS RECORD FORM" else "➕ ADD / REGISTER CUSTOM DEVICE WITH LIVE GPS",
                            color = if (isAddingCustomRecord) NeonAmber else CyberTextSecondary,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Icon(Icons.Default.Add, contentDescription = null, tint = if (isAddingCustomRecord) NeonAmber else CyberTextSecondary, modifier = Modifier.size(14.dp))
                    }
                }

                if (isAddingCustomRecord) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CyberBlack, RoundedCornerShape(8.dp))
                            .border(1.dp, NeonAmber.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("CUSTOM HARDWARE / GPS PROFILE:", color = NeonAmber, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)

                            // Quick Fill Real GPS
                            Surface(
                                onClick = {
                                    coroutineScope.launch {
                                        val gps = locationProvider.getLiveLocation()
                                        if (gps != null) {
                                            customLatInput = "%.6f".format(gps.latitude)
                                            customLonInput = "%.6f".format(gps.longitude)
                                            customAddressInput = gps.addressLine
                                            Toast.makeText(context, "Filled with real live GPS!", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, "Location permission needed", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(4.dp),
                                color = NeonEmerald.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, NeonEmerald)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.GpsFixed, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(10.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("USE REAL GPS", color = NeonEmerald, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }

                        OutlinedTextField(
                            value = customNameInput,
                            onValueChange = { customNameInput = it },
                            placeholder = { Text("Device Name (e.g. My Primary Phone)", fontSize = 10.sp, color = CyberTextMuted) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = customAddressInput,
                            onValueChange = { customAddressInput = it },
                            placeholder = { Text("Real Address (e.g. 12 Cyber City, Rohini)", fontSize = 10.sp, color = CyberTextMuted) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = customLatInput,
                                onValueChange = { customLatInput = it },
                                placeholder = { Text("Lat (28.6139)", fontSize = 10.sp, color = CyberTextMuted) },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = customLonInput,
                                onValueChange = { customLonInput = it },
                                placeholder = { Text("Lon (77.2090)", fontSize = 10.sp, color = CyberTextMuted) },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }
                        Button(
                            onClick = {
                                val lat = customLatInput.toDoubleOrNull() ?: 28.6139
                                val lon = customLonInput.toDoubleOrNull() ?: 77.2090
                                val imeiToSave = targetInputText.ifBlank { "358901234567890" }

                                forensicEngine.registerCustomDevice(
                                    MaxForensicAntiTheftEngine.CustomDeviceRecord(
                                        imei = imeiToSave,
                                        deviceName = customNameInput.ifBlank { "Registered Phone" },
                                        ownerName = "Master Abhishek Saini",
                                        lastKnownAddress = customAddressInput.ifBlank { "Current User GPS Coordinates" },
                                        latitude = lat,
                                        longitude = lon,
                                        isLiveGpsDerived = true
                                    )
                                )
                                Toast.makeText(context, "Saved custom device record with real GPS!", Toast.LENGTH_SHORT).show()
                                isAddingCustomRecord = false
                            },
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonAmber),
                            modifier = Modifier.fillMaxWidth().height(34.dp)
                        ) {
                            Text("SAVE REAL LOCATION TO REGISTRY", color = CyberBlack, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Execute Button
                Button(
                    onClick = {
                        val finalInput = targetInputText.ifBlank {
                            when (selectedMode) {
                                ForensicTrackingMode.LIVE_GPS_TRACKER -> "CURRENT_DEVICE_GPS"
                                ForensicTrackingMode.IMEI_THEFT_LOCATOR, ForensicTrackingMode.REMOTE_LOCK -> "358901234567890"
                                ForensicTrackingMode.FAMILY_GUARDIAN -> "Aryan"
                                ForensicTrackingMode.CELL_TRIANGULATION -> "CID: 40582 LAC: 1204"
                            }
                        }
                        onExecuteTracking(selectedMode, finalInput, customLockMessage)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = selectedMode.accentColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("execute_forensic_tracking_btn")
                ) {
                    Icon(
                        imageVector = selectedMode.icon,
                        contentDescription = null,
                        tint = CyberBlack,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when (selectedMode) {
                            ForensicTrackingMode.LIVE_GPS_TRACKER -> "ACQUIRE LIVE GPS COORDINATES"
                            ForensicTrackingMode.IMEI_THEFT_LOCATOR -> "RETRIEVE DEVICE LOCATION"
                            ForensicTrackingMode.FAMILY_GUARDIAN -> "RETRIEVE FAMILY GPS TELEMETRY"
                            ForensicTrackingMode.CELL_TRIANGULATION -> "EXECUTE CELL TRIANGULATION"
                            ForensicTrackingMode.REMOTE_LOCK -> "DISPATCH ANTI-THEFT LOCK"
                        },
                        color = CyberBlack,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.5.sp
                    )
                }
            }
        }
    }
}
