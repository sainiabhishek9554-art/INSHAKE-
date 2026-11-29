package com.example.system.max.telecom

import android.util.Log

enum class BossCommandType {
    ANSWER_SPEAKER,           // "Call uthao" -> answer call, speaker ON
    ANSWER_AND_SPEAK_FOR_ME,  // "Call uthao aur bol do..." -> answer, speak for me, listen & relay
    REJECT_CALL,              // "Cut kar do" / "kaat do"
    REJECT_AND_SMS,           // "Message bhej do ki baad me call karta hu"
    SILENCE_RINGER,           // "Silent kar do" / "ignore"
    SCHEDULE_CALLBACK_REMINDER, // "Baad me call karunga" -> reject, SMS, set reminder
    HANDOVER_TO_BOSS,         // "call mujhe do"
    CUSTOM_INSTRUCTION        // Any custom instruction to deliver to caller
}

data class BossCommandDecision(
    val commandType: BossCommandType,
    val customInstructionToCaller: String? = null,
    val smsTextToSend: String? = null,
    val isFastPath: Boolean = true
)

object MaxReceptionistBossInterpreter {

    private const val TAG = "MaxBossInterpreter"

    /**
     * Parses Boss's spoken response into a structured decision in under 1s fast-path or via intent logic.
     */
    fun interpretBossCommand(
        spokenInput: String,
        maxGender: String = "DUNGA" // "DUNGA" -> dunga, "DUNGI" -> dungi
    ): BossCommandDecision {
        val lower = spokenInput.lowercase().trim()

        // 1. Handover
        if (lower.contains("call mujhe do") || lower.contains("main baat karta hu") || lower.contains("mujhe do")) {
            return BossCommandDecision(BossCommandType.HANDOVER_TO_BOSS)
        }

        // 2. Reject
        if (lower == "cut kar do" || lower == "kaat do" || lower == "reject" || lower == "cut karo" || lower == "disconnect") {
            return BossCommandDecision(BossCommandType.REJECT_CALL)
        }

        // 3. Silence / Ignore
        if (lower == "silent kar do" || lower == "ignore" || lower == "silent" || lower == "chup karo") {
            return BossCommandDecision(BossCommandType.SILENCE_RINGER)
        }

        // 4. Reject & Send SMS
        if (lower.contains("message bhej do") || lower.contains("sms kar do") || lower.contains("text kar do")) {
            val smsMessage = if (lower.contains("baad me")) "Baad me call karta hu." else "Abhi busy hu, baad me baat karte hain."
            return BossCommandDecision(
                commandType = BossCommandType.REJECT_AND_SMS,
                smsTextToSend = smsMessage
            )
        }

        // 5. Schedule Callback Reminder & Reject
        if (lower.contains("baad me call karunga") || lower.contains("baad me baat karenge")) {
            return BossCommandDecision(
                commandType = BossCommandType.SCHEDULE_CALLBACK_REMINDER,
                smsTextToSend = "Baad me call karta hu."
            )
        }

        // 6. Direct Answer with Speaker
        if (lower == "call uthao" || lower == "uthao" || lower == "answer" || lower == "pick up") {
            return BossCommandDecision(BossCommandType.ANSWER_SPEAKER)
        }

        // 7. Answer & Speak for me (e.g. "Call uthao aur bol do abhi busy hu, koi kaam ho to bata dijiye")
        if (lower.contains("aur bol do") || lower.contains("bol do") || lower.contains("keh do") || lower.contains("tell them")) {
            val verbEnding = if (maxGender == "DUNGI") "dungi" else "dunga"
            val customText = extractCustomInstruction(spokenInput, verbEnding)
            return BossCommandDecision(
                commandType = BossCommandType.ANSWER_AND_SPEAK_FOR_ME,
                customInstructionToCaller = customText,
                isFastPath = true
            )
        }

        // Default: If unparsed, treat as custom instruction to speak to caller
        val verbEnding = if (maxGender == "DUNGI") "dungi" else "dunga"
        return BossCommandDecision(
            commandType = BossCommandType.ANSWER_AND_SPEAK_FOR_ME,
            customInstructionToCaller = "Namaste, Boss ne kaha hai ki '$spokenInput'. Aapko koi message Dena ho to bata dijiye, main unhe bata $verbEnding.",
            isFastPath = false
        )
    }

    private fun extractCustomInstruction(rawInput: String, verbEnding: String): String {
        val lower = rawInput.lowercase()
        return if (lower.contains("busy hu") || lower.contains("busy hai")) {
            "Namaste, Boss abhi busy hain. Aapko koi kaam ho to bata dijiye, main unhe bata $verbEnding."
        } else if (lower.contains("kal call") || lower.contains("kal baat")) {
            "Namaste, Boss ne kaha hai ki woh kal call karenge. Koi urgeny ho to bata dijiye."
        } else {
            val cleaned = rawInput.replace(Regex("(?i)call uthao aur|bol do|keh do"), "").trim()
            "Namaste, Boss ne kaha hai ki '$cleaned'. Main unhe aapka message bata $verbEnding."
        }
    }
}
