package com.example.system.media

import android.content.ContentValues
import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import kotlin.math.sin
import kotlin.random.Random

object CreativeAudioManager {
    private const val TAG = "CreativeAudioManager"
    private var mediaPlayer: MediaPlayer? = null
    private val scope = CoroutineScope(Dispatchers.Main)
    private var progressJob: Job? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentTrackId = MutableStateFlow<String?>(null)
    val currentTrackId: StateFlow<String?> = _currentTrackId.asStateFlow()

    private val _playbackProgress = MutableStateFlow(0f) // 0.0 to 1.0
    val playbackProgress: StateFlow<Float> = _playbackProgress.asStateFlow()

    private val _currentPositionMs = MutableStateFlow(0)
    val currentPositionMs: StateFlow<Int> = _currentPositionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0)
    val durationMs: StateFlow<Int> = _durationMs.asStateFlow()

    // 32-band live dancing frequency equalizer levels (0.0 to 1.0 for each band)
    private val _visualizerBands = MutableStateFlow(List(32) { 0.05f })
    val visualizerBands: StateFlow<List<Float>> = _visualizerBands.asStateFlow()

    /**
     * Play synthesized WAV byte stream
     */
    fun playAudio(context: Context, trackId: String, wavBytes: ByteArray, loop: Boolean = false) {
        try {
            stopAudio()

            val tempFile = File(context.cacheDir, "lyria_${trackId}_${System.currentTimeMillis()}.wav")
            FileOutputStream(tempFile).use { it.write(wavBytes) }

            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(tempFile.absolutePath)
                isLooping = loop
                prepare()
                start()
            }

            _currentTrackId.value = trackId
            _isPlaying.value = true
            _durationMs.value = mediaPlayer?.duration ?: 15000

            mediaPlayer?.setOnCompletionListener {
                if (!loop) {
                    _isPlaying.value = false
                    _playbackProgress.value = 1f
                    stopProgressTracker()
                }
            }

            startProgressTracker()
        } catch (e: Exception) {
            Log.e(TAG, "Error playing audio", e)
            _isPlaying.value = false
        }
    }

    /**
     * Play base64 WAV data
     */
    fun playBase64Audio(context: Context, trackId: String, base64Wav: String, loop: Boolean = false) {
        try {
            val bytes = Base64.decode(base64Wav, Base64.DEFAULT)
            playAudio(context, trackId, bytes, loop)
        } catch (e: Exception) {
            Log.e(TAG, "Error decoding base64 audio", e)
        }
    }

    fun pauseAudio() {
        try {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
                _isPlaying.value = false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error pausing audio", e)
        }
    }

    fun resumeAudio() {
        try {
            if (mediaPlayer != null && !_isPlaying.value) {
                mediaPlayer?.start()
                _isPlaying.value = true
                startProgressTracker()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error resuming audio", e)
        }
    }

    fun togglePlayPause(context: Context, trackId: String, wavBytes: ByteArray?) {
        if (_currentTrackId.value == trackId && mediaPlayer != null) {
            if (_isPlaying.value) pauseAudio() else resumeAudio()
        } else if (wavBytes != null) {
            playAudio(context, trackId, wavBytes)
        }
    }

    fun seekTo(progressFraction: Float) {
        try {
            val dur = mediaPlayer?.duration ?: 0
            if (dur > 0) {
                val targetMs = (dur * progressFraction.coerceIn(0f, 1f)).toInt()
                mediaPlayer?.seekTo(targetMs)
                _playbackProgress.value = progressFraction
                _currentPositionMs.value = targetMs
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error seeking audio", e)
        }
    }

    fun stopAudio() {
        try {
            stopProgressTracker()
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
            _isPlaying.value = false
            _playbackProgress.value = 0f
            _currentPositionMs.value = 0
            _visualizerBands.value = List(32) { 0.05f }
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping audio", e)
        }
    }

    private fun startProgressTracker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            var phase = 0f
            while (isActive && mediaPlayer != null) {
                try {
                    val current = mediaPlayer?.currentPosition ?: 0
                    val dur = mediaPlayer?.duration ?: 1
                    if (dur > 0) {
                        _currentPositionMs.value = current
                        _playbackProgress.value = current.toFloat() / dur.toFloat()
                    }

                    // Generate responsive dancing visualizer bars
                    if (_isPlaying.value) {
                        phase += 0.35f
                        val bands = MutableList(32) { i ->
                            val freqVar = sin(phase + (i * 0.45f)).toFloat() * 0.4f + 0.5f
                            val noise = Random.nextFloat() * 0.3f
                            (freqVar * 0.7f + noise * 0.3f).coerceIn(0.1f, 1.0f)
                        }
                        _visualizerBands.value = bands
                    } else {
                        _visualizerBands.value = List(32) { 0.05f }
                    }
                } catch (e: Exception) {
                    // Ignore transient state
                }
                delay(50L) // 20 FPS visualizer & progress updates
            }
        }
    }

    private fun stopProgressTracker() {
        progressJob?.cancel()
        progressJob = null
    }

    /**
     * Save generated WAV audio track to Device Music / Storage
     */
    fun saveWavToDevice(context: Context, trackTitle: String, wavBytes: ByteArray): Uri? {
        return try {
            val fileName = "INSHAKE_LYRIA_${trackTitle.replace(Regex("[^a-zA-Z0-9_-]"), "_")}_${System.currentTimeMillis()}.wav"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Audio.Media.MIME_TYPE, "audio/wav")
                    put(MediaStore.Audio.Media.RELATIVE_PATH, Environment.DIRECTORY_MUSIC + "/INSHAKE_Studio")
                }
                val uri = context.contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(wavBytes) }
                }
                uri
            } else {
                val musicDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
                val appDir = File(musicDir, "INSHAKE_Studio").apply { mkdirs() }
                val file = File(appDir, fileName)
                FileOutputStream(file).use { it.write(wavBytes) }
                Uri.fromFile(file)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save WAV to device", e)
            null
        }
    }
}
