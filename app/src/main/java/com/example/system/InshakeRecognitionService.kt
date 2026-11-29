package com.example.system

import android.content.Intent
import android.speech.RecognitionService
import android.util.Log

/**
 * InshakeRecognitionService:
 * Speech Recognition Service companion for VoiceInteractionService.
 * Directs speech recognition events to INSHAKE's voice engine.
 */
class InshakeRecognitionService : RecognitionService() {

    companion object {
        private const val TAG = "InshakeRecognitionSvc"
    }

    override fun onStartListening(recognizerIntent: Intent?, listener: Callback?) {
        Log.d(TAG, "onStartListening called")
        // Delegated to FloatModeManager / VoiceSpeechManager
    }

    override fun onCancel(listener: Callback?) {
        Log.d(TAG, "onCancel called")
    }

    override fun onStopListening(listener: Callback?) {
        Log.d(TAG, "onStopListening called")
    }
}
