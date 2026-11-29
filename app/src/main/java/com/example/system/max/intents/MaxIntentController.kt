package com.example.system.max.intents

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import com.example.system.AppIndex
import com.example.system.ContactIndex

/**
 * Result of executing an intent or deep link action.
 */
data class MaxIntentActionResult(
    val success: Boolean,
    val actionType: String,
    val message: String,
    val speechResponse: String,
    val target: String? = null
)

/**
 * MaxIntentController: High-speed Android Intent & Deep-Link dispatcher.
 * Handles opening apps, composing WhatsApp messages, SMS, emails, dialing,
 * navigation, alarms, timers, music playback, content sharing, and opening settings.
 */
object MaxIntentController {
    private const val TAG = "MaxIntentController"

    /**
     * Opens an installed application by package name or search query (English/Hindi).
     */
    fun openApp(query: String, context: Context): MaxIntentActionResult {
        val clean = query.trim().lowercase()
        var pkg: String? = null

        // 1. Direct package match
        if (clean.contains(".")) {
            pkg = clean
        }

        // 2. Lookup in cached AppIndex
        if (pkg == null) {
            val (app, _) = AppIndex.findApp(clean)
            if (app != null) {
                pkg = app.packageName
            }
        }

        // 3. Known package shortcuts
        if (pkg == null) {
            pkg = when {
                clean.contains("whatsapp") -> "com.whatsapp"
                clean.contains("instagram") || clean.contains("insta") -> "com.instagram.android"
                clean.contains("youtube") || clean.contains("yt") -> "com.google.android.youtube"
                clean.contains("spotify") -> "com.spotify.music"
                clean.contains("chrome") || clean.contains("browser") -> "com.android.chrome"
                clean.contains("map") || clean.contains("navigation") -> "com.google.android.apps.maps"
                clean.contains("calc") -> "com.google.android.calculator"
                clean.contains("camera") -> "com.google.android.GoogleCamera"
                clean.contains("telegram") -> "org.telegram.messenger"
                clean.contains("settings") -> "com.android.settings"
                clean.contains("gmail") || clean.contains("email") -> "com.google.android.gm"
                clean.contains("photo") || clean.contains("gallery") -> "com.google.android.apps.photos"
                else -> null
            }
        }

        if (pkg != null) {
            val intent = context.packageManager.getLaunchIntentForPackage(pkg)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                return try {
                    context.startActivity(intent)
                    MaxIntentActionResult(
                        success = true,
                        actionType = "OPEN_APP",
                        message = "🚀 Opened **$query** (`$pkg`)",
                        speechResponse = "Opening $query.",
                        target = pkg
                    )
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to launch $pkg: ${e.message}")
                    MaxIntentActionResult(
                        success = false,
                        actionType = "OPEN_APP",
                        message = "⚠️ Failed to open $query: ${e.message}",
                        speechResponse = "Could not open $query on this device."
                    )
                }
            }
        }

