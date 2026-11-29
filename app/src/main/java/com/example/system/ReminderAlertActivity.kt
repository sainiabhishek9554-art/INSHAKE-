package com.example.system

import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.MainActivity
import com.example.R
import com.example.data.model.ReminderAlarmItem
import com.example.ui.theme.CyberBlack
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberCardSurface
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPurple
import java.util.Locale

/**
 * ReminderAlertActivity: High-Priority Full Screen Popup for INSHAKE Routine Reminders.
 *
 * Automatically turns screen on, wakes device, and displays over the lockscreen / any active app.
 * Simultaneously plays alarm alert and loudly speaks the reminder message over the speaker.
 */
class ReminderAlertActivity : ComponentActivity(), TextToSpeech.OnInitListener {

    private var textToSpeech: TextToSpeech? = null
    private var ringtone: Ringtone? = null
    private var alarmId: Long = 0L
    private var alarmTitle: String = "INSHAKE Reminder"
    private var alarmNotes: String = ""
    private var timeDisplay: String = ""

    private var isTtsReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Ensure Activity wakes up the device and shows over lockscreen
        turnScreenOnAndUnlock()

        alarmId = intent.getLongExtra("ALARM_ID", 0L)
        alarmTitle = intent.getStringExtra("ALARM_TITLE") ?: "Routine Reminder"
        alarmNotes = intent.getStringExtra("ALARM_NOTES") ?: "Routine task for Master Abhishek Saini"
        timeDisplay = intent.getStringExtra("TIME_DISPLAY") ?: "Now"

        // Initialize Text-To-Speech for loud speaker announcement
        textToSpeech = TextToSpeech(applicationContext, this)

        // Play alarm sound and vibration
        startAlarmAudioAndVibration()

        setContent {
            ReminderAlertScreen(
                title = alarmTitle,
                message = alarmNotes,
                timeDisplay = timeDisplay,
                onReplayVoice = { speakReminderOverSpeaker() },
                onSnooze = { snoozeReminder() },
                onDismiss = { dismissReminder() },
                onOpenApp = { openInshakeApp() }
            )
        }
    }

    private fun turnScreenOnAndUnlock() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            keyguardManager?.requestDismissKeyguard(this, null)
        }
        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        )
    }

    private fun startAlarmAudioAndVibration() {
        try {
            // Set max alarm volume for crystal clear voice & chime
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            audioManager?.let { am ->
                val maxAlarmVol = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
                val targetVol = (maxAlarmVol * 0.9f).toInt().coerceAtLeast(1)
                am.setStreamVolume(AudioManager.STREAM_ALARM, targetVol, 0)
            }

            // Ringtone
            val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ringtone = RingtoneManager.getRingtone(applicationContext, alarmUri)?.apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    audioAttributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                }
                play()
            }

            // Vibration pattern
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator?.vibrate(
                    VibrationEffect.createWaveform(longArrayOf(0, 500, 200, 500, 200, 700), -1)
                )
            } else {
                @Suppress("DEPRECATION")
                val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 500, 200, 500, 200, 700), -1)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isTtsReady = true
            textToSpeech?.let { tts ->
                val result = tts.setLanguage(Locale("hi", "IN"))
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts.language = Locale.ENGLISH
                }
                // Speak out loud over speaker
                speakReminderOverSpeaker()
            }
        }
    }

    private fun speakReminderOverSpeaker() {
        if (!isTtsReady) return
        textToSpeech?.let { tts ->
            val speechAnnouncement = "Attention Master Abhishek! Your routine reminder: $alarmNotes. Time is $timeDisplay."
            val params = Bundle().apply {
                putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_ALARM)
            }
            tts.speak(speechAnnouncement, TextToSpeech.QUEUE_FLUSH, params, "routine_reminder_alert_${System.currentTimeMillis()}")
        }
    }

    private fun snoozeReminder() {
        stopAllAlerts()
        val scheduler = AlarmReminderScheduler(applicationContext)
        val snoozeTimeMillis = System.currentTimeMillis() + (5 * 60_000L)
        val snoozedItem = ReminderAlarmItem(
            id = if (alarmId > 0) alarmId else (System.currentTimeMillis() % 100000),
            title = alarmTitle,
            timeDisplay = "Snoozed 5m",
            triggerTimestamp = snoozeTimeMillis,
            isAlarm = true,
            isEnabled = true,
            notes = alarmNotes
        )
        scheduler.scheduleAlarm(snoozedItem)
        finish()
    }

    private fun dismissReminder() {
        stopAllAlerts()
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        notificationManager?.cancelAll()
        finish()
    }

    private fun openInshakeApp() {
        stopAllAlerts()
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("FROM_ROUTINE_REMINDER", true)
            putExtra("ROUTINE_MESSAGE", alarmNotes)
        }
        startActivity(intent)
        finish()
    }

    private fun stopAllAlerts() {
        try {
            ringtone?.let {
                if (it.isPlaying) it.stop()
            }
            textToSpeech?.stop()
        } catch (_: Exception) {}
    }

    override fun onDestroy() {
        super.onDestroy()
        stopAllAlerts()
        textToSpeech?.shutdown()
        textToSpeech = null
    }
}

