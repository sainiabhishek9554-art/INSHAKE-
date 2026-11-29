import re

path = "app/src/main/java/com/example/ui/screens/HackerDeckOverlayScreen.kt"
with open(path, "r") as f:
    content = f.read()

content = content.replace("import androidx.compose.ui.Modifier", "import androidx.compose.ui.Modifier\nimport com.example.system.UsbConnectionManager")

# Add state collection
state_str = """
    val opacity by telemetryManager.overlayOpacity.collectAsState()
    val isUsbConnected by UsbConnectionManager.isConnected.collectAsState()
"""
content = content.replace("    val opacity by telemetryManager.overlayOpacity.collectAsState()", state_str)

# Find where to put the UI. Maybe next to the "PAUSE" / "RESUME" telemetry buttons or in a header.
# Let's find "Top Action Bar" or "Header"
# There is a row: "Row(..., horizontalArrangement = Arrangement.SpaceBetween)"
header_str = """                // Top Action Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {"""

new_header = """                // Top Action Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // USB Status Badge
                    Surface(
                        color = if (isUsbConnected) Color(0xFF10B981).copy(alpha = 0.2f) else Color(0xFFEF4444).copy(alpha = 0.2f),
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, if (isUsbConnected) Color(0xFF10B981) else Color(0xFFEF4444)),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Usb,
                                contentDescription = null,
                                tint = if (isUsbConnected) Color(0xFF10B981) else Color(0xFFEF4444),
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isUsbConnected) "USB: SECURE" else "USB: DISCONNECTED",
                                color = if (isUsbConnected) Color(0xFF10B981) else Color(0xFFEF4444),
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
"""
content = content.replace(header_str, new_header)

with open(path, "w") as f:
    f.write(content)
