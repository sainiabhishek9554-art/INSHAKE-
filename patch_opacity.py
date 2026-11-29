import re

path = "app/src/main/java/com/example/ui/screens/HackerDeckOverlayScreen.kt"
with open(path, "r") as f:
    content = f.read()

target = "    val opacity by telemetryManager.overlayOpacity.collectAsState()"
replacement = "    val opacity by telemetryManager.overlayOpacity.collectAsState()\n    val isUsbConnected by UsbConnectionManager.isConnected.collectAsState()"

content = content.replace(target, replacement)

with open(path, "w") as f:
    f.write(content)
