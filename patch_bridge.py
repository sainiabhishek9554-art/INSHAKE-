import re

path = "app/src/main/java/com/example/system/UsbVsCodeBridge.kt"

with open(path, "r") as f:
    content = f.read()

# Add states for USB Permission Dialog
new_states = """
    private val _showUsbPermissionDialog = MutableStateFlow(false)
    val showUsbPermissionDialog: StateFlow<Boolean> = _showUsbPermissionDialog.asStateFlow()

    fun triggerUsbPermissionRequest() {
        _showUsbPermissionDialog.value = true
    }

    fun grantUsbConnectionPermission() {
        _showUsbPermissionDialog.value = false
        connectToPc(isSimulatedMode = false)
    }

    fun denyUsbConnectionPermission() {
        _showUsbPermissionDialog.value = false
        disconnect()
    }
"""
content = content.replace("private val scope = CoroutineScope(Dispatchers.IO + Job())", new_states + "\n    private val scope = CoroutineScope(Dispatchers.IO + Job())")

with open(path, "w") as f:
    f.write(content)
print("Patch applied to UsbVsCodeBridge.kt")
