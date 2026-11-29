package com.example.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class CalendarEventItem(
    val id: Long = 0,
    val title: String,
    val startTimestamp: Long = 0L,
    val endTimestamp: Long = 0L,
    val formattedTime: String = "",
    val dateStr: String = "",
    val location: String = "",
    val description: String = "",
    val isAllDay: Boolean = false,
    val calendarName: String = "Primary Calendar"
)

@JsonClass(generateAdapter = true)
data class FreeSlotItem(
    val dateStr: String,
    val startTimestamp: Long,
    val endTimestamp: Long,
    val formattedTimeSlot: String,
    val durationMinutes: Int
)

@JsonClass(generateAdapter = true)
data class CalendarCardData(
    val title: String = "📅 Calendar Schedule",
    val actionType: String = "LIST_EVENTS", // "CREATE", "LIST", "UPDATE", "DELETE", "FREE_SLOT"
    val confirmationMessage: String = "",
    val events: List<CalendarEventItem> = emptyList(),
    val freeSlots: List<FreeSlotItem> = emptyList(),
    val isSuccess: Boolean = true
)

@JsonClass(generateAdapter = true)
data class WeatherCurrentData(
    val temperatureC: Float = 25f,
    val conditionText: String = "Clear Sky",
    val weatherCode: Int = 0,
    val isDay: Boolean = true,
    val humidityPercent: Int = 45,
    val windSpeedKmh: Float = 12f,
    val rainProbabilityPercent: Int = 10,
    val uvIndex: Float = 5f,
    val feelsLikeC: Float = 26f,
    val iconSymbol: String = "☀️"
)

@JsonClass(generateAdapter = true)
data class DailyForecastItem(
    val dateStr: String = "",
    val dayOfWeek: String = "",
    val maxTempC: Float = 30f,
    val minTempC: Float = 20f,
    val rainProbabilityPercent: Int = 20,
    val conditionText: String = "Partly Cloudy",
    val iconSymbol: String = "⛅"
)

@JsonClass(generateAdapter = true)
data class HourlyForecastItem(
    val timeStr: String = "",
    val hour: Int = 12,
    val tempC: Float = 25f,
    val rainProbabilityPercent: Int = 15,
    val conditionText: String = "Clear",
    val iconSymbol: String = "☀️"
)

@JsonClass(generateAdapter = true)
data class WeatherAlertItem(
    val headline: String,
    val severity: String = "Moderate",
    val description: String = "",
    val event: String = "",
    val effectiveTime: String = "",
    val expiresTime: String = ""
)

@JsonClass(generateAdapter = true)
data class WeatherCardData(
    val cityName: String = "Current Location",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val current: WeatherCurrentData = WeatherCurrentData(),
    val hourly: List<HourlyForecastItem> = emptyList(),
    val daily: List<DailyForecastItem> = emptyList(),
    val alerts: List<WeatherAlertItem> = emptyList(),
    val umbrellaAdvice: String = "No umbrella needed today.",
    val timestamp: Long = System.currentTimeMillis()
)
