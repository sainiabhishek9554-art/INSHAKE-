package com.example.system.max.intents

import com.example.system.max.core.MaxExecutionContext
import com.example.system.max.core.MaxRiskLevel
import com.example.system.max.core.MaxTool
import com.example.system.max.core.MaxToolResult
import org.json.JSONArray
import org.json.JSONObject

/**
 * Tool: open_app
 */
class MaxOpenAppTool : MaxTool {
    override val name: String = "open_app"
    override val description: String = "Opens an installed application on the phone (e.g., 'WhatsApp', 'Instagram', 'YouTube', 'Chrome', 'Spotify', 'Settings')."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.LOW

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("name", name)
            put("description", description)
            put("parameters", JSONObject().apply {
                put("type", "object")
                put("required", JSONArray(listOf("app_name")))
                put("properties", JSONObject().apply {
                    put("app_name", JSONObject().apply {
                        put("type", "string")
                        put("description", "Name or package of the app to launch (e.g. 'instagram', 'whatsapp', 'camera')")
                    })
                })
            })
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult {
        val appName = parameters["app_name"] as? String ?: ""
        val result = MaxIntentController.openApp(appName, context.context)
        return MaxToolResult(
            success = result.success,
            output = result.message,
            speechResponse = result.speechResponse,
            actionTag = "OPEN_APP",
            data = mapOf("target" to (result.target ?: appName))
        )
    }
}

/**
 * Tool: send_whatsapp_intent
 */
class MaxSendWhatsAppIntentTool : MaxTool {
    override val name: String = "send_whatsapp_intent"
    override val description: String = "Composes and sends a WhatsApp message to a specific contact or phone number via official deep link."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.HIGH

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("name", name)
            put("description", description)
            put("parameters", JSONObject().apply {
                put("type", "object")
                put("required", JSONArray(listOf("recipient", "message")))
                put("properties", JSONObject().apply {
                    put("recipient", JSONObject().apply {
                        put("type", "string")
                        put("description", "Name of the contact or phone number with country code")
                    })
                    put("message", JSONObject().apply {
                        put("type", "string")
                        put("description", "Text message body to send")
                    })
                })
            })
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult {
        val recipient = parameters["recipient"] as? String ?: ""
        val message = parameters["message"] as? String ?: ""
        val result = MaxIntentController.sendWhatsApp(recipient, message, context.context)
        return MaxToolResult(
            success = result.success,
            output = result.message,
            speechResponse = result.speechResponse,
            actionTag = "WHATSAPP_INTENT",
            data = mapOf("recipient" to recipient)
        )
    }
}

/**
 * Tool: send_sms_intent
 */
class MaxSendSmsIntentTool : MaxTool {
    override val name: String = "send_sms_intent"
    override val description: String = "Prepares and opens the SMS composer to send a text message to a contact or phone number."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.HIGH

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("name", name)
            put("description", description)
            put("parameters", JSONObject().apply {
                put("type", "object")
                put("required", JSONArray(listOf("recipient", "message")))
                put("properties", JSONObject().apply {
                    put("recipient", JSONObject().apply {
                        put("type", "string")
                        put("description", "Name of the contact or phone number")
                    })
                    put("message", JSONObject().apply {
                        put("type", "string")
                        put("description", "SMS text message body")
                    })
                })
            })
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult {
        val recipient = parameters["recipient"] as? String ?: ""
        val message = parameters["message"] as? String ?: ""
        val result = MaxIntentController.sendSms(recipient, message, context.context)
        return MaxToolResult(
            success = result.success,
            output = result.message,
            speechResponse = result.speechResponse,
            actionTag = "SMS_INTENT",
            data = mapOf("recipient" to recipient)
        )
    }
}

/**
 * Tool: send_email_intent
 */
