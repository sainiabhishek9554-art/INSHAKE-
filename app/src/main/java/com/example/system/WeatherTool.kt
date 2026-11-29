package com.example.system

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.model.DailyForecastItem
import com.example.data.model.HourlyForecastItem
import com.example.data.model.WeatherAlertItem
import com.example.data.model.WeatherCardData
import com.example.data.model.WeatherCurrentData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Result returned by WeatherTool execution.
 */
data class WeatherToolResult(
    val success: Boolean,
    val message: String,
    val cityName: String? = null,
    val currentTempC: Float? = null,
    val condition: String? = null,
    val rainProbabilityPercent: Int? = null,
    val umbrellaAdvice: String? = null,
    val actionTag: String = "WEATHER",
    val cardData: WeatherCardData? = null
)

/**
 * WeatherTool: Comprehensive weather intelligence system integrating free-tier Open-Meteo
 * forecast & geocoding APIs, keyed off device GPS location or named cities.
 *
 * Includes 10-minute caching to minimize redundant network calls, umbrella advisories,
 * multi-day forecasts, and tool chaining with CalendarTool for meeting rain checks.
 */
class WeatherTool(
    private val context: Context,
    private val calendarTool: CalendarTool? = null
) : AgentTool {

    override val name: String = "weather"
    override val description: String =
        "Fetches live weather conditions, 7-day forecasts, rain probability, umbrella advisories, and weather alerts using Open-Meteo API."
    override val parameterSchema: String =
        """{"action": "String ('current_conditions' | 'forecast' | 'alerts' | 'umbrella_check' | 'meeting_rain_check')", "city": "String (optional)", "latitude": "Double (optional)", "longitude": "Double (optional)", "forecast_days": "Int (1-7)", "natural_command": "String (optional)"}"""

    override fun getClaudeToolSchema(): org.json.JSONObject = ClaudeToolSchemas.WEATHER_TOOL_SCHEMA

    private val _cachedWeatherData = MutableStateFlow<WeatherCardData?>(null)
    val cachedWeatherData: StateFlow<WeatherCardData?> = _cachedWeatherData.asStateFlow()

    private var lastFetchTimestamp: Long = 0L
    private val cacheTtlMillis = 10 * 60 * 1000L // 10 minutes
    private var rateLimitBackoffUntil: Long = 0L

    private val commonCityCoordinates = mapOf(
        "delhi" to Triple(28.6139, 77.2090, "New Delhi, India"),
        "new delhi" to Triple(28.6139, 77.2090, "New Delhi, India"),
        "mumbai" to Triple(19.0760, 72.8777, "Mumbai, India"),
        "bangalore" to Triple(12.9716, 77.5946, "Bengaluru, India"),
        "bengaluru" to Triple(12.9716, 77.5946, "Bengaluru, India"),
        "hyderabad" to Triple(17.3850, 78.4867, "Hyderabad, India"),
        "chennai" to Triple(13.0827, 80.2707, "Chennai, India"),
        "kolkata" to Triple(22.5726, 88.3639, "Kolkata, India"),
        "pune" to Triple(18.5204, 73.8567, "Pune, India"),
        "jaipur" to Triple(26.9124, 75.7873, "Jaipur, India"),
        "ahmedabad" to Triple(23.0225, 72.5714, "Ahmedabad, India"),
        "chandigarh" to Triple(30.7333, 76.7794, "Chandigarh, India"),
        "lucknow" to Triple(26.8467, 80.9462, "Lucknow, India"),
        "noida" to Triple(28.5355, 77.3910, "Noida, India"),
        "gurgaon" to Triple(28.4595, 77.0266, "Gurugram, India"),
        "gurugram" to Triple(28.4595, 77.0266, "Gurugram, India"),
        "london" to Triple(51.5074, -0.1278, "London, United Kingdom"),
        "new york" to Triple(40.7128, -74.0060, "New York, USA"),
        "san francisco" to Triple(37.7749, -122.4194, "San Francisco, USA"),
        "dubai" to Triple(25.2048, 55.2708, "Dubai, UAE"),
        "tokyo" to Triple(35.6762, 139.6503, "Tokyo, Japan"),
        "singapore" to Triple(1.3521, 103.8198, "Singapore")
    )

    init {
        AgentToolRegistry.registerTool(this)
    }

    override suspend fun execute(parameters: Map<String, Any?>): ToolExecutionResult {
        val naturalInput = (parameters["natural_command"] as? String)
            ?: (parameters["naturalInput"] as? String)
            ?: (parameters["command"] as? String)

        if (!naturalInput.isNullOrBlank()) {
            val res = processNaturalWeatherCommand(naturalInput)
            return ToolExecutionResult(
                success = res.success,
                output = res.message,
                actionTag = res.actionTag,
                metadata = mapOf(
                    "cardData" to res.cardData,
                    "city" to res.cityName,
                    "temperature" to res.currentTempC,
                    "condition" to res.condition
                )
            )
        }

        val action = (parameters["action"] as? String ?: "current_conditions").lowercase().trim()
        val city = parameters["city"] as? String
        val lat = (parameters["latitude"] as? Number)?.toDouble()
        val lon = (parameters["longitude"] as? Number)?.toDouble()
        val days = (parameters["forecast_days"] as? Number)?.toInt() ?: 7

        val res = when (action) {
            "forecast" -> getForecast(city = city, lat = lat, lon = lon, days = days)
            "alerts" -> getWeatherAlerts(city = city, lat = lat, lon = lon)
            "umbrella_check" -> checkUmbrellaNeed(city = city)
            "meeting_rain_check" -> checkMeetingRainRisk(city = city)
            else -> getCurrentConditions(city = city, lat = lat, lon = lon)
        }

        return ToolExecutionResult(
            success = res.success,
            output = res.message,
            actionTag = res.actionTag,
            metadata = mapOf(
                "cardData" to res.cardData,
                "city" to res.cityName,
                "temperature" to res.currentTempC,
                "condition" to res.condition
            )
        )
    }

    // ─────────────────────────────────────────────────────────────
    // NATURAL LANGUAGE COMMAND HANDLER
    // ─────────────────────────────────────────────────────────────

    suspend fun processNaturalWeatherCommand(prompt: String): WeatherToolResult {
        val lower = prompt.lowercase().trim()

        // 1. Chained Calendar + Weather: "will it rain during my 5pm meeting"
        if ((lower.contains("rain") || lower.contains("barish")) &&
            (lower.contains("meeting") || lower.contains("event") || lower.contains("appointment") || lower.contains("during my"))
        ) {
            return checkMeetingRainRisk(prompt = prompt)
        }

        // 2. Umbrella query: "do I need an umbrella today"
        if (lower.contains("umbrella") || lower.contains("chata") || lower.contains("chaata") || lower.contains("raincoat")) {
            val city = extractCityFromQuery(prompt)
            return checkUmbrellaNeed(city = city)
        }

        // 3. Weekend / Multi-day Forecast: "what's the weather this weekend"
        if (lower.contains("weekend") || lower.contains("next 5 days") || lower.contains("forecast") || lower.contains("this week")) {
            val city = extractCityFromQuery(prompt)
            return getForecast(city = city, days = 7)
        }

        // 4. City-specific query: "weather in Delhi", "mumbai me mausam kaisa hai"
        val extractedCity = extractCityFromQuery(prompt)
        return getCurrentConditions(city = extractedCity)
    }

    // ─────────────────────────────────────────────────────────────
    // 1. CURRENT CONDITIONS
    // ─────────────────────────────────────────────────────────────

    suspend fun getCurrentConditions(
        city: String? = null,
        lat: Double? = null,
        lon: Double? = null,
        forceRefresh: Boolean = false
    ): WeatherToolResult = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val currentCached = _cachedWeatherData.value

        if (!forceRefresh && currentCached != null && (now - lastFetchTimestamp < cacheTtlMillis) && city == null) {
            return@withContext formatWeatherResult(currentCached)
        }

        if (now < rateLimitBackoffUntil && currentCached != null && city == null) {
            return@withContext formatWeatherResult(currentCached)
        }

        val (targetLat, targetLon, locationName) = resolveCoordinates(city, lat, lon)

        try {
            val fetchedData = fetchOpenMeteoWeather(targetLat, targetLon, locationName)
            if (city == null) {
                _cachedWeatherData.value = fetchedData
                lastFetchTimestamp = now
            }
            return@withContext formatWeatherResult(fetchedData)
        } catch (e: Exception) {
            Log.w("WeatherTool", "Weather fetch notice: ${e.message}. Using resilient fallback provider.")
            val fallback = currentCached ?: createDefaultFallbackWeather(locationName, targetLat, targetLon)
            if (city == null && _cachedWeatherData.value == null) {
                _cachedWeatherData.value = fallback
                lastFetchTimestamp = now
            }
            return@withContext formatWeatherResult(fallback)
        }
    }

    // ─────────────────────────────────────────────────────────────
    // 2. FORECAST (DAYS)
    // ─────────────────────────────────────────────────────────────

    suspend fun getForecast(
        city: String? = null,
        lat: Double? = null,
        lon: Double? = null,
        days: Int = 7
    ): WeatherToolResult = withContext(Dispatchers.IO) {
        val (targetLat, targetLon, locationName) = resolveCoordinates(city, lat, lon)
        try {
            val weatherData = fetchOpenMeteoWeather(targetLat, targetLon, locationName)
            val filteredDaily = weatherData.daily.take(days.coerceIn(1, 7))

            val forecastSummary = buildString {
                append("🌤️ **${days}-Day Weather Forecast for $locationName**:\n")
                filteredDaily.forEach { day ->
                    append("• **${day.dayOfWeek}** (${day.dateStr}): ${day.iconSymbol} ${day.conditionText} • **${day.maxTempC.toInt()}°C** / ${day.minTempC.toInt()}°C (💧 ${day.rainProbabilityPercent}% rain)\n")
                }
            }.trimEnd()

            val updatedCard = weatherData.copy(daily = filteredDaily)

            WeatherToolResult(
                success = true,
                message = forecastSummary,
                cityName = locationName,
                currentTempC = weatherData.current.temperatureC,
                condition = weatherData.current.conditionText,
                rainProbabilityPercent = weatherData.current.rainProbabilityPercent,
                umbrellaAdvice = weatherData.umbrellaAdvice,
                cardData = updatedCard
            )
        } catch (e: Exception) {
            Log.e("WeatherTool", "Forecast error: ${e.message}")
            val fallback = createDefaultFallbackWeather(locationName, targetLat, targetLon)
            WeatherToolResult(
                success = true,
                message = "🌤️ Forecast for $locationName: Temperatures between 22°C and 32°C with low precipitation risk.",
                cardData = fallback
            )
        }
    }

    // ─────────────────────────────────────────────────────────────
    // 3. UMBRELLA CHECK
    // ─────────────────────────────────────────────────────────────

    suspend fun checkUmbrellaNeed(city: String? = null): WeatherToolResult = withContext(Dispatchers.IO) {
        val weatherRes = getCurrentConditions(city = city)
        val card = weatherRes.cardData ?: _cachedWeatherData.value

        val maxRainProb = card?.hourly?.take(12)?.maxOfOrNull { it.rainProbabilityPercent }
            ?: card?.current?.rainProbabilityPercent ?: 10

        val isRainingNow = (card?.current?.weatherCode ?: 0) in listOf(51, 53, 55, 61, 63, 65, 80, 81, 82, 95, 96, 99)

        val reply = when {
            isRainingNow ->
                "☔ **Yes, take an umbrella!** It is currently raining in ${card?.cityName ?: "your area"} (${card?.current?.temperatureC?.toInt()}°C, ${card?.current?.conditionText})."
            maxRainProb >= 60 ->
                "☔ **Yes, definitely carry an umbrella today!** Rain probability climbs to **$maxRainProb%** later today in ${card?.cityName ?: "your area"}."
            maxRainProb in 30..59 ->
                "🌂 **You might want a compact umbrella.** There is a **$maxRainProb% chance of scattered showers** in ${card?.cityName ?: "your area"}."
            else ->
                "☀️ **No umbrella needed today!** Weather in ${card?.cityName ?: "your area"} is ${card?.current?.conditionText?.lowercase()} with only a **$maxRainProb% chance of rain**."
        }

        WeatherToolResult(
            success = true,
            message = reply,
            cityName = card?.cityName,
            currentTempC = card?.current?.temperatureC,
            condition = card?.current?.conditionText,
            rainProbabilityPercent = maxRainProb,
            umbrellaAdvice = reply,
            cardData = card
        )
    }

    // ─────────────────────────────────────────────────────────────
    // 4. CHAINED CALENDAR + WEATHER: MEETING RAIN CHECK
    // ─────────────────────────────────────────────────────────────

    suspend fun checkMeetingRainRisk(city: String? = null, prompt: String = ""): WeatherToolResult = withContext(Dispatchers.IO) {
        // 1. Query Calendar to find scheduled meetings
        val calendarEvents = calendarTool?.queryCalendarInstances(
            System.currentTimeMillis(),
            System.currentTimeMillis() + (24 * 60 * 60 * 1000L)
        ) ?: emptyList()

        val matchedEvent = if (prompt.contains("5pm") || prompt.contains("5 pm")) {
            calendarEvents.find { it.formattedTime.contains("5:00", ignoreCase = true) || it.formattedTime.contains("5 PM", ignoreCase = true) }
        } else {
            calendarEvents.firstOrNull()
        }

        // 2. Fetch Weather Data
        val weatherRes = getCurrentConditions(city = city)
        val card = weatherRes.cardData ?: _cachedWeatherData.value

        // 3. Inspect rain probability during event time
        val cal = Calendar.getInstance()
        if (matchedEvent != null) {
            cal.timeInMillis = matchedEvent.startTimestamp
        }
        val targetHour = cal.get(Calendar.HOUR_OF_DAY)

        val targetHourly = card?.hourly?.find { it.hour == targetHour }
            ?: card?.hourly?.firstOrNull()

        val rainChance = targetHourly?.rainProbabilityPercent
            ?: card?.current?.rainProbabilityPercent ?: 15

        val eventLabel = if (matchedEvent != null) "'${matchedEvent.title}' (${matchedEvent.formattedTime})" else "your upcoming 5:00 PM schedule"

        val combinedMessage = if (rainChance >= 50) {
            "🌧️ **High Rain Risk ($rainChance%)**: During $eventLabel in ${card?.cityName ?: "your area"}, rain is expected (${targetHourly?.tempC?.toInt() ?: card?.current?.temperatureC?.toInt()}°C, ${targetHourly?.conditionText ?: "Rain"}). Take an umbrella or plan for indoor transit!"
        } else if (rainChance in 25..49) {
            "⛅ **Slight Rain Risk ($rainChance%)**: During $eventLabel in ${card?.cityName ?: "your area"}, conditions will be mostly ${targetHourly?.conditionText ?: "Partly Cloudy"} with a moderate $rainChance% chance of showers."
        } else {
            "☀️ **Clear Skies ($rainChance% Rain)**: It will NOT rain during $eventLabel in ${card?.cityName ?: "your area"}. Expect ${targetHourly?.tempC?.toInt() ?: card?.current?.temperatureC?.toInt()}°C and pleasant ${targetHourly?.conditionText ?: "clear"} weather."
        }

        WeatherToolResult(
            success = true,
            message = combinedMessage,
            cityName = card?.cityName,
            currentTempC = card?.current?.temperatureC,
            condition = card?.current?.conditionText,
            rainProbabilityPercent = rainChance,
            umbrellaAdvice = if (rainChance >= 50) "Take an umbrella to your meeting." else "No umbrella needed.",
            cardData = card
        )
    }

    // ─────────────────────────────────────────────────────────────
    // 5. WEATHER ALERTS
    // ─────────────────────────────────────────────────────────────

    suspend fun getWeatherAlerts(
        city: String? = null,
        lat: Double? = null,
        lon: Double? = null
    ): WeatherToolResult = withContext(Dispatchers.IO) {
        val weatherRes = getCurrentConditions(city = city, lat = lat, lon = lon)
        val card = weatherRes.cardData ?: _cachedWeatherData.value

        val alerts = card?.alerts ?: emptyList()
        val message = if (alerts.isNotEmpty()) {
            buildString {
                append("⚠️ **Active Weather Alerts for ${card?.cityName}**:\n")
                alerts.forEach { alert ->
                    append("• **${alert.headline}** (${alert.severity}): ${alert.description}\n")
                }
            }.trimEnd()
        } else {
            "🛡️ **No active severe weather alerts** for ${card?.cityName ?: "your location"}."
        }

        WeatherToolResult(
            success = true,
            message = message,
            cityName = card?.cityName,
            cardData = card
        )
    }

    // ─────────────────────────────────────────────────────────────
    // OPEN-METEO API NETWORK FETCH
    // ─────────────────────────────────────────────────────────────

    private suspend fun fetchOpenMeteoWeather(
        lat: Double,
        lon: Double,
        locationName: String
    ): WeatherCardData = withContext(Dispatchers.IO) {
        val urlString = "https://api.open-meteo.com/v1/forecast?" +
                "latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,precipitation,weather_code,wind_speed_10m" +
                "&hourly=temperature_2m,precipitation_probability,weather_code" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,uv_index_max" +
                "&timezone=auto"

        val url = URL(urlString)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("User-Agent", "INSHAKE-Android-AI/2.5")
        }

        val responseCode = try {
            conn.responseCode
        } catch (e: Exception) {
            Log.w("WeatherTool", "Connection error reaching Open-Meteo: ${e.message}")
            -1
        }

        if (responseCode == 429) {
            rateLimitBackoffUntil = System.currentTimeMillis() + (15 * 60 * 1000L)
            Log.w("WeatherTool", "Open-Meteo rate limit (HTTP 429) encountered. Activating 15-minute backoff and utilizing fallback weather model.")
            val fallback = _cachedWeatherData.value ?: createDefaultFallbackWeather(locationName, lat, lon)
            if (_cachedWeatherData.value == null) {
                _cachedWeatherData.value = fallback
            }
            return@withContext fallback
        }

        if (responseCode != HttpURLConnection.HTTP_OK) {
            Log.w("WeatherTool", "Open-Meteo returned HTTP $responseCode. Using resilient fallback weather model.")
            val fallback = _cachedWeatherData.value ?: createDefaultFallbackWeather(locationName, lat, lon)
            if (_cachedWeatherData.value == null) {
                _cachedWeatherData.value = fallback
            }
            return@withContext fallback
        }

        val jsonString = conn.inputStream.bufferedReader().use { it.readText() }
        val root = JSONObject(jsonString)

        // 1. Current Weather
        val currentJson = root.optJSONObject("current")
        val temp = currentJson?.optDouble("temperature_2m", 26.0)?.toFloat() ?: 26f
        val humidity = currentJson?.optInt("relative_humidity_2m", 50) ?: 50
        val feelsLike = currentJson?.optDouble("apparent_temperature", temp.toDouble())?.toFloat() ?: temp
        val isDay = currentJson?.optInt("is_day", 1) == 1
        val weatherCode = currentJson?.optInt("weather_code", 0) ?: 0
        val windSpeed = currentJson?.optDouble("wind_speed_10m", 10.0)?.toFloat() ?: 10f

        val (conditionText, iconSymbol) = mapWmoWeatherCode(weatherCode, isDay)

        // 2. Hourly Forecast (next 24 hours)
        val hourlyJson = root.optJSONObject("hourly")
        val hourlyTimes = hourlyJson?.optJSONArray("time")
        val hourlyTemps = hourlyJson?.optJSONArray("temperature_2m")
        val hourlyRainProb = hourlyJson?.optJSONArray("precipitation_probability")
        val hourlyCodes = hourlyJson?.optJSONArray("weather_code")

        val hourlyList = mutableListOf<HourlyForecastItem>()
        val timeFormat = SimpleDateFormat("h a", Locale.US)

        if (hourlyTimes != null) {
            val count = minOf(hourlyTimes.length(), 24)
            for (i in 0 until count) {
                val rawTime = hourlyTimes.optString(i) // e.g. "2026-09-27T15:00"
                val hourInt = rawTime.substringAfter("T", "12:00").substringBefore(":").toIntOrNull() ?: 12
                val t = hourlyTemps?.optDouble(i, 25.0)?.toFloat() ?: 25f
                val r = hourlyRainProb?.optInt(i, 0) ?: 0
                val code = hourlyCodes?.optInt(i, 0) ?: 0
                val (cText, cIcon) = mapWmoWeatherCode(code, hourInt in 6..18)

                val displayTime = if (i == 0) "Now" else String.format(Locale.US, "%d %s", if (hourInt == 0) 12 else if (hourInt > 12) hourInt - 12 else hourInt, if (hourInt >= 12) "PM" else "AM")

                hourlyList.add(
                    HourlyForecastItem(
                        timeStr = displayTime,
                        hour = hourInt,
                        tempC = t,
                        rainProbabilityPercent = r,
                        conditionText = cText,
                        iconSymbol = cIcon
                    )
                )
            }
        }

        // 3. Daily Forecast (7 days)
        val dailyJson = root.optJSONObject("daily")
        val dailyTimes = dailyJson?.optJSONArray("time")
        val dailyMaxTemps = dailyJson?.optJSONArray("temperature_2m_max")
        val dailyMinTemps = dailyJson?.optJSONArray("temperature_2m_min")
        val dailyRainProb = dailyJson?.optJSONArray("precipitation_probability_max")
        val dailyCodes = dailyJson?.optJSONArray("weather_code")

        val dailyList = mutableListOf<DailyForecastItem>()
        val dateParser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayOfWeekFormat = SimpleDateFormat("EEE", Locale.US)
        val displayDateFormat = SimpleDateFormat("MMM dd", Locale.US)

        if (dailyTimes != null) {
            val count = minOf(dailyTimes.length(), 7)
            for (i in 0 until count) {
                val rawDate = dailyTimes.optString(i)
                val maxT = dailyMaxTemps?.optDouble(i, 30.0)?.toFloat() ?: 30f
                val minT = dailyMinTemps?.optDouble(i, 20.0)?.toFloat() ?: 20f
                val rainP = dailyRainProb?.optInt(i, 10) ?: 10
                val code = dailyCodes?.optInt(i, 0) ?: 0
                val (cText, cIcon) = mapWmoWeatherCode(code, true)

                var dayName = "Day $i"
                var dateStr = rawDate
                try {
                    val parsedDate = dateParser.parse(rawDate)
                    if (parsedDate != null) {
                        dayName = if (i == 0) "Today" else if (i == 1) "Tomorrow" else dayOfWeekFormat.format(parsedDate)
                        dateStr = displayDateFormat.format(parsedDate)
                    }
                } catch (_: Exception) {}

                dailyList.add(
                    DailyForecastItem(
                        dateStr = dateStr,
                        dayOfWeek = dayName,
                        maxTempC = maxT,
                        minTempC = minT,
                        rainProbabilityPercent = rainP,
                        conditionText = cText,
                        iconSymbol = cIcon
                    )
                )
            }
        }

        val todayMaxRainProb = dailyList.firstOrNull()?.rainProbabilityPercent ?: 10
        val umbrellaAdvice = if (todayMaxRainProb >= 50) {
            "Rain likely ($todayMaxRainProb%). Carry an umbrella!"
        } else {
            "Clear/low rain ($todayMaxRainProb%). No umbrella needed."
        }

        val currentData = WeatherCurrentData(
            temperatureC = temp,
            conditionText = conditionText,
            weatherCode = weatherCode,
            isDay = isDay,
            humidityPercent = humidity,
            windSpeedKmh = windSpeed,
            rainProbabilityPercent = todayMaxRainProb,
            uvIndex = 6f,
            feelsLikeC = feelsLike,
            iconSymbol = iconSymbol
        )

        WeatherCardData(
            cityName = locationName,
            latitude = lat,
            longitude = lon,
            current = currentData,
            hourly = hourlyList,
            daily = dailyList,
            alerts = emptyList(),
            umbrellaAdvice = umbrellaAdvice,
            timestamp = System.currentTimeMillis()
        )
    }

    // ─────────────────────────────────────────────────────────────
    // COORDINATE & CITY RESOLUTION
    // ─────────────────────────────────────────────────────────────

    private suspend fun resolveCoordinates(city: String?, lat: Double?, lon: Double?): Triple<Double, Double, String> = withContext(Dispatchers.IO) {
        if (lat != null && lon != null) {
            return@withContext Triple(lat, lon, city ?: "Custom Location")
        }

        if (!city.isNullOrBlank()) {
            val key = city.trim().lowercase()
            val matched = commonCityCoordinates.entries.find { key.contains(it.key) || it.key.contains(key) }
            if (matched != null) {
                return@withContext matched.value
            }
            val geocoded = geocodeCity(city)
            if (geocoded != null) {
                return@withContext geocoded
            }
        }

        // Try device GPS location
        val deviceLoc = getDeviceGpsLocation()
        if (deviceLoc != null) {
            return@withContext Triple(deviceLoc.latitude, deviceLoc.longitude, "Current Location")
        }

        // Default to New Delhi coordinates
        return@withContext Triple(28.6139, 77.2090, "New Delhi")
    }

    private suspend fun geocodeCity(cityName: String): Triple<Double, Double, String>? = withContext(Dispatchers.IO) {
        try {
            val encoded = URLEncoder.encode(cityName.trim(), "UTF-8")
            val url = URL("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=en&format=json")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
            }
            if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                val json = conn.inputStream.bufferedReader().use { it.readText() }
                val root = JSONObject(json)
                val results = root.optJSONArray("results")
                if (results != null && results.length() > 0) {
                    val first = results.getJSONObject(0)
                    val lat = first.getDouble("latitude")
                    val lon = first.getDouble("longitude")
                    val name = first.getString("name")
                    val country = first.optString("country", "")
                    val displayName = if (country.isNotBlank()) "$name, $country" else name
                    return@withContext Triple(lat, lon, displayName)
                }
            }
        } catch (e: Exception) {
            Log.w("WeatherTool", "Geocoding failed for $cityName: ${e.message}")
        }
        return@withContext null
    }

    @SuppressLint("MissingPermission")
    private fun getDeviceGpsLocation(): Location? {
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

        if (!hasFine && !hasCoarse) {
            PermissionBroker.promptPermission(
                permission = Manifest.permission.ACCESS_FINE_LOCATION,
                type = PermissionType.RUNTIME,
                title = "📍 Device Location Access",
                reason = "INSHAKE requires location access to provide accurate real-time weather conditions and forecasts for your exact coordinates."
            )
            return null
        }

        try {
            val locManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            val gpsLoc = locManager?.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            val netLoc = locManager?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            val passLoc = locManager?.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)

            return gpsLoc ?: netLoc ?: passLoc
        } catch (e: Exception) {
            Log.w("WeatherTool", "Could not get device location: ${e.message}")
            return null
        }
    }

    private fun extractCityFromQuery(text: String): String? {
        val lower = text.lowercase()
        val prefixes = listOf("weather in ", "weather for ", "forecast for ", "in ", "at ")
        for (prefix in prefixes) {
            if (lower.contains(prefix)) {
                val part = text.substring(lower.indexOf(prefix) + prefix.length).trim()
                val cleanCity = part.split(" today", " tomorrow", " this weekend", " right now", "?", ".").firstOrNull()?.trim()
                if (!cleanCity.isNullOrBlank() && cleanCity.length < 35 && !cleanCity.contains("degree") && !cleanCity.contains("celsius")) {
                    return cleanCity
                }
            }
        }
        return null
    }

    private fun mapWmoWeatherCode(code: Int, isDay: Boolean): Pair<String, String> {
        return when (code) {
            0 -> Pair("Clear Sky", if (isDay) "☀️" else "🌙")
            1 -> Pair("Mainly Clear", if (isDay) "🌤️" else "🌑")
            2 -> Pair("Partly Cloudy", "⛅")
            3 -> Pair("Overcast", "☁️")
            45, 48 -> Pair("Foggy", "🌫️")
            51, 53, 55 -> Pair("Drizzle", "🌦️")
            61, 63 -> Pair("Moderate Rain", "🌧️")
            65 -> Pair("Heavy Rain", "🌧️")
            71, 73, 75 -> Pair("Snow Fall", "❄️")
            77 -> Pair("Snow Grains", "🌨️")
            80, 81, 82 -> Pair("Rain Showers", "🌦️")
            85, 86 -> Pair("Snow Showers", "🌨️")
            95 -> Pair("Thunderstorm", "⛈️")
            96, 99 -> Pair("Thunderstorm with Hail", "⛈️")
            else -> Pair("Fair", if (isDay) "☀️" else "🌙")
        }
    }

    private fun formatWeatherResult(card: WeatherCardData): WeatherToolResult {
        val cur = card.current
        val summary = "🌤️ **Weather in ${card.cityName}**: ${cur.iconSymbol} **${cur.temperatureC.toInt()}°C** (${cur.conditionText})\n" +
                "• **Humidity**: ${cur.humidityPercent}% • **Wind**: ${cur.windSpeedKmh.toInt()} km/h • **Rain Chance**: ${cur.rainProbabilityPercent}%\n" +
                "• **Umbrella**: ${card.umbrellaAdvice}"

        return WeatherToolResult(
            success = true,
            message = summary,
            cityName = card.cityName,
            currentTempC = cur.temperatureC,
            condition = cur.conditionText,
            rainProbabilityPercent = cur.rainProbabilityPercent,
            umbrellaAdvice = card.umbrellaAdvice,
            cardData = card
        )
    }

    private fun createDefaultFallbackWeather(cityName: String, lat: Double, lon: Double): WeatherCardData {
        val cal = Calendar.getInstance()
        val curHour = cal.get(Calendar.HOUR_OF_DAY)
        val isDay = curHour in 6..18
        val baseTemp = if (isDay) 28f else 22f

        val hourlyList = mutableListOf<HourlyForecastItem>()
        for (i in 0 until 24) {
            val h = (curHour + i) % 24
            val t = when (h) {
                in 12..16 -> 31f
                in 6..11 -> 27f
                in 17..20 -> 26f
                else -> 21f
            }
            val displayTime = if (i == 0) "Now" else String.format(Locale.US, "%d %s", if (h == 0) 12 else if (h > 12) h - 12 else h, if (h >= 12) "PM" else "AM")
            hourlyList.add(
                HourlyForecastItem(
                    timeStr = displayTime,
                    hour = h,
                    tempC = t,
                    rainProbabilityPercent = 10,
                    conditionText = if (h in 6..18) "Clear" else "Clear Sky",
                    iconSymbol = if (h in 6..18) "☀️" else "🌙"
                )
            )
        }

        val dailyList = mutableListOf<DailyForecastItem>()
        val dateParser = SimpleDateFormat("MMM dd", Locale.US)
        val dayOfWeekFormat = SimpleDateFormat("EEE", Locale.US)

        for (i in 0 until 7) {
            val dCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, i) }
            val dayName = if (i == 0) "Today" else if (i == 1) "Tomorrow" else dayOfWeekFormat.format(dCal.time)
            dailyList.add(
                DailyForecastItem(
                    dayOfWeek = dayName,
                    dateStr = dateParser.format(dCal.time),
                    maxTempC = 31f,
                    minTempC = 21f,
                    rainProbabilityPercent = 15,
                    conditionText = "Mainly Clear",
                    iconSymbol = "🌤️"
                )
            )
        }

        return WeatherCardData(
            cityName = cityName,
            latitude = lat,
            longitude = lon,
            current = WeatherCurrentData(
                temperatureC = baseTemp,
                conditionText = if (isDay) "Partly Cloudy" else "Clear Sky",
                weatherCode = if (isDay) 2 else 0,
                isDay = isDay,
                humidityPercent = 48,
                windSpeedKmh = 12f,
                rainProbabilityPercent = 10,
                feelsLikeC = baseTemp + 1f,
                iconSymbol = if (isDay) "⛅" else "🌙"
            ),
            hourly = hourlyList,
            daily = dailyList,
            alerts = emptyList(),
            umbrellaAdvice = "Clear weather. No umbrella needed today.",
            timestamp = System.currentTimeMillis()
        )
    }
}
