path = "app/src/main/java/com/example/ui/screens/VsCodeBridgeScreen.kt"
with open(path, "r") as f:
    content = f.read()

target = "            }\n        }\n    }\n}\n\n@Composable\nprivate fun UsbConnectionHeaderCard"
dialog_code = """
        val showUsbDialog by UsbVsCodeBridge.showUsbPermissionDialog.collectAsState()
        if (showUsbDialog) {
            androidx.compose.material3.AlertDialog(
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
                    androidx.compose.material3.TextButton(onClick = { UsbVsCodeBridge.grantUsbConnectionPermission() }) {
                        Text("ALLOW", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    androidx.compose.material3.TextButton(onClick = { UsbVsCodeBridge.denyUsbConnectionPermission() }) {
                        Text("DENY", color = Color.Gray)
                    }
                }
            )
        }
    }
}

@Composable
private fun UsbConnectionHeaderCard"""

content = content.replace(target, dialog_code)

with open(path, "w") as f:
    f.write(content)
