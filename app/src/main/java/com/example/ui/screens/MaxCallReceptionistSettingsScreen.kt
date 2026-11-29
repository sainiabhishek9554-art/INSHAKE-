package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneCallback
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system.max.telecom.MaxCallScreeningService
import com.example.system.max.telecom.MaxReceptionistSettings
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPurple

/**
 * Dedicated Full Screen Settings for MAX Call Receptionist Mode.
 * Manages:
 * 1. Receptionist Master Toggle (ON / OFF)
 * 2. Gender Selection for Voice Grammar (dunga / dungi)
 * 3. Custom Greeting Text Customization
 * 4. VIP Contact List Management (Add / Delete VIP numbers)
 * 5. Auto-Reject Spam Rules
 * 6. Default Action on No Response (Silence / Reject / Auto-Answer)
 * 7. Privacy & Transcript Controls
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaxCallReceptionistSettingsScreen(
    onNavigateBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val settingsManager = remember { MaxReceptionistSettings.getInstance(context) }
    val currentConfig by settingsManager.config.collectAsState()

    var isEnabled by remember(currentConfig) { mutableStateOf(currentConfig.isEnabled) }
    var defaultAction by remember(currentConfig) { mutableStateOf(currentConfig.defaultNoResponseAction) }
    var contactsOnly by remember(currentConfig) { mutableStateOf(currentConfig.contactsOnlyMode) }
    var autoRejectSpam by remember(currentConfig) { mutableStateOf(currentConfig.autoRejectSpam) }
    var gender by remember(currentConfig) { mutableStateOf(currentConfig.maxGender) }
    var greetingText by remember(currentConfig) { mutableStateOf(currentConfig.customGreetingText) }
    var keepTranscripts by remember(currentConfig) { mutableStateOf(currentConfig.keepTranscriptsToggle) }

    var newVipNumberInput by remember { mutableStateOf("") }
    var isCallScreeningRoleGranted by remember {
        mutableStateOf(MaxCallScreeningService.isCallScreeningRoleHeld(context))
    }

    val roleRequestLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        isCallScreeningRoleGranted = MaxCallScreeningService.isCallScreeningRoleHeld(context)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.PhoneCallback,
                            contentDescription = null,
                            tint = NeonCyan
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Call Receptionist Settings",
                            color = CyberTextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = CyberTextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CyberDarkSurface
                )
            )
        },
        containerColor = CyberDarkSurface
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // SECTION 1: MASTER TOGGLE
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF161F2E)),
                    border = BorderStroke(1.dp, if (isEnabled) NeonEmerald else Color(0xFF233044))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Call Receptionist Mode",
                                color = CyberTextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isEnabled)
                                    "ACTIVE - MAX will ask Boss before answering incoming calls"
                                else
                                    "DISABLED - Standard call ringing behavior",
                                color = if (isEnabled) NeonEmerald else CyberTextMuted,
                                fontSize = 11.5.sp
                            )
                        }
                        Switch(
                            checked = isEnabled,
                            onCheckedChange = {
                                isEnabled = it
                                settingsManager.updateConfig(currentConfig.copy(isEnabled = it))
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = NeonEmerald,
                                checkedTrackColor = NeonEmerald.copy(alpha = 0.3f)
                            )
                        )
                    }
                }
            }

            // SECTION 1.5: CALL SCREENING ROLE & TELECOM INTEGRATION STATUS
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF161F2E)),
                    border = BorderStroke(1.dp, if (isCallScreeningRoleGranted) NeonCyan.copy(alpha = 0.5f) else NeonAmber.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (isCallScreeningRoleGranted) Icons.Default.CheckCircle else Icons.Default.Security,
                                    contentDescription = null,
                                    tint = if (isCallScreeningRoleGranted) NeonCyan else NeonAmber
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Call Screening Role (Telecom)",
                                    color = CyberTextPrimary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = if (isCallScreeningRoleGranted)
                                    "ACTIVE - MAX intercepts & screens callers automatically"
                                else
                                    "REQUIRED - Grant Call Screening role for automatic caller identification",
                                color = if (isCallScreeningRoleGranted) NeonCyan else NeonAmber,
                                fontSize = 11.sp
                            )
                        }
                        if (!isCallScreeningRoleGranted) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    val intent = MaxCallScreeningService.createRequestRoleIntent(context)
                                    if (intent != null) {
                                        roleRequestLauncher.launch(intent)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonAmber,
                                    contentColor = Color.Black
                                ),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Grant Role", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // SECTION 2: GENDER GRAMMAR SELECTION
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF161F2E)),
                    border = BorderStroke(1.dp, Color(0xFF233044))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = NeonCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Voice Grammar Gender (Hindi Suffix)",
                                color = CyberTextPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Determines whether MAX speaks with male ('dunga') or female ('dungi') Hindi verbs.",
                            color = CyberTextMuted,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    gender = "DUNGA"
                                    settingsManager.updateConfig(currentConfig.copy(maxGender = "DUNGA"))
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (gender == "DUNGA") NeonCyan else Color(0xFF101622),
                                    contentColor = if (gender == "DUNGA") Color.Black else CyberTextPrimary
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Male (dunga)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = {
                                    gender = "DUNGI"
                                    settingsManager.updateConfig(currentConfig.copy(maxGender = "DUNGI"))
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (gender == "DUNGI") NeonCyan else Color(0xFF101622),
                                    contentColor = if (gender == "DUNGI") Color.Black else CyberTextPrimary
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Female (dungi)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // SECTION 3: GREETING CUSTOMIZATION
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF161F2E)),
                    border = BorderStroke(1.dp, Color(0xFF233044))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Edit, contentDescription = null, tint = NeonAmber)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Greeting Text Customization",
                                color = CyberTextPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Spoken aloud to callers when MAX answers on your behalf.",
                            color = CyberTextMuted,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = greetingText,
                            onValueChange = {
                                greetingText = it
                                settingsManager.updateConfig(currentConfig.copy(customGreetingText = it))
                            },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            maxLines = 4,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonAmber,
                                unfocusedBorderColor = Color(0xFF233044),
                                focusedTextColor = CyberTextPrimary,
                                unfocusedTextColor = CyberTextPrimary
                            )
                        )
                    }
                }
            }

            // SECTION 4: VIP CONTACT LIST
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF161F2E)),
                    border = BorderStroke(1.dp, Color(0xFF233044))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = NeonAmber)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "VIP Contact Whitelist",
                                color = CyberTextPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Calls from VIP contacts always trigger high-priority Boss prompts.",
                            color = CyberTextMuted,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        // Add VIP Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = newVipNumberInput,
                                onValueChange = { newVipNumberInput = it },
                                placeholder = { Text("+919876543210 or Rahul", fontSize = 11.sp, color = CyberTextMuted) },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = Color(0xFF233044)
                                )
                            )
                            Button(
                                onClick = {
                                    if (newVipNumberInput.isNotBlank()) {
                                        settingsManager.addVipNumber(newVipNumberInput)
                                        newVipNumberInput = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = Color.Black),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add VIP")
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // VIP List Items
                        if (currentConfig.vipWhitelistNumbers.isEmpty()) {
                            Text("No VIP contacts added yet.", color = CyberTextMuted, fontSize = 11.sp)
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                currentConfig.vipWhitelistNumbers.forEach { vipNumber ->
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF101622)),
                                        border = BorderStroke(1.dp, Color(0xFF233044))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.Person, contentDescription = null, tint = NeonCyan)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(vipNumber, color = CyberTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                            IconButton(onClick = { settingsManager.removeVipNumber(vipNumber) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Remove", tint = Color(0xFFFF5252))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // SECTION 5: AUTO-REJECT SPAM & NO RESPONSE RULES
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF161F2E)),
                    border = BorderStroke(1.dp, Color(0xFF233044))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Block, contentDescription = null, tint = Color(0xFFFF5252))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Auto-Reject Spam & Screening Rules",
                                color = CyberTextPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))

                        // Auto-Reject Spam Switch
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Auto-Reject Known Spam Numbers", color = CyberTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text("Automatically declines flagged telemarketers.", color = CyberTextMuted, fontSize = 10.5.sp)
                            }
                            Switch(
                                checked = autoRejectSpam,
                                onCheckedChange = {
                                    autoRejectSpam = it
                                    settingsManager.updateConfig(currentConfig.copy(autoRejectSpam = it))
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Contacts Only Switch
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Contacts-Only Screening Mode", color = CyberTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text("Silences ringer for non-saved unknown numbers.", color = CyberTextMuted, fontSize = 10.5.sp)
                            }
                            Switch(
                                checked = contactsOnly,
                                onCheckedChange = {
                                    contactsOnly = it
                                    settingsManager.updateConfig(currentConfig.copy(contactsOnlyMode = it))
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Default No Response Action Selector
                        Text("Default Action when Boss Doesn't Respond (8s)", color = CyberTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("SILENCE", "REJECT", "AUTO_ANSWER").forEach { act ->
                                Button(
                                    onClick = {
                                        defaultAction = act
                                        settingsManager.updateConfig(currentConfig.copy(defaultNoResponseAction = act))
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (defaultAction == act) NeonAmber else Color(0xFF101622),
                                        contentColor = if (defaultAction == act) Color.Black else CyberTextPrimary
                                    ),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(act, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // SECTION 6: PRIVACY CONTROLS
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF161F2E)),
                    border = BorderStroke(1.dp, Color(0xFF233044))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Keep Full Call Transcripts", color = CyberTextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "OFF by default for privacy (stores text summaries only).",
                                color = CyberTextMuted,
                                fontSize = 10.5.sp
                            )
                        }
                        Switch(
                            checked = keepTranscripts,
                            onCheckedChange = {
                                keepTranscripts = it
                                settingsManager.updateConfig(currentConfig.copy(keepTranscriptsToggle = it))
                            }
                        )
                    }
                }
            }
        }
    }
}
