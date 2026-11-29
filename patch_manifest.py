import re

path = "app/src/main/AndroidManifest.xml"
with open(path, "r") as f:
    content = f.read()

usb_intent = """            <intent-filter>
                <action android:name="android.hardware.usb.action.USB_DEVICE_ATTACHED" />
            </intent-filter>
            <meta-data
                android:name="android.hardware.usb.action.USB_DEVICE_ATTACHED"
                android:resource="@xml/usb_device_filter" />
"""

content = content.replace("            </intent-filter>\n        </activity>", "            </intent-filter>\n" + usb_intent + "        </activity>")

with open(path, "w") as f:
    f.write(content)
