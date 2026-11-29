package com.example.system.max.voice

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

/**
 * Natural Multilingual TTS Synthesizer for MAX.
 * Features:
 * - Sentence-level language detection (Hindi/Hinglish vs English)
 * - Optimal pitch & speech rate tuning for human-sounding cadence
 * - Clear Hindi pronunciation without Western accent
 * - Zero-latency flush & stop for instant barge-in
 */
class MaxTtsSynthesizer(private val context: Context) : TextToSpeech.OnInitListener {

    companion object {
        private const val TAG = "MaxTtsSynthesizer"
        private val HINDI_DEVANAGARI_REGEX = Regex("[\\u0900-\\u097F]")
        private val HINGLISH_KEYWORDS = setOf(
            "karo", "kare", "karna", "hai", "hain", "nahi", "raha", "rahe", "rahi",
            "chalu", "batao", "dhanyawad", "kaise", "kya", "kyu", "kyun", "accha",
            "shukriya", "namaste", "bhejo", "kholiye", "chalo", "baje", "subah", "shaam",
            "roko", "rukna", "sunao", "boliye", "kripya", "badhao", "kam"
        )
    }

    private var tts: TextToSpeech? = null
    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val utteranceCounter = AtomicInteger(0)

    var onSpeechStarted: (() -> Unit)? = null
    var onSpeechFinished: (() -> Unit)? = null
    var onSpeechError: ((String) -> Unit)? = null

    // Preferred Speech Parameters
    var speechRate: Float = 1.02f
    var pitch: Float = 1.0f

    init {
        try {
            tts = TextToSpeech(context.applicationContext, this)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize TTS engine: ${e.message}")
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            _isReady.value = true
            tts?.setSpeechRate(speechRate)
            tts?.setPitch(pitch)

            // Select best available Indian English or Hindi voice
            try {
                val hindiLocale = Locale("hi", "IN")
                val langResult = tts?.isLanguageAvailable(hindiLocale)
                if (langResult == TextToSpeech.LANG_AVAILABLE || langResult == TextToSpeech.LANG_COUNTRY_AVAILABLE) {
                    tts?.language = hindiLocale
                } else {
                    tts?.language = Locale("en", "IN")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Error setting initial TTS language: ${e.message}")
            }

            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                    onSpeechStarted?.invoke()
                }

                override fun onDone(utteranceId: String?) {
                    _isSpeaking.value = false
                    onSpeechFinished?.invoke()
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                    onSpeechError?.invoke("TTS Error on utterance $utteranceId")
                }
            })
            Log.d(TAG, "MAX Natural TTS Synthesizer initialized successfully")
        } else {
            Log.e(TAG, "TTS Initialization failed with status code $status")
        }
    }

    /**
     * Synthesizes and speaks text with automatic per-sentence language detection.
     */
    fun speak(text: String, defaultLanguage: String = "hi-IN", flushQueue: Boolean = true) {
        if (!_isReady.value || text.isBlank()) return
        val ttsInstance = tts ?: return

        val cleanText = sanitizeTextForSpeech(text)
        if (cleanText.isBlank()) return

        // Sentence splitting for smooth multi-language flow
        val sentences = splitIntoSentences(cleanText)
        val queueMode = if (flushQueue) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD

        _isSpeaking.value = true

        for (index in sentences.indices) {
            val sentence = sentences[index]
            val detectedLocale = detectSentenceLocale(sentence, defaultLanguage)

            try {
                ttsInstance.language = detectedLocale
                ttsInstance.setSpeechRate(speechRate)
                ttsInstance.setPitch(pitch)
            } catch (e: Exception) {
                Log.w(TAG, "Failed setting language $detectedLocale for sentence: ${e.message}")
            }

            val utteranceId = "MAX_TTS_${utteranceCounter.incrementAndGet()}"
            val params = Bundle().apply {
                putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
            }

            val currentQueueMode = if (index == 0) queueMode else TextToSpeech.QUEUE_ADD
            ttsInstance.speak(sentence, currentQueueMode, params, utteranceId)
        }
    }

    /**
     * Instantly stops speech synthesis (Barge-in).
     */
    fun stop() {
        try {
            tts?.stop()
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping TTS: ${e.message}")
        }
        _isSpeaking.value = false
    }

    /**
     * Shuts down TTS resources.
     */
    fun destroy() {
        try {
            tts?.stop()
            tts?.shutdown()
            tts = null
        } catch (e: Exception) {
            Log.w(TAG, "Error shutting down TTS: ${e.message}")
        }
        _isReady.value = false
        _isSpeaking.value = false
    }

    /**
     * Detects whether sentence is Hindi (Devanagari or Hinglish) or English.
     */
    private fun detectSentenceLocale(sentence: String, defaultLanguageTag: String): Locale {
        // 1. Devanagari Script check -> Pure Hindi
        if (HINDI_DEVANAGARI_REGEX.containsMatchIn(sentence)) {
            return Locale("hi", "IN")
        }

        // 2. Hinglish Keyword density check
        val lowerWords = sentence.lowercase().split(Regex("[^a-zA-Z]+")).filter { it.isNotBlank() }
        val hinglishMatchCount = lowerWords.count { HINGLISH_KEYWORDS.contains(it) }

        if (hinglishMatchCount > 0 && hinglishMatchCount.toFloat() / maxOf(1, lowerWords.size) >= 0.25f) {
            return Locale("hi", "IN")
        }

        // 3. Fallback to default specified tag or Indian English
        return when {
            defaultLanguageTag.startsWith("hi", ignoreCase = true) -> Locale("hi", "IN")
            defaultLanguageTag.startsWith("en", ignoreCase = true) -> Locale("en", "IN")
            else -> Locale.forLanguageTag(defaultLanguageTag) ?: Locale.US
        }
    }

    private fun splitIntoSentences(text: String): List<String> {
        return text.split(Regex("(?<=[.!?।\n])\\s+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
    }

    private fun sanitizeTextForSpeech(text: String): String {
        return text
            .replace(Regex("[📌💡•━═─#*`_~\\[\\]()<>{}]"), " ")
            .replace(Regex("\\bhttps?://\\S+"), "")
            .replace(Regex("\\[ACTION:[^\\]]+\\]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
