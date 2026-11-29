path = "app/src/main/java/com/example/ui/screens/VsCodeBridgeScreen.kt"
with open(path, "r") as f:
    content = f.read()

start_str = "    val showUsbDialog by UsbVsCodeBridge.showUsbPermissionDialog.collectAsState()"
end_str = "@Composable\nprivate fun UsbConnectionHeaderCard"

start_idx = content.find(start_str)
end_idx = content.find(end_str)

if start_idx != -1 and end_idx != -1:
    content = content[:start_idx] + content[end_idx:]

with open(path, "w") as f:
    f.write(content)