        return MaxIntentActionResult(
            success = false,
            actionType = "OPEN_APP",
            message = "⚠️ Could not find app matching **\"$query\"** on device.",
            speechResponse = "Could not find $query on your phone."
        )
    }

    /**
     * Composes and sends a WhatsApp message via official deep link or Intent.
     */
    fun sendWhatsApp(
        recipientOrPhone: String,
        message: String,
        context: Context
    ): MaxIntentActionResult {
        var phone = recipientOrPhone.replace(Regex("[^0-9+]"), "")

        // If not a number, search in ContactIndex
        var displayName = recipientOrPhone
        if (phone.length < 7) {
            val (contact, _) = ContactIndex.findContact(recipientOrPhone)
            if (contact != null && contact.phoneNumber.isNotBlank()) {
                phone = contact.phoneNumber.replace(Regex("[^0-9+]"), "")
                displayName = contact.name
            }
        }

        // Clean international dialing prefix for WhatsApp url format
        val cleanPhone = if (phone.startsWith("+")) phone.substring(1) else if (phone.length == 10) "91$phone" else phone

        return try {
            if (cleanPhone.length >= 7) {
                val uri = Uri.parse("https://api.whatsapp.com/send?phone=$cleanPhone&text=${Uri.encode(message)}")
                val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                    setPackage("com.whatsapp")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            } else {
                // Fallback to general WhatsApp share
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    setPackage("com.whatsapp")
                    putExtra(Intent.EXTRA_TEXT, message)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            }

            MaxIntentActionResult(
                success = true,
                actionType = "WHATSAPP_INTENT",
                message = "💬 Opened WhatsApp chat with **$displayName**: \"$message\"",
                speechResponse = "Sending WhatsApp message to $displayName.",
                target = displayName
            )
        } catch (e: Exception) {
            Log.e(TAG, "WhatsApp intent failed: ${e.message}")
            MaxIntentActionResult(
                success = false,
                actionType = "WHATSAPP_INTENT",
                message = "⚠️ Failed to open WhatsApp: ${e.message}",
                speechResponse = "WhatsApp is not installed or could not be opened."
            )
        }
    }

    /**
     * Composes an SMS message via standard smsto: Intent.
     */
    fun sendSms(
        recipientOrPhone: String,
        message: String,
        context: Context
    ): MaxIntentActionResult {
        var phone = recipientOrPhone.replace(Regex("[^0-9+]"), "")
        var displayName = recipientOrPhone

        if (phone.length < 3) {
            val (contact, _) = ContactIndex.findContact(recipientOrPhone)
            if (contact != null) {
                phone = contact.phoneNumber
                displayName = contact.name
            }
        }

        return try {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("smsto:${Uri.encode(phone)}")
                putExtra("sms_body", message)
                putExtra(Intent.EXTRA_TEXT, message)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            MaxIntentActionResult(
                success = true,
                actionType = "SMS_INTENT",
                message = "✉️ Prepared SMS to **$displayName** (`$phone`): \"$message\"",
                speechResponse = "Preparing SMS for $displayName.",
                target = displayName
            )
        } catch (e: Exception) {
            Log.e(TAG, "SMS intent failed: ${e.message}")
            MaxIntentActionResult(
                success = false,
                actionType = "SMS_INTENT",
                message = "⚠️ Could not open SMS composer: ${e.message}",
                speechResponse = "Could not open SMS app."
            )
        }
    }

    /**
     * Composes an Email via mailto: Intent.
     */
    fun sendEmail(
        recipient: String,
        subject: String,
        body: String,
        context: Context
    ): MaxIntentActionResult {
        return try {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:${Uri.encode(recipient)}")
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            MaxIntentActionResult(
                success = true,
                actionType = "EMAIL_INTENT",
                message = "📧 Opened Email composer to **$recipient**\n- **Subject:** $subject\n- **Body:** $body",
                speechResponse = "Drafting email to $recipient with subject $subject.",
                target = recipient
            )
        } catch (e: Exception) {
            Log.e(TAG, "Email intent failed: ${e.message}")
            MaxIntentActionResult(
                success = false,
                actionType = "EMAIL_INTENT",
                message = "⚠️ No email app available: ${e.message}",
                speechResponse = "No email app found on device."
            )
        }
    }

    /**
     * Opens turn-by-turn navigation or searches location in Google Maps.
     */
    fun navigateTo(
        destination: String,
        mode: String = "d", // 'd' driving, 'w' walking, 'b' bicycling, 'l' transit
        context: Context
    ): MaxIntentActionResult {
        return try {
            val navUri = Uri.parse("google.navigation:q=${Uri.encode(destination)}&mode=$mode")
            val mapIntent = Intent(Intent.ACTION_VIEW, navUri).apply {
                setPackage("com.google.android.apps.maps")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }

            if (mapIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(mapIntent)
            } else {
                // Fallback to geo URI
                val geoUri = Uri.parse("geo:0,0?q=${Uri.encode(destination)}")
                val fallbackIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(fallbackIntent)
            }

            MaxIntentActionResult(
                success = true,
                actionType = "NAVIGATE_INTENT",
                message = "🗺️ Starting navigation to **$destination**",
                speechResponse = "Starting navigation to $destination.",
                target = destination
            )
        } catch (e: Exception) {
            Log.e(TAG, "Navigation intent failed: ${e.message}")
            MaxIntentActionResult(
                success = false,
                actionType = "NAVIGATE_INTENT",
                message = "⚠️ Navigation failed: ${e.message}",
                speechResponse = "Could not start navigation to $destination."
            )
        }
    }

    /**
     * Sets an alarm using AlarmClock.ACTION_SET_ALARM.
     */
    fun setAlarm(
        hour: Int,
        minute: Int,
        label: String = "MAX Alarm",
        skipUi: Boolean = true,
        context: Context
    ): MaxIntentActionResult {
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour)
                putExtra(AlarmClock.EXTRA_MINUTES, minute)
                putExtra(AlarmClock.EXTRA_MESSAGE, label)
                putExtra(AlarmClock.EXTRA_SKIP_UI, skipUi)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            val timeStr = String.format("%02d:%02d", hour, minute)
            MaxIntentActionResult(
                success = true,
                actionType = "SET_ALARM",
                message = "⏰ Alarm set for **$timeStr** (\"$label\")",
                speechResponse = "Alarm set for $timeStr.",
                target = timeStr
            )
        } catch (e: Exception) {
            Log.e(TAG, "Set alarm failed: ${e.message}")
            MaxIntentActionResult(
                success = false,
                actionType = "SET_ALARM",
                message = "⚠️ Could not set alarm: ${e.message}",
                speechResponse = "Could not set alarm on this device."
            )
        }
    }

    /**
     * Sets a countdown timer using AlarmClock.ACTION_SET_TIMER.
     */
    fun setTimer(
        seconds: Int,
        label: String = "MAX Timer",
        skipUi: Boolean = true,
        context: Context
    ): MaxIntentActionResult {
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
                putExtra(AlarmClock.EXTRA_LENGTH, seconds)
                putExtra(AlarmClock.EXTRA_MESSAGE, label)
                putExtra(AlarmClock.EXTRA_SKIP_UI, skipUi)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            val mins = seconds / 60
            val secRem = seconds % 60
            val timeDesc = if (mins > 0 && secRem > 0) "$mins minutes $secRem seconds" else if (mins > 0) "$mins minutes" else "$seconds seconds"
            MaxIntentActionResult(
                success = true,
                actionType = "SET_TIMER",
                message = "⏳ Timer set for **$timeDesc** (\"$label\")",
                speechResponse = "Timer set for $timeDesc.",
                target = "$seconds"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Set timer failed: ${e.message}")
            MaxIntentActionResult(
                success = false,
                actionType = "SET_TIMER",
                message = "⚠️ Could not set timer: ${e.message}",
                speechResponse = "Could not set timer on this device."
            )
        }
    }

    /**
     * Plays music or searches tracks on Spotify, YouTube Music, or default media player.
     */
    fun playMusic(
        query: String,
        targetService: String = "auto", // "spotify", "youtube", "auto"
        context: Context
    ): MaxIntentActionResult {
        return try {
            val cleanQuery = query.trim()
            val service = targetService.lowercase()

            when {
                service == "spotify" || (service == "auto" && !cleanQuery.contains("youtube")) -> {
                    val intent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
                        putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
                        putExtra(MediaStore.EXTRA_MEDIA_TITLE, cleanQuery)
                        putExtra(MediaStore.EXTRA_MEDIA_ARTIST, cleanQuery)
                        putExtra(Intent.EXTRA_TITLE, cleanQuery)
                        setPackage("com.spotify.music")
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    if (intent.resolveActivity(context.packageManager) != null) {
                        context.startActivity(intent)
                        return MaxIntentActionResult(
                            success = true,
                            actionType = "PLAY_MUSIC",
                            message = "🎵 Playing **$cleanQuery** on Spotify",
                            speechResponse = "Playing $cleanQuery on Spotify.",
                            target = cleanQuery
                        )
                    }
                }
            }

            // YouTube / YouTube Music fallback
            val ytUri = Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(cleanQuery)}")
            val ytIntent = Intent(Intent.ACTION_VIEW, ytUri).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(ytIntent)
            MaxIntentActionResult(
                success = true,
                actionType = "PLAY_MUSIC",
                message = "▶️ Playing **$cleanQuery** on YouTube",
                speechResponse = "Playing $cleanQuery.",
                target = cleanQuery
            )
        } catch (e: Exception) {
            Log.e(TAG, "Play music failed: ${e.message}")
            MaxIntentActionResult(
                success = false,
                actionType = "PLAY_MUSIC",
                message = "⚠️ Could not play music: ${e.message}",
                speechResponse = "Could not play $query."
            )
        }
    }

    /**
     * Shares content to other apps using Android ACTION_SEND chooser.
     */
    fun shareContent(
        content: String,
        title: String = "Share with MAX",
        context: Context
    ): MaxIntentActionResult {
        return try {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, content)
                putExtra(Intent.EXTRA_TITLE, title)
            }
            val chooser = Intent.createChooser(sendIntent, title).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(chooser)
            MaxIntentActionResult(
                success = true,
                actionType = "SHARE_CONTENT",
                message = "📤 Opened Share Sheet for content: \"$content\"",
                speechResponse = "Opening share menu.",
                target = content
            )
        } catch (e: Exception) {
            Log.e(TAG, "Share failed: ${e.message}")
            MaxIntentActionResult(
                success = false,
                actionType = "SHARE_CONTENT",
                message = "⚠️ Could not open share sheet: ${e.message}",
                speechResponse = "Could not open share menu."
            )
        }
    }

    /**
     * Opens exact device settings pages (Wi-Fi, Bluetooth, Display, Sound, Accessibility, etc.).
     */
    fun openSettings(
        settingType: String,
        context: Context
    ): MaxIntentActionResult {
        val action = when (settingType.lowercase().trim()) {
            "wifi", "wi-fi", "internet" -> Settings.ACTION_WIFI_SETTINGS
            "bluetooth", "bt" -> Settings.ACTION_BLUETOOTH_SETTINGS
            "display", "brightness", "screen" -> Settings.ACTION_DISPLAY_SETTINGS
            "sound", "volume", "audio" -> Settings.ACTION_SOUND_SETTINGS
            "dnd", "do_not_disturb", "notification_policy" -> Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS
            "accessibility" -> Settings.ACTION_ACCESSIBILITY_SETTINGS
            "notification_listener", "notifications" -> Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS
            "battery", "battery_saver" -> Settings.ACTION_BATTERY_SAVER_SETTINGS
            "apps", "application_settings" -> Settings.ACTION_APPLICATION_SETTINGS
            "location", "gps" -> Settings.ACTION_LOCATION_SOURCE_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }

        return try {
            val intent = Intent(action).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            MaxIntentActionResult(
                success = true,
                actionType = "OPEN_SETTINGS",
                message = "⚙️ Opened **$settingType** Settings",
                speechResponse = "Opening $settingType settings.",
                target = settingType
            )
        } catch (e: Exception) {
            Log.e(TAG, "Open settings failed: ${e.message}")
            MaxIntentActionResult(
                success = false,
                actionType = "OPEN_SETTINGS",
                message = "⚠️ Could not open $settingType settings: ${e.message}",
                speechResponse = "Could not open settings."
            )
        }
    }
}
