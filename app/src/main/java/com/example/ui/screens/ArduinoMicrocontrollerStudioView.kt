package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ElectricalServices
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.UsbOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.arduino.ArduinoSketch
import com.example.data.arduino.ArduinoTemplateRepository
import com.example.data.arduino.MicrocontrollerFamily
import com.example.data.arduino.MotionGestureClass
import com.example.data.arduino.SensorCategory
import com.example.data.arduino.UsbBaudRate
import com.example.system.arduino.ArduinoUsbHardwareBridge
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
import kotlinx.coroutines.launch

@Composable
fun ArduinoMicrocontrollerStudioView(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val selectedBoard by ArduinoUsbHardwareBridge.selectedBoard.collectAsState()
    val selectedBaudRate by ArduinoUsbHardwareBridge.selectedBaudRate.collectAsState()
    val isUsbConnected by ArduinoUsbHardwareBridge.isUsbConnected.collectAsState()
    val activeSketch by ArduinoUsbHardwareBridge.activeSketch.collectAsState()
    val savedSketches by ArduinoUsbHardwareBridge.savedSketches.collectAsState()
    val flashingState by ArduinoUsbHardwareBridge.flashingState.collectAsState()
    val serialLogs by ArduinoUsbHardwareBridge.serialLogs.collectAsState()

    val liveImu by ArduinoUsbHardwareBridge.liveImu.collectAsState()
    val liveEnv by ArduinoUsbHardwareBridge.liveEnvironment.collectAsState()
    val liveDist by ArduinoUsbHardwareBridge.liveDistance.collectAsState()
    val liveBio by ArduinoUsbHardwareBridge.liveBiometric.collectAsState()
    val liveActuators by ArduinoUsbHardwareBridge.liveActuators.collectAsState()
    val pinStates by ArduinoUsbHardwareBridge.pinStates.collectAsState()
    val brainModel by ArduinoUsbHardwareBridge.brainModel.collectAsState()
    val isRecordingGesture by ArduinoUsbHardwareBridge.isRecordingGesture.collectAsState()
    val recordingClassId by ArduinoUsbHardwareBridge.recordingGestureClassId.collectAsState()

    val scopeCh1 by ArduinoUsbHardwareBridge.scopeWaveformCh1.collectAsState()
    val scopeCh2 by ArduinoUsbHardwareBridge.scopeWaveformCh2.collectAsState()
    val scopeCh3 by ArduinoUsbHardwareBridge.scopeWaveformCh3.collectAsState()

    var activeTab by remember { mutableStateOf("IDE") } // IDE, BRAIN_MOTION, SENSORS, ACTUATORS, PINOUT, SERIAL
    var editableCode by remember(activeSketch.id, activeSketch.codeContent) { mutableStateOf(activeSketch.codeContent) }
    var serialCmdInput by remember { mutableStateOf("") }
    var isAiDialogOpen by remember { mutableStateOf(false) }
    var aiPromptInput by remember { mutableStateOf("") }
    var isAiGenerating by remember { mutableStateOf(false) }
    var isNewSketchDialogOpen by remember { mutableStateOf(false) }
    var newSketchTitle by remember { mutableStateOf("") }

    val serialListState = rememberLazyListState()

    LaunchedEffect(serialLogs.size) {
        if (serialLogs.isNotEmpty() && activeTab == "SERIAL") {
            serialListState.animateScrollToItem(serialLogs.size - 1)
        }
    }

    // AI Code Generation Dialog
    if (isAiDialogOpen) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { isAiDialogOpen = false }) {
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
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                        Text("GEMINI ARDUINO CODE ARCHITECT", color = NeonCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }

                    Text("Describe any sensor, actuator, or microcontroller algorithm to generate complete C++ Arduino firmware:", color = CyberTextSecondary, fontSize = 11.sp)

                    OutlinedTextField(
                        value = aiPromptInput,
                        onValueChange = { aiPromptInput = it },
                        placeholder = { Text("e.g. Read MPU6050 & HC-SR04, trigger servo if distance < 20cm, stream JSON over Serial", color = CyberTextMuted, fontSize = 11.sp) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = CyberCardBorder,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { isAiDialogOpen = false }, modifier = Modifier.weight(1f)) {
                            Text("CANCEL", color = CyberTextMuted, fontSize = 11.sp)
                        }

                        Button(
                            onClick = {
                                if (aiPromptInput.isNotBlank()) {
                                    isAiGenerating = true
                                    scope.launch {
                                        val prompt = "Write a complete, high-quality Arduino C++ sketch (.ino) for ${selectedBoard.displayName}. Requirements: $aiPromptInput. Include all necessary #include libraries, setup(), loop(), and clear comments."
                                        val generated = viewModel.generateAiArduinoCode(prompt)
                                        editableCode = generated
                                        ArduinoUsbHardwareBridge.updateActiveSketchCode(generated)
                                        isAiGenerating = false
                                        isAiDialogOpen = false
                                        aiPromptInput = ""
                                        Toast.makeText(context, "Arduino Code Generated Successfully!", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            enabled = !isAiGenerating,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                        ) {
                            if (isAiGenerating) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = CyberBlack, strokeWidth = 2.dp)
                            } else {
                                Text("GENERATE", color = CyberBlack, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBlack)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // TOP HEADER BAR: Board Selector & USB Connection Engine
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = CyberDarkSurface,
            border = BorderStroke(1.dp, CyberCardBorder)
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isUsbConnected) NeonEmerald.copy(alpha = 0.2f) else NeonCyan.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isUsbConnected) Icons.Default.Usb else Icons.Default.Memory,
                                contentDescription = null,
                                tint = if (isUsbConnected) NeonEmerald else NeonCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("ARDUINO & MICROCONTROLLER STUDIO", color = NeonCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                NeonBadge(
                                    text = if (isUsbConnected) "USB OTG ONLINE" else "SIMULATOR READY",
                                    color = if (isUsbConnected) NeonEmerald else NeonAmber
                                )
                            }
                            Text(
                                text = "${selectedBoard.displayName} • ${selectedBoard.architecture} • ${selectedBaudRate.rate} baud",
                                color = CyberTextMuted,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    // Connect/Disconnect Action Button
                    Button(
                        onClick = {
                            ArduinoUsbHardwareBridge.toggleUsbConnection()
                            viewModel.phoneController.hapticTick()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = if (isUsbConnected) NeonEmerald else NeonCyan),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = if (isUsbConnected) Icons.Default.Check else Icons.Default.Usb,
                            contentDescription = null,
                            tint = CyberBlack,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isUsbConnected) "CONNECTED" else "CONNECT USB",
                            color = CyberBlack,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Board Selection Chips
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    items(MicrocontrollerFamily.values()) { board ->
                        val isSel = board == selectedBoard
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    ArduinoUsbHardwareBridge.setBoard(board)
                                    viewModel.phoneController.hapticTick()
                                },
                            color = if (isSel) NeonCyan.copy(alpha = 0.25f) else CyberBlack,
                            border = BorderStroke(1.dp, if (isSel) NeonCyan else CyberCardBorder)
                        ) {
                            Text(
                                text = board.displayName,
                                color = if (isSel) NeonCyan else CyberTextSecondary,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }

        // NAVIGATION MODE TABS (6 Powerhouse Tabs)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val navTabs = listOf(
                Triple("IDE", "💻 IDE", NeonCyan),
                Triple("BRAIN_MOTION", "🧠 Brain", NeonEmerald),
                Triple("SENSORS", "📟 Sensors", NeonAmber),
                Triple("ACTUATORS", "🕹️ Actuators", NeonPurple),
                Triple("PINOUT", "🎛️ Pins", NeonCyan),
                Triple("SERIAL", "📡 Monitor", NeonCoral)
            )

            navTabs.forEach { (key, label, accent) ->
                val isSel = activeTab == key
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            activeTab = key
                            viewModel.phoneController.hapticTick()
                        }
                        .testTag("arduino_tab_$key"),
                    color = if (isSel) accent.copy(alpha = 0.22f) else CyberDarkSurface,
                    border = BorderStroke(1.dp, if (isSel) accent else CyberCardBorder)
                ) {
                    Text(
                        text = label,
                        color = if (isSel) accent else CyberTextSecondary,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 6.dp),
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // MAIN CONTENT AREA BASED ON TAB
        when (activeTab) {
            "IDE" -> {
                // ==================== TAB 1: CODE IDE & FLASHING ====================
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Sketch Selector & Action Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(savedSketches) { sk ->
                                val isSel = sk.id == activeSketch.id
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            ArduinoUsbHardwareBridge.selectSketch(sk)
                                            editableCode = sk.codeContent
                                        },
                                    color = if (isSel) NeonCyan.copy(alpha = 0.2f) else CyberDarkSurface,
                                    border = BorderStroke(1.dp, if (isSel) NeonCyan else CyberCardBorder)
                                ) {
                                    Text(
                                        text = sk.title,
                                        color = if (isSel) NeonCyan else CyberTextSecondary,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // AI Assist Button
                        Button(
                            onClick = { isAiDialogOpen = true },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("AI ARCHITECT", color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Flashing Progress Indicator Bar
                    if (flashingState.isFlashing || flashingState.stage == "COMPLETE") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = CyberDarkSurface,
                            border = BorderStroke(1.dp, if (flashingState.stage == "COMPLETE") NeonEmerald else NeonAmber)
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("USB BOOTLOADER FLASHING: ${flashingState.stage}", color = NeonAmber, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                    Text("${(flashingState.progressPercent * 100).toInt()}%", color = NeonCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                                LinearProgressIndicator(
                                    progress = { flashingState.progressPercent },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp)),
                                    color = if (flashingState.stage == "COMPLETE") NeonEmerald else NeonAmber,
                                    trackColor = CyberBlack
                                )
                                Text(flashingState.logOutput, color = CyberTextMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace, maxLines = 2)
                            }
                        }
                    }

                    // Quick Snippets Bar
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        val snippets = listOf(
                            "pinMode(13, OUTPUT);" to "pinMode(13, OUTPUT);\n",
                            "digitalWrite(13, HIGH);" to "digitalWrite(13, HIGH);\n",
                            "analogRead(A0)" to "int val = analogRead(A0);\n",
                            "Serial.println()" to "Serial.println(\"DATA\");\n",
                            "Wire.begin()" to "Wire.begin();\n",
                            "Servo.attach()" to "servo.attach(9);\nservo.write(90);\n",
                            "MPU6050.read()" to "sensors_event_t a, g, temp;\nmpu.getEvent(&a, &g, &temp);\n"
                        )
                        items(snippets) { (label, snippet) ->
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable {
                                        editableCode += "\n$snippet"
                                        ArduinoUsbHardwareBridge.updateActiveSketchCode(editableCode)
                                    },
                                color = CyberDarkSurface,
                                border = BorderStroke(1.dp, CyberCardBorder)
                            ) {
                                Text(
                                    text = "+ $label",
                                    color = NeonCyan,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    // Code Editor
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = CyberBlack,
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f))
                    ) {
                        OutlinedTextField(
                            value = editableCode,
                            onValueChange = {
                                editableCode = it
                                ArduinoUsbHardwareBridge.updateActiveSketchCode(it)
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("arduino_code_editor"),
                            textStyle = androidx.compose.ui.text.TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.5.sp,
                                color = CyberTextPrimary,
                                lineHeight = 16.sp
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedContainerColor = CyberBlack,
                                unfocusedContainerColor = CyberBlack
                            )
                        )
                    }

                    // Bottom Action Bar: Compile & Flash Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                ArduinoUsbHardwareBridge.compileSketch { success, msg ->
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f).height(40.dp),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, NeonCyan)
                        ) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("COMPILE / VERIFY", color = NeonCyan, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }

                        Button(
                            onClick = {
                                ArduinoUsbHardwareBridge.flashSketchToUsb { success, msg ->
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f).height(40.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald)
                        ) {
                            Icon(imageVector = Icons.Default.Bolt, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("FLASH VIA USB OTG", color = CyberBlack, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }

            "BRAIN_MOTION" -> {
                // ==================== TAB 2: TINYML NEURAL BRAIN & MOTION TRAINING ====================
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Neural Brain Status Banner
                    CyberCard(borderColor = NeonEmerald) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(imageVector = Icons.Default.Psychology, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(20.dp))
                                    Text("TINYML EMBEDDED MOTION BRAIN", color = NeonEmerald, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }
                                NeonBadge(
                                    text = if (brainModel.isTraining) "TRAINING..." else "ACCURACY: ${String.format(java.util.Locale.US, "%.1f", brainModel.accuracyPercent)}%",
                                    color = if (brainModel.isTraining) NeonAmber else NeonEmerald
                                )
                            }

                            Text("Train a quantized on-device neural network to recognize 6 physical motion gestures using real IMU/accelerometer telemetry. Export directly to C++ Arduino firmware (`model.h`).", color = CyberTextSecondary, fontSize = 10.5.sp)

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        ArduinoUsbHardwareBridge.trainTinyMlBrain { success ->
                                            Toast.makeText(context, "TinyML Neural Model Trained!", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    enabled = !brainModel.isTraining,
                                    modifier = Modifier.weight(1.2f).height(38.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald)
                                ) {
                                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (brainModel.isTraining) "TRAINING EPOCH ${brainModel.currentEpoch}..." else "TRAIN NEURAL BRAIN", color = CyberBlack, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                }

                                OutlinedButton(
                                    onClick = {
                                        ArduinoUsbHardwareBridge.exportModelToActiveSketch()
                                        Toast.makeText(context, "Injected model.h into sketch!", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.weight(1f).height(38.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, NeonCyan)
                                ) {
                                    Icon(imageVector = Icons.Default.Code, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("EXPORT model.h", color = NeonCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Live Inference Meter (What gesture the microcontroller / phone detects right now!)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = CyberDarkSurface,
                        border = BorderStroke(1.dp, NeonCyan)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("LIVE INFERENCE PREDICTION:", color = CyberTextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                Text(brainModel.activeInferenceClass, color = NeonCyan, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text("CONFIDENCE", color = CyberTextMuted, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                                Text("${(brainModel.activeInferenceConfidence * 100).toInt()}%", color = NeonEmerald, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Loss & Epoch History Visualizer Curve
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = CyberBlack,
                        border = BorderStroke(1.dp, CyberCardBorder)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                            val w = size.width
                            val h = size.height
                            val losses = brainModel.lossHistory
                            if (losses.size >= 2) {
                                val stepX = w / (losses.size - 1)
                                val path = Path()
                                losses.forEachIndexed { i, loss ->
                                    val x = i * stepX
                                    val y = (loss.coerceIn(0f, 1f)) * h
                                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                }
                                drawPath(path, color = NeonEmerald, style = Stroke(width = 2.dp.toPx()))
                            }
                        }
                    }

                    // Gesture Dataset Classes List & Recording
                    Text("GESTURE MOTION DATASET (${brainModel.gestureClasses.size} CLASSES):", color = NeonCyan, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        brainModel.gestureClasses.forEach { gClass ->
                            val isRec = isRecordingGesture && recordingClassId == gClass.id
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                color = if (isRec) NeonCoral.copy(alpha = 0.15f) else CyberDarkSurface,
                                border = BorderStroke(1.dp, if (isRec) NeonCoral else CyberCardBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(gClass.emoji, fontSize = 20.sp)
                                        Column {
                                            Text(gClass.name, color = CyberTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            Text("${gClass.recordedSamples.size} recorded sample runs • ${gClass.triggerAction}", color = CyberTextMuted, fontSize = 10.sp)
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            if (isRec) {
                                                ArduinoUsbHardwareBridge.stopRecordingGesture()
                                            } else {
                                                ArduinoUsbHardwareBridge.startRecordingGesture(gClass.id)
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = if (isRec) NeonCoral else NeonCyan),
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.FiberManualRecord, contentDescription = null, tint = CyberBlack, modifier = Modifier.size(12.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (isRec) "RECORDING..." else "RECORD", color = CyberBlack, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "SENSORS" -> {
                // ==================== TAB 3: SENSORS & REAL-TIME PLOTTER ====================
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Multi-Channel Real-time Oscilloscope Plotter Canvas
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = CyberBlack,
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.7f))
                    ) {
                        Column(modifier = Modifier.padding(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("USB MULTI-CHANNEL OSCILLOSCOPE (LIVE)", color = NeonCyan, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("CH1: AX (Cyan)", color = NeonCyan, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                                    Text("CH2: AY (Emerald)", color = NeonEmerald, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                                    Text("CH3: DIST (Amber)", color = NeonAmber, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                                }
                            }

                            Canvas(modifier = Modifier.fillMaxSize().padding(top = 4.dp)) {
                                val w = size.width
                                val h = size.height
                                val midY = h / 2

                                // Grid lines
                                drawLine(Color(0xFF003B46).copy(alpha = 0.5f), Offset(0f, midY), Offset(w, midY), strokeWidth = 1f)
                                drawLine(Color(0xFF003B46).copy(alpha = 0.3f), Offset(0f, h * 0.25f), Offset(w, h * 0.25f), strokeWidth = 1f)
                                drawLine(Color(0xFF003B46).copy(alpha = 0.3f), Offset(0f, h * 0.75f), Offset(w, h * 0.75f), strokeWidth = 1f)

                                // Draw CH1
                                if (scopeCh1.size >= 2) {
                                    val step = w / (scopeCh1.size - 1)
                                    val p1 = Path()
                                    scopeCh1.forEachIndexed { i, v ->
                                        val x = i * step
                                        val y = (midY - (v * 12f)).coerceIn(2f, h - 2f)
                                        if (i == 0) p1.moveTo(x, y) else p1.lineTo(x, y)
                                    }
                                    drawPath(p1, color = NeonCyan, style = Stroke(width = 2.dp.toPx()))
                                }

                                // Draw CH2
                                if (scopeCh2.size >= 2) {
                                    val step = w / (scopeCh2.size - 1)
                                    val p2 = Path()
                                    scopeCh2.forEachIndexed { i, v ->
                                        val x = i * step
                                        val y = (midY - (v * 12f)).coerceIn(2f, h - 2f)
                                        if (i == 0) p2.moveTo(x, y) else p2.lineTo(x, y)
                                    }
                                    drawPath(p2, color = NeonEmerald, style = Stroke(width = 2.dp.toPx()))
                                }

                                // Draw CH3
                                if (scopeCh3.size >= 2) {
                                    val step = w / (scopeCh3.size - 1)
                                    val p3 = Path()
                                    scopeCh3.forEachIndexed { i, v ->
                                        val x = i * step
                                        val y = (midY - (v * 8f)).coerceIn(2f, h - 2f)
                                        if (i == 0) p3.moveTo(x, y) else p3.lineTo(x, y)
                                    }
                                    drawPath(p3, color = NeonAmber, style = Stroke(width = 1.5.dp.toPx()))
                                }
                            }
                        }
                    }

                    // Live Sensor Cards Grid
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // 1. MPU-6050 Motion Sensor
                        CyberCard(borderColor = NeonCyan) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("🧭 MPU6050 6-AXIS IMU MOTION", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                    Text("I2C 0x68 @ 400kHz", color = CyberTextMuted, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("ACCEL: X=${String.format(java.util.Locale.US, "%.2f", liveImu.accelX)} Y=${String.format(java.util.Locale.US, "%.2f", liveImu.accelY)} Z=${String.format(java.util.Locale.US, "%.2f", liveImu.accelZ)} m/s²", color = CyberTextPrimary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("PITCH: ${liveImu.pitchDeg.toInt()}°", color = NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text("ROLL: ${liveImu.rollDeg.toInt()}°", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text("YAW: ${liveImu.yawDeg.toInt()}°", color = NeonAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text("TEMP: ${liveImu.tempC.toInt()}°C", color = CyberTextSecondary, fontSize = 11.sp)
                                }
                            }
                        }

                        // 2. BME280 Environmental Sensor
                        CyberCard(borderColor = NeonEmerald) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("🌡️ BME280 CLIMATE & BAROMETER", color = NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                    Text("I2C 0x76", color = CyberTextMuted, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("TEMP: ${String.format(java.util.Locale.US, "%.1f", liveEnv.tempC)} °C", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text("HUMIDITY: ${String.format(java.util.Locale.US, "%.1f", liveEnv.humidityPercent)} %", color = NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text("PRESS: ${liveEnv.pressureHpa.toInt()} hPa", color = NeonAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // 3. HC-SR04 & VL53L0X Distance
                        CyberCard(borderColor = NeonAmber) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("📡 HC-SR04 SONAR & VL53L0X TOF LIDAR", color = NeonAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                    Text("GPIO 9/10 + I2C", color = CyberTextMuted, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("DISTANCE: ${String.format(java.util.Locale.US, "%.1f", liveDist.ultrasonicCm)} cm", color = NeonAmber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text("TOF: ${liveDist.tofLidarMm} mm", color = NeonCyan, fontSize = 11.sp)
                                    Text(if (liveDist.pirMotionDetected) "🚨 MOTION DETECTED" else "CLEAR", color = if (liveDist.pirMotionDetected) NeonCoral else NeonEmerald, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // 4. MAX30102 Biometric Sensor
                        CyberCard(borderColor = NeonPurple) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("💓 MAX30102 BIOMETRIC PULSE OXIMETER", color = NeonPurple, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                    Text("I2C 0x57", color = CyberTextMuted, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("PULSE: ${liveBio.bpmHeartRate} BPM", color = NeonCoral, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text("SPO2: ${liveBio.spo2Percent} %", color = NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text("EMG: ${String.format(java.util.Locale.US, "%.2f", liveBio.emgMusclePotentialMv)} mV", color = NeonPurple, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }

            "ACTUATORS" -> {
                // ==================== TAB 4: ACTUATORS & HARDWARE CONTROL ====================
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. Dual Servo Motor Controls
                    CyberCard(borderColor = NeonPurple) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("🤖 DUAL SERVO CONTROLLER (0° - 180°)", color = NeonPurple, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)

                            // Servo 1
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("SERVO 1 (Pin 9 / Base):", color = CyberTextSecondary, fontSize = 10.5.sp)
                                Text("${liveActuators.servo1Angle}°", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = liveActuators.servo1Angle.toFloat(),
                                onValueChange = { ArduinoUsbHardwareBridge.updateServo1Angle(it.toInt()) },
                                valueRange = 0f..180f,
                                colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan, inactiveTrackColor = CyberBlack),
                                modifier = Modifier.height(24.dp)
                            )

                            // Servo 2
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("SERVO 2 (Pin 10 / Arm):", color = CyberTextSecondary, fontSize = 10.5.sp)
                                Text("${liveActuators.servo2Angle}°", color = NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = liveActuators.servo2Angle.toFloat(),
                                onValueChange = { ArduinoUsbHardwareBridge.updateServo2Angle(it.toInt()) },
                                valueRange = 0f..180f,
                                colors = SliderDefaults.colors(thumbColor = NeonEmerald, activeTrackColor = NeonEmerald, inactiveTrackColor = CyberBlack),
                                modifier = Modifier.height(24.dp)
                            )
                        }
                    }

                    // 2. DC Motor PWM H-Bridge
                    CyberCard(borderColor = NeonCyan) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("⚡ L298N DUAL DC MOTOR SPEED REGULATOR", color = NeonCyan, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                Text("PWM: ${liveActuators.dcMotor1Pwm} / 255", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = liveActuators.dcMotor1Pwm.toFloat(),
                                onValueChange = { ArduinoUsbHardwareBridge.updateDcMotorsPwm(it.toInt()) },
                                valueRange = 0f..255f,
                                colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan, inactiveTrackColor = CyberBlack),
                                modifier = Modifier.height(24.dp)
                            )
                        }
                    }

                    // 3. WS2812B NeoPixel Strip
                    CyberCard(borderColor = NeonAmber) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("🌈 WS2812B NEOPIXEL RGB MATRIX", color = NeonAmber, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                val colors = listOf(0xFF00E5FF to "CYAN", 0xFF00E676 to "EMERALD", 0xFFFF0055 to "CORAL", 0xFFFFD600 to "GOLD", 0xFF7C4DFF to "PURPLE")
                                colors.forEach { (hex, label) ->
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { ArduinoUsbHardwareBridge.updateNeoPixelColor(hex) },
                                        color = Color(hex),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                                    ) {
                                        Text(label, color = Color.Black, fontSize = 8.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 6.dp))
                                    }
                                }
                            }
                        }
                    }

                    // 4. SSD1306 OLED Virtual Preview
                    CyberCard(borderColor = CyberCardBorder) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("📟 SSD1306 128x64 OLED DISPLAY BUFFER", color = CyberTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(70.dp),
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF001122),
                                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = liveActuators.oledScreenText,
                                    color = NeonCyan,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(8.dp),
                                    lineHeight = 14.sp
                                )
                            }
                        }
                    }
                }
            }

            "PINOUT" -> {
                // ==================== TAB 5: PINOUT & BREADBOARD ====================
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("VIRTUAL BREADBOARD & PIN MATRIX (${selectedBoard.displayName}):", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        pinStates.forEach { pin ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        ArduinoUsbHardwareBridge.toggleDigitalPin(pin.pinNumber)
                                        viewModel.phoneController.hapticTick()
                                    },
                                color = if (pin.digitalValue) NeonCyan.copy(alpha = 0.15f) else CyberDarkSurface,
                                border = BorderStroke(1.dp, if (pin.digitalValue) NeonCyan else CyberCardBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(if (pin.digitalValue) NeonEmerald else CyberTextMuted)
                                        )
                                        Text(pin.label, color = CyberTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            text = if (pin.isAnalog) "ADC: ${pin.analogValue}" else if (pin.isPwm) "PWM: ${pin.analogValue}" else (if (pin.digitalValue) "HIGH (1)" else "LOW (0)"),
                                            color = if (pin.digitalValue) NeonEmerald else CyberTextSecondary,
                                            fontSize = 10.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        Text(
                                            text = "${String.format(java.util.Locale.US, "%.2f", pin.voltage)}V",
                                            color = NeonCyan,
                                            fontSize = 11.sp,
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

            "SERIAL" -> {
                // ==================== TAB 6: USB SERIAL MONITOR ====================
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Top controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("USB SERIAL CONSOLE (@ ${selectedBaudRate.rate} BAUD)", color = NeonCoral, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { ArduinoUsbHardwareBridge.clearSerialLogs() },
                                modifier = Modifier.height(28.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                border = BorderStroke(1.dp, CyberCardBorder)
                            ) {
                                Text("CLEAR", color = CyberTextMuted, fontSize = 9.sp)
                            }

                            OutlinedButton(
                                onClick = { ArduinoUsbHardwareBridge.sendSerialCommand("RESET") },
                                modifier = Modifier.height(28.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                border = BorderStroke(1.dp, NeonCoral)
                            ) {
                                Text("DTR RESET", color = NeonCoral, fontSize = 9.sp)
                            }
                        }
                    }

                    // Terminal Window
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = CyberBlack,
                        border = BorderStroke(1.dp, NeonCoral.copy(alpha = 0.6f))
                    ) {
                        LazyColumn(
                            state = serialListState,
                            modifier = Modifier.fillMaxSize().padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(serialLogs) { log ->
                                val color = when (log.direction) {
                                    "TX" -> NeonCyan
                                    "RX" -> NeonEmerald
                                    "FLASH" -> NeonAmber
                                    else -> CyberTextSecondary
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(log.timestamp, color = CyberTextMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                                    Text("[${log.direction}]", color = color, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                    Text(log.content, color = if (log.isError) NeonCoral else color, fontSize = 10.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // Command Sender Input
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = serialCmdInput,
                            onValueChange = { serialCmdInput = it },
                            placeholder = { Text("Send Serial Command...", color = CyberTextMuted, fontSize = 10.5.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCoral,
                                unfocusedBorderColor = CyberCardBorder,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            )
                        )

                        Button(
                            onClick = {
                                if (serialCmdInput.isNotBlank()) {
                                    ArduinoUsbHardwareBridge.sendSerialCommand(serialCmdInput)
                                    serialCmdInput = ""
                                }
                            },
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCoral)
                        ) {
                            Text("SEND", color = CyberBlack, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }
    }
}
