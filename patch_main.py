import re

path = "app/src/main/java/com/example/MainActivity.kt"
with open(path, "r") as f:
    content = f.read()

# Replace UsbBroadcastReceiver with UsbConnectionManager
content = content.replace("import com.example.system.UsbBroadcastReceiver", "import com.example.system.UsbConnectionManager")
content = content.replace("private val usbReceiver = UsbBroadcastReceiver()", "")
content = content.replace("val filter = IntentFilter(\"android.hardware.usb.action.USB_STATE\")\n        registerReceiver(usbReceiver, filter)", "com.example.system.UsbConnectionManager.initialize(this)")
content = content.replace("unregisterReceiver(usbReceiver)", "com.example.system.UsbConnectionManager.unregister(this)")

with open(path, "w") as f:
    f.write(content)
