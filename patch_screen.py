import re

path = "app/src/main/java/com/example/ui/screens/VsCodeBridgeScreen.kt"
with open(path, "r") as f:
    content = f.read()

# Replace connectToPc with triggerUsbPermissionRequest
content = content.replace(
    "UsbVsCodeBridge.connectToPc(isSimulatedMode = false)",
    "UsbVsCodeBridge.triggerUsbPermissionRequest()"
)

# Add the dialog UI at the bottom of the screen (inside the Scaffold but outside Column)
dialog_ui = """
        }
        
        val showUsbDialog by UsbVsCodeBridge.showUsbPermissionDialog.collectAsState()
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
}
"""

content = re.sub(r'        }\n    }\n}', dialog_ui, content)

with open(path, "w") as f:
    f.write(content)
print("Patch applied to VsCodeBridgeScreen.kt")
