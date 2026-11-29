path = "app/src/main/java/com/example/ui/screens/VsCodeBridgeScreen.kt"
with open(path, "r") as f:
    content = f.read()

# 1. Add TextButton import
if "import androidx.compose.material3.TextButton" not in content:
    content = content.replace(
        "import androidx.compose.material3.AlertDialog",
        "import androidx.compose.material3.AlertDialog\nimport androidx.compose.material3.TextButton"
    )

# 2. Insert the dialog block before `@Composable\nprivate fun UsbConnectionHeaderCard`
target = "@Composable\nprivate fun UsbConnectionHeaderCard"

dialog_block = """    val showUsbDialog by UsbVsCodeBridge.showUsbPermissionDialog.collectAsState()
    if (showUsbDialog) {
        AlertDialog(
            onDismissRequest = { UsbVsCodeBridge.denyUsbConnectionPermission() },
            containerColor = Color(0xFF0F172A),
            titleContentColor = Color.White,
            textContentColor = Color(0xFF94A3B8),
            title = { 
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Usb, contentDescription = null, tint = Color(0xFF38BDF8))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Allow USB Connection?") 
                }
            },
            text = { Text("Allow INSHAKE Autonomous CyberBridge to access the connected USB Master Daemon?") },
            confirmButton = {
                TextButton(onClick = { UsbVsCodeBridge.grantUsbConnectionPermission() }) {
                    Text("ALLOW", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { UsbVsCodeBridge.denyUsbConnectionPermission() }) {
                    Text("DENY", color = Color.Gray)
                }
            }
        )
    }
}

@Composable
private fun UsbConnectionHeaderCard"""

if "val showUsbDialog by UsbVsCodeBridge.showUsbPermissionDialog" not in content:
    content = content.replace(target, dialog_block)

with open(path, "w") as f:
    f.write(content)

print("VsCodeBridgeScreen updated successfully.")
