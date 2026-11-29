path = "app/src/main/java/com/example/ui/screens/VsCodeBridgeScreen.kt"
with open(path, "r") as f:
    content = f.read()

# First, remove all the badly inserted AlertDialog blocks
import re
# The block starts with "        val showUsbDialog by UsbVsCodeBridge.showUsbPermissionDialog.collectAsState()"
# and ends with "    }\n}" which we can match safely if we use regex.
pattern = r"val showUsbDialog by UsbVsCodeBridge\.showUsbPermissionDialog\.collectAsState\(\).*?dismissButton = \{.*?\}\n            \)\n        \}"
content = re.sub(pattern, "", content, flags=re.DOTALL)

# Also fix the `triggerUsbPermissionRequest` which was already substituted:
# Wait, let's just make sure it's "UsbVsCodeBridge.triggerUsbPermissionRequest()" inside onConnectClick.

with open(path, "w") as f:
    f.write(content)
print("Cleaned up bad dialogs.")
