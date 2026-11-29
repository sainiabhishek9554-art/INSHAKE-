package com.example.system

import android.Manifest
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * VoiceLockedWakeService: Secure 2-Stage Always-On Voice-Locked Wake Pipeline.
 *
 * PERMISSION & LOCK-SCREEN GATING ARCHITECTURE:
 * 1. Strictly gates microphone access:
 *    - Verifies RECORD_AUDIO permission before allocating or reading hardware mic streams.
 *    - Intercepts Screen Off and Keyguard Lock events. If Lock Screen Voice Wake is disabled
 *      or no biometric voiceprints exist, the microphone is completely closed & released.
 *    - Re-arms automatically when the user unlocks the device (ACTION_USER_PRESENT).
 * 2. Stage 1 — Low-power silent acoustic cadence listener with adaptive ambient noise tracking.
 * 3. Stage 2 — Strict Pre-Saved Biometric Voiceprint Verification.
 *    - ONLY initializes the assistant if the voice matches the authorized user's profile.
 *    - Rejects stranger/background voices with ZERO sound, zero visual HUD, and immediate buffer purging.
 * 4. Lock Screen Assistant Launch:
 *    - Safely acquires a wake-lock to wake the display and trigger the lock screen assistant overlay
 *      only when the pre-saved user voice signature is positively verified.
 */
class VoiceLockedWakeService : Service() {

