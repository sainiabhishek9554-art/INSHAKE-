import re

path = "app/src/main/java/com/example/ui/screens/HackerDeckOverlayScreen.kt"
with open(path, "r") as f:
    content = f.read()

target = """            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Freeze / Live toggle"""

new_code = """            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // USB Status Badge
                Surface(
                    color = if (isUsbConnected) Color(0xFF10B981).copy(alpha = 0.2f) else Color(0xFFEF4444).copy(alpha = 0.2f),
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, if (isUsbConnected) Color(0xFF10B981) else Color(0xFFEF4444)),
                    modifier = Modifier.padding(end = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Usb,
                            contentDescription = null,
                            tint = if (isUsbConnected) Color(0xFF10B981) else Color(0xFFEF4444),
                            modifier = Modifier.size(10.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isUsbConnected) "USB: SECURE" else "USB: DISCONNECTED",
                            color = if (isUsbConnected) Color(0xFF10B981) else Color(0xFFEF4444),
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Freeze / Live toggle"""

content = content.replace(target, new_code)

if "import androidx.compose.material.icons.filled.Usb" not in content:
    content = content.replace("import androidx.compose.material.icons.filled.Close", "import androidx.compose.material.icons.filled.Close\nimport androidx.compose.material.icons.filled.Usb")

with open(path, "w") as f:
    f.write(content)
