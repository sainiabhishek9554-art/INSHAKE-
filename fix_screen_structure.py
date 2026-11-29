path = "app/src/main/java/com/example/ui/screens/VsCodeBridgeScreen.kt"
with open(path, "r") as f:
    content = f.read()

# Cut out everything from "val showUsbDialog by UsbVsCodeBridge.showUsbPermissionDialog.collectAsState()" to "@Composable\nprivate fun UsbConnectionHeaderCard"
start_str = "    val showUsbDialog by UsbVsCodeBridge.showUsbPermissionDialog.collectAsState()"
end_str = "@Composable\nprivate fun UsbConnectionHeaderCard"

start_idx = content.find(start_str)
end_idx = content.find(end_str)

if start_idx != -1 and end_idx != -1:
    content = content[:start_idx] + content[end_idx:]

# Now find where "if (showCompanionSetupSheet) {" ends
sheet_marker = "                Spacer(modifier = Modifier.height(16.dp))\n            }\n        }\n"

dialog_code = """                Spacer(modifier = Modifier.height(16.dp))
            }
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

# Replace sheet_marker + closing brace of VsCodeBridgeScreen
target_to_replace = sheet_marker + "    }\n}\n"
if target_to_replace in content:
    content = content.replace(target_to_replace, dialog_code + "\n")
else:
    # Try finding sheet_marker and replacing it
    content = content.replace(sheet_marker, dialog_code)

with open(path, "w") as f:
    f.write(content)

print("Screen structure fixed.")