class MaxSendEmailIntentTool : MaxTool {
    override val name: String = "send_email_intent"
    override val description: String = "Prepares an email draft in Gmail or default mail client with recipient, subject, and body."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.MEDIUM

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("name", name)
            put("description", description)
            put("parameters", JSONObject().apply {
                put("type", "object")
                put("required", JSONArray(listOf("recipient", "subject", "body")))
                put("properties", JSONObject().apply {
                    put("recipient", JSONObject().apply {
                        put("type", "string")
                        put("description", "Recipient email address")
                    })
                    put("subject", JSONObject().apply {
                        put("type", "string")
                        put("description", "Subject line of the email")
                    })
                    put("body", JSONObject().apply {
                        put("type", "string")
                        put("description", "Body content of the email")
                    })
                })
            })
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult {
        val recipient = parameters["recipient"] as? String ?: ""
        val subject = parameters["subject"] as? String ?: "Note from MAX"
        val body = parameters["body"] as? String ?: ""
        val result = MaxIntentController.sendEmail(recipient, subject, body, context.context)
        return MaxToolResult(
            success = result.success,
            output = result.message,
            speechResponse = result.speechResponse,
            actionTag = "EMAIL_INTENT",
            data = mapOf("recipient" to recipient)
        )
    }
}

/**
 * Tool: navigate_to_location
 */
class MaxNavigateToLocationTool : MaxTool {
    override val name: String = "navigate_to_location"
    override val description: String = "Starts turn-by-turn navigation or opens a destination on Google Maps."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.LOW

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("name", name)
            put("description", description)
            put("parameters", JSONObject().apply {
                put("type", "object")
                put("required", JSONArray(listOf("destination")))
                put("properties", JSONObject().apply {
                    put("destination", JSONObject().apply {
                        put("type", "string")
                        put("description", "Address, place name, or coordinates (e.g., 'Connaught Place New Delhi', 'Airport')")
                    })
                    put("mode", JSONObject().apply {
                        put("type", "string")
                        put("enum", JSONArray(listOf("d", "w", "b", "l")))
                        put("description", "Travel mode: 'd' (driving), 'w' (walking), 'b' (bicycling), 'l' (transit)")
                    })
                })
            })
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult {
        val dest = parameters["destination"] as? String ?: ""
        val mode = parameters["mode"] as? String ?: "d"
        val result = MaxIntentController.navigateTo(dest, mode, context.context)
        return MaxToolResult(
            success = result.success,
            output = result.message,
            speechResponse = result.speechResponse,
            actionTag = "NAVIGATE_INTENT",
            data = mapOf("destination" to dest)
        )
    }
}

/**
 * Tool: set_alarm_intent
 */
class MaxSetAlarmIntentTool : MaxTool {
    override val name: String = "set_alarm_intent"
    override val description: String = "Sets an alarm clock on the device for a specific hour and minute."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.LOW

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("name", name)
            put("description", description)
            put("parameters", JSONObject().apply {
                put("type", "object")
                put("required", JSONArray(listOf("hour", "minute")))
                put("properties", JSONObject().apply {
                    put("hour", JSONObject().apply {
                        put("type", "integer")
                        put("description", "Hour of the day in 24-hour format (0-23)")
                    })
                    put("minute", JSONObject().apply {
                        put("type", "integer")
                        put("description", "Minute of the hour (0-59)")
                    })
                    put("label", JSONObject().apply {
                        put("type", "string")
                        put("description", "Optional label or description for the alarm")
                    })
                })
            })
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult {
        val hour = (parameters["hour"] as? Number)?.toInt() ?: 7
        val minute = (parameters["minute"] as? Number)?.toInt() ?: 0
        val label = parameters["label"] as? String ?: "MAX Alarm"
        val result = MaxIntentController.setAlarm(hour, minute, label, true, context.context)
        return MaxToolResult(
            success = result.success,
            output = result.message,
            speechResponse = result.speechResponse,
            actionTag = "SET_ALARM",
            data = mapOf("time" to String.format("%02d:%02d", hour, minute))
        )
    }
}

/**
 * Tool: set_timer_intent
 */
class MaxSetTimerIntentTool : MaxTool {
    override val name: String = "set_timer_intent"
    override val description: String = "Sets a countdown timer on the device for specified duration in seconds."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.LOW

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("name", name)
            put("description", description)
            put("parameters", JSONObject().apply {
                put("type", "object")
                put("required", JSONArray(listOf("seconds")))
                put("properties", JSONObject().apply {
                    put("seconds", JSONObject().apply {
                        put("type", "integer")
                        put("description", "Duration in seconds (e.g., 300 for 5 minutes)")
                    })
                    put("label", JSONObject().apply {
                        put("type", "string")
                        put("description", "Optional label for the timer")
                    })
                })
            })
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult {
        val seconds = (parameters["seconds"] as? Number)?.toInt() ?: 60
        val label = parameters["label"] as? String ?: "MAX Timer"
        val result = MaxIntentController.setTimer(seconds, label, true, context.context)
        return MaxToolResult(
            success = result.success,
            output = result.message,
            speechResponse = result.speechResponse,
            actionTag = "SET_TIMER",
            data = mapOf("seconds" to seconds)
        )
    }
}