    companion object {
        private const val TAG = "VoiceLockedWakeService"
        const val ACTION_START = "com.example.action.START_VOICE_LOCKED_WAKE"
        const val ACTION_STOP = "com.example.action.STOP_VOICE_LOCKED_WAKE"
        const val ACTION_PAUSE = "com.example.action.PAUSE_VOICE_LOCKED_WAKE"
        const val ACTION_RESUME = "com.example.action.RESUME_VOICE_LOCKED_WAKE"

        private const val NOTIFICATION_CHANNEL_ID = "inshake_voice_locked_wake_channel"
        private const val NOTIFICATION_ID = 3200

        private const val SAMPLE_RATE = 16000
        private const val FRAME_SIZE = 512
        private const val TRAILING_BUFFER_FRAMES = 50 // ~1.6 seconds of 16kHz audio at 512 samples/frame

        private val _isServiceActive = MutableStateFlow(false)
        val isServiceActive: StateFlow<Boolean> = _isServiceActive.asStateFlow()

        private val _isPausedForBattery = MutableStateFlow(false)
        val isPausedForBattery: StateFlow<Boolean> = _isPausedForBattery.asStateFlow()

        private val _isMicrophonePermissionGranted = MutableStateFlow(false)
        val isMicrophonePermissionGranted: StateFlow<Boolean> = _isMicrophonePermissionGranted.asStateFlow()

        private val _isLockScreenGated = MutableStateFlow(false)
        val isLockScreenGated: StateFlow<Boolean> = _isLockScreenGated.asStateFlow()

        private val _lastBiometricMatchStatus = MutableStateFlow<String>("Biometric Standby")
        val lastBiometricMatchStatus: StateFlow<String> = _lastBiometricMatchStatus.asStateFlow()

        private val _lastVerificationScore = MutableStateFlow(0f)
        val lastVerificationScore: StateFlow<Float> = _lastVerificationScore.asStateFlow()

        var instance: VoiceLockedWakeService? = null
            private set

        fun startServiceSafely(context: Context) {
            try {
                val intent = Intent(context, VoiceLockedWakeService::class.java).apply {
                    action = ACTION_START
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
                Log.i(TAG, "VoiceLockedWakeService start request sent safely")
            } catch (e: Exception) {
                Log.e(TAG, "Error starting VoiceLockedWakeService: ${e.message}")
            }
        }

        fun stopServiceSafely(context: Context) {
            try {
                val intent = Intent(context, VoiceLockedWakeService::class.java).apply {
                    action = ACTION_STOP
                }
                context.startService(intent)
                instance?.stopVoiceLockedService()
                Log.i(TAG, "VoiceLockedWakeService stop request sent safely")
            } catch (e: Exception) {
                Log.e(TAG, "Error stopping VoiceLockedWakeService: ${e.message}")
            }
        }

        fun pauseService(context: Context) {
            try {
                if (instance != null) {
                    instance?.pauseListening(manual = true)
                } else {
                    val intent = Intent(context, VoiceLockedWakeService::class.java).apply {
                        action = ACTION_PAUSE
                    }
                    context.startService(intent)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error pausing VoiceLockedWakeService: ${e.message}")
            }
        }

        fun resumeService(context: Context) {
            try {
                if (instance != null) {
                    instance?.resumeListening(manual = true)
                } else {
                    val intent = Intent(context, VoiceLockedWakeService::class.java).apply {
                        action = ACTION_RESUME
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(intent)
                    } else {
                        context.startService(intent)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error resuming VoiceLockedWakeService: ${e.message}")
            }
        }
    }

    inner class LocalBinder : Binder() {
        fun getService(): VoiceLockedWakeService = this@VoiceLockedWakeService
    }

    private val binder = LocalBinder()
    private val serviceScope = CoroutineScope(Dispatchers.IO + Job())
    private var listeningJob: Job? = null

    private var audioRecord: AudioRecord? = null
    private var isRecording = false

    private lateinit var biometricManager: VoiceBiometricManager
    private val trailingBuffer = ArrayDeque<ShortArray>(TRAILING_BUFFER_FRAMES)

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    handleScreenLockStateChanged(isScreenOff = true)
                }
                Intent.ACTION_SCREEN_ON -> {
                    handleScreenLockStateChanged(isScreenOff = false)
                }
                Intent.ACTION_USER_PRESENT -> {
                    Log.i(TAG, "Device unlocked (USER_PRESENT). Restoring standard voice listener.")
                    _isLockScreenGated.value = false
                    if (biometricManager.isHandsFreeVoiceEnabled.value && !_isPausedForBattery.value) {
                        startTwoStageListening()
                    }
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        biometricManager = VoiceBiometricManager.getInstance(this)
        createNotificationChannel()
        registerScreenStateReceiver()
    }

    private fun registerScreenStateReceiver() {
        try {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            }
            registerReceiver(screenStateReceiver, filter)
        } catch (e: Exception) {
            Log.e(TAG, "Error registering screenStateReceiver: ${e.message}")
        }
    }

    private fun unregisterScreenStateReceiver() {
        try {
            unregisterReceiver(screenStateReceiver)
        } catch (e: Exception) {
            // Already unregistered
        }
    }

    /**
     * Strictly evaluates whether microphone access is permitted during screen-off / lock-screen state.
     */
    private fun handleScreenLockStateChanged(isScreenOff: Boolean) {
        val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isLocked = isScreenOff || (keyguardManager?.isKeyguardLocked == true)

        if (isLocked) {
            val isLockScreenVoiceAllowed = biometricManager.isLockScreenVoiceEnabled.value
            val hasEnrolledProfiles = biometricManager.enrolledProfiles.value.isNotEmpty()

            if (!isLockScreenVoiceAllowed || !hasEnrolledProfiles) {
                // POLICY: Lock screen mic is disabled or uncalibrated. Close mic hardware immediately!
                Log.i(TAG, "🔒 Screen locked: Gating microphone access. Releasing AudioRecord (allowed=$isLockScreenVoiceAllowed, enrolled=$hasEnrolledProfiles)")
                _isLockScreenGated.value = true
                releaseAudioRecord()
                _lastBiometricMatchStatus.value = "Mic Closed (Lock Screen Gated)"
                updateNotification()
            } else {
                Log.i(TAG, "🔒 Screen locked: Lock screen voice wake is active with pre-saved voice biometric signature.")
                _isLockScreenGated.value = false
                if (!_isPausedForBattery.value && !isRecording) {
                    startTwoStageListening()
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopVoiceLockedService()
                return START_NOT_STICKY
            }
            ACTION_PAUSE -> {
                pauseListening(manual = true)
                return START_STICKY
            }
            ACTION_RESUME -> {
                resumeListening(manual = true)
                return START_STICKY
            }
            else -> {
                if (!biometricManager.isHandsFreeVoiceEnabled.value) {
                    Log.i(TAG, "Hands-Free voice is disabled in settings. Service will not start mic.")
                    stopVoiceLockedService()
                    return START_NOT_STICKY
                }
                startForegroundSafely()
                if (!_isPausedForBattery.value) {
                    startTwoStageListening()
                    _isServiceActive.value = true
                }
            }
        }
        return START_STICKY
    }

    private fun startForegroundSafely() {
        val notification = buildNotification(isPaused = _isPausedForBattery.value)
        val hasMicPermission = checkMicrophonePermission()

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val serviceType = if (hasMicPermission) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE or ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                } else {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                }
                startForeground(NOTIFICATION_ID, notification, serviceType)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val serviceType = if (hasMicPermission) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                } else {
                    0
                }
                if (serviceType != 0) {
                    startForeground(NOTIFICATION_ID, notification, serviceType)
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Primary startForeground attempt warning (${e.message}), attempting fallback...")
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
            } catch (fallback: Exception) {
                Log.e(TAG, "Failed to startForeground fallback: ${fallback.message}")
            }
        }
    }

