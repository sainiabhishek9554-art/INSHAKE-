package com.example.system

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbAccessory
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object UsbConnectionManager {
    private const val ACTION_USB_PERMISSION = "com.example.USB_PERMISSION"
    private const val TAG = "UsbConnectionManager"

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _connectedDeviceName = MutableStateFlow<String?>(null)
    val connectedDeviceName: StateFlow<String?> = _connectedDeviceName.asStateFlow()

    private var usbManager: UsbManager? = null
    private var isReceiverRegistered = false

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val action = intent.action
            Log.d(TAG, "USB Event Received: $action")
            when (action) {
                ACTION_USB_PERMISSION -> {
                    synchronized(this) {
                        val device: UsbDevice? = getParcelableExtraCompat(intent, UsbManager.EXTRA_DEVICE)
                        val accessory: UsbAccessory? = getParcelableExtraCompat(intent, UsbManager.EXTRA_ACCESSORY)
                        val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                        
                        if (granted) {
                            Log.d(TAG, "USB Permission GRANTED for $device / $accessory")
                            _isConnected.value = true
                            _connectedDeviceName.value = device?.deviceName ?: accessory?.description ?: "USB PC Master Daemon"
                            UsbVsCodeBridge.triggerUsbPermissionRequest()
                        } else {
                            Log.d(TAG, "USB Permission DENIED")
                            _isConnected.value = false
                            _connectedDeviceName.value = null
                        }
                    }
                }
                "android.hardware.usb.action.USB_STATE" -> {
                    val connected = intent.getBooleanExtra("connected", false)
                    val configured = intent.getBooleanExtra("configured", false)
                    val adb = intent.getBooleanExtra("adb", false)
                    Log.d(TAG, "USB_STATE -> connected: $connected, configured: $configured, adb: $adb")
                    if (connected) {
                        _isConnected.value = true
                        _connectedDeviceName.value = if (adb) "PC ADB Debug Interface" else "USB Cable Link"
                        UsbVsCodeBridge.triggerUsbPermissionRequest()
                    } else {
                        _isConnected.value = false
                        _connectedDeviceName.value = null
                        UsbVsCodeBridge.disconnect()
                    }
                }
                UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                    val device: UsbDevice? = getParcelableExtraCompat(intent, UsbManager.EXTRA_DEVICE)
                    Log.d(TAG, "USB Device Attached: ${device?.deviceName}")
                    device?.let { requestPermission(context, it) } ?: run {
                        _isConnected.value = true
                        UsbVsCodeBridge.triggerUsbPermissionRequest()
                    }
                }
                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    Log.d(TAG, "USB Device Detached")
                    _isConnected.value = false
                    _connectedDeviceName.value = null
                    UsbVsCodeBridge.disconnect()
                }
                UsbManager.ACTION_USB_ACCESSORY_ATTACHED -> {
                    val accessory: UsbAccessory? = getParcelableExtraCompat(intent, UsbManager.EXTRA_ACCESSORY)
                    Log.d(TAG, "USB Accessory Attached: ${accessory?.description}")
                    accessory?.let { requestAccessoryPermission(context, it) } ?: run {
                        _isConnected.value = true
                        UsbVsCodeBridge.triggerUsbPermissionRequest()
                    }
                }
                UsbManager.ACTION_USB_ACCESSORY_DETACHED -> {
                    Log.d(TAG, "USB Accessory Detached")
                    _isConnected.value = false
                    _connectedDeviceName.value = null
                    UsbVsCodeBridge.disconnect()
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun <T> getParcelableExtraCompat(intent: Intent, key: String): T? {
        return try {
            intent.getParcelableExtra(key)
        } catch (e: Exception) {
            null
        }
    }

    fun initialize(context: Context) {
        if (isReceiverRegistered) return
        usbManager = context.getSystemService(Context.USB_SERVICE) as? UsbManager
        
        val filter = IntentFilter().apply {
            addAction(ACTION_USB_PERMISSION)
            addAction("android.hardware.usb.action.USB_STATE")
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            addAction(UsbManager.ACTION_USB_ACCESSORY_ATTACHED)
            addAction(UsbManager.ACTION_USB_ACCESSORY_DETACHED)
        }
        
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(usbReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                context.registerReceiver(usbReceiver, filter)
            }
            isReceiverRegistered = true
        } catch (e: Exception) {
            Log.e(TAG, "Error registering USB receiver", e)
        }

        checkExistingDevices(context)
    }

    fun checkExistingDevices(context: Context) {
        val manager = usbManager ?: (context.getSystemService(Context.USB_SERVICE) as? UsbManager)
        val devices = manager?.deviceList
        val accessories = manager?.accessoryList

        if (!devices.isNullOrEmpty()) {
            val device = devices.values.first()
            if (manager?.hasPermission(device) == true) {
                _isConnected.value = true
                _connectedDeviceName.value = device.deviceName
            } else {
                requestPermission(context, device)
            }
        } else if (!accessories.isNullOrEmpty()) {
            val accessory = accessories.first()
            if (manager?.hasPermission(accessory) == true) {
                _isConnected.value = true
                _connectedDeviceName.value = accessory.description ?: "USB Accessory"
            } else {
                requestAccessoryPermission(context, accessory)
            }
        }
    }

    fun requestPermission(context: Context, device: UsbDevice) {
        val manager = usbManager ?: (context.getSystemService(Context.USB_SERVICE) as? UsbManager)
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val permissionIntent = PendingIntent.getBroadcast(
            context, 0, Intent(ACTION_USB_PERMISSION).setPackage(context.packageName), flags
        )
        manager?.requestPermission(device, permissionIntent)
    }

    fun requestAccessoryPermission(context: Context, accessory: UsbAccessory) {
        val manager = usbManager ?: (context.getSystemService(Context.USB_SERVICE) as? UsbManager)
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val permissionIntent = PendingIntent.getBroadcast(
            context, 0, Intent(ACTION_USB_PERMISSION).setPackage(context.packageName), flags
        )
        manager?.requestPermission(accessory, permissionIntent)
    }

    fun unregister(context: Context) {
        if (!isReceiverRegistered) return
        try {
            context.unregisterReceiver(usbReceiver)
            isReceiverRegistered = false
        } catch (e: Exception) {
            Log.e(TAG, "Failed to unregister receiver", e)
        }
    }
}