/**
 * Tool: play_music_intent
 */
class MaxPlayMusicIntentTool : MaxTool {
    override val name: String = "play_music_intent"
    override val description: String = "Searches and plays a song, artist, album, or playlist on Spotify, YouTube Music, or YouTube."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.LOW

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("name", name)
            put("description", description)
            put("parameters", JSONObject().apply {
                put("type", "object")
                put("required", JSONArray(listOf("query")))
                put("properties", JSONObject().apply {
                    put("query", JSONObject().apply {
                        put("type", "string")
                        put("description", "Song name, artist, album or genre to play")
                    })
                    put("service", JSONObject().apply {
                        put("type", "string")
                        put("enum", JSONArray(listOf("auto", "spotify", "youtube")))
                        put("description", "Preferred streaming platform")
                    })
                })
            })
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult {
        val query = parameters["query"] as? String ?: ""
        val service = parameters["service"] as? String ?: "auto"
        val result = MaxIntentController.playMusic(query, service, context.context)
        return MaxToolResult(
            success = result.success,
            output = result.message,
            speechResponse = result.speechResponse,
            actionTag = "PLAY_MUSIC",
            data = mapOf("query" to query)
        )
    }
}

/**
 * Tool: share_content_intent
 */
class MaxShareContentIntentTool : MaxTool {
    override val name: String = "share_content_intent"
    override val description: String = "Opens the Android system share sheet to share text, links, or generated content with any installed app."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.LOW

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("name", name)
            put("description", description)
            put("parameters", JSONObject().apply {
                put("type", "object")
                put("required", JSONArray(listOf("content")))
                put("properties", JSONObject().apply {
                    put("content", JSONObject().apply {
                        put("type", "string")
                        put("description", "Text or link to share")
                    })
                    put("title", JSONObject().apply {
                        put("type", "string")
                        put("description", "Optional title for the share chooser")
                    })
                })
            })
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult {
        val content = parameters["content"] as? String ?: ""
        val title = parameters["title"] as? String ?: "Share via MAX"
        val result = MaxIntentController.shareContent(content, title, context.context)
        return MaxToolResult(
            success = result.success,
            output = result.message,
            speechResponse = result.speechResponse,
            actionTag = "SHARE_CONTENT"
        )
    }
}

/**
 * Tool: open_device_settings
 */
class MaxOpenSettingsTool : MaxTool {
    override val name: String = "open_device_settings"
    override val description: String = "Opens specific Android system settings pages (wifi, bluetooth, display, sound, dnd, accessibility, notification_listener, battery)."
    override val riskLevel: MaxRiskLevel = MaxRiskLevel.LOW

    override fun getJsonSchema(): JSONObject {
        return JSONObject().apply {
            put("name", name)
            put("description", description)
            put("parameters", JSONObject().apply {
                put("type", "object")
                put("required", JSONArray(listOf("setting_type")))
                put("properties", JSONObject().apply {
                    put("setting_type", JSONObject().apply {
                        put("type", "string")
                        put("enum", JSONArray(listOf("wifi", "bluetooth", "display", "sound", "dnd", "accessibility", "notification_listener", "battery", "apps", "location")))
                        put("description", "The specific system settings category to open")
                    })
                })
            })
        }
    }

    override suspend fun execute(
        parameters: Map<String, Any?>,
        context: MaxExecutionContext
    ): MaxToolResult {
        val settingType = parameters["setting_type"] as? String ?: "general"
        val result = MaxIntentController.openSettings(settingType, context.context)
        return MaxToolResult(
            success = result.success,
            output = result.message,
            speechResponse = result.speechResponse,
            actionTag = "OPEN_SETTINGS",
            data = mapOf("setting" to settingType)
        )
    }
}