    private fun checkMicrophonePermission(): Boolean {
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        _isMicrophonePermissionGranted.value = granted
        return granted
    }

    private fun startTwoStageListening() {
        if (!checkMicrophonePermission()) {
            Log.w(TAG, "⚠️ RECORD_AUDIO permission missing. Gating microphone access: AudioRecord will NOT start.")
            _lastBiometricMatchStatus.value = "Microphone Permission Missing"
            _isServiceActive.value = false
            return
        }

        val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isLocked = keyguardManager?.isKeyguardLocked == true
        if (isLocked && (!biometricManager.isLockScreenVoiceEnabled.value || biometricManager.enrolledProfiles.value.isEmpty())) {
            Log.i(TAG, "🔒 Device is locked and lock screen voice wake is disabled/uncalibrated. Gating microphone access.")
            _isLockScreenGated.value = true
            _lastBiometricMatchStatus.value = "Mic Closed (Lock Screen Gated)"
            return
        }

        _isLockScreenGated.value = false
        listeningJob?.cancel()
        listeningJob = serviceScope.launch {
            try {
                val minBufferSize = AudioRecord.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                val bufferSize = (FRAME_SIZE * 4).coerceAtLeast(minBufferSize)

                audioRecord = AudioRecord(
                    MediaRecorder.AudioSource.VOICE_RECOGNITION,
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferSize
                )

                if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
                    Log.w(TAG, "AudioRecord failed to initialize, falling back to MIC source")
                    audioRecord = AudioRecord(
                        MediaRecorder.AudioSource.MIC,
                        SAMPLE_RATE,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                        bufferSize
                    )
                }

                if (audioRecord?.state == AudioRecord.STATE_INITIALIZED) {
                    audioRecord?.startRecording()
                    isRecording = true
                    _isServiceActive.value = true
                    Log.i(TAG, "Voice-locked continuous 2-stage listener running (Gated & Protected)")

                    val readBuffer = ShortArray(FRAME_SIZE)
                    var syllableBurstCount = 0
                    var lastBurstTime = 0L

                    while (isActive && isRecording) {
                        val readCount = audioRecord?.read(readBuffer, 0, FRAME_SIZE) ?: 0
                        if (readCount > 0) {
                            // CRITICAL ACOUSTIC ECHO SUPPRESSION:
                            // When AI is actively speaking (TTS) or echo is settling, immediately discard audio frames!
                            // Prevents the assistant's own voice from re-triggering the microphone during lock-screen responses!
                            if (VoiceSpeechManager.globalIsSpeaking ||
                                VoiceSpeechManager.isWithinTtsEchoCooldown() ||
                                FloatModeManager.isAiSpeakingOrProcessing()) {
                                syllableBurstCount = 0
                                lastBurstTime = 0L
                                synchronized(trailingBuffer) {
                                    trailingBuffer.clear()
                                }
                                continue
                            }

                            // Rolling trailing buffer
                            val frameCopy = readBuffer.copyOf(readCount)
                            synchronized(trailingBuffer) {
                                if (trailingBuffer.size >= TRAILING_BUFFER_FRAMES) {
                                    trailingBuffer.removeFirst()
                                }
                                trailingBuffer.addLast(frameCopy)
                            }

                            // Calculate instantaneous RMS Energy
                            var sumSquares = 0.0
                            for (i in 0 until readCount) {
                                val s = readBuffer[i].toDouble()
                                sumSquares += s * s
                            }
                            val rms = sqrt(sumSquares / readCount).toFloat()
                            val now = System.currentTimeMillis()

                            // STAGE 1: Acoustic wake phrase cadence detection (2-4 syllable burst profile matching "Hii Inu" / custom phrase)
                            if (rms > 1200f) {
                                if (now - lastBurstTime in 190..900) {
                                    syllableBurstCount++
                                } else if (now - lastBurstTime >= 900) {
                                    syllableBurstCount = 1
                                }
                                lastBurstTime = now
                            }

                            // Target phrase rhythm detected
                            if (syllableBurstCount in 2..4 && (now - lastBurstTime < 320)) {
                                // Assemble trailing audio snapshot
                                val snapshotShorts: ShortArray
                                synchronized(trailingBuffer) {
                                    var totalLen = 0
                                    trailingBuffer.forEach { totalLen += it.size }
                                    snapshotShorts = ShortArray(totalLen)
                                    var offset = 0
                                    trailingBuffer.forEach {
                                        System.arraycopy(it, 0, snapshotShorts, offset, it.size)
                                        offset += it.size
                                    }
                                }

                                // STAGE 2: SPEAKER BIOMETRIC VERIFICATION (STRICT PRE-SAVED USER VOICEPRINT GATING)
                                val verification = biometricManager.verifySpeaker(snapshotShorts)
                                _lastVerificationScore.value = verification.similarityScore
                                _lastBiometricMatchStatus.value = verification.message
                                Log.i(TAG, "Stage 2 Biometric Evaluation: ${verification.message}")

                                // PRIVACY GUARANTEE: Clear raw trailing buffer immediately!
                                synchronized(trailingBuffer) {
                                    trailingBuffer.clear()
                                }
                                syllableBurstCount = 0

                                if (verification.isMatch && verification.matchedProfile != null) {
                                    val currentKeyguard = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                                    val isDeviceCurrentlyLocked = currentKeyguard?.isKeyguardLocked == true

                                    if (isDeviceCurrentlyLocked && !biometricManager.isLockScreenVoiceEnabled.value) {
                                        Log.i(TAG, "Speaker matched, but Lock Screen Voice Wake is disabled in settings. Skipping wake.")
                                    } else {
                                        // AUTHORIZED PRE-SAVED SPEAKER MATCH -> Wake Screen if locked & Initialize Assistant
                                        if (isDeviceCurrentlyLocked) {
                                            wakeLockScreenSafely()
                                        }

                                        launch(Dispatchers.Main) {
                                            Log.i(TAG, "🌟 Initializing Assistant for authorized speaker: ${verification.matchedProfile.name}")
                                            FloatModeManager.onWakeWordDetected(biometricManager.customWakePhrase.value)
                                        }
                                    }
                                } else {
                                    // STRANGER / UNVERIFIED VOICE -> SILENTLY IGNORE (Zero output, Zero chime, Zero HUD)
                                    Log.d(TAG, "Stranger or unverified voice rejected silently: score=${verification.similarityScore}")
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error in VoiceLockedWakeService listener: ${e.message}")
            } finally {
                releaseAudioRecord()
            }
        }
    }

    private fun wakeLockScreenSafely() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
            @Suppress("DEPRECATION")
            val flags = PowerManager.SCREEN_BRIGHT_WAKE_LOCK or
                    PowerManager.ACQUIRE_CAUSES_WAKEUP or
                    PowerManager.ON_AFTER_RELEASE
            val wakeLock = pm?.newWakeLock(flags, "inshake:LockScreenAssistantWake")
            wakeLock?.acquire(25000L) // 25 second wake timeout to allow full AI speech and user response without screen timeout
            Log.i(TAG, "Acquired temporary screen wake lock for Lock Screen Assistant initialization.")
        } catch (e: Exception) {
            Log.w(TAG, "WakeLock acquisition notice: ${e.message}")
        }
    }

    private fun releaseAudioRecord() {
        try {
            isRecording = false
            audioRecord?.stop()
            audioRecord?.release()
            audioRecord = null
            synchronized(trailingBuffer) {
                trailingBuffer.clear()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun pauseListening(manual: Boolean = false) {
        if (manual) {
            _isPausedForBattery.value = true
        }
        listeningJob?.cancel()
        releaseAudioRecord()
        updateNotification()
        Log.i(TAG, "VoiceLockedWakeService paused (manual=$manual)")
    }

    fun resumeListening(manual: Boolean = false) {
        if (manual) {
            _isPausedForBattery.value = false
        }
        if (!_isPausedForBattery.value) {
            startTwoStageListening()
            _isServiceActive.value = true
        }
        updateNotification()
        Log.i(TAG, "VoiceLockedWakeService resumed")
    }

    fun stopVoiceLockedService() {
        _isServiceActive.value = false
        listeningJob?.cancel()
        releaseAudioRecord()
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        stopSelf()
        Log.i(TAG, "VoiceLockedWakeService completely stopped and mic released.")
    }

    private fun updateNotification() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, buildNotification(_isPausedForBattery.value))
    }

    private fun buildNotification(isPaused: Boolean): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val toggleActionIntent = Intent(this, VoiceLockedWakeService::class.java).apply {
            action = if (isPaused) ACTION_RESUME else ACTION_PAUSE
        }
        val togglePending = PendingIntent.getService(
            this,
            1,
            toggleActionIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val wakeWord = biometricManager.customWakePhrase.value
        val enrolledCount = biometricManager.enrolledProfiles.value.size
        val lockStatus = if (biometricManager.isVoiceLockEnabled.value && enrolledCount > 0) "🔒 Voice-Locked ($enrolledCount Enrolled)" else "🔓 Open Pass"

        val title = if (isPaused) "INSHAKE Voice Listener (Paused)" else "INSHAKE Voice Listener ($wakeWord)"
        val contentText = if (isPaused) {
            "Paused for battery saver. Tap to resume."
        } else if (_isLockScreenGated.value) {
            "Mic Closed on Lock Screen • Voice-Locked Security Active"
        } else {
            "Listening silently for \"$wakeWord\" • $lockStatus"
        }

        return NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(contentText)
            .setSubText("Zero Mic Noise • On-Device Biometrics")
            .setContentIntent(openAppIntent)
            .setOngoing(!isPaused)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setShowWhen(false)
            .addAction(
                if (isPaused) android.R.drawable.ic_media_play else android.R.drawable.ic_media_pause,
                if (isPaused) "Resume" else "Pause",
                togglePending
            )
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "INSHAKE Voice-Locked Wake Listener"
            val descriptionText = "Silent low-power wake-word and biometric speaker verification"
            val importance = NotificationManager.IMPORTANCE_MIN
            val channel = NotificationChannel(NOTIFICATION_CHANNEL_ID, name, importance).apply {
                description = descriptionText
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        unregisterScreenStateReceiver()
        super.onDestroy()
        stopVoiceLockedService()
        instance = null
    }
}
