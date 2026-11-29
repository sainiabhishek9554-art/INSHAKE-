package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Room Entity for Action Audit Logging.
 * Records every tool invocation, parameters, execution outcome, security taint status,
 * confirmation state, explainability rationale, and undo capability.
 */
@Entity(tableName = "max_action_audit_logs")
data class MaxActionAuditLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val toolName: String,
    val argumentsJson: String = "{}",
    val timestamp: Long = System.currentTimeMillis(),
    val resultOutput: String = "",
    val isSuccess: Boolean = true,
    val isConfirmed: Boolean = false,
    val riskLevel: String = "LOW",
    val isTainted: Boolean = false,
    val isUndone: Boolean = false,
    val undoActionTag: String? = null,
    val explainabilityReason: String = "Executed based on direct user voice command."
) {
    val formattedTime: String
        get() = SimpleDateFormat("hh:mm:ss a, dd MMM", Locale.getDefault()).format(Date(timestamp))

    val canBeUndone: Boolean
        get() = !isUndone && !undoActionTag.isNullOrBlank()
}

