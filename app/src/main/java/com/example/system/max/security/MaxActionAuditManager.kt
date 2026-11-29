package com.example.system.max.security

import android.content.Context
import android.media.AudioManager
import android.util.Log
import com.example.data.local.AppDatabase
import com.example.data.local.MaxActionAuditDao
import com.example.data.model.MaxActionAuditLogEntity
import com.example.system.AppUsageManager
import com.example.system.PhoneSystemController
import com.example.system.VoiceBiometricManager
import com.example.system.max.telecom.MaxAiReceptionistController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Action Audit Log & Reversible Undo Manager.
 * Guarantees accountability for every tool invoked by MAX, with state tracking and single-tap undo.
 */
object MaxActionAuditManager {

    private const val TAG = "MaxActionAuditManager"
    private val scope = CoroutineScope(Dispatchers.IO)

    private fun getDao(context: Context): MaxActionAuditDao {
        return AppDatabase.getDatabase(context).maxActionAuditDao()
    }

    /**
     * Records an executed action in the persistent audit trail.
     */
    fun recordAction(
        context: Context,
        toolName: String,
        argumentsJson: String = "{}",
        resultOutput: String,
        isSuccess: Boolean = true,
        isConfirmed: Boolean = false,
        riskLevel: String = "LOW",
        isTainted: Boolean = false,
        undoActionTag: String? = null,
        explainabilityReason: String = "Autonomous execution based on user intent."
    ) {
        scope.launch {
            try {
                val entity = MaxActionAuditLogEntity(
                    toolName = toolName,
                    argumentsJson = argumentsJson,
                    timestamp = System.currentTimeMillis(),
                    resultOutput = resultOutput.take(500),
                    isSuccess = isSuccess,
                    isConfirmed = isConfirmed,
                    riskLevel = riskLevel,
                    isTainted = isTainted,
                    isUndone = false,
                    undoActionTag = undoActionTag,
                    explainabilityReason = explainabilityReason
                )
                getDao(context).insertAuditLog(entity)
                Log.d(TAG, "Audit log recorded: $toolName [Risk: $riskLevel, Tainted: $isTainted, Reason: $explainabilityReason]")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to record audit log: ${e.message}")
            }
        }
    }

    fun getAuditLogsFlow(context: Context): Flow<List<MaxActionAuditLogEntity>> {
        return getDao(context).getAllLogsFlow(150)
    }

    /**
     * Executes the inverse/compensating operation for a reversible action.
     */
    suspend fun undoAction(
        context: Context,
        logId: Long,
        phoneController: PhoneSystemController
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val dao = getDao(context)
        val log = dao.getLogById(logId) ?: return@withContext Pair(false, "Audit record not found.")

        if (log.isUndone) {
            return@withContext Pair(false, "Action has already been undone.")
        }

        val tag = log.undoActionTag
        if (tag.isNullOrBlank()) {
            return@withContext Pair(false, "This action (${log.toolName}) cannot be undone.")
        }

        var undoSuccess = false
        var message = ""

        try {
            when (tag) {
                "UNDO_TORCH_OFF" -> {
                    phoneController.toggleFlashlight(false)
                    undoSuccess = true
                    message = "Flashlight turned back OFF."
                }
                "UNDO_TORCH_ON" -> {
                    phoneController.toggleFlashlight(true)
                    undoSuccess = true
                    message = "Flashlight turned back ON."
                }
                "UNDO_SILENT_MODE", "UNDO_VIBRATE_MODE" -> {
                    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                    am?.ringerMode = AudioManager.RINGER_MODE_NORMAL
                    undoSuccess = true
                    message = "Ringer mode restored to NORMAL."
                }
                "UNDO_NORMAL_MODE" -> {
                    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                    am?.ringerMode = AudioManager.RINGER_MODE_SILENT
                    undoSuccess = true
                    message = "Ringer mode restored to SILENT."
                }
                "UNDO_FOCUS_MODE" -> {
                    AppUsageManager.stopFocusMode()
                    undoSuccess = true
                    message = "Focus mode ended and app restrictions lifted."
                }
                "UNDO_VOICE_LOCK_ON" -> {
                    VoiceBiometricManager.getInstance(context).setVoiceLockEnabled(false)
                    undoSuccess = true
                    message = "Voice-Lock disabled."
                }
                "UNDO_VOICE_LOCK_OFF" -> {
                    VoiceBiometricManager.getInstance(context).setVoiceLockEnabled(true)
                    undoSuccess = true
                    message = "Voice-Lock re-enabled."
                }
                "UNDO_RECEPTIONIST_ON" -> {
                    MaxAiReceptionistController.setReceptionistEnabled(false)
                    undoSuccess = true
                    message = "AI Receptionist mode disabled."
                }
                "UNDO_RECEPTIONIST_OFF" -> {
                    MaxAiReceptionistController.setReceptionistEnabled(true)
                    undoSuccess = true
                    message = "AI Receptionist mode re-enabled."
                }
                else -> {
                    undoSuccess = false
                    message = "No undo handler defined for: $tag"
                }
            }

            if (undoSuccess) {
                dao.markAsUndone(logId)
                phoneController.hapticTick()
                Log.i(TAG, "Successfully executed undo for action ID: $logId [Tag: $tag]")
            }
        } catch (e: Exception) {
            undoSuccess = false
            message = "Undo failed: ${e.message}"
            Log.e(TAG, "Undo exception: ${e.message}", e)
        }

        return@withContext Pair(undoSuccess, message)
    }

    suspend fun clearAll(context: Context) = withContext(Dispatchers.IO) {
        getDao(context).clearAllAuditLogs()
    }
}
