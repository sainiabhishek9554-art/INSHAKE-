package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.FormatAlignLeft
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.arduino.ArduinoLibrary
import com.example.data.arduino.ArduinoSketch
import com.example.data.arduino.ArduinoTemplateRepository
import com.example.data.arduino.LibraryCategory
import com.example.data.arduino.MicrocontrollerFamily
import com.example.data.arduino.UsbBaudRate
import com.example.system.arduino.ArduinoUsbHardwareBridge
import com.example.ui.InshakeViewModel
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

/**
 * Dedicated Arduino C++ Code Editor Tab for Hacker Deck
 */
@Composable
fun HackerDeckArduinoIdeView(
    viewModel: InshakeViewModel,
    onOpenLibraryManager: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()

    val activeSketch by ArduinoUsbHardwareBridge.activeSketch.collectAsState()
    val savedSketches by ArduinoUsbHardwareBridge.savedSketches.collectAsState()
    val selectedBoard by ArduinoUsbHardwareBridge.selectedBoard.collectAsState()
    val isUsbConnected by ArduinoUsbHardwareBridge.isUsbConnected.collectAsState()
    val selectedBaud by ArduinoUsbHardwareBridge.selectedBaudRate.collectAsState()
    val flashingState by ArduinoUsbHardwareBridge.flashingState.collectAsState()
    val serialLogs by ArduinoUsbHardwareBridge.serialLogs.collectAsState()

    val userSnippets by ArduinoUsbHardwareBridge.userSnippets.collectAsState()
    val pinStates by ArduinoUsbHardwareBridge.pinStates.collectAsState()
    var showQuickInsertPanel by remember { mutableStateOf(true) }
    var insertPanelTab by remember { mutableStateOf(0) } // 0 = Standard, 1 = Pinouts, 2 = Custom
    var customSnippetName by remember { mutableStateOf("") }

    var showNewSketchDialog by remember { mutableStateOf(false) }
    var showTemplatesDialog by remember { mutableStateOf(false) }
    var newSketchTitle by remember { mutableStateOf("") }
    var showBoardSelector by remember { mutableStateOf(false) }
    var showBaudSelector by remember { mutableStateOf(false) }
    var isAiGenerating by remember { mutableStateOf(false) }
    var codeText by remember(activeSketch.id, activeSketch.codeContent) {
        mutableStateOf(activeSketch.codeContent)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag("hacker_arduino_ide_root")
    ) {
        // Top Action Bar & Hardware Status
        Surface(
            color = CyberDarkSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, CyberCardBorder),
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
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = NeonCyan.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "💻 C++ IDE",
                                color = NeonCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        // Active Sketch Title Chip
                        Text(
                            text = activeSketch.title,
                            color = CyberTextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Open Library Manager Button
                        Surface(
                            onClick = onOpenLibraryManager,
                            shape = RoundedCornerShape(8.dp),
                            color = NeonPurple.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, NeonPurple)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LibraryBooks,
                                    contentDescription = "Libraries",
                                    tint = NeonPurple,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Libraries",
                                    color = NeonPurple,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        // New Sketch
                        IconButton(
                            onClick = { showNewSketchDialog = true },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "New Sketch",
                                tint = NeonEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Board & USB-OTG Status Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Board selector chip
                    Surface(
                        onClick = { showBoardSelector = !showBoardSelector },
                        shape = RoundedCornerShape(6.dp),
                        color = CyberCardSurface,
                        border = BorderStroke(1.dp, if (showBoardSelector) NeonCyan else CyberCardBorder)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeveloperBoard,
                                contentDescription = "Board",
                                tint = NeonCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = selectedBoard.displayName,
                                color = NeonCyan,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    // Baud Rate chip
                    Surface(
                        onClick = { showBaudSelector = !showBaudSelector },
                        shape = RoundedCornerShape(6.dp),
                        color = CyberCardSurface,
                        border = BorderStroke(1.dp, CyberCardBorder)
                    ) {
                        Text(
                            text = "${selectedBaud.rate} baud",
                            color = NeonAmber,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }

                    // USB Connection status
                    Surface(
                        onClick = { ArduinoUsbHardwareBridge.toggleUsbConnection() },
                        shape = RoundedCornerShape(6.dp),
                        color = if (isUsbConnected) NeonEmerald.copy(alpha = 0.2f) else CyberCardSurface,
                        border = BorderStroke(1.dp, if (isUsbConnected) NeonEmerald else CyberCardBorder)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(if (isUsbConnected) NeonEmerald else Color.Gray, CircleShape)
                            )
                            Text(
                                text = if (isUsbConnected) "USB LINKED" else "USB OTG",
                                color = if (isUsbConnected) NeonEmerald else CyberTextSecondary,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Board Selector Dropdown Strip
                if (showBoardSelector) {
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(MicrocontrollerFamily.values()) { board ->
                            val isSel = board == selectedBoard
                            Surface(
                                onClick = {
                                    ArduinoUsbHardwareBridge.setBoard(board)
                                    showBoardSelector = false
                                },
                                shape = RoundedCornerShape(6.dp),
                                color = if (isSel) NeonCyan.copy(alpha = 0.25f) else CyberBlack,
                                border = BorderStroke(1.dp, if (isSel) NeonCyan else CyberCardBorder)
                            ) {
                                Text(
                                    text = board.displayName,
                                    color = if (isSel) NeonCyan else CyberTextSecondary,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                // Baud Selector Strip
                if (showBaudSelector) {
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(UsbBaudRate.values()) { baud ->
                            val isSel = baud == selectedBaud
                            Surface(
                                onClick = {
                                    ArduinoUsbHardwareBridge.setBaudRate(baud)
                                    showBaudSelector = false
                                },
                                shape = RoundedCornerShape(6.dp),
                                color = if (isSel) NeonAmber.copy(alpha = 0.25f) else CyberBlack,
                                border = BorderStroke(1.dp, if (isSel) NeonAmber else CyberCardBorder)
                            ) {
                                Text(
                                    text = "${baud.rate}",
                                    color = if (isSel) NeonAmber else CyberTextSecondary,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Sketches Horizontal Selector
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            // Template Gallery Entry Chip
            item {
                Surface(
                    onClick = { showTemplatesDialog = true },
                    shape = RoundedCornerShape(8.dp),
                    color = NeonAmber.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, NeonAmber)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FolderOpen,
                            contentDescription = "Templates",
                            tint = NeonAmber,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Templates Gallery",
                            color = NeonAmber,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            items(savedSketches) { sk ->
                val isSelected = sk.id == activeSketch.id
                Surface(
                    onClick = {
                        ArduinoUsbHardwareBridge.selectSketch(sk)
                        codeText = sk.codeContent
                    },
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) NeonCyan.copy(alpha = 0.18f) else CyberDarkSurface,
                    border = BorderStroke(1.dp, if (isSelected) NeonCyan else CyberCardBorder)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Code,
                            contentDescription = null,
                            tint = if (isSelected) NeonCyan else CyberTextMuted,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = sk.title,
                            color = if (isSelected) NeonCyan else CyberTextSecondary,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Quick Code Insert Chips & Auto-Format Controls
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            // Auto Format Button
            item {
                Surface(
                    onClick = {
                        val formatted = ArduinoTemplateRepository.formatArduinoCppCode(codeText)
                        codeText = formatted
                        ArduinoUsbHardwareBridge.updateActiveSketchCode(formatted)
                        Toast.makeText(context, "⚡ Code auto-formatted & indented", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(6.dp),
                    color = NeonEmerald.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, NeonEmerald)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoFixHigh,
                            contentDescription = "Format",
                            tint = NeonEmerald,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "Auto-Indent",
                            color = NeonEmerald,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            // Quick Insert Panel Toggle Button
            item {
                Surface(
                    onClick = { showQuickInsertPanel = !showQuickInsertPanel },
                    shape = RoundedCornerShape(6.dp),
                    color = NeonCyan.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, NeonCyan)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Insert Panel",
                            tint = NeonCyan,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (showQuickInsertPanel) "Hide Insert Panel" else "Show Insert Panel",
                            color = NeonCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            // Quick Code Snippets (Horizontal access list)
            val snippets = listOf(
                "Serial.println(\"...\")" to "Serial.println(F(\"[+] Telemetry OK\"));\n",
                "pinMode(OUTPUT)" to "pinMode(13, OUTPUT);\n",
                "digitalWrite(HIGH)" to "digitalWrite(13, HIGH);\n",
                "analogRead(A0)" to "int sensorVal = analogRead(A0);\n",
                "delay(ms)" to "delay(100);\n",
                "Wire.begin()" to "#include <Wire.h>\nWire.begin();\n",
                "millis() timer" to "static unsigned long lastTime = 0;\nif (millis() - lastTime > 1000) {\n  lastTime = millis();\n  // task\n}\n"
            )

            items(snippets) { (label, snippet) ->
                Surface(
                    onClick = {
                        codeText = codeText + "\n" + snippet
                        ArduinoUsbHardwareBridge.updateActiveSketchCode(codeText)
                    },
                    shape = RoundedCornerShape(6.dp),
                    color = CyberCardSurface,
                    border = BorderStroke(1.dp, CyberCardBorder)
                ) {
                    Text(
                        text = "+ $label",
                        color = CyberTextSecondary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Main Editor Card
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = CyberBlack),
            border = BorderStroke(1.dp, CyberCardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                OutlinedTextField(
                    value = codeText,
                    onValueChange = {
                        codeText = it
                        ArduinoUsbHardwareBridge.updateActiveSketchCode(it)
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp)
                        .testTag("arduino_code_editor_field"),
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = CyberTextPrimary,
                        lineHeight = 16.sp
                    ),
                    visualTransformation = ArduinoCppSyntaxHighlighter(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = CyberBlack,
                        unfocusedContainerColor = CyberBlack,
                        cursorColor = NeonCyan
                    )
                )
            }
        }

        // Quick Insert Panel
        if (showQuickInsertPanel) {
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                border = BorderStroke(1.dp, CyberCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp)
                ) {
                    Text(
                        text = "🔌 QUICK INSERT PANEL",
                        color = NeonCyan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    // Sub-tabs row inside Quick Insert Panel
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val tabs = listOf("SNIPPETS", "PINOUTS", "CUSTOM")
                        tabs.forEachIndexed { index, title ->
                            val isSelected = insertPanelTab == index
                            Surface(
                                onClick = { insertPanelTab = index },
                                shape = RoundedCornerShape(6.dp),
                                color = if (isSelected) NeonCyan.copy(alpha = 0.15f) else CyberBlack,
                                border = BorderStroke(1.dp, if (isSelected) NeonCyan else CyberCardBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = title,
                                    color = if (isSelected) NeonCyan else CyberTextSecondary,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Tab content switcher
                    when (insertPanelTab) {
                        0 -> {
                            // Standard Snippets Tab
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val stdSnippets = listOf(
                                        "Setup Structure" to "void setup() {\n  Serial.begin(115200);\n  pinMode(13, OUTPUT);\n}\n",
                                        "Loop Structure" to "void loop() {\n  digitalWrite(13, HIGH);\n  delay(500);\n  digitalWrite(13, LOW);\n  delay(500);\n}\n",
                                        "Interval Timer" to "static unsigned long prevMs = 0;\nif (millis() - prevMs >= 1000) {\n  prevMs = millis();\n  // task here\n}\n",
                                        "Analog Reading Averaging" to "long sum = 0;\nfor(int i=0; i<10; i++) sum += analogRead(A0);\nint avg = sum / 10;\n",
                                        "SPI init" to "#include <SPI.h>\nvoid setup() {\n  SPI.begin();\n}\n"
                                    )
                                    stdSnippets.forEach { (label, code) ->
                                        Surface(
                                            onClick = {
                                                codeText = codeText + "\n" + code
                                                ArduinoUsbHardwareBridge.updateActiveSketchCode(codeText)
                                            },
                                            shape = RoundedCornerShape(6.dp),
                                            color = CyberBlack,
                                            border = BorderStroke(1.dp, CyberCardBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(6.dp)) {
                                                Text(text = label, color = NeonAmber, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                Text(text = code.lines().take(2).joinToString("\n") + "...", color = CyberTextMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                // Save Custom Snippet Form
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = CyberBlack,
                                    border = BorderStroke(1.dp, CyberCardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(6.dp)) {
                                        Text("Save Code Fragment", color = CyberTextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        OutlinedTextField(
                                            value = customSnippetName,
                                            onValueChange = { customSnippetName = it },
                                            placeholder = { Text("Snippet Name", color = CyberTextMuted, fontSize = 9.sp) },
                                            modifier = Modifier.fillMaxWidth().height(40.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = NeonCyan,
                                                unfocusedBorderColor = CyberCardBorder,
                                                focusedTextColor = CyberTextPrimary,
                                                unfocusedTextColor = CyberTextPrimary
                                            ),
                                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 10.sp)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Button(
                                            onClick = {
                                                if (customSnippetName.isNotBlank()) {
                                                    // Save standard serial print snippet or clipboard text
                                                    val snippetToSave = "Serial.println(F(\"⚡ custom callback\"));\n"
                                                    ArduinoUsbHardwareBridge.saveCustomSnippet(customSnippetName, snippetToSave)
                                                    customSnippetName = ""
                                                    Toast.makeText(context, "Snippet Saved!", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth().height(28.dp),
                                            contentPadding = PaddingValues(vertical = 0.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                                        ) {
                                            Text("Save Current Selection", color = CyberBlack, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                        1 -> {
                            // Pinout Configs Tab
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Tap any pin to inject #define config:",
                                    color = CyberTextSecondary,
                                    fontSize = 9.sp,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    pinStates.forEach { pin ->
                                        val pinTypeName = if (pin.isAnalog) "ANALOG" else if (pin.isPwm) "PWM" else "DIGITAL"
                                        val pinCodeName = pin.label.uppercase()
                                            .replace("(", "_")
                                            .replace(")", "")
                                            .replace("/", "_")
                                            .replace(" ", "_")
                                            .replace("-", "_")

                                        Surface(
                                            onClick = {
                                                val defineStr = "#define PIN_${pinCodeName} ${pin.pinNumber} // ${pin.label} (${pinTypeName})\n"
                                                codeText = defineStr + codeText
                                                ArduinoUsbHardwareBridge.updateActiveSketchCode(codeText)
                                                Toast.makeText(context, "Injected Pin ${pin.pinNumber}", Toast.LENGTH_SHORT).show()
                                            },
                                            shape = RoundedCornerShape(6.dp),
                                            color = CyberBlack,
                                            border = BorderStroke(1.dp, CyberCardBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(6.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Text(text = pin.label, color = CyberTextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                    Text(text = "Pin ${pin.pinNumber} • $pinTypeName", color = CyberTextMuted, fontSize = 9.sp)
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .background(
                                                            if (pin.digitalValue) NeonEmerald else if (pin.isAnalog) NeonAmber else NeonCyan,
                                                            CircleShape
                                                        )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        2 -> {
                            // Custom Saved Snippets Tab
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (userSnippets.isEmpty()) {
                                    Text(
                                        text = "No custom snippets yet. Save one from the SNIPPETS tab!",
                                        color = CyberTextMuted,
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                } else {
                                    userSnippets.forEach { (label, code) ->
                                        Surface(
                                            onClick = {
                                                codeText = codeText + "\n" + code
                                                ArduinoUsbHardwareBridge.updateActiveSketchCode(codeText)
                                            },
                                            shape = RoundedCornerShape(6.dp),
                                            color = CyberBlack,
                                            border = BorderStroke(1.dp, CyberCardBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(6.dp)) {
                                                Text(text = label, color = NeonEmerald, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                Text(text = code, color = CyberTextSecondary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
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

        // Flashing Progress Indicator / Compiler Banner
        AnimatedVisibility(visible = flashingState.isFlashing || flashingState.stage == "COMPLETE" || flashingState.stage == "ERROR") {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = when (flashingState.stage) {
                    "COMPLETE" -> NeonEmerald.copy(alpha = 0.15f)
                    "ERROR" -> NeonCoral.copy(alpha = 0.15f)
                    else -> NeonCyan.copy(alpha = 0.15f)
                },
                border = BorderStroke(
                    1.dp,
                    when (flashingState.stage) {
                        "COMPLETE" -> NeonEmerald
                        "ERROR" -> NeonCoral
                        else -> NeonCyan
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Stage: ${flashingState.stage} (${(flashingState.progressPercent * 100).toInt()}%)",
                            color = when (flashingState.stage) {
                                "COMPLETE" -> NeonEmerald
                                "ERROR" -> NeonCoral
                                else -> NeonCyan
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        if (flashingState.isFlashing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                color = NeonCyan,
                                strokeWidth = 2.dp
                            )
                        }
                    }
                    if (flashingState.isFlashing) {
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { flashingState.progressPercent },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = NeonCyan,
                            trackColor = CyberCardBorder
                        )
                    }
                    Text(
                        text = flashingState.logOutput.lines().takeLast(2).joinToString("\n"),
                        color = CyberTextSecondary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Bottom Action Controls (Compile, Flash USB-OTG, AI Prompt)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Compile Button
            Button(
                onClick = {
                    ArduinoUsbHardwareBridge.compileSketch { success, msg ->
                        Toast.makeText(context, if (success) "✓ Build Successful!" else "✗ $msg", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .testTag("arduino_compile_button"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CyberDarkSurface),
                border = BorderStroke(1.dp, NeonCyan)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = "Compile",
                        tint = NeonCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Compile",
                        color = NeonCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            // Flash via USB-OTG Button
            Button(
                onClick = {
                    ArduinoUsbHardwareBridge.flashSketchToUsb { success, msg ->
                        Toast.makeText(context, if (success) "🚀 Firmware Flashed via USB-OTG!" else "✗ $msg", Toast.LENGTH_LONG).show()
                    }
                },
                modifier = Modifier
                    .weight(1.3f)
                    .height(44.dp)
                    .testTag("arduino_flash_button"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald.copy(alpha = 0.25f)),
                border = BorderStroke(1.dp, NeonEmerald)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ElectricBolt,
                        contentDescription = "Flash OTG",
                        tint = NeonEmerald,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Flash USB-OTG",
                        color = NeonEmerald,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }

    // New Sketch Dialog
    if (showNewSketchDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showNewSketchDialog = false },
            title = {
                Text(
                    text = "Create New Arduino Sketch",
                    color = CyberTextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            },
            text = {
                Column {
                    Text(
                        text = "Enter a title for your custom sketch:",
                        color = CyberTextSecondary,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newSketchTitle,
                        onValueChange = { newSketchTitle = it },
                        placeholder = { Text("e.g., LidarObstacleAvoider", color = CyberTextMuted) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = CyberCardBorder,
                            focusedTextColor = CyberTextPrimary
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newSketchTitle.isNotBlank()) {
                            ArduinoUsbHardwareBridge.addNewBlankSketch(newSketchTitle.trim(), selectedBoard)
                            showNewSketchDialog = false
                            newSketchTitle = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                ) {
                    Text("Create", color = CyberBlack, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showNewSketchDialog = false }) {
                    Text("Cancel", color = CyberTextSecondary)
                }
            },
            containerColor = CyberDarkSurface
        )
    }

    // Pre-built Arduino Templates Gallery Dialog
    if (showTemplatesDialog) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { showTemplatesDialog = false }) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
                border = BorderStroke(1.dp, NeonAmber),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "📁 STARTER SKETCH GALLERY",
                            color = NeonAmber,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        IconButton(onClick = { showTemplatesDialog = false }) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = CyberTextSecondary)
                        }
                    }

                    Divider(color = CyberCardBorder, modifier = Modifier.padding(vertical = 8.dp))

                    Text(
                        text = "Select a prebuilt project template to load into your editor. This will overwrite the current content.",
                        color = CyberTextSecondary,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    // Templates list
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        val starters = ArduinoTemplateRepository.getStarterSketches()
                        items(starters) { starter ->
                            Card(
                                onClick = {
                                    ArduinoUsbHardwareBridge.selectSketch(starter)
                                    codeText = starter.codeContent
                                    showTemplatesDialog = false
                                    Toast.makeText(context, "Loaded template: ${starter.title}", Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(containerColor = CyberBlack),
                                border = BorderStroke(1.dp, CyberCardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = starter.title,
                                            color = NeonCyan,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = NeonCyan.copy(alpha = 0.15f),
                                            border = BorderStroke(0.5.dp, NeonCyan.copy(alpha = 0.5f))
                                        ) {
                                            Text(
                                                text = starter.boardFamily.displayName,
                                                color = NeonCyan,
                                                fontSize = 9.sp,
                                                fontFamily = FontFamily.Monospace,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = starter.description,
                                        color = CyberTextSecondary,
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Bolt,
                                            contentDescription = null,
                                            tint = NeonEmerald,
                                            modifier = Modifier.size(10.dp)
                                        )
                                        Text(
                                            text = "1-Click Load Template",
                                            color = NeonEmerald,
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

/**
 * Dedicated Library Manager View for Hacker Deck
 */
@Composable
fun HackerDeckLibraryManagerView(
    onBackToEditor: () -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(LibraryCategory.ALL) }

    val libraries = remember(searchQuery, selectedCategory) {
        ArduinoUsbHardwareBridge.searchLibraries(searchQuery, selectedCategory)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("hacker_library_manager_root")
    ) {
        // Header & Back to Editor
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onBackToEditor,
                    shape = RoundedCornerShape(8.dp),
                    color = CyberDarkSurface,
                    border = BorderStroke(1.dp, CyberCardBorder)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Code,
                            contentDescription = "Back to Code",
                            tint = NeonCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Back to Editor",
                            color = NeonCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Text(
                    text = "📚 Library Manager",
                    color = CyberTextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }

            Text(
                text = "${libraries.size} Available",
                color = NeonPurple,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Search Input Field
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search sensors, OLED, MQTT, Servo, FastLED...", color = CyberTextMuted, fontSize = 12.sp) },
            leadingIcon = {
                Icon(imageVector = Icons.Default.Search, contentDescription = "Search", tint = CyberTextMuted, modifier = Modifier.size(16.dp))
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear", tint = CyberTextMuted, modifier = Modifier.size(14.dp))
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = CyberDarkSurface,
                unfocusedContainerColor = CyberDarkSurface,
                focusedBorderColor = NeonPurple,
                unfocusedBorderColor = CyberCardBorder,
                focusedTextColor = CyberTextPrimary
            )
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Categories Chips Filter
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(LibraryCategory.values()) { cat ->
                val isSelected = cat == selectedCategory
                Surface(
                    onClick = { selectedCategory = cat },
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) NeonPurple.copy(alpha = 0.25f) else CyberDarkSurface,
                    border = BorderStroke(1.dp, if (isSelected) NeonPurple else CyberCardBorder)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(text = cat.emoji, fontSize = 11.sp)
                        Text(
                            text = cat.displayName,
                            color = if (isSelected) NeonPurple else CyberTextSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Libraries List
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            items(libraries) { lib ->
                ArduinoLibraryCard(
                    library = lib,
                    onIncludeInSketch = {
                        ArduinoUsbHardwareBridge.includeLibrary(lib)
                        Toast.makeText(context, "✓ Included <${lib.headerInclude.lines().first()}> into active sketch!", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }
}

@Composable
fun ArduinoLibraryCard(
    library: ArduinoLibrary,
    onIncludeInSketch: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = CyberDarkSurface),
        border = BorderStroke(1.dp, if (expanded) NeonPurple else CyberCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = library.name,
                            color = CyberTextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = NeonPurple.copy(alpha = 0.15f),
                            border = BorderStroke(0.5.dp, NeonPurple.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "v${library.version}",
                                color = NeonPurple,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Text(
                        text = "Author: ${library.author} • ${library.category.displayName}",
                        color = CyberTextMuted,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                // 1-Tap Include in Active Sketch Button
                Button(
                    onClick = onIncludeInSketch,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald.copy(alpha = 0.2f)),
                    border = BorderStroke(1.dp, NeonEmerald),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Include",
                            tint = NeonEmerald,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "Include",
                            color = NeonEmerald,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = library.description,
                color = CyberTextSecondary,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Code Preview Header Snippet
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = CyberBlack,
                border = BorderStroke(1.dp, CyberCardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Text(
                        text = library.headerInclude,
                        color = NeonCyan,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    if (expanded && library.boilerplateInit.isNotBlank()) {
                        Divider(modifier = Modifier.padding(vertical = 4.dp), color = CyberCardBorder)
                        Text(
                            text = library.boilerplateInit,
                            color = NeonAmber,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}

class ArduinoCppSyntaxHighlighter : androidx.compose.ui.text.input.VisualTransformation {
    override fun filter(text: androidx.compose.ui.text.AnnotatedString): androidx.compose.ui.text.input.TransformedText {
        val raw = text.text
        val annotated = androidx.compose.ui.text.buildAnnotatedString {
            append(raw)
            
            // Comments
            val commentRegex = Regex("//.*|/\\*[\\s\\S]*?\\*/")
            commentRegex.findAll(raw).forEach { match ->
                addStyle(
                    androidx.compose.ui.text.SpanStyle(
                        color = Color(0xFF6A9955), 
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                    ), 
                    match.range.first, 
                    match.range.last + 1
                )
            }
            
            // Preprocessors
            val preprocessorRegex = Regex("#\\s*(include|define|ifdef|ifndef|endif|if|else|elif)\\b")
            preprocessorRegex.findAll(raw).forEach { match ->
                addStyle(
                    androidx.compose.ui.text.SpanStyle(
                        color = Color(0xFF569CD6), 
                        fontWeight = FontWeight.Bold
                    ), 
                    match.range.first, 
                    match.range.last + 1
                )
            }

            // Headers
            val headerRegex = Regex("<\\w+\\.h>|\"\\w+\\.h\"")
            headerRegex.findAll(raw).forEach { match ->
                addStyle(
                    androidx.compose.ui.text.SpanStyle(color = Color(0xFFCE9178)), 
                    match.range.first, 
                    match.range.last + 1
                )
            }
            
            // Keywords
            val keywords = setOf(
                "void", "int", "float", "double", "char", "const", "unsigned", "long", "short", "bool", "boolean",
                "if", "else", "for", "while", "return", "switch", "case", "break", "continue", "class", "struct",
                "public", "private", "inline", "volatile", "static", "true", "false", "HIGH", "LOW", "INPUT", "OUTPUT", "INPUT_PULLUP"
            )
            val wordRegex = Regex("\\b\\w+\\b")
            wordRegex.findAll(raw).forEach { match ->
                val word = match.value
                if (keywords.contains(word)) {
                    addStyle(
                        androidx.compose.ui.text.SpanStyle(
                            color = Color(0xFFC586C0), 
                            fontWeight = FontWeight.Bold
                        ), 
                        match.range.first, 
                        match.range.last + 1
                    )
                } else if (word == "Serial" || word == "Serial1" || word == "Serial2" || word == "Wire" || word == "SPI" || word == "myServo") {
                    addStyle(
                        androidx.compose.ui.text.SpanStyle(
                            color = Color(0xFF4FC1FF), 
                            fontWeight = FontWeight.Bold
                        ), 
                        match.range.first, 
                        match.range.last + 1
                    )
                } else if (word.matches(Regex("setup|loop|pinMode|digitalWrite|digitalRead|analogRead|analogWrite|delay|delayMicroseconds|millis|micros|begin|print|println|available|read|write|attach|writeMicroseconds|readTemperature|readHumidity|readPressure"))) {
                    addStyle(
                        androidx.compose.ui.text.SpanStyle(
                            color = Color(0xFFDCDCAA), 
                            fontWeight = FontWeight.Medium
                        ), 
                        match.range.first, 
                        match.range.last + 1
                    )
                }
            }
            
            // Strings
            val stringRegex = Regex("\".*?\"|'.*?'")
            stringRegex.findAll(raw).forEach { match ->
                addStyle(
                    androidx.compose.ui.text.SpanStyle(color = Color(0xFFCE9178)), 
                    match.range.first, 
                    match.range.last + 1
                )
            }
            
            // Numbers
            val numberRegex = Regex("\\b\\d+\\b")
            numberRegex.findAll(raw).forEach { match ->
                addStyle(
                    androidx.compose.ui.text.SpanStyle(color = Color(0xFFB5CEA8)), 
                    match.range.first, 
                    match.range.last + 1
                )
            }
        }
        return androidx.compose.ui.text.input.TransformedText(annotated, androidx.compose.ui.text.input.OffsetMapping.Identity)
    }
}
