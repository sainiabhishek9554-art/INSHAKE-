package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.IotDeviceType
import com.example.data.model.SmartIotDevice
import com.example.ui.InshakeViewModel
import com.example.ui.components.CyberCard
import com.example.ui.components.NeonBadge
import com.example.ui.theme.CyberBlack
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberCardSurface
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPurple

@Composable
fun SmartIotControllerView(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier
) {
    val iotDevices by viewModel.iotDevices.collectAsState()
    val isScanning by viewModel.isScanningIotNetwork.collectAsState()
    val automatedSensorRules by viewModel.automatedSensorRules.collectAsState()
    val mqttBridgeStatus by viewModel.mqttBridgeStatus.collectAsState()
    val mqttLogs by viewModel.mqttLogs.collectAsState()

    var activeSubTab by remember { mutableStateOf("DEVICES") } // DEVICES, AUTOMATION, MQTT_BRIDGE
    var selectedRoom by remember { mutableStateOf("ALL ROOMS") }
    val roomFilters = listOf("ALL ROOMS", "LIVING ROOM", "WORKSTATION", "BEDROOM", "OUTDOOR")

    var isAddRuleDialogOpen by remember { mutableStateOf(false) }
    var newRuleTitle by remember { mutableStateOf("") }
    var newRuleCondition by remember { mutableStateOf("Battery < 20%") }
    var newRuleAction by remember { mutableStateOf("Dim Room Lights & Switch Eco Plug") }

    var mqttTopicInput by remember { mutableStateOf("inshake/relay/1/SET") }
    var mqttPayloadInput by remember { mutableStateOf("ON") }

    var isAddDeviceDialogOpen by remember { mutableStateOf(false) }
    var newDeviceName by remember { mutableStateOf("") }
    var newDeviceRoom by remember { mutableStateOf("Living Room") }
    var newDeviceType by remember { mutableStateOf(IotDeviceType.SMART_LIGHT) }
    var newDeviceIp by remember { mutableStateOf("192.168.1.130") }

    if (isAddDeviceDialogOpen) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { isAddDeviceDialogOpen = false }) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, NeonCyan)
            ) {
                Column(
                    modifier = Modifier
                        .padding(18.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("ADD NEW SMART IoT DEVICE", color = NeonCyan, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)

                    OutlinedTextField(
                        value = newDeviceName,
                        onValueChange = { newDeviceName = it },
                        label = { Text("Device Name (e.g. Master Lamp)", color = CyberTextMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = CyberCardBorder,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = newDeviceRoom,
                        onValueChange = { newDeviceRoom = it },
                        label = { Text("Room Location (e.g. Workstation)", color = CyberTextMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = CyberCardBorder,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = newDeviceIp,
                        onValueChange = { newDeviceIp = it },
                        label = { Text("IP Address (e.g. 192.168.1.130)", color = CyberTextMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = CyberCardBorder,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Device Category:", color = CyberTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TypePill("Light", IotDeviceType.SMART_LIGHT, newDeviceType) { newDeviceType = it }
                        TypePill("Thermostat", IotDeviceType.THERMOSTAT, newDeviceType) { newDeviceType = it }
                        TypePill("Plug", IotDeviceType.SMART_PLUG, newDeviceType) { newDeviceType = it }
                        TypePill("Cam", IotDeviceType.SECURITY_CAM, newDeviceType) { newDeviceType = it }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(onClick = { isAddDeviceDialogOpen = false }, modifier = Modifier.weight(1f)) {
                            Text("CANCEL", color = CyberTextMuted, fontSize = 11.sp)
                        }
                        Button(
                            onClick = {
                                viewModel.addCustomIotDevice(newDeviceName, newDeviceRoom, newDeviceType, newDeviceIp)
                                isAddDeviceDialogOpen = false
                                newDeviceName = ""
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                        ) {
                            Text("ADD DEVICE", color = CyberBlack, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (isAddRuleDialogOpen) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { isAddRuleDialogOpen = false }) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, NeonEmerald)
            ) {
                Column(
                    modifier = Modifier
                        .padding(18.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("CREATE AUTOMATED SENSOR RULE", color = NeonEmerald, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)

                    OutlinedTextField(
                        value = newRuleTitle,
                        onValueChange = { newRuleTitle = it },
                        label = { Text("Rule Title (e.g. Workstation Night Shift)", color = CyberTextMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonEmerald,
                            unfocusedBorderColor = CyberCardBorder,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = newRuleCondition,
                        onValueChange = { newRuleCondition = it },
                        label = { Text("Trigger Condition (e.g. Battery < 20% / Motion)", color = CyberTextMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonEmerald,
                            unfocusedBorderColor = CyberCardBorder,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = newRuleAction,
                        onValueChange = { newRuleAction = it },
                        label = { Text("Target Action (e.g. Dim Lights & Switch Eco Plug)", color = CyberTextMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonEmerald,
                            unfocusedBorderColor = CyberCardBorder,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(onClick = { isAddRuleDialogOpen = false }, modifier = Modifier.weight(1f)) {
                            Text("CANCEL", color = CyberTextMuted, fontSize = 11.sp)
                        }
                        Button(
                            onClick = {
                                viewModel.addAutomatedSensorRule(newRuleTitle, newRuleCondition, newRuleAction)
                                isAddRuleDialogOpen = false
                                newRuleTitle = ""
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald)
                        ) {
                            Text("CREATE RULE", color = CyberBlack, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    val filteredDevices = if (selectedRoom == "ALL ROOMS") {
        iotDevices
    } else {
        iotDevices.filter { it.location.equals(selectedRoom, ignoreCase = true) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBlack),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Banner: Local UPnP / mDNS Network Discovery
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = CyberDarkSurface,
            border = BorderStroke(1.dp, CyberCardBorder)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Router, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                        Column {
                            Text("SMART HOME & LOCAL IoT CONTROLLER", color = NeonCyan, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            Text("Local Wi-Fi mDNS/UPnP Mesh • Zero Cloud Required", color = CyberTextMuted, fontSize = 10.5.sp)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = { isAddDeviceDialogOpen = true },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ADD", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { viewModel.scanLocalIotDevices() },
                            colors = ButtonDefaults.buttonColors(containerColor = if (isScanning) NeonAmber else NeonCyan),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            enabled = !isScanning
                        ) {
                            Icon(imageVector = Icons.Default.Radar, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isScanning) "SCANNING..." else "DISCOVER",
                                color = CyberBlack,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                // Quick Scene Macros Row
                Text("ONE-TAP AUTOMATION SCENES:", color = NeonEmerald, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ScenePill("🌙 Night Mode", NeonPurple) { viewModel.triggerIotScene("NIGHT_MODE") }
                    ScenePill("💼 Deep Focus", NeonCyan) { viewModel.triggerIotScene("DEEP_FOCUS") }
                    ScenePill("🎬 Cinema", NeonAmber) { viewModel.triggerIotScene("CINEMA") }
                    ScenePill("🚪 Away Lock", NeonCoral) { viewModel.triggerIotScene("AWAY_LOCK") }
                }
            }
        }

        // Sub-Mode Navigation Selector Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val tabs = listOf(
                Triple("DEVICES", "📱 Devices (${iotDevices.size})", NeonCyan),
                Triple("AUTOMATION", "⚡ Sensor Rules (${automatedSensorRules.size})", NeonEmerald),
                Triple("MQTT_BRIDGE", "🔌 MQTT Bridge", NeonPurple)
            )

            tabs.forEach { (tabKey, tabLabel, accentColor) ->
                val isSel = activeSubTab == tabKey
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            activeSubTab = tabKey
                            viewModel.phoneController.hapticTick()
                        },
                    color = if (isSel) accentColor.copy(alpha = 0.22f) else CyberDarkSurface,
                    border = BorderStroke(1.dp, if (isSel) accentColor else CyberCardBorder)
                ) {
                    Text(
                        text = tabLabel,
                        color = if (isSel) accentColor else CyberTextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 8.dp),
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        when (activeSubTab) {
            "AUTOMATION" -> {
                // ⚡ Automated Sensor Triggers View
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CyberCard(borderColor = NeonEmerald) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("AUTOMATED SENSOR TRIGGERS", color = NeonEmerald, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                Button(
                                    onClick = { isAddRuleDialogOpen = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("CREATE RULE", color = CyberBlack, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Text(
                                "Hardware sensor rules execute locally without cloud latency (e.g. Battery < 20%, Focus Mode, Motion Detection).",
                                color = CyberTextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(automatedSensorRules) { rule ->
                            CyberCard(
                                borderColor = if (rule.isEnabled) NeonEmerald else CyberCardBorder,
                                glowColor = if (rule.isEnabled) NeonEmerald.copy(alpha = 0.12f) else Color.Transparent
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(imageVector = Icons.Default.Sensors, contentDescription = null, tint = if (rule.isEnabled) NeonEmerald else CyberTextMuted, modifier = Modifier.size(18.dp))
                                            Text(rule.title, color = CyberTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }

                                        Switch(
                                            checked = rule.isEnabled,
                                            onCheckedChange = { viewModel.toggleSensorRule(rule.id) },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = CyberBlack,
                                                checkedTrackColor = NeonEmerald,
                                                uncheckedThumbColor = CyberTextMuted,
                                                uncheckedTrackColor = CyberDarkSurface
                                            )
                                        )
                                    }

                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(6.dp),
                                        color = CyberDarkSurface,
                                        border = BorderStroke(1.dp, CyberCardBorder)
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text("IF CONDITION: ${rule.triggerCondition}", color = NeonAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                            Text("THEN ACTION: ${rule.targetAction}", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Last Executed: ${rule.lastTriggered}", color = CyberTextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                        OutlinedButton(
                                            onClick = { viewModel.triggerSensorRuleManually(rule.id) },
                                            modifier = Modifier.height(28.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                            border = BorderStroke(1.dp, NeonEmerald)
                                        ) {
                                            Text("TEST TRIGGER", color = NeonEmerald, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "MQTT_BRIDGE" -> {
                // 🔌 MQTT & Zigbee Relay Bridge View
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CyberCard(borderColor = NeonPurple) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(imageVector = Icons.Default.Bolt, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(18.dp))
                                    Text("MQTT 5.0 / ZIGBEE2MQTT BRIDGE", color = NeonPurple, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }
                                NeonBadge(
                                    text = if (mqttBridgeStatus.isConnected) "ONLINE" else "DISCONNECTED",
                                    color = if (mqttBridgeStatus.isConnected) NeonEmerald else NeonCoral
                                )
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("BROKER: ${mqttBridgeStatus.brokerUrl}", color = CyberTextSecondary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                Text("TOPICS: ${mqttBridgeStatus.activeTopicsCount}", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = { viewModel.reconnectMqttBridge() },
                                modifier = Modifier.fillMaxWidth().height(36.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text("RECONNECT & FLUSH MQTT SOCKETS", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Topic Message Publisher Card
                    CyberCard(borderColor = NeonCyan) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("PUBLISH RELAY / SWITCH PAYLOAD", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = mqttTopicInput,
                                    onValueChange = { mqttTopicInput = it },
                                    label = { Text("Topic", color = CyberTextMuted, fontSize = 10.sp) },
                                    modifier = Modifier.weight(1.3f),
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = NeonCyan,
                                        unfocusedBorderColor = CyberCardBorder,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    )
                                )

                                OutlinedTextField(
                                    value = mqttPayloadInput,
                                    onValueChange = { mqttPayloadInput = it },
                                    label = { Text("Payload", color = CyberTextMuted, fontSize = 10.sp) },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = NeonCyan,
                                        unfocusedBorderColor = CyberCardBorder,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    )
                                )
                            }

                            Button(
                                onClick = { viewModel.publishMqttMessage(mqttTopicInput, mqttPayloadInput) },
                                modifier = Modifier.fillMaxWidth().height(38.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text("PUBLISH MQTT COMMAND", color = CyberBlack, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Live Payload Stream Log
                    CyberCard(borderColor = CyberCardBorder) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("LIVE TOPIC PAYLOAD LOGS:", color = NeonEmerald, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(mqttLogs) { log ->
                                    Text(
                                        text = log,
                                        color = if (log.contains("PUB")) NeonCyan else if (log.contains("RECONNECTED")) NeonEmerald else CyberTextSecondary,
                                        fontSize = 10.5.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                // 📱 Standard Devices View
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Room Filter Tabs
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(roomFilters) { room ->
                            val isSelected = selectedRoom == room
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable {
                                        selectedRoom = room
                                        viewModel.phoneController.hapticTick()
                                    },
                                color = if (isSelected) NeonCyan.copy(alpha = 0.25f) else CyberDarkSurface,
                                border = BorderStroke(1.dp, if (isSelected) NeonCyan else CyberCardBorder)
                            ) {
                                Text(
                                    text = room,
                                    color = if (isSelected) NeonCyan else CyberTextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }

                    // Devices List / Grid
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(filteredDevices) { device ->
                            IotDeviceCardItem(device = device, viewModel = viewModel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TypePill(
    label: String,
    type: IotDeviceType,
    selectedType: IotDeviceType,
    onSelect: (IotDeviceType) -> Unit
) {
    val isSel = type == selectedType
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable { onSelect(type) },
        color = if (isSel) NeonCyan.copy(alpha = 0.25f) else CyberDarkSurface,
        border = BorderStroke(1.dp, if (isSel) NeonCyan else CyberCardBorder)
    ) {
        Text(
            text = label,
            color = if (isSel) NeonCyan else CyberTextMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun ScenePill(
    label: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() },
        color = accentColor.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f))
    ) {
        Text(
            text = label,
            color = accentColor,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun IotDeviceCardItem(
    device: SmartIotDevice,
    viewModel: InshakeViewModel
) {
    val icon = when (device.type) {
        IotDeviceType.SMART_LIGHT -> Icons.Default.Lightbulb
        IotDeviceType.SMART_TV -> Icons.Default.Tv
        IotDeviceType.THERMOSTAT -> Icons.Default.Air
        IotDeviceType.SMART_PLUG -> Icons.Default.Bolt
        IotDeviceType.SECURITY_CAM -> Icons.Default.Videocam
        IotDeviceType.SPEAKER -> Icons.Default.Speaker
    }

    val themeColor = when (device.type) {
        IotDeviceType.SMART_LIGHT -> NeonAmber
        IotDeviceType.SMART_TV -> NeonCyan
        IotDeviceType.THERMOSTAT -> NeonEmerald
        IotDeviceType.SMART_PLUG -> NeonPurple
        IotDeviceType.SECURITY_CAM -> NeonCoral
        IotDeviceType.SPEAKER -> NeonCyan
    }

    CyberCard(
        borderColor = if (device.isPoweredOn) themeColor else CyberCardBorder,
        glowColor = if (device.isPoweredOn) themeColor.copy(alpha = 0.15f) else Color.Transparent
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (device.isPoweredOn) themeColor.copy(alpha = 0.2f) else CyberDarkSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = icon, contentDescription = null, tint = if (device.isPoweredOn) themeColor else CyberTextMuted, modifier = Modifier.size(20.dp))
                    }

                    Column {
                        Text(device.name, color = CyberTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("${device.location} • ${device.ipAddress}", color = CyberTextMuted, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    NeonBadge(
                        text = if (device.isPoweredOn) "ONLINE" else "STANDBY",
                        color = if (device.isPoweredOn) NeonEmerald else CyberTextMuted
                    )

                    Switch(
                        checked = device.isPoweredOn,
                        onCheckedChange = { viewModel.toggleIotDevicePower(device.id) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CyberBlack,
                            checkedTrackColor = themeColor,
                            uncheckedThumbColor = CyberTextMuted,
                            uncheckedTrackColor = CyberDarkSurface
                        )
                    )

                    IconButton(
                        onClick = { viewModel.deleteIotDevice(device.id) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Remove Device",
                            tint = NeonCoral.copy(alpha = 0.7f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Custom Interactive Controls based on Device Type
            if (device.isPoweredOn) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = CyberDarkSurface,
                    border = BorderStroke(1.dp, CyberCardBorder)
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("STATUS: ${device.primaryValueStr}", color = themeColor, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            Text("MODE: ${device.secondaryValueStr}", color = CyberTextSecondary, fontSize = 11.sp)
                        }

                        // Level Adjustment Slider (Brightness / Volume / Temp)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("LEVEL / POWER REGULATION:", color = CyberTextMuted, fontSize = 10.sp)
                                Text("${device.levelValue}%", color = themeColor, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = device.levelValue.toFloat(),
                                onValueChange = { viewModel.updateIotDeviceLevel(device.id, it.toInt()) },
                                valueRange = 0f..100f,
                                colors = SliderDefaults.colors(
                                    thumbColor = themeColor,
                                    activeTrackColor = themeColor,
                                    inactiveTrackColor = CyberBlack
                                ),
                                modifier = Modifier.height(24.dp)
                            )
                        }

                        // Specific Device Action Buttons
                        when (device.type) {
                            IotDeviceType.SMART_LIGHT -> {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    ColorPalettePill("Cyan", NeonCyan) { viewModel.updateIotLightColor(device.id, "Cyan RGB", NeonCyan) }
                                    ColorPalettePill("Purple", NeonPurple) { viewModel.updateIotLightColor(device.id, "Purple RGB", NeonPurple) }
                                    ColorPalettePill("Amber", NeonAmber) { viewModel.updateIotLightColor(device.id, "Amber Warm", NeonAmber) }
                                    ColorPalettePill("Emerald", NeonEmerald) { viewModel.updateIotLightColor(device.id, "Emerald Green", NeonEmerald) }
                                }
                            }
                            IotDeviceType.THERMOSTAT -> {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedButton(
                                        onClick = { viewModel.adjustThermostatTemp(device.id, -1) },
                                        modifier = Modifier.height(30.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                    ) { Text("- 1°C", color = NeonCyan, fontSize = 11.sp) }

                                    OutlinedButton(
                                        onClick = { viewModel.adjustThermostatTemp(device.id, +1) },
                                        modifier = Modifier.height(30.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                    ) { Text("+ 1°C", color = NeonCyan, fontSize = 11.sp) }

                                    Text("HVAC: Cool Mode", color = NeonEmerald, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                }
                            }
                            IotDeviceType.SECURITY_CAM -> {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("🎥 LIVE 4K IP STREAM (FEED SIMULATOR)", color = NeonCoral, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(80.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(CyberBlack)
                                            .border(1.dp, NeonCoral.copy(alpha = 0.5f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(imageVector = Icons.Default.Videocam, contentDescription = null, tint = NeonCoral, modifier = Modifier.size(24.dp))
                                            Text("Perimeter Clear • Motion Sensors Armed", color = CyberTextSecondary, fontSize = 10.5.sp)
                                        }
                                    }
                                }
                            }
                            else -> {
                                Text("Wi-Fi Mesh Signal: ${device.signalStrengthDbm} dBm (Excellent)", color = CyberTextMuted, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorPalettePill(label: String, color: Color, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable { onClick() },
        color = color.copy(alpha = 0.2f),
        border = BorderStroke(1.dp, color)
    ) {
        Text(label, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
    }
}
