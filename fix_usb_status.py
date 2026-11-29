path = "app/src/main/java/com/example/ui/screens/HackerDeckOverlayScreen.kt"
with open(path, "r") as f:
    content = f.read()

# Remove the duplicated lines inside HackerDeckOverlayScreen
content = content.replace("    val isUsbConnected by UsbConnectionManager.isConnected.collectAsState()\n    val isUsbConnected by UsbConnectionManager.isConnected.collectAsState()", "")
content = content.replace("    val isUsbConnected by UsbConnectionManager.isConnected.collectAsState()", "")

# Add the state collection inside HackerOverlayTopHeader
target = """@Composable
private fun HackerOverlayTopHeader(
    primaryColor: Color,
    cpu: CpuTelemetry,
    net: NetworkDiagnosticTelemetry,
    hw: HardwareTelemetry,
    isPaused: Boolean,
    isCompact: Boolean,
    onTogglePause: () -> Unit,
    onToggleCompact: () -> Unit,
    onToggleSettings: () -> Unit,
    onClose: () -> Unit
) {"""

new_target = target + "\n    val isUsbConnected by UsbConnectionManager.isConnected.collectAsState()"

content = content.replace(target, new_target)

with open(path, "w") as f:
    f.write(content)
