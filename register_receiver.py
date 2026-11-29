path = "app/src/main/java/com/example/MainActivity.kt"
with open(path, "r") as f:
    content = f.read()

# We need to insert a dynamic receiver in MainActivity.kt
import re

if "UsbBroadcastReceiver" not in content:
    # Add imports
    content = content.replace("import android.os.Bundle", "import android.os.Bundle\nimport android.content.IntentFilter\nimport com.example.system.UsbBroadcastReceiver")
    
    receiver_code = """
    private val usbReceiver = UsbBroadcastReceiver()
    
    override fun onResume() {
        super.onResume()
        val filter = IntentFilter("android.hardware.usb.action.USB_STATE")
        registerReceiver(usbReceiver, filter)
    }

    override fun onPause() {
        super.onPause()
        unregisterReceiver(usbReceiver)
    }
"""
    # Insert at the top of MainActivity class
    content = content.replace("class MainActivity : ComponentActivity() {", "class MainActivity : ComponentActivity() {\n" + receiver_code)

    with open(path, "w") as f:
        f.write(content)
    print("Receiver registered in MainActivity.")
else:
    print("Receiver already registered.")
