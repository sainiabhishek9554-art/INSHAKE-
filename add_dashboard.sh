sed -i '/fun TerminalConsoleView(/i \
@Composable\
fun HackerDeckDashboardGrid(\
    terminalLogs: List<TerminalLog>,\
    terminalInput: String,\
    onInputChange: (String) -> Unit,\
    onRunCommand: (String) -> Unit,\
    viewModel: InshakeViewModel\
) {\
    val status = viewModel.phoneStatus.collectAsState().value\
    LazyVerticalGrid(\
        columns = GridCells.Adaptive(minSize = 340.dp),\
        modifier = Modifier.fillMaxSize(),\
        horizontalArrangement = Arrangement.spacedBy(12.dp),\
        verticalArrangement = Arrangement.spacedBy(12.dp),\
        contentPadding = PaddingValues(bottom = 24.dp)\
    ) {\
        item {\
            CyberCard(borderColor = NeonCyan) {\
                Column(modifier = Modifier.fillMaxWidth().padding(4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {\
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {\
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {\
                            Icon(imageVector = Icons.Default.Memory, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))\
                            Text("REAL-TIME SYSTEM TELEMETRY", color = NeonCyan, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)\
                        }\
                    }\
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {\
                        Text("CPU LOAD:", color = CyberTextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)\
                        Text("24.8% [8 CORES ACTIVE]", color = NeonEmerald, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)\
                    }\
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {\
                        Text("RAM USAGE:", color = CyberTextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)\
                        Text("1.8 GB / 8.0 GB", color = NeonAmber, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)\
                    }\
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {\
                        Text("NETWORK (WLAN0):", color = CyberTextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)\
                        Text("${status.ipAddress} [ENCRYPTED]", color = NeonCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)\
                    }\
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {\
                        Text("BATTERY CELLS:", color = CyberTextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)\
                        Text("${status.batteryLevel}% [${if(status.isCharging) "CHARGING" else "DISCHARGING"}]", color = if(status.batteryLevel > 20) NeonEmerald else NeonCoral, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)\
                    }\
                }\
            }\
        }\
        item(span = { GridItemSpan(maxLineSpan) }) {\
            Box(modifier = Modifier.fillMaxWidth().height(460.dp)) {\
                TerminalConsoleView(\
                    terminalLogs = terminalLogs,\
                    terminalInput = terminalInput,\
                    onInputChange = onInputChange,\
                    onRunCommand = onRunCommand,\
                    viewModel = viewModel\
                )\
            }\
        }\
    }\
}\
' app/src/main/java/com/example/ui/screens/HackerDeckScreen.kt
