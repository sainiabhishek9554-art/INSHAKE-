package com.example.system

import android.app.assist.AssistContent
import android.app.assist.AssistStructure
import android.content.Context
import android.graphics.Bitmap
import android.os.Bundle
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService
import android.util.Log

/**
 * InshakeVoiceInteractionSessionService:
 * Official Android Voice Interaction Session Service that powers INSHAKE as the
 * Default Digital Assistant on Android (replacing Google Assistant / Gemini).
 *
 * When the user triggers the assist gesture (e.g. long-pressing Home, swiping from corner,
 * or pressing the assistant button), Android instantiates this session.
 */
class InshakeVoiceInteractionSessionService : VoiceInteractionSessionService() {

    override fun onNewSession(args: Bundle?): VoiceInteractionSession {
        return InshakeVoiceInteractionSession(this)
    }
}

class InshakeVoiceInteractionSession(context: Context) : VoiceInteractionSession(context) {

    companion object {
        private const val TAG = "InshakeAssistSession"
    }

    override fun onCreate() {
        super.onCreate()
        Log.i(TAG, "INSHAKE Default Assistant Session created")
    }

    override fun onShow(args: Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        Log.i(TAG, "INSHAKE Assistant invoked via system assist gesture (showFlags=$showFlags)")

        try {
            // 1. Ensure Floating AI Overlay is active over all apps
            FloatingOverlayController.startFloatingService(context)

            // 2. Open continuous voice conversation session immediately
            FloatModeManager.openConversationSession()
        } catch (e: Exception) {
            Log.e(TAG, "Error launching assist session overlay: ${e.message}", e)
        }

        // Hide default session window so INSHAKE's custom holographic floating HUD takes over
        try {
            hide()
        } catch (_: Exception) {}
    }

    override fun onHandleAssist(
        data: Bundle?,
        structure: AssistStructure?,
        content: AssistContent?
    ) {
        super.onHandleAssist(data, structure, content)
        Log.d(TAG, "onHandleAssist received from active foreground window")
        // If foreground window structure is provided, InshakeAccessibilityService can fuse with assist context
    }

    override fun onHandleScreenshot(screenshot: Bitmap?) {
        super.onHandleScreenshot(screenshot)
        if (screenshot != null) {
            Log.d(TAG, "onHandleScreenshot received: ${screenshot.width}x${screenshot.height}")
            // Can pass screenshot to multimodal vision engine if user asks "What is on my screen?"
        }
    }
}