@Composable
fun ReminderAlertScreen(
    title: String,
    message: String,
    timeDisplay: String,
    onReplayVoice: () -> Unit,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit,
    onOpenApp: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    var isVoicePlaying by remember { mutableStateOf(true) }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        // Futuristic Cyber Background
        Image(
            painter = painterResource(id = R.drawable.img_main_bg),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Dark gradient scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            CyberBlack.copy(alpha = 0.82f),
                            CyberBlack.copy(alpha = 0.92f),
                            CyberBlack.copy(alpha = 0.98f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Status & Header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                // Pulsing Holographic Alarm Radar
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .scale(pulseScale),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(110.dp)
                            .clip(CircleShape)
                            .background(NeonAmber.copy(alpha = 0.15f))
                            .border(2.dp, NeonAmber, CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(85.dp)
                            .clip(CircleShape)
                            .background(NeonAmber.copy(alpha = 0.25f))
                            .border(1.dp, NeonCyan, CircleShape)
                    )
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = "Active Reminder Alarm",
                        tint = NeonAmber,
                        modifier = Modifier.size(46.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "⚡ INSHAKE ROUTINE REMINDER",
                    color = NeonCyan,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.5.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Master Abhishek Saini • $timeDisplay",
                    color = CyberTextSecondary,
                    fontSize = 12.5.sp
                )
            }

            // Central Message Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .border(
                        BorderStroke(
                            1.5.dp,
                            Brush.linearGradient(listOf(NeonAmber, NeonCyan, NeonPurple))
                        ),
                        RoundedCornerShape(20.dp)
                    ),
                color = CyberDarkSurface.copy(alpha = 0.94f)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Alarm,
                            contentDescription = null,
                            tint = NeonAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = title.uppercase(),
                            color = NeonAmber,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = message.ifBlank { "Routine Reminder active for Master Abhishek" },
                        color = CyberTextPrimary,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        lineHeight = 26.sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Voice Speaker Status Pill
                    Surface(
                        onClick = {
                            isVoicePlaying = true
                            onReplayVoice()
                        },
                        shape = RoundedCornerShape(20.dp),
                        color = NeonEmerald.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, NeonEmerald)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VolumeUp,
                                contentDescription = "Speaker Announcement",
                                tint = NeonEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "🔊 Replay Speaker Voice",
                                color = NeonEmerald,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Bottom Action Controls
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Primary Dismiss Button
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("dismiss_routine_reminder_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonEmerald,
                        contentColor = CyberBlack
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Dismiss",
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "DISMISS / DONE",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.sp
                        )
                    }
                }

                // Row: Snooze & Open App
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onSnooze,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("snooze_routine_reminder_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, NeonAmber),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonAmber)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Snooze,
                                contentDescription = "Snooze",
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "SNOOZE 5M",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenApp,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("open_inshake_from_reminder_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, NeonCyan),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.OpenInNew,
                                contentDescription = "Open Inshake",
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "OPEN INSHAKE",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
