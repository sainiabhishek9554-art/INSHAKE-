package com.example.system

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import java.net.Inet4Address
import java.net.NetworkInterface

data class PhoneStatus(
    val batteryLevel: Int,
    val isCharging: Boolean,
    val isWifiConnected: Boolean,
    val isFlashlightOn: Boolean,
    val currentVolumePercent: Int,
    val availableStorageGb: Double,
    val totalStorageGb: Double,
    val ramFreeMb: Long,
    val ipAddress: String
)

class PhoneSystemController(private val context: Context) {

    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    private var isTorchOn = false

    fun toggleFlashlight(enable: Boolean? = null): Boolean {
        try {
            val target = enable ?: !isTorchOn
            val cameraId = cameraManager?.cameraIdList?.firstOrNull { id ->
                val characteristics = cameraManager.getCameraCharacteristics(id)
                characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            if (cameraId != null) {
                cameraManager?.setTorchMode(cameraId, target)
                isTorchOn = target
                hapticTick()
                return isTorchOn
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return false
    }

    fun isFlashlightActive(): Boolean = isTorchOn

    fun setVolumeLevel(percent: Int) {
        try {
            audioManager?.let { am ->
                val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                val target = ((percent.coerceIn(0, 100) / 100f) * max).toInt()
                am.setStreamVolume(AudioManager.STREAM_MUSIC, target, AudioManager.FLAG_SHOW_UI)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun getBatteryInfo(): Pair<Int, Boolean> {
        return try {
            val ifilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            val batteryStatus: Intent? = context.registerReceiver(null, ifilter)
            val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            val status = batteryStatus?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
            val pct = if (level >= 0 && scale > 0) (level * 100 / scale) else 85
            Pair(pct, isCharging)
        } catch (e: Exception) {
            Pair(85, false)
        }
    }

    fun getStorageMetrics(): Pair<Double, Double> {
        return try {
            val path = Environment.getDataDirectory()
            val stat = StatFs(path.path)
            val blockSize = stat.blockSizeLong
            val totalBlocks = stat.blockCountLong
            val availableBlocks = stat.availableBlocksLong
            val totalGb = (totalBlocks * blockSize) / (1024.0 * 1024 * 1024)
            val availGb = (availableBlocks * blockSize) / (1024.0 * 1024 * 1024)
            Pair(availGb, totalGb)
        } catch (e: Exception) {
            Pair(42.5, 128.0)
        }
    }

    fun getLocalIpAddress(): String {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                val addresses = iface.inetAddresses
                while (addresses.hasMoreElements()) {
                    val addr = addresses.nextElement()
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        return addr.hostAddress ?: "127.0.0.1"
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return "192.168.1.108"
    }

    fun getPhoneStatus(): PhoneStatus {
        val (bat, charging) = getBatteryInfo()
        val (availGb, totalGb) = getStorageMetrics()
        val runtime = Runtime.getRuntime()
        val freeMb = (runtime.freeMemory() + (runtime.maxMemory() - runtime.totalMemory())) / (1024 * 1024)

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val isWifi = cm?.getNetworkCapabilities(cm.activeNetwork)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ?: true

        val maxVol = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15
        val curVol = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 10
        val volPct = if (maxVol > 0) (curVol * 100 / maxVol) else 70

        return PhoneStatus(
            batteryLevel = bat,
            isCharging = charging,
            isWifiConnected = isWifi,
            isFlashlightOn = isTorchOn,
            currentVolumePercent = volPct,
            availableStorageGb = availGb,
            totalStorageGb = totalGb,
            ramFreeMb = freeMb,
            ipAddress = getLocalIpAddress()
        )
    }

    fun hapticTick() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(45, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(45)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun hapticHeavyClick() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(80, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(80)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Custom pulsing alarm vibration pattern for IDS threat detections.
     */
    fun vibrateThreatDetected() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, 100, 70, 180, 60, 220)
                val amplitudes = intArrayOf(0, 180, 0, 240, 0, 255)
                vibrator?.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 100, 70, 180, 60, 220), -1)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Custom heavy rumble vibration pattern for Stealth Mode emergency panic lockdown.
     */
    fun vibrateStealthModeActivated() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, 250, 80, 250, 80, 450)
                val amplitudes = intArrayOf(0, 255, 0, 255, 0, 255)
                vibrator?.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 250, 80, 250, 80, 450), -1)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Quick dual pulse for IDS anomaly drops.
     */
    fun vibrateIdsAnomaly() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, 60, 40, 70)
                val amplitudes = intArrayOf(0, 160, 0, 200)
                vibrator?.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 60, 40, 70), -1)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Ascending confirmation haptic for disarming panic mode.
     */
    fun vibrateDisarmPanic() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, 80, 50, 120)
                val amplitudes = intArrayOf(0, 120, 0, 200)
                vibrator?.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 80, 50, 120), -1)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun vibrateSuccess() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 50, 40, 80), intArrayOf(0, 180, 0, 240), -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 50, 40, 80), -1)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun vibrateError() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 80, 50, 160), intArrayOf(0, 220, 0, 255), -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 80, 50, 160), -1)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // App & Intent triggers
    fun launchCamera() {
        val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        tryLaunch(intent, "Camera")
    }

    fun launchDialer(phoneNumber: String = "") {
        val uri = if (phoneNumber.isNotEmpty()) Uri.parse("tel:$phoneNumber") else Uri.parse("tel:")
        val intent = Intent(Intent.ACTION_DIAL, uri).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        tryLaunch(intent, "Dialer")
    }

    fun makeDirectCall(phoneNumber: String) {
        val cleanNumber = phoneNumber.replace(Regex("[^0-9+]"), "")
        try {
            val callIntent = Intent(Intent.ACTION_CALL, Uri.parse("tel:$cleanNumber")).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(callIntent)
        } catch (e: SecurityException) {
            // Fallback to dialer if CALL_PHONE permission not granted at runtime
            launchDialer(cleanNumber)
        } catch (e: Exception) {
            launchDialer(cleanNumber)
        }
    }

    fun launchPackageDirectly(packageName: String, activityName: String? = null) {
        try {
            val pm = context.packageManager
            val intent = if (!activityName.isNullOrBlank()) {
                Intent().apply {
                    setClassName(packageName, activityName)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
                }
            } else {
                pm.getLaunchIntentForPackage(packageName)?.apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
                }
            }
            if (intent != null) {
                context.startActivity(intent)
            } else {
                launchGenericApp(packageName)
            }
        } catch (e: Exception) {
            launchGenericApp(packageName)
        }
    }

    fun sendWhatsApp(phoneNumber: String?, message: String) {
        try {
            if (!phoneNumber.isNullOrBlank()) {
                val cleanPhone = phoneNumber.replace(Regex("[^0-9]"), "")
                val uri = Uri.parse("https://api.whatsapp.com/send?phone=$cleanPhone&text=${Uri.encode(message)}")
                val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                    setPackage("com.whatsapp")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            } else {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                    setPackage("com.whatsapp")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            }
        } catch (e: Exception) {
            // Fallback to generic SMS
            launchSms(phoneNumber ?: "", message)
        }
    }

    fun dispatchMediaAction(action: MediaType) {
        try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val keyCode = when (action) {
                MediaType.PLAY -> android.view.KeyEvent.KEYCODE_MEDIA_PLAY
                MediaType.PAUSE -> android.view.KeyEvent.KEYCODE_MEDIA_PAUSE
                MediaType.NEXT -> android.view.KeyEvent.KEYCODE_MEDIA_NEXT
                MediaType.PREVIOUS -> android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS
                MediaType.STOP -> android.view.KeyEvent.KEYCODE_MEDIA_STOP
                MediaType.PLAY_YOUTUBE -> return
            }
            am.dispatchMediaKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, keyCode))
            am.dispatchMediaKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, keyCode))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun launchSms(phoneNumber: String = "", message: String = "") {
        val uri = Uri.parse("smsto:$phoneNumber")
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            putExtra("sms_body", message)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        tryLaunch(intent, "Messages")
    }

    fun launchAlarm(hour: Int = 7, minutes: Int = 0, message: String = "INSHAKE Alarm") {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minutes)
            putExtra(AlarmClock.EXTRA_MESSAGE, message)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        tryLaunch(intent, "Alarm Clock")
    }

    fun launchTimer(seconds: Int = 300, message: String = "INSHAKE Timer") {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, seconds)
            putExtra(AlarmClock.EXTRA_MESSAGE, message)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        tryLaunch(intent, "Timer")
    }

    fun launchCalendar(title: String = "INSHAKE Reminder") {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        tryLaunch(intent, "Calendar")
    }

    fun launchMapsNavigation(destination: String) {
        val uri = Uri.parse("google.navigation:q=${Uri.encode(destination)}")
        val mapIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.google.android.apps.maps")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        try {
            context.startActivity(mapIntent)
        } catch (e: Exception) {
            val webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${Uri.encode(destination)}")
            val webIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            tryLaunch(webIntent, "Google Maps")
        }
    }

    fun launchWebSearch(query: String) {
        val intent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra(SearchManager.QUERY, query)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        tryLaunch(intent, "Browser Search")
    }

    fun launchSmsApp(number: String? = null, body: String? = null) {
        try {
            val intent = if (!number.isNullOrBlank()) {
                Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$number")).apply {
                    if (!body.isNullOrBlank()) putExtra("sms_body", body)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
            } else {
                Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_APP_MESSAGING)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            val fallback = Intent(Intent.ACTION_VIEW, Uri.parse("sms:")).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            tryLaunch(fallback, "SMS")
        }
    }

    fun openBrowserUrl(rawUrl: String): Boolean {
        return try {
            val formattedUrl = if (!rawUrl.startsWith("http://", ignoreCase = true) && !rawUrl.startsWith("https://", ignoreCase = true)) {
                "https://$rawUrl"
            } else rawUrl
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(formattedUrl)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            launchWebSearch(rawUrl)
            false
        }
    }

    fun searchWebAndOpenBrowser(query: String): Boolean {
        return try {
            val searchUrl = "https://www.google.com/search?q=${java.net.URLEncoder.encode(query, "UTF-8")}"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(searchUrl)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            launchWebSearch(query)
            false
        }
    }

    fun launchYoutube(query: String = "") {
        val intent = if (query.isNotEmpty()) {
            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(query)}"))
        } else {
            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com"))
        }
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        tryLaunch(intent, "YouTube")
    }

    fun launchGenericApp(query: String) {
        val pm = context.packageManager
        val raw = query.lowercase().trim()
        val cleanedQuery = raw
            .removePrefix("open app ")
            .removePrefix("open ")
            .removePrefix("launch ")
            .removePrefix("kholo ")
            .removePrefix("chalao ")
            .removePrefix("chala do ")
            .removePrefix("khol do ")
            .removePrefix("mera ")
            .removePrefix("meri ")
            .replace(" open karo", "")
            .replace(" open kar do", "")
            .replace(" khol do", "")
            .replace(" kholo", "")
            .replace(" chalao", "")
            .replace(" chala do", "")
            .replace(" app", "")
            .trim()

        // 1. Special core system aliases
        when (cleanedQuery) {
            "camera", "optical camera", "photo", "camera app" -> {
                launchCamera()
                return
            }
            "dialer", "phone", "dial", "call app", "contacts", "contact" -> {
                launchDialer()
                return
            }
            "settings", "setting", "phone settings", "device settings" -> {
                launchSettings("GENERAL")
                return
            }
            "messages", "sms", "message", "messaging", "text" -> {
                launchSmsApp()
                return
            }
            "clock", "alarm", "alarms" -> {
                launchAlarm()
                return
            }
            "timer" -> {
                launchTimer(300)
                return
            }
            "calendar" -> {
                launchCalendar()
                return
            }
            "youtube" -> {
                launchYoutube()
                return
            }
        }

        // 2. Comprehensive Known App Package Dictionary
        val knownPackages = mapOf(
            "whatsapp" to "com.whatsapp",
            "whatsapp business" to "com.whatsapp.w4b",
            "facebook" to "com.facebook.katana",
            "instagram" to "com.instagram.android",
            "spotify" to "com.spotify.music",
            "gmail" to "com.google.android.gm",
            "mail" to "com.google.android.gm",
            "email" to "com.google.android.gm",
            "maps" to "com.google.android.apps.maps",
            "google maps" to "com.google.android.apps.maps",
            "chrome" to "com.android.chrome",
            "browser" to "com.android.chrome",
            "calculator" to "com.google.android.calculator",
            "calc" to "com.google.android.calculator",
            "calendar" to "com.google.android.calendar",
            "contacts" to "com.google.android.contacts",
            "telegram" to "org.telegram.messenger",
            "snapchat" to "com.snapchat.android",
            "twitter" to "com.twitter.android",
            "x" to "com.twitter.android",
            "playstore" to "com.android.vending",
            "play store" to "com.android.vending",
            "google play" to "com.android.vending",
            "youtube" to "com.google.android.youtube",
            "uber" to "com.ubercab",
            "ola" to "com.olacabs.customer",
            "rapido" to "com.rapido.passenger",
            "irctc" to "cris.org.in.prs.ima",
            "redbus" to "in.redbus.android",
            "makemytrip" to "com.makemytrip",
            "paytm" to "net.one97.paytm",
            "phonepe" to "com.phonepe.app",
            "gpay" to "com.google.android.apps.nbu.paisa.user",
            "google pay" to "com.google.android.apps.nbu.paisa.user",
            "gallery" to "com.google.android.apps.photos",
            "photos" to "com.google.android.apps.photos",
            "google photos" to "com.google.android.apps.photos",
            "files" to "com.google.android.apps.nbu.files",
            "file manager" to "com.google.android.apps.nbu.files",
            "drive" to "com.google.android.apps.docs",
            "google drive" to "com.google.android.apps.docs",
            "truecaller" to "com.truecaller",
            "zomato" to "com.application.zomato",
            "swiggy" to "in.swiggy.android",
            "netflix" to "com.netflix.mediaclient",
            "prime video" to "com.amazon.avod.thirdpartyclient",
            "hotstar" to "in.startv.hotstar",
            "jio cinema" to "com.jio.media.ondemand"
        )

        val directTargetPkg = knownPackages[cleanedQuery]
        if (directTargetPkg != null) {
            val launchIntent = pm.getLaunchIntentForPackage(directTargetPkg)
            if (launchIntent != null) {
                launchIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
                tryLaunch(launchIntent, cleanedQuery)
                return
            }
        }

        // 3. Dynamic Full Device Launcher Scan
        try {
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val launcherApps = pm.queryIntentActivities(mainIntent, 0)
            
            // First pass: exact label or exact package match
            for (ri in launcherApps) {
                val label = ri.loadLabel(pm).toString().lowercase().trim()
                val pkg = ri.activityInfo.packageName.lowercase()
                if (label == cleanedQuery || pkg == cleanedQuery) {
                    val intent = pm.getLaunchIntentForPackage(ri.activityInfo.packageName) ?: Intent().apply {
                        setClassName(ri.activityInfo.packageName, ri.activityInfo.name)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
                    tryLaunch(intent, label)
                    return
                }
            }

            // Second pass: startsWith / contains match
            for (ri in launcherApps) {
                val label = ri.loadLabel(pm).toString().lowercase().trim()
                val pkg = ri.activityInfo.packageName.lowercase()
                if (label.contains(cleanedQuery) || cleanedQuery.contains(label) || pkg.contains(cleanedQuery)) {
                    val intent = pm.getLaunchIntentForPackage(ri.activityInfo.packageName) ?: Intent().apply {
                        setClassName(ri.activityInfo.packageName, ri.activityInfo.name)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
                    tryLaunch(intent, label)
                    return
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 4. Fallback Generic Intent Categories
        val categoryIntent = when (cleanedQuery) {
            "calculator", "calc" -> Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_APP_CALCULATOR)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            "calendar" -> Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_APP_CALENDAR)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            "maps", "google maps", "location", "nav", "navigation" -> Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=maps")).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            "browser", "chrome", "internet", "web" -> Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            "mail", "gmail", "email" -> Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_APP_EMAIL)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            "music", "audio" -> Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_APP_MUSIC)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            "gallery", "photos" -> Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_APP_GALLERY)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            "messages", "sms", "messaging" -> Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_APP_MESSAGING)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            else -> null
        }

        if (categoryIntent != null) {
            tryLaunch(categoryIntent, query)
        } else {
            // 5. Final fallback: Open in Play Store or Web Search
            val playStoreIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=${Uri.encode(cleanedQuery)}")).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            try {
                context.startActivity(playStoreIntent)
            } catch (e: Exception) {
                launchWebSearch(cleanedQuery)
            }
        }
    }

    fun launchSettings(type: String = "GENERAL") {
        val action = when (type.uppercase()) {
            "WIFI" -> Settings.ACTION_WIFI_SETTINGS
            "BLUETOOTH" -> Settings.ACTION_BLUETOOTH_SETTINGS
            "DISPLAY" -> Settings.ACTION_DISPLAY_SETTINGS
            "SOUND" -> Settings.ACTION_SOUND_SETTINGS
            "SECURITY" -> Settings.ACTION_SECURITY_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }
        val intent = Intent(action).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        tryLaunch(intent, "Settings")
    }

    private fun tryLaunch(intent: Intent, appName: String) {
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "Opening $appName...", Toast.LENGTH_SHORT).show()
        }
    }
}
