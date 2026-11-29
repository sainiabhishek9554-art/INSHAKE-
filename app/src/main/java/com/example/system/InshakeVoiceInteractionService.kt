package com.example.system

import android.os.Bundle
import android.service.voice.VoiceInteractionService
import android.service.voice.VoiceInteractionSession
import android.util.Log

/**
 * InshakeVoiceInteractionService:
 * Core Android VoiceInteractionService that enables Android OS to register INSHAKE
 * as the system's Default Digital Assistant App (replacing Google Assistant).
 */
class InshakeVoiceInteractionService : VoiceInteractionService() {

    companion object {
        private const val TAG = "InshakeVoiceService"
        var instance: InshakeVoiceInteractionService? = null
            private set
    }

    override fun onReady() {
        super.onReady()
        instance = this
        Log.i(TAG, "INSHAKE VoiceInteractionService is READY as Default Assistant.")
    }

    override fun onShutdown() {
        if (instance == this) {
            instance = null
        }
        super.onShutdown()
        Log.i(TAG, "INSHAKE VoiceInteractionService is shutdown.")
    }

    fun triggerAssistSession(args: Bundle? = null) {
        try {
            showSession(args ?: Bundle(), VoiceInteractionSession.SHOW_WITH_ASSIST or VoiceInteractionSession.SHOW_WITH_SCREENSHOT)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to show session: ${e.message}", e)
        }
    }
}
