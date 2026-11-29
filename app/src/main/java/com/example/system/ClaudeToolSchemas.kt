package com.example.system

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Standard Claude tool-use function definitions and parameter schemas (JSON Schema format)
 * compatible with Anthropic's Messages API ("tools" parameter).
 *
 * Enables Claude/Gemini to invoke:
 * 1. calendar: create_event, list_events, update_event, delete_event, find_free_slot
 * 2. weather: current_conditions, forecast, alerts, umbrella_check, meeting_rain_check
 * 3. schedule_alarm: hour, minute, label, isTomorrow, naturalInput
 * 4. phone control tools: call_contact, send_message, control_phone_setting, web_search
 */
object ClaudeToolSchemas {

    /**
     * Standard Claude tool-use schema for the native Android Calendar subsystem.
     */
    val CALENDAR_TOOL_SCHEMA: JSONObject = JSONObject().apply {
        put("name", "calendar")
        put("description", "Read, create, update, delete, and query free slots on the user's on-device Android calendar via CalendarContract provider. Works with Google Calendar, Samsung Calendar, and system calendars.")
        put("input_schema", JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject().apply {
                put("action", JSONObject().apply {
                    put("type", "string")
                    put("description", "The calendar operation to perform.")
                    put("enum", JSONArray(listOf(
                        "create_event",
                        "list_events",
                        "update_event",
                        "delete_event",
                        "find_free_slot"
                    )))
                })
                put("title", JSONObject().apply {
                    put("type", "string")
                    put("description", "The title, meeting subject, or event name (e.g. 'Meeting with Raj').")
                })
                put("start_time", JSONObject().apply {
                    put("type", "string")
                    put("description", "Start time in ISO-8601 string, relative time, or epoch milliseconds.")
                })
                put("end_time", JSONObject().apply {
                    put("type", "string")
                    put("description", "End time in ISO-8601 string, relative time, or epoch milliseconds.")
                })
                put("duration_minutes", JSONObject().apply {
                    put("type", "integer")
                    put("description", "Duration of the event in minutes (default is 60).")
                })
                put("location", JSONObject().apply {
                    put("type", "string")
                    put("description", "Physical location, conference room, or address of the event.")
                })
                put("description", JSONObject().apply {
                    put("type", "string")
                    put("description", "Notes, agenda, or detailed description for the event.")
                })
                put("date_range", JSONObject().apply {
                    put("type", "string")
                    put("description", "Time range for list_events: 'today', 'tomorrow', 'this_week', 'all'.")
                    put("enum", JSONArray(listOf("today", "tomorrow", "this_week", "all")))
                })
                put("event_query", JSONObject().apply {
                    put("type", "string")
                    put("description", "Keyword or time string to find an existing event to update or delete (e.g. '3pm', 'Raj').")
                })
                put("new_title", JSONObject().apply {
                    put("type", "string")
                    put("description", "New title to assign when updating an event.")
                })
                put("target_date", JSONObject().apply {
                    put("type", "string")
                    put("description", "Target day when searching for free slots (e.g. 'today', 'tomorrow', 'thursday', 'friday').")
                })
                put("natural_command", JSONObject().apply {
                    put("type", "string")
                    put("description", "Original natural speech or text command (e.g. 'schedule a meeting with Raj at 5pm Friday', 'move my 3pm to 4pm').")
                })
            })
            put("required", JSONArray(listOf("action")))
        })
    }

    /**
     * Standard Claude tool-use schema for the real-time Weather intelligence subsystem.
     */
    val WEATHER_TOOL_SCHEMA: JSONObject = JSONObject().apply {
        put("name", "weather")
        put("description", "Fetches live weather conditions, 7-day multi-day forecasts, rain probability, umbrella advisories, severe weather alerts, and meeting rain risk checks via free-tier Open-Meteo API.")
        put("input_schema", JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject().apply {
                put("action", JSONObject().apply {
                    put("type", "string")
                    put("description", "The weather operation to perform.")
                    put("enum", JSONArray(listOf(
                        "current_conditions",
                        "forecast",
                        "alerts",
                        "umbrella_check",
                        "meeting_rain_check"
                    )))
                })
                put("city", JSONObject().apply {
                    put("type", "string")
                    put("description", "City or town name to fetch weather for. If omitted, device GPS location is used automatically.")
                })
                put("latitude", JSONObject().apply {
                    put("type", "number")
                    put("description", "GPS latitude coordinate (optional).")
                })
                put("longitude", JSONObject().apply {
                    put("type", "number")
                    put("description", "GPS longitude coordinate (optional).")
                })
                put("forecast_days", JSONObject().apply {
                    put("type", "integer")
                    put("description", "Number of days for forecast, 1 to 7 (default 7).")
                })
                put("natural_command", JSONObject().apply {
                    put("type", "string")
                    put("description", "Natural speech or text question (e.g. 'do I need an umbrella today', 'will it rain during my 5pm meeting').")
                })
            })
            put("required", JSONArray(listOf("action")))
        })
    }

    /**
     * Standard Claude tool-use schema for the Android AlarmManager subsystem.
     */
    val ALARM_TOOL_SCHEMA: JSONObject = JSONObject().apply {
        put("name", "schedule_alarm")
        put("description", "Directly arms and schedules alarms, wake-up calls, and timers on Android AlarmManager.")
        put("input_schema", JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject().apply {
                put("hour", JSONObject().apply {
                    put("type", "integer")
                    put("description", "Hour in 24-hour format (0-23).")
                })
                put("minute", JSONObject().apply {
                    put("type", "integer")
                    put("description", "Minute in hour (0-59).")
                })
                put("label", JSONObject().apply {
                    put("type", "string")
                    put("description", "Descriptive label for the alarm (e.g. 'Morning Standup').")
                })
                put("isTomorrow", JSONObject().apply {
                    put("type", "boolean")
                    put("description", "Whether the alarm is to be set for tomorrow morning.")
                })
                put("naturalInput", JSONObject().apply {
                    put("type", "string")
                    put("description", "Natural speech string (e.g. 'wake me up at 6am tomorrow').")
                })
            })
        })
    }

    /**
     * Standard Claude tool-use schema for Call Contact.
     */
    val CALL_CONTACT_SCHEMA: JSONObject = JSONObject().apply {
        put("name", "call_contact")
        put("description", "Places a direct phone call or opens the dialer for a specified contact or phone number.")
        put("input_schema", JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject().apply {
                put("name_or_number", JSONObject().apply {
                    put("type", "string")
                    put("description", "Name of the contact or raw phone number to dial.")
                })
            })
            put("required", JSONArray(listOf("name_or_number")))
        })
    }

    /**
     * Standard Claude tool-use schema for Send Message (WhatsApp, SMS, Telegram).
     */
    val SEND_MESSAGE_SCHEMA: JSONObject = JSONObject().apply {
        put("name", "send_message")
        put("description", "Sends or drafts a message to a contact via SMS, WhatsApp, or Telegram.")
        put("input_schema", JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject().apply {
                put("app", JSONObject().apply {
                    put("type", "string")
                    put("description", "App to send through: 'sms', 'whatsapp', or 'telegram'.")
                    put("enum", JSONArray(listOf("sms", "whatsapp", "telegram")))
                })
                put("contact", JSONObject().apply {
                    put("type", "string")
                    put("description", "Name or phone number of the recipient.")
                })
                put("text", JSONObject().apply {
                    put("type", "string")
                    put("description", "Message body text.")
                })
            })
            put("required", JSONArray(listOf("contact", "text")))
        })
    }

    /**
     * Standard Claude tool-use schema for Phone Settings Control.
     */
    val PHONE_SETTINGS_SCHEMA: JSONObject = JSONObject().apply {
        put("name", "control_phone_setting")
        put("description", "Opens and manages Android system settings: Wi-Fi, Bluetooth, Battery, Flashlight, Volume.")
        put("input_schema", JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject().apply {
                put("action", JSONObject().apply {
                    put("type", "string")
                    put("description", "Setting action: 'open_setting', 'toggle_flashlight', 'volume'.")
                })
                put("target", JSONObject().apply {
                    put("type", "string")
                    put("description", "Setting target: 'wifi', 'bluetooth', 'battery', 'display', 'sound'.")
                })
            })
            put("required", JSONArray(listOf("action")))
        })
    }

    /**
     * Standard Claude tool-use schema for Real-Time Web Search.
     */
    val WEB_SEARCH_SCHEMA: JSONObject = JSONObject().apply {
        put("name", "web_search")
        put("description", "Searches the live web for breaking news, current facts, or web pages.")
        put("input_schema", JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject().apply {
                put("query", JSONObject().apply {
                    put("type", "string")
                    put("description", "Search query keywords.")
                })
            })
            put("required", JSONArray(listOf("query")))
        })
    }

    /**
     * Standard Claude tool-use schema for Official Telegram API Actions.
     */
    val TELEGRAM_TOOL_SCHEMA: JSONObject = JSONObject().apply {
        put("name", "telegram_action")
        put("description", "Executes official Telegram API actions (send_message, read_messages, reply_message, send_reaction, post_comment) on Telegram chats, users, or channels.")
        put("input_schema", JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject().apply {
                put("action", JSONObject().apply {
                    put("type", "string")
                    put("description", "Action to perform on Telegram.")
                    put("enum", JSONArray(listOf("send_message", "read_messages", "reply_message", "send_reaction", "post_comment")))
                })
                put("target", JSONObject().apply {
                    put("type", "string")
                    put("description", "Target username (e.g. '@raj'), chat_id, or channel name.")
                })
                put("content", JSONObject().apply {
                    put("type", "string")
                    put("description", "Message text, comment, or emoji reaction to send.")
                })
            })
            put("required", JSONArray(listOf("action", "target")))
        })
    }

    /**
     * Standard Claude tool-use schema for Screen Automation Actions (Instagram & WhatsApp).
     */
    val SCREEN_ACTION_TOOL_SCHEMA: JSONObject = JSONObject().apply {
        put("name", "screen_action")
        put("description", "Performs hands-free UI automation on personal logged-in apps (Instagram, WhatsApp) including commenting, liking, replying, and reading screen content via Accessibility Service.")
        put("input_schema", JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject().apply {
                put("app", JSONObject().apply {
                    put("type", "string")
                    put("description", "The target app to automate.")
                    put("enum", JSONArray(listOf("instagram", "whatsapp")))
                })
                put("action", JSONObject().apply {
                    put("type", "string")
                    put("description", "Action to perform on screen.")
                    put("enum", JSONArray(listOf("comment", "like", "reply", "read")))
                })
                put("target", JSONObject().apply {
                    put("type", "string")
                    put("description", "Target person, friend's name, post author, or chat title (e.g. 'Raj', 'the group').")
                })
                put("content", JSONObject().apply {
                    put("type", "string")
                    put("description", "Content of the comment or reply.")
                })
            })
            put("required", JSONArray(listOf("app", "action")))
        })
    }

    /**
     * Returns all registered Claude tools as a standard JSON Array for Anthropic API tool-use.
     */
    fun getAllClaudeTools(): JSONArray {
        return JSONArray().apply {
            put(CALENDAR_TOOL_SCHEMA)
            put(WEATHER_TOOL_SCHEMA)
            put(ALARM_TOOL_SCHEMA)
            put(CALL_CONTACT_SCHEMA)
            put(SEND_MESSAGE_SCHEMA)
            put(PHONE_SETTINGS_SCHEMA)
            put(WEB_SEARCH_SCHEMA)
            put(TELEGRAM_TOOL_SCHEMA)
            put(SCREEN_ACTION_TOOL_SCHEMA)
        }
    }

    /**
     * Returns the formatted JSON string representing all Claude tools for system prompting or REST payloads.
     */
    fun getToolsJsonString(indentSpaces: Int = 2): String {
        return getAllClaudeTools().toString(indentSpaces)
    }

    /**
     * Lookup tool schema by name.
     */
    fun getToolByName(name: String): JSONObject? {
        val lower = name.lowercase().trim()
        val all = getAllClaudeTools()
        for (i in 0 until all.length()) {
            val tool = all.getJSONObject(i)
            if (tool.optString("name").equals(lower, ignoreCase = true)) {
                return tool
            }
        }
        return null
    }
}
