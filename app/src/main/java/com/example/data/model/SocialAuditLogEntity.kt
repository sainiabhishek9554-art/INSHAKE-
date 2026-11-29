package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Local Room Entity for logging all AI-driven social and messaging actions.
 * Ensures complete transparency, verifiable audit trails, and rate limit compliance.
 */
@Entity(tableName = "social_audit_logs")
data class SocialAuditLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val app: String, // "instagram", "whatsapp", "telegram"
    val action: String, // "comment", "like", "reply", "read", "send_message"
    val target: String?, // e.g. "Raj's latest post", "@channel", "Group"
    val contentSnippet: String?,
    val isSuccess: Boolean,
    val errorMessage: String? = null,
    val latencyMs: Long = 0L
)
