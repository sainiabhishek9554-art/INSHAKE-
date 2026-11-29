package com.example.system

import android.Manifest
import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.database.Cursor
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.local.PersonalScheduleDao
import com.example.data.model.CalendarCardData
import com.example.data.model.CalendarEventItem
import com.example.data.model.FreeSlotItem
import com.example.data.model.PersonalScheduleItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.regex.Pattern

/**
 * Result returned by CalendarTool execution.
 */
data class CalendarToolResult(
    val success: Boolean,
    val message: String,
    val eventId: Long? = null,
    val title: String? = null,
    val startTimestamp: Long? = null,
    val endTimestamp: Long? = null,
    val formattedTimeSpan: String? = null,
    val location: String? = null,
    val actionTag: String = "CALENDAR",
    val cardData: CalendarCardData? = null
)

/**
 * CalendarTool: Comprehensive Calendar Subsystem interfacing with Android CalendarContract
 * provider (CalendarContract.Events, CalendarContract.Instances, CalendarContract.Calendars).
 *
 * Supports Claude/Gemini tool schemas with actions:
 * - create_event
 * - list_events
 * - update_event
 * - delete_event
 * - find_free_slot
 */
class CalendarTool(
    private val context: Context,
    private val scheduleDao: PersonalScheduleDao? = null,
    private val coroutineScope: CoroutineScope = CoroutineScope(Dispatchers.IO)
) : AgentTool {

    override val name: String = "calendar"
    override val description: String =
        "Interfaces with Android CalendarContract (Events & Instances) to create, list, update, delete events, and find free calendar slots."
    override val parameterSchema: String =
        """{"action": "String ('create_event' | 'list_events' | 'update_event' | 'delete_event' | 'find_free_slot')", "title": "String", "start_time": "String or Long (epoch millis)", "end_time": "String or Long", "duration_minutes": "Int (default 60)", "location": "String", "description": "String", "date_range": "String ('today' | 'tomorrow' | 'this_week' | 'all')", "event_query": "String", "target_date": "String", "natural_command": "String (optional)"}"""

    override fun getClaudeToolSchema(): org.json.JSONObject = ClaudeToolSchemas.CALENDAR_TOOL_SCHEMA

    private val _nextUpcomingEvent = MutableStateFlow<CalendarEventItem?>(null)
    val nextUpcomingEvent: StateFlow<CalendarEventItem?> = _nextUpcomingEvent.asStateFlow()

    private val _todayEvents = MutableStateFlow<List<CalendarEventItem>>(emptyList())
    val todayEvents: StateFlow<List<CalendarEventItem>> = _todayEvents.asStateFlow()

    private var calendarObserver: ContentObserver? = null

    init {
        // Register in central AgentToolRegistry
        AgentToolRegistry.registerTool(this)
        // Also register legacy alias for seamless backward compatibility
        AgentToolRegistry.registerTool(object : AgentTool {
            override val name: String = "schedule_calendar_event"
            override val description: String = this@CalendarTool.description
            override val parameterSchema: String = this@CalendarTool.parameterSchema
            override suspend fun execute(parameters: Map<String, Any?>): ToolExecutionResult =
                this@CalendarTool.execute(parameters)
        })

        registerCalendarObserver()
        coroutineScope.launch {
            refreshCalendarState()
        }
    }

    /**
     * Registers a ContentObserver on CalendarContract.Events.CONTENT_URI to automatically
     * refresh app state when native calendar entries change.
     */
    fun registerCalendarObserver() {
        try {
            if (calendarObserver == null) {
                calendarObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
                    override fun onChange(selfChange: Boolean, uri: Uri?) {
                        super.onChange(selfChange, uri)
                        Log.d("CalendarTool", "Native Calendar change detected: $uri")
                        coroutineScope.launch {
                            refreshCalendarState()
                        }
                    }
                }
                context.contentResolver.registerContentObserver(
                    CalendarContract.Events.CONTENT_URI,
                    true,
                    calendarObserver!!
                )
            }
        } catch (e: Exception) {
            Log.w("CalendarTool", "Could not register calendar observer: ${e.message}")
        }
    }

    fun unregisterCalendarObserver() {
        try {
            calendarObserver?.let {
                context.contentResolver.unregisterContentObserver(it)
                calendarObserver = null
            }
        } catch (e: Exception) {
            Log.w("CalendarTool", "Could not unregister calendar observer: ${e.message}")
        }
    }

    /**
     * Refreshes the cached upcoming event and today's events for the main screen affordance chip.
     */
    suspend fun refreshCalendarState() = withContext(Dispatchers.IO) {
        if (!hasReadPermission()) {
            return@withContext
        }
        try {
            val now = System.currentTimeMillis()
            val startOfDay = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            val endOfDay = startOfDay + (24 * 60 * 60 * 1000L) - 1

            val todays = queryCalendarInstances(startOfDay, endOfDay)
            _todayEvents.value = todays

            val upcomingList = queryCalendarInstances(now, now + (7 * 24 * 60 * 60 * 1000L))
            _nextUpcomingEvent.value = upcomingList.firstOrNull { it.endTimestamp > now }
        } catch (e: Exception) {
            Log.e("CalendarTool", "Failed to refresh calendar state: ${e.message}")
        }
    }

    override suspend fun execute(parameters: Map<String, Any?>): ToolExecutionResult {
        val naturalInput = (parameters["natural_command"] as? String)
            ?: (parameters["naturalInput"] as? String)
            ?: (parameters["command"] as? String)

        if (!naturalInput.isNullOrBlank()) {
            val res = processNaturalLanguageCommand(naturalInput)
            return ToolExecutionResult(
                success = res.success,
                output = res.message,
                actionTag = res.actionTag,
                metadata = mapOf(
                    "cardData" to res.cardData,
                    "title" to res.title,
                    "timeSpan" to res.formattedTimeSpan,
                    "location" to res.location
                )
            )
        }

        val action = (parameters["action"] as? String ?: "create_event").lowercase().trim()

        val res = when (action) {
            "list_events", "list", "get_events", "events" -> {
                val range = parameters["date_range"] as? String ?: "today"
                listEvents(range)
            }
            "find_free_slot", "free_slot", "availability", "free_time" -> {
                val targetDate = parameters["target_date"] as? String ?: "today"
                val duration = (parameters["duration_minutes"] as? Number)?.toInt() ?: 60
                findFreeSlots(targetDate, duration)
            }
            "update_event", "move_event", "reschedule" -> {
                val query = parameters["event_query"] as? String ?: parameters["title"] as? String ?: ""
                val startMillis = parseTimeParam(parameters["start_time"] ?: parameters["startMillis"])
                val durationMinutes = (parameters["duration_minutes"] as? Number)?.toInt() ?: 60
                val newTitle = parameters["new_title"] as? String
                val newLocation = parameters["location"] as? String
                updateEvent(query, startMillis, durationMinutes, newTitle, newLocation)
            }
            "delete_event", "cancel_event", "remove_event" -> {
                val query = parameters["event_query"] as? String ?: parameters["title"] as? String ?: ""
                deleteEvent(query)
            }
            else -> { // create_event
                val title = parameters["title"] as? String ?: "INSHAKE Scheduled Event"
                val startMillis = parseTimeParam(parameters["start_time"] ?: parameters["startMillis"])
                    ?: (System.currentTimeMillis() + 3600000L)
                val durationMinutes = (parameters["duration_minutes"] as? Number)?.toInt()
                    ?: (parameters["durationMinutes"] as? Number)?.toInt()
                    ?: 60
                val endMillis = startMillis + (durationMinutes * 60 * 1000L)
                val location = parameters["location"] as? String ?: ""
                val description = parameters["description"] as? String ?: "Scheduled via INSHAKE Autonomous CalendarTool"

                createEvent(
                    title = title,
                    startTimeMillis = startMillis,
                    endTimeMillis = endMillis,
                    location = location,
                    description = description
                )
            }
        }

        return ToolExecutionResult(
            success = res.success,
            output = res.message,
            actionTag = res.actionTag,
            metadata = mapOf(
                "cardData" to res.cardData,
                "title" to res.title,
                "timeSpan" to res.formattedTimeSpan,
                "location" to res.location
            )
        )
    }

    private fun parseTimeParam(value: Any?): Long? {
        return when (value) {
            is Number -> value.toLong()
            is String -> value.toLongOrNull()
            else -> null
        }
    }

    // ─────────────────────────────────────────────────────────────
    // CALENDAR PERMISSIONS
    // ─────────────────────────────────────────────────────────────

    fun hasReadPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun hasWritePermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED

    private fun requestPermissionsIfNeeded(onGranted: () -> Unit = {}) {
        if (!hasReadPermission() || !hasWritePermission()) {
            PermissionBroker.promptPermission(
                permission = Manifest.permission.READ_CALENDAR,
                type = PermissionType.RUNTIME,
                title = "📅 Calendar Access Required",
                reason = "INSHAKE needs calendar access to read your events, schedule meetings, check free slots, and provide weather sync for appointments.",
                onGranted = {
                    onGranted()
                    coroutineScope.launch { refreshCalendarState() }
                }
            )
        }
    }

    // ─────────────────────────────────────────────────────────────
    // NATURAL LANGUAGE COMMAND PROCESSOR
    // ─────────────────────────────────────────────────────────────

    suspend fun processNaturalLanguageCommand(naturalInput: String): CalendarToolResult {
        val lower = naturalInput.lowercase().trim()

        // 1. Check if user is asking for Free Slots / Availability
        if (lower.contains("am i free") || lower.contains("free slot") || lower.contains("free time") ||
            lower.contains("kya main free hoon") || lower.contains("free hu") || lower.contains("availability")
        ) {
            val baseDay = when {
                lower.contains("tomorrow") || lower.contains("kal") || lower.contains("kl") -> "tomorrow"
                lower.contains("thursday") -> "thursday"
                lower.contains("friday") -> "friday"
                lower.contains("saturday") -> "saturday"
                lower.contains("sunday") -> "sunday"
                lower.contains("monday") -> "monday"
                lower.contains("tuesday") -> "tuesday"
                lower.contains("wednesday") -> "wednesday"
                else -> "today"
            }
            val period = when {
                lower.contains("afternoon") || lower.contains("dophar") -> "afternoon"
                lower.contains("morning") || lower.contains("subah") -> "morning"
                lower.contains("evening") || lower.contains("shaam") -> "evening"
                else -> ""
            }
            val targetDay = if (period.isNotBlank()) "$baseDay $period" else baseDay
            return findFreeSlots(targetDay, 60)
        }

        // 2. Check if user is asking to List/Read Events
        if (lower.contains("what's on my calendar") || lower.contains("what is on my calendar") ||
            lower.contains("show calendar") || lower.contains("calendar dikhao") ||
            lower.contains("list events") || lower.contains("mere events") ||
            lower.contains("today's events") || lower.contains("meetings today") ||
            lower.contains("meetings tomorrow") || lower.contains("any meeting") ||
            (lower.contains("calendar") && (lower.contains("check") || lower.contains("batao") || lower.contains("show") || lower.contains("kya hai")))
        ) {
            val range = when {
                lower.contains("tomorrow") || lower.contains("kal") || lower.contains("kl") -> "tomorrow"
                lower.contains("this week") || lower.contains("is hafte") -> "this_week"
                lower.contains("all") -> "all"
                else -> "today"
            }
            return listEvents(range)
        }

        // 3. Check if user is asking to Move / Reschedule an event
        if (lower.contains("move ") || lower.contains("reschedule") || lower.contains("shift") || lower.contains("badal do")) {
            return processNaturalMoveCommand(naturalInput)
        }

        // 4. Check if user is asking to Delete / Cancel an event
        if (lower.contains("delete ") || lower.contains("cancel ") || lower.contains("remove ") ||
            lower.contains("hata do") || lower.contains("cancel kar do")
        ) {
            val query = naturalInput
                .replace(Regex("(?i)(delete|cancel|remove|meeting|event|from calendar|calendar se|hata do|cancel kar do)"), "")
                .trim()
            return deleteEvent(query)
        }

        // 5. Default: Create / Schedule Event from natural language
        return scheduleEventFromNaturalLanguage(naturalInput)
    }

    private suspend fun processNaturalMoveCommand(input: String): CalendarToolResult {
        // e.g. "move my 3pm to 4pm" or "reschedule meeting with Raj to tomorrow 5pm"
        val lower = input.lowercase()
        var targetQuery = ""
        var targetTimeText = input

        if (lower.contains(" to ")) {
            val parts = input.split(Regex("(?i)\\bto\\b"), limit = 2)
            val pre = parts[0].trim()
            val post = parts[1].trim()
            targetQuery = pre
                .replace(Regex("(?i)(move|reschedule|shift|badal do|my|the|event|meeting)"), "")
                .trim()
            targetTimeText = post
        } else if (lower.contains("3pm") || lower.contains("3 pm")) {
            targetQuery = "3"
        }

        val parsed = parseNaturalLanguageCalendarInput(targetTimeText)
        return updateEvent(
            eventQuery = targetQuery,
            newStartMillis = parsed.startMillis,
            durationMinutes = ((parsed.endMillis - parsed.startMillis) / (60 * 1000)).toInt(),
            newTitle = parsed.title.takeIf { it != "Scheduled Calendar Event" && it != "Meeting" },
            newLocation = parsed.location.takeIf { it.isNotBlank() }
        )
    }

    // ─────────────────────────────────────────────────────────────
    // 1. CREATE EVENT
    // ─────────────────────────────────────────────────────────────

    suspend fun scheduleEventFromNaturalLanguage(naturalInput: String): CalendarToolResult {
        val parsed = parseNaturalLanguageCalendarInput(naturalInput)
        return createEvent(
            title = parsed.title,
            startTimeMillis = parsed.startMillis,
            endTimeMillis = parsed.endMillis,
            location = parsed.location,
            description = parsed.description
        )
    }

    suspend fun scheduleEvent(
        title: String,
        startTimeMillis: Long,
        endTimeMillis: Long,
        location: String = "",
        description: String = "Scheduled via INSHAKE Autonomous CalendarTool",
        isAllDay: Boolean = false
    ): CalendarToolResult = createEvent(title, startTimeMillis, endTimeMillis, location, description, isAllDay)

    suspend fun createEvent(
        title: String,
        startTimeMillis: Long,
        endTimeMillis: Long,
        location: String = "",
        description: String = "Scheduled via INSHAKE Autonomous CalendarTool",
        isAllDay: Boolean = false
    ): CalendarToolResult = withContext(Dispatchers.IO) {
        requestPermissionsIfNeeded()

        try {
            val startCal = Calendar.getInstance().apply { timeInMillis = startTimeMillis }
            val endCal = Calendar.getInstance().apply { timeInMillis = endTimeMillis }
            val timeFormat = SimpleDateFormat("EEE, dd MMM yyyy • hh:mm a", Locale.US)
            val dayTimeFormat = SimpleDateFormat("EEEE h:mm a", Locale.US)
            val endHourFormat = SimpleDateFormat("h:mm a", Locale.US)
            val formattedSpan = "${dayTimeFormat.format(startCal.time)} - ${endHourFormat.format(endCal.time)}"
            val fullTimeSpan = "${timeFormat.format(startCal.time)} - ${endHourFormat.format(endCal.time)}"
            val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(startCal.time)
            val timeSlotStr = SimpleDateFormat("hh:mm a", Locale.US).format(startCal.time)

            var insertedEventId: Long? = null

            // 1. Direct insertion via ContentResolver
            if (hasWritePermission()) {
                try {
                    val cr: ContentResolver = context.contentResolver
                    val primaryCalId = getPrimaryCalendarId(cr)

                    val values = ContentValues().apply {
                        put(CalendarContract.Events.DTSTART, startTimeMillis)
                        put(CalendarContract.Events.DTEND, endTimeMillis)
                        put(CalendarContract.Events.TITLE, title)
                        put(CalendarContract.Events.DESCRIPTION, description)
                        put(CalendarContract.Events.CALENDAR_ID, primaryCalId)
                        put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
                        if (location.isNotBlank()) {
                            put(CalendarContract.Events.EVENT_LOCATION, location)
                        }
                        if (isAllDay) {
                            put(CalendarContract.Events.ALL_DAY, 1)
                        }
                    }

                    val uri: Uri? = cr.insert(CalendarContract.Events.CONTENT_URI, values)
                    insertedEventId = uri?.lastPathSegment?.toLongOrNull()
                    Log.d("CalendarTool", "Inserted event directly into CalendarContract: $uri")
                } catch (e: Exception) {
                    Log.w("CalendarTool", "Direct calendar insertion fallback: ${e.message}")
                }
            }

            // 2. Persist into Local Personal Schedule Room Database
            if (scheduleDao != null) {
                try {
                    scheduleDao.insertSchedule(
                        PersonalScheduleItem(
                            title = title,
                            timeSlot = timeSlotStr,
                            dateString = dateStr,
                            category = if (location.isNotBlank()) "MEETING" else "ROUTINE",
                            isCompleted = false,
                            priority = "HIGH",
                            notes = if (location.isNotBlank()) "Location: $location • $description" else description
                        )
                    )
                } catch (e: Exception) {
                    Log.e("CalendarTool", "Failed to insert into local schedule database", e)
                }
            }

            // Natural language confirmation format: "Booked: Meeting with Raj, Friday 5-6pm"
            val naturalConfirmation = buildString {
                append("📅 **Booked**: $title, $formattedSpan")
                if (location.isNotBlank()) {
                    append(" at $location")
                }
            }

            val eventItem = CalendarEventItem(
                id = insertedEventId ?: System.currentTimeMillis(),
                title = title,
                startTimestamp = startTimeMillis,
                endTimestamp = endTimeMillis,
                formattedTime = formattedSpan,
                dateStr = dateStr,
                location = location,
                description = description,
                isAllDay = isAllDay
            )

            val cardData = CalendarCardData(
                title = "📅 Event Confirmed",
                actionType = "CREATE",
                confirmationMessage = naturalConfirmation,
                events = listOf(eventItem),
                isSuccess = true
            )

            refreshCalendarState()

            CalendarToolResult(
                success = true,
                message = naturalConfirmation,
                eventId = insertedEventId,
                title = title,
                startTimestamp = startTimeMillis,
                endTimestamp = endTimeMillis,
                formattedTimeSpan = fullTimeSpan,
                location = location,
                actionTag = "[ACTION:SET_CALENDAR:$title]",
                cardData = cardData
            )
        } catch (e: Exception) {
            Log.e("CalendarTool", "Error creating calendar event", e)
            CalendarToolResult(
                success = false,
                message = "Calendar scheduling error: ${e.localizedMessage ?: "Unknown failure"}"
            )
        }
    }

    // ─────────────────────────────────────────────────────────────
    // 2. LIST EVENTS (BY DAY / RANGE)
    // ─────────────────────────────────────────────────────────────

    suspend fun listEvents(range: String): CalendarToolResult = withContext(Dispatchers.IO) {
        requestPermissionsIfNeeded()

        val cal = Calendar.getInstance()
        val (startMillis, endMillis, label) = when (range.lowercase()) {
            "tomorrow", "kal", "kl" -> {
                cal.add(Calendar.DAY_OF_YEAR, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val s = cal.timeInMillis
                val e = s + (24 * 60 * 60 * 1000L) - 1
                Triple(s, e, "Tomorrow")
            }
            "this_week", "week", "is hafte" -> {
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                val s = cal.timeInMillis
                val e = s + (7 * 24 * 60 * 60 * 1000L)
                Triple(s, e, "This Week")
            }
            "all" -> {
                val s = System.currentTimeMillis() - (24 * 60 * 60 * 1000L)
                val e = s + (30 * 24 * 60 * 60 * 1000L)
                Triple(s, e, "Upcoming 30 Days")
            }
            else -> { // Today
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val s = cal.timeInMillis
                val e = s + (24 * 60 * 60 * 1000L) - 1
                Triple(s, e, "Today")
            }
        }

        val events = queryCalendarInstances(startMillis, endMillis)

        val summaryMessage = if (events.isEmpty()) {
            "📅 You have no scheduled events on your calendar for $label."
        } else {
            buildString {
                append("📅 **$label's Calendar** (${events.size} event${if (events.size > 1) "s" else ""}):\n")
                events.forEachIndexed { idx, ev ->
                    append("${idx + 1}. **${ev.title}** • ${ev.formattedTime}${if (ev.location.isNotBlank()) " (${ev.location})" else ""}\n")
                }
            }.trimEnd()
        }

        val cardData = CalendarCardData(
            title = "📅 $label's Schedule",
            actionType = "LIST",
            confirmationMessage = summaryMessage,
            events = events,
            isSuccess = true
        )

        CalendarToolResult(
            success = true,
            message = summaryMessage,
            cardData = cardData
        )
    }

    // ─────────────────────────────────────────────────────────────
    // 3. FIND FREE SLOTS
    // ─────────────────────────────────────────────────────────────

    suspend fun findFreeSlots(targetDate: String, requiredDurationMinutes: Int = 60): CalendarToolResult = withContext(Dispatchers.IO) {
        requestPermissionsIfNeeded()

        val cal = Calendar.getInstance()
        val lowerTarget = targetDate.lowercase()
        when {
            lowerTarget.contains("tomorrow") || lowerTarget.contains("kal") || lowerTarget.contains("kl") -> cal.add(Calendar.DAY_OF_YEAR, 1)
            lowerTarget.contains("thursday") -> setCalendarToNextDayOfWeek(cal, Calendar.THURSDAY)
            lowerTarget.contains("friday") -> setCalendarToNextDayOfWeek(cal, Calendar.FRIDAY)
            lowerTarget.contains("saturday") -> setCalendarToNextDayOfWeek(cal, Calendar.SATURDAY)
            lowerTarget.contains("sunday") -> setCalendarToNextDayOfWeek(cal, Calendar.SUNDAY)
            lowerTarget.contains("monday") -> setCalendarToNextDayOfWeek(cal, Calendar.MONDAY)
            lowerTarget.contains("tuesday") -> setCalendarToNextDayOfWeek(cal, Calendar.TUESDAY)
            lowerTarget.contains("wednesday") -> setCalendarToNextDayOfWeek(cal, Calendar.WEDNESDAY)
        }

        val isAfternoon = lowerTarget.contains("afternoon") || lowerTarget.contains("dophar")
        val isMorning = lowerTarget.contains("morning") || lowerTarget.contains("subah")
        val isEvening = lowerTarget.contains("evening") || lowerTarget.contains("shaam")

        val (startHour, endHour, periodName) = when {
            isAfternoon -> Triple(12, 17, "afternoon (12:00 PM - 5:00 PM)")
            isMorning -> Triple(9, 12, "morning (9:00 AM - 12:00 PM)")
            isEvening -> Triple(17, 21, "evening (5:00 PM - 9:00 PM)")
            else -> Triple(9, 18, "")
        }

        val dayLabel = SimpleDateFormat("EEEE, MMM dd", Locale.US).format(cal.time)

        // Working hours / query window
        cal.set(Calendar.HOUR_OF_DAY, startHour)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val workStart = cal.timeInMillis

        cal.set(Calendar.HOUR_OF_DAY, endHour)
        cal.set(Calendar.MINUTE, 0)
        val workEnd = cal.timeInMillis

        val events = queryCalendarInstances(workStart, workEnd)
            .sortedBy { it.startTimestamp }

        val freeSlots = mutableListOf<FreeSlotItem>()
        var currentSlotStart = workStart
        val timeFormat = SimpleDateFormat("hh:mm a", Locale.US)

        for (event in events) {
            if (event.startTimestamp > currentSlotStart) {
                val gapMinutes = ((event.startTimestamp - currentSlotStart) / (60 * 1000)).toInt()
                if (gapMinutes >= requiredDurationMinutes) {
                    val span = "${timeFormat.format(Date(currentSlotStart))} - ${timeFormat.format(Date(event.startTimestamp))}"
                    freeSlots.add(
                        FreeSlotItem(
                            dateStr = dayLabel,
                            startTimestamp = currentSlotStart,
                            endTimestamp = event.startTimestamp,
                            formattedTimeSlot = span,
                            durationMinutes = gapMinutes
                        )
                    )
                }
            }
            if (event.endTimestamp > currentSlotStart) {
                currentSlotStart = event.endTimestamp
            }
        }

        if (currentSlotStart < workEnd) {
            val gapMinutes = ((workEnd - currentSlotStart) / (60 * 1000)).toInt()
            if (gapMinutes >= requiredDurationMinutes) {
                val span = "${timeFormat.format(Date(currentSlotStart))} - ${timeFormat.format(Date(workEnd))}"
                freeSlots.add(
                    FreeSlotItem(
                        dateStr = dayLabel,
                        startTimestamp = currentSlotStart,
                        endTimestamp = workEnd,
                        formattedTimeSlot = span,
                        durationMinutes = gapMinutes
                    )
                )
            }
        }

        val reply = if (freeSlots.isNotEmpty()) {
            buildString {
                val windowText = if (periodName.isNotBlank()) " $periodName" else ""
                append("✅ **You are free on $dayLabel$windowText** during:\n")
                freeSlots.forEach { slot ->
                    append("• **${slot.formattedTimeSlot}** (${slot.durationMinutes} mins available)\n")
                }
            }.trimEnd()
        } else {
            val windowText = if (periodName.isNotBlank()) " during $periodName" else " between 9:00 AM and 6:00 PM"
            "⚠️ You have no open ${requiredDurationMinutes}-minute free slots on $dayLabel$windowText."
        }

        val cardData = CalendarCardData(
            title = "🗓️ Free Slots ($dayLabel)",
            actionType = "FREE_SLOT",
            confirmationMessage = reply,
            events = events,
            freeSlots = freeSlots,
            isSuccess = true
        )

        CalendarToolResult(
            success = true,
            message = reply,
            cardData = cardData
        )
    }

    private fun setCalendarToNextDayOfWeek(cal: Calendar, targetDay: Int) {
        val currentDay = cal.get(Calendar.DAY_OF_WEEK)
        var daysToAdd = targetDay - currentDay
        if (daysToAdd <= 0) daysToAdd += 7
        cal.add(Calendar.DAY_OF_YEAR, daysToAdd)
    }

    // ─────────────────────────────────────────────────────────────
    // 4. UPDATE EVENT
    // ─────────────────────────────────────────────────────────────

    suspend fun updateEvent(
        eventQuery: String,
        newStartMillis: Long?,
        durationMinutes: Int = 60,
        newTitle: String? = null,
        newLocation: String? = null
    ): CalendarToolResult = withContext(Dispatchers.IO) {
        requestPermissionsIfNeeded()

        if (!hasWritePermission()) {
            return@withContext CalendarToolResult(
                success = false,
                message = "Calendar write permission required to modify events."
            )
        }

        try {
            val now = System.currentTimeMillis() - (24 * 60 * 60 * 1000L)
            val oneMonth = now + (30 * 24 * 60 * 60 * 1000L)
            val existing = queryCalendarInstances(now, oneMonth)

            val matchedEvent = if (eventQuery.isNotBlank()) {
                existing.find { it.title.contains(eventQuery, ignoreCase = true) }
                    ?: existing.find { it.formattedTime.contains(eventQuery, ignoreCase = true) }
                    ?: existing.firstOrNull()
            } else {
                existing.firstOrNull()
            }

            if (matchedEvent == null) {
                return@withContext CalendarToolResult(
                    success = false,
                    message = "Could not find a matching calendar event for '$eventQuery' to reschedule."
                )
            }

            val startMillis = newStartMillis ?: matchedEvent.startTimestamp
            val endMillis = startMillis + (durationMinutes * 60 * 1000L)
            val updatedTitle = newTitle ?: matchedEvent.title
            val updatedLocation = newLocation ?: matchedEvent.location

            val values = ContentValues().apply {
                put(CalendarContract.Events.DTSTART, startMillis)
                put(CalendarContract.Events.DTEND, endMillis)
                put(CalendarContract.Events.TITLE, updatedTitle)
                if (updatedLocation.isNotBlank()) {
                    put(CalendarContract.Events.EVENT_LOCATION, updatedLocation)
                }
            }

            val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, matchedEvent.id)
            context.contentResolver.update(uri, values, null, null)

            val timeFormat = SimpleDateFormat("EEEE, MMM dd • hh:mm a", Locale.US)
            val newTimeSpan = "${timeFormat.format(Date(startMillis))} - ${SimpleDateFormat("hh:mm a", Locale.US).format(Date(endMillis))}"

            val confirmation = "📅 **Moved**: '$updatedTitle' to $newTimeSpan${if (updatedLocation.isNotBlank()) " at $updatedLocation" else ""}."

            val updatedItem = matchedEvent.copy(
                title = updatedTitle,
                startTimestamp = startMillis,
                endTimestamp = endMillis,
                formattedTime = newTimeSpan,
                location = updatedLocation
            )

            val cardData = CalendarCardData(
                title = "📅 Event Rescheduled",
                actionType = "UPDATE",
                confirmationMessage = confirmation,
                events = listOf(updatedItem),
                isSuccess = true
            )

            refreshCalendarState()

            CalendarToolResult(
                success = true,
                message = confirmation,
                eventId = matchedEvent.id,
                title = updatedTitle,
                startTimestamp = startMillis,
                endTimestamp = endMillis,
                formattedTimeSpan = newTimeSpan,
                location = updatedLocation,
                cardData = cardData
            )
        } catch (e: Exception) {
            Log.e("CalendarTool", "Failed to update calendar event", e)
            CalendarToolResult(false, "Failed to update calendar event: ${e.message}")
        }
    }

    // ─────────────────────────────────────────────────────────────
    // 5. DELETE EVENT
    // ─────────────────────────────────────────────────────────────

    suspend fun deleteEvent(eventQuery: String): CalendarToolResult = withContext(Dispatchers.IO) {
        requestPermissionsIfNeeded()

        if (!hasWritePermission()) {
            return@withContext CalendarToolResult(
                success = false,
                message = "Calendar write permission required to delete events."
            )
        }

        try {
            val now = System.currentTimeMillis() - (24 * 60 * 60 * 1000L)
            val oneMonth = now + (30 * 24 * 60 * 60 * 1000L)
            val existing = queryCalendarInstances(now, oneMonth)

            val matchedEvent = if (eventQuery.isNotBlank()) {
                existing.find { it.title.contains(eventQuery, ignoreCase = true) }
                    ?: existing.find { it.formattedTime.contains(eventQuery, ignoreCase = true) }
                    ?: existing.firstOrNull()
            } else {
                existing.firstOrNull()
            }

            if (matchedEvent == null) {
                return@withContext CalendarToolResult(
                    success = false,
                    message = "No matching event found for '$eventQuery' to delete."
                )
            }

            val deleteUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, matchedEvent.id)
            context.contentResolver.delete(deleteUri, null, null)

            val confirmation = "🗑️ **Deleted**: '${matchedEvent.title}' (${matchedEvent.formattedTime}) from your calendar."

            val cardData = CalendarCardData(
                title = "🗑️ Event Removed",
                actionType = "DELETE",
                confirmationMessage = confirmation,
                events = emptyList(),
                isSuccess = true
            )

            refreshCalendarState()

            CalendarToolResult(
                success = true,
                message = confirmation,
                cardData = cardData
            )
        } catch (e: Exception) {
            Log.e("CalendarTool", "Failed to delete calendar event", e)
            CalendarToolResult(false, "Failed to delete calendar event: ${e.message}")
        }
    }

    // ─────────────────────────────────────────────────────────────
    // CALENDAR PROVIDER QUERIES (CalendarContract.Instances)
    // ─────────────────────────────────────────────────────────────

    suspend fun queryCalendarInstances(startMillis: Long, endMillis: Long): List<CalendarEventItem> = withContext(Dispatchers.IO) {
        if (!hasReadPermission()) {
            return@withContext emptyList()
        }

        val eventsList = mutableListOf<CalendarEventItem>()
        try {
            val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(builder, startMillis)
            ContentUris.appendId(builder, endMillis)

            val projection = arrayOf(
                CalendarContract.Instances.EVENT_ID,
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.END,
                CalendarContract.Instances.EVENT_LOCATION,
                CalendarContract.Instances.DESCRIPTION,
                CalendarContract.Instances.ALL_DAY
            )

            val cursor: Cursor? = context.contentResolver.query(
                builder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )

            val timeFormat = SimpleDateFormat("hh:mm a", Locale.US)
            val dateFormat = SimpleDateFormat("EEE, MMM dd", Locale.US)

            cursor?.use {
                while (it.moveToNext()) {
                    val id = it.getLong(0)
                    val title = it.getString(1) ?: "Untitled Event"
                    val begin = it.getLong(2)
                    val end = it.getLong(3)
                    val location = it.getString(4) ?: ""
                    val desc = it.getString(5) ?: ""
                    val allDay = it.getInt(6) == 1

                    val formattedTime = if (allDay) {
                        "All Day • ${dateFormat.format(Date(begin))}"
                    } else {
                        "${timeFormat.format(Date(begin))} - ${timeFormat.format(Date(end))}"
                    }

                    eventsList.add(
                        CalendarEventItem(
                            id = id,
                            title = title,
                            startTimestamp = begin,
                            endTimestamp = end,
                            formattedTime = formattedTime,
                            dateStr = dateFormat.format(Date(begin)),
                            location = location,
                            description = desc,
                            isAllDay = allDay
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.e("CalendarTool", "Failed to query CalendarContract instances: ${e.message}")
        }
        return@withContext eventsList
    }

    private fun getPrimaryCalendarId(cr: ContentResolver): Long {
        val projection = arrayOf(CalendarContract.Calendars._ID, CalendarContract.Calendars.IS_PRIMARY)
        try {
            val cursor = cr.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                null,
                null,
                null
            )
            cursor?.use {
                if (it.moveToFirst()) {
                    return it.getLong(0)
                }
            }
        } catch (e: Exception) {
            Log.w("CalendarTool", "Could not query primary calendar ID: ${e.message}")
        }
        return 1L
    }

    // ─────────────────────────────────────────────────────────────
    // NATURAL LANGUAGE PARSING
    // ─────────────────────────────────────────────────────────────

    data class ParsedCalendarEvent(
        val title: String,
        val startMillis: Long,
        val endMillis: Long,
        val location: String,
        val description: String
    )

    fun parseNaturalLanguageCalendarInput(text: String): ParsedCalendarEvent {
        val lower = text.lowercase()
        val isTomorrow = lower.contains("kl") || lower.contains("kal") || lower.contains("tomorrow")
        val isToday = lower.contains("aaj") || lower.contains("today")

        var hour = 17 // default 5 PM if afternoon / evening
        var minute = 0

        val timeMatcher = Pattern.compile("""(\d{1,2}):(\d{2})""").matcher(lower)
        if (timeMatcher.find()) {
            hour = timeMatcher.group(1)?.toIntOrNull() ?: 17
            minute = timeMatcher.group(2)?.toIntOrNull() ?: 0
        } else {
            val singleMatcher = Pattern.compile("""(\d{1,2})\s*(?:bje|baje|am|pm|o'?clock)""").matcher(lower)
            if (singleMatcher.find()) {
                val matched = singleMatcher.group(1)?.toIntOrNull()
                if (matched != null && matched in 1..24) {
                    hour = matched
                }
            }
        }

        val isEvening = lower.contains("pm") || lower.contains("shaam") || lower.contains("sham") || lower.contains("night") || lower.contains("evening") || lower.contains("afternoon")
        val isMorning = lower.contains("am") || lower.contains("subh") || lower.contains("subah") || lower.contains("morning")

        if (isEvening && hour in 1..11) {
            hour += 12
        } else if (isMorning && hour == 12) {
            hour = 0
        }

        val cal = Calendar.getInstance().apply {
            when {
                lower.contains("friday") -> setCalendarToNextDayOfWeek(this, Calendar.FRIDAY)
                lower.contains("thursday") -> setCalendarToNextDayOfWeek(this, Calendar.THURSDAY)
                lower.contains("saturday") -> setCalendarToNextDayOfWeek(this, Calendar.SATURDAY)
                lower.contains("sunday") -> setCalendarToNextDayOfWeek(this, Calendar.SUNDAY)
                lower.contains("monday") -> setCalendarToNextDayOfWeek(this, Calendar.MONDAY)
                lower.contains("tuesday") -> setCalendarToNextDayOfWeek(this, Calendar.TUESDAY)
                lower.contains("wednesday") -> setCalendarToNextDayOfWeek(this, Calendar.WEDNESDAY)
                isTomorrow -> add(Calendar.DAY_OF_YEAR, 1)
            }
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (!isTomorrow && !isToday && timeInMillis < System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val startMillis = cal.timeInMillis
        val endMillis = startMillis + (60 * 60 * 1000L) // Default 1 hour duration

        // Extract Location
        var location = ""
        val locPrefixes = listOf("at ", "in ", "near ", "location ")
        for (prefix in locPrefixes) {
            if (lower.contains(prefix)) {
                val locPart = text.substring(lower.indexOf(prefix) + prefix.length).trim()
                val locClean = locPart.split(" on ", " at ", " with ", " for ").firstOrNull()?.trim() ?: ""
                if (locClean.isNotBlank() && locClean.length < 50 && !locClean.contains("pm") && !locClean.contains("am")) {
                    location = locClean
                    break
                }
            }
        }

        // Infer Title (e.g. "schedule a meeting with Raj at 5pm Friday")
        var title = "Meeting"
        when {
            lower.contains("meeting with ") -> {
                val withIdx = lower.indexOf("meeting with ")
                val person = text.substring(withIdx + 13).split(" at ", " on ", " for ", " tomorrow ").firstOrNull()?.trim() ?: "Team"
                title = "Meeting with $person"
            }
            lower.contains("doctor") || lower.contains("clinic") -> title = "Doctor Appointment"
            lower.contains("gym") || lower.contains("workout") -> title = "Gym Workout"
            lower.contains("dinner") || lower.contains("lunch") -> title = "Dinner with Friends"
            lower.contains("flight") -> title = "Flight Departure"
            lower.contains("train") -> title = "Train Departure"
            else -> {
                val cleaned = text.replace(Regex("(?i)(schedule|calendar me daal do|add to calendar|set meeting|remind me to)"), "").trim()
                title = if (cleaned.isNotBlank() && cleaned.length < 50) cleaned else "Scheduled Calendar Event"
            }
        }

        return ParsedCalendarEvent(
            title = title,
            startMillis = startMillis,
            endMillis = endMillis,
            location = location,
            description = "Created automatically via INSHAKE Sovereign CalendarTool"
        )
    }

    /**
     * Helper data class for compact calendar summaries.
     */
    data class CalendarEventSummary(
        val title: String,
        val timeSpan: String
    )

    /**
     * Returns a quick list of upcoming calendar event summaries.
     */
    fun getUpcomingEventsList(limit: Int = 3): List<CalendarEventSummary> {
        return _todayEvents.value.take(limit).map { event ->
            CalendarEventSummary(
                title = event.title,
                timeSpan = event.formattedTime
            )
        }
    }

    companion object {
        @Volatile
        private var instance: CalendarTool? = null

        fun getInstance(context: Context): CalendarTool {
            return instance ?: synchronized(this) {
                instance ?: CalendarTool(context.applicationContext).also { instance = it }
            }
        }
    }
}
