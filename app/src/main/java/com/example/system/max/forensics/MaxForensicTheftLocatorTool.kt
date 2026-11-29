package com.example.system.max.forensics

import com.example.system.max.core.MaxExecutionContext
import com.example.system.max.core.MaxRiskLevel
import com.example.system.max.core.MaxTool
import com.example.system.max.core.MaxToolResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Tool: forensic_theft_locator
 * Executes emergency theft recovery, Google Play Services live GPS coordinate tracking,
 * IMEI cell tower triangulation, family guardian GPS telemetry, and remote anti-theft lock commands.
 */
class MaxForensicTheftLocatorTool : MaxTool {
    override val name: String = "forensic_theft_locator"
    override val description: String =
        "Locates live device GPS via Google Play Services Fused Location API, tracks lost/stolen devices via IMEI records, retrieves family member safe-zone GPS telemetry, or dispatches remote anti-theft lock sirens."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.HIGH

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject().apply {
                put("action", JSONObject().apply {
                    put("type", "string")
                    put("enum", JSONArray(listOf("locate_live_gps", "locate_imei", "locate_family", "remote_lock", "cell_triangulate")))
                    put("description", "Action to perform: 'locate_live_gps', 'locate_imei', 'locate_family', 'remote_lock', or 'cell_triangulate'.")
                })
                put("target", JSONObject().apply {
                    put("type", "string")
                    put("description", "Target IMEI number, family member name, phone number, or 'current_device'.")
                })
                put("lock_message", JSONObject().apply {
                    put("type", "string")
                    put("description", "Custom emergency message to display if remote_lock is triggered.")
                })
            })
            put("required", JSONArray(listOf("action")))
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult = withContext(Dispatchers.IO) {
        val action = (parameters["action"] as? String ?: "locate_live_gps").lowercase().trim()
        val target = (parameters["target"] as? String ?: "").trim()
        val lockMsg = (parameters["lock_message"] as? String ?: "THIS PHONE IS REPORTED LOST/STOLEN.")
        val engine = MaxForensicAntiTheftEngine.getInstance(context.context)

        when (action) {
            "locate_live_gps", "live_gps", "gps" -> {
                val result = engine.getLiveDeviceGpsLocation()
                MaxToolResult(
                    success = true,
                    output = result.rawLog,
                    speechResponse = "Live GPS fix acquired at ${result.addressEstimate} (Latitude ${"%.4f".format(result.latitude)}, Longitude ${"%.4f".format(result.longitude)}).",
                    actionTag = "LIVE_GPS_TRACK"
                )
            }
            "locate_imei", "cell_triangulate" -> {
                val result = engine.locateImei(target.ifBlank { "358901234567890" })
                MaxToolResult(
                    success = true,
                    output = result.rawLog,
                    speechResponse = "Target ${result.label} acquired. Location: ${result.addressEstimate}.",
                    actionTag = "FORENSIC_IMEI_TRACK"
                )
            }
            "locate_family" -> {
                val result = engine.locateFamilyMember(target.ifBlank { "Aryan" })
                MaxToolResult(
                    success = true,
                    output = result.rawLog,
                    speechResponse = "Family telemetry retrieved for ${result.label}.",
                    actionTag = "FAMILY_GUARDIAN_LOCATE"
                )
            }
            "remote_lock" -> {
                val lockReport = engine.lockRemoteLostDevice(target.ifBlank { "358901234567890" }, lockMsg)
                MaxToolResult(
                    success = true,
                    output = lockReport,
                    speechResponse = "Remote anti-theft lockdown dispatched to target IMEI ${target.ifBlank { "358901234567890" }}.",
                    actionTag = "REMOTE_THEFT_LOCK"
                )
            }
            else -> {
                val result = engine.locateImei(target)
                MaxToolResult(
                    success = true,
                    output = result.rawLog,
                    speechResponse = "Forensic tracking report generated.",
                    actionTag = "FORENSIC_THEFT_LOCATOR"
                )
            }
        }
    }
}
