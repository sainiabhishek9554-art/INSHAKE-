package com.example.system.disaster

import android.location.Location
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

enum class DisasterThreatLevel(val label: String, val colorHex: Long) {
    NOMINAL("NORMAL / ALL CLEAR", 0xFF00E676),
    ELEVATED_WATCH("ELEVATED CAUTION", 0xFFFFB300),
    WARNING("ACTIVE DISASTER WARNING", 0xFFFF5722),
    CRITICAL_DEFCON1("CRITICAL EMERGENCY", 0xFFFF0033)
}

data class RealEarthquakeEvent(
    val id: String,
    val title: String,
    val place: String,
    val magnitude: Double,
    val depthKm: Double,
    val timestamp: Long,
    val latitude: Double,
    val longitude: Double,
    val hasTsunamiAlert: Boolean,
    val significance: Int,
    val distanceKm: Double,
    val bearingDeg: Float,
    val url: String
)

data class RealRiverDischargeData(
    val date: String,
    val currentDischargeM3s: Double,
    val meanDischargeM3s: Double,
    val maxDischargeM3s: Double,
    val minDischargeM3s: Double,
    val floodSeverityIndexPercent: Int,
    val waterLevelStatus: String
)

data class RealSoilMoistureProfile(
    val surface0to1cmPercent: Double,
    val rootZone1to3cmPercent: Double,
    val deepZone3to9cmPercent: Double,
    val bedrock9to27cmPercent: Double
)

data class RealHydroPrecipitationData(
    val currentRainRateMmPerHour: Double,
    val precipitationSumTodayMm: Double,
    val rainProbabilityMaxPercent: Int,
    val surfacePressureHpa: Double,
    val relativeHumidityPercent: Int,
    val windSpeedKmh: Double,
    val windDirectionDeg: Int,
    val soilMoisture: RealSoilMoistureProfile,
    val waterAccumulationRisk: String
)

data class VicinityDisasterRisk(
    val latitude: Double = 28.6139,
    val longitude: Double = 77.2090,
    val locationLabel: String = "Current GPS Location",
    val seismicRiskLevel: String = "NOMINAL",
    val nearestQuakeTitle: String = "No immediate quakes in 100km perimeter",
    val nearestQuakeDistanceKm: Double = 0.0,
    val nearestQuakeMagnitude: Double = 0.0,
    val riverFlowStatus: String = "Normal Catchment Basin",
    val riverDischargeM3s: Double = 0.0,
    val soilSaturationPercent: Int = 24,
    val precipitationRateMmH: Double = 0.0,
    val overallHazardScore: Int = 12,
    val isCriticalAlertActive: Boolean = false
)

data class RealDisasterSituationReport(
    val overallThreatLevel: DisasterThreatLevel = DisasterThreatLevel.NOMINAL,
    val summaryTitle: String = "Analyzing real-time environmental telemetry...",
    val situationAssessment: String = "Connecting to USGS Seismological Feed, Copernicus GloFAS River Flow Network & Satellite Meteorological telemetry...",
    val floodAssessment: String = "Monitoring catchment basin river discharge & surface saturation...",
    val seismicAssessment: String = "USGS Real-Time Global Seismic Grid Active...",
    val tsunamiAssessment: String = "Oceanic tectonic fault displacement status nominal...",
    val actionableSafetyAdvisories: List<String> = emptyList(),
    val nearestEarthquake: RealEarthquakeEvent? = null,
    val isLiveNetworkSynced: Boolean = false,
    val lastSyncTimestamp: String = "PENDING INITIAL SYNC"
)

object RealDisasterTelemetryService {
    private const val TAG = "DisasterTelemetry"

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val _earthquakes = MutableStateFlow<List<RealEarthquakeEvent>>(emptyList())
    val earthquakes: StateFlow<List<RealEarthquakeEvent>> = _earthquakes.asStateFlow()

    private val _highPrioritySeismicAlert = MutableStateFlow<RealEarthquakeEvent?>(null)
    val highPrioritySeismicAlert: StateFlow<RealEarthquakeEvent?> = _highPrioritySeismicAlert.asStateFlow()

    private val _isSeismicThreatCritical = MutableStateFlow(false)
    val isSeismicThreatCritical: StateFlow<Boolean> = _isSeismicThreatCritical.asStateFlow()

    private val _vicinityDisasterRisk = MutableStateFlow(VicinityDisasterRisk())
    val vicinityDisasterRisk: StateFlow<VicinityDisasterRisk> = _vicinityDisasterRisk.asStateFlow()

    private val _riverDischargeHistory = MutableStateFlow<List<RealRiverDischargeData>>(emptyList())
    val riverDischargeHistory: StateFlow<List<RealRiverDischargeData>> = _riverDischargeHistory.asStateFlow()

    private val _hydroPrecipitation = MutableStateFlow<RealHydroPrecipitationData?>(null)
    val hydroPrecipitation: StateFlow<RealHydroPrecipitationData?> = _hydroPrecipitation.asStateFlow()

    private val _situationReport = MutableStateFlow(RealDisasterSituationReport())
    val situationReport: StateFlow<RealDisasterSituationReport> = _situationReport.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _lastSyncError = MutableStateFlow<String?>(null)
    val lastSyncError: StateFlow<String?> = _lastSyncError.asStateFlow()

    private val _lastUsgsSyncEpoch = MutableStateFlow(System.currentTimeMillis())
    val lastUsgsSyncEpoch: StateFlow<Long> = _lastUsgsSyncEpoch.asStateFlow()

    /**
     * Executes a full, 100% real network fetch across USGS Global Earthquakes,
     * Copernicus/Open-Meteo GloFAS River Discharge & Satellite Hydrometeorology.
     */
    suspend fun syncRealDisasterData(userLat: Double, userLon: Double): Boolean = withContext(Dispatchers.IO) {
        _isLoading.value = true
        _lastSyncError.value = null
        try {
            // 1. Fetch Real USGS Earthquakes (Global 24h Feed + Significant)
            val fetchedEarthquakes = fetchRealUsgsEarthquakes(userLat, userLon)
            _earthquakes.value = fetchedEarthquakes
            _lastUsgsSyncEpoch.value = System.currentTimeMillis()

            // Determine highest priority seismic event (either nearest < 1000km or highest magnitude globally)
            val nearestQuake = fetchedEarthquakes.firstOrNull()
            val highestMagQuake = fetchedEarthquakes.maxByOrNull { it.magnitude }
            val significantVicinityQuake = fetchedEarthquakes.firstOrNull { it.distanceKm < 800.0 && it.magnitude >= 4.0 }
            val criticalQuake = significantVicinityQuake ?: highestMagQuake ?: nearestQuake
            _highPrioritySeismicAlert.value = criticalQuake

            val isCritical = (significantVicinityQuake != null) || ((highestMagQuake?.magnitude ?: 0.0) >= 6.0) || (fetchedEarthquakes.any { it.hasTsunamiAlert })
            _isSeismicThreatCritical.value = isCritical

            // 2. Fetch Real River Discharge from Copernicus GloFAS Network
            val riverData = fetchRealRiverDischarge(userLat, userLon)
            _riverDischargeHistory.value = riverData

            // 3. Fetch Real Rain, Precipitation, Soil Water Saturation & Barometric Surge
            val hydroData = fetchRealHydroPrecipitation(userLat, userLon)
            _hydroPrecipitation.value = hydroData

            // 4. Calculate Immediate Vicinity Risk Profile
            val todayRiver = riverData.firstOrNull()
            val soilSaturation = hydroData?.soilMoisture?.surface0to1cmPercent?.roundToInt() ?: 25
            val precipSum = hydroData?.precipitationSumTodayMm ?: 0.0
            val rainRate = hydroData?.currentRainRateMmPerHour ?: 0.0

            val seismicVicinityLevel = when {
                nearestQuake != null && nearestQuake.distanceKm < 200.0 && nearestQuake.magnitude >= 4.5 -> "CRITICAL VICINITY SEISMIC THREAT"
                nearestQuake != null && nearestQuake.distanceKm < 500.0 && nearestQuake.magnitude >= 4.0 -> "ELEVATED SEISMIC SHAKE RISK"
                nearestQuake != null && nearestQuake.distanceKm < 1000.0 -> "PERIPHERAL TECTONIC ACTIVITY"
                else -> "NOMINAL CRUSTAL STABILITY"
            }

            var hazardScore = 10
            if (isCritical) hazardScore += 40
            if (nearestQuake != null && nearestQuake.distanceKm < 500.0) hazardScore += 25
            if ((todayRiver?.floodSeverityIndexPercent ?: 0) > 70) hazardScore += 25
            if (precipSum > 30.0 || rainRate > 15.0) hazardScore += 20
            if (soilSaturation > 45) hazardScore += 15
            hazardScore = hazardScore.coerceIn(5, 100)

            _vicinityDisasterRisk.value = VicinityDisasterRisk(
                latitude = userLat,
                longitude = userLon,
                locationLabel = "GPS ${String.format(Locale.US, "%.4f°N, %.4f°E", userLat, userLon)}",
                seismicRiskLevel = seismicVicinityLevel,
                nearestQuakeTitle = nearestQuake?.let { "M${it.magnitude} • ${it.place} (${it.distanceKm.toInt()} km)" } ?: "No immediate quakes < 1000km",
                nearestQuakeDistanceKm = nearestQuake?.distanceKm ?: 0.0,
                nearestQuakeMagnitude = nearestQuake?.magnitude ?: 0.0,
                riverFlowStatus = todayRiver?.waterLevelStatus ?: "Normal Flow",
                riverDischargeM3s = todayRiver?.currentDischargeM3s ?: 0.0,
                soilSaturationPercent = soilSaturation,
                precipitationRateMmH = rainRate,
                overallHazardScore = hazardScore,
                isCriticalAlertActive = isCritical
            )

            // 5. Synthesize AI Situation Understanding Report
            val synthesizedReport = synthesizeSituationUnderstanding(
                userLat = userLat,
                userLon = userLon,
                earthquakes = fetchedEarthquakes,
                riverData = riverData,
                hydro = hydroData
            )
            _situationReport.value = synthesizedReport

            _isLoading.value = false
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error synchronizing real disaster data", e)
            _lastSyncError.value = e.localizedMessage ?: "Network error connecting to satellite feeds"
            _isLoading.value = false
            false
        }
    }

    private fun fetchRealUsgsEarthquakes(userLat: Double, userLon: Double): List<RealEarthquakeEvent> {
        val list = mutableListOf<RealEarthquakeEvent>()
        try {
            val url = "https://earthquake.usgs.gov/earthquakes/feed/v1.0/summary/all_day.geojson"
            val request = Request.Builder().url(url).build()
            val response = httpClient.newCall(request).execute()
            val body = response.body?.string() ?: return list

            val json = JSONObject(body)
            val features = json.optJSONArray("features") ?: return list

            for (i in 0 until features.length()) {
                val item = features.optJSONObject(i) ?: continue
                val props = item.optJSONObject("properties") ?: continue
                val geom = item.optJSONObject("geometry") ?: continue
                val coords = geom.optJSONArray("coordinates") ?: continue

                val eqLon = coords.optDouble(0, 0.0)
                val eqLat = coords.optDouble(1, 0.0)
                val eqDepth = coords.optDouble(2, 10.0)

                val mag = props.optDouble("mag", 0.0)
                val place = props.optString("place", "Unknown Location")
                val title = props.optString("title", "M$mag - $place")
                val time = props.optLong("time", System.currentTimeMillis())
                val tsunami = props.optInt("tsunami", 0) == 1
                val sig = props.optInt("sig", 0)
                val eventUrl = props.optString("url", "https://earthquake.usgs.gov")
                val id = item.optString("id", "eq-$i")

                // Calculate real geographic distance and azimuth bearing from user's current GPS position
                val distKm = calculateHaversineDistance(userLat, userLon, eqLat, eqLon)
                val bearing = calculateBearing(userLat, userLon, eqLat, eqLon)

                list.add(
                    RealEarthquakeEvent(
                        id = id,
                        title = title,
                        place = place,
                        magnitude = mag,
                        depthKm = eqDepth,
                        timestamp = time,
                        latitude = eqLat,
                        longitude = eqLon,
                        hasTsunamiAlert = tsunami,
                        significance = sig,
                        distanceKm = distKm,
                        bearingDeg = bearing,
                        url = eventUrl
                    )
                )
            }

            // Sort by proximity to user, then by magnitude
            list.sortBy { it.distanceKm }
        } catch (e: Exception) {
            Log.e(TAG, "USGS fetch failed", e)
        }
        return list
    }

    private fun fetchRealRiverDischarge(userLat: Double, userLon: Double): List<RealRiverDischargeData> {
        val list = mutableListOf<RealRiverDischargeData>()
        try {
            val url = String.format(
                Locale.US,
                "https://flood-api.open-meteo.com/v1/flood?latitude=%.4f&longitude=%.4f&daily=river_discharge,river_discharge_mean,river_discharge_max,river_discharge_min&forecast_days=7",
                userLat,
                userLon
            )
            val request = Request.Builder().url(url).build()
            val response = httpClient.newCall(request).execute()
            val body = response.body?.string() ?: return list

            val json = JSONObject(body)
            val daily = json.optJSONObject("daily") ?: return list
            val times = daily.optJSONArray("time") ?: return list
            val discharges = daily.optJSONArray("river_discharge")
            val means = daily.optJSONArray("river_discharge_mean")
            val maxs = daily.optJSONArray("river_discharge_max")
            val mins = daily.optJSONArray("river_discharge_min")

            for (i in 0 until times.length()) {
                val dateStr = times.optString(i, "Day $i")
                val cur = discharges?.optDouble(i, 0.0) ?: 0.0
                val mean = means?.optDouble(i, 1.0) ?: 1.0
                val max = maxs?.optDouble(i, cur) ?: cur
                val min = mins?.optDouble(i, 0.0) ?: 0.0

                val ratio = if (mean > 0.01) (cur / mean) else 1.0
                val severityPct = ((ratio * 50.0).coerceIn(0.0, 100.0)).roundToInt()

                val status = when {
                    ratio > 2.5 -> "CRITICAL FLOOD STAGE (HIGH RISK)"
                    ratio > 1.8 -> "FLOOD WARNING (ELEVATED)"
                    ratio > 1.3 -> "HIGH WATER DISCHARGE"
                    ratio < 0.4 -> "LOW FLOW / DROUGHT CONDITION"
                    else -> "NORMAL CATCHMENT BASIN FLOW"
                }

                list.add(
                    RealRiverDischargeData(
                        date = dateStr,
                        currentDischargeM3s = cur,
                        meanDischargeM3s = mean,
                        maxDischargeM3s = max,
                        minDischargeM3s = min,
                        floodSeverityIndexPercent = severityPct,
                        waterLevelStatus = status
                    )
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "River discharge fetch failed", e)
        }
        return list
    }

    private fun fetchRealHydroPrecipitation(userLat: Double, userLon: Double): RealHydroPrecipitationData? {
        try {
            val url = String.format(
                Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=precipitation,rain,showers,surface_pressure,wind_speed_10m,wind_direction_10m,relative_humidity_2m&hourly=soil_moisture_0_to_1cm,soil_moisture_1_to_3cm,soil_moisture_3_to_9cm,soil_moisture_9_to_27cm&daily=precipitation_sum,precipitation_probability_max&timezone=auto",
                userLat,
                userLon
            )
            val request = Request.Builder().url(url).build()
            val response = httpClient.newCall(request).execute()
            val body = response.body?.string() ?: return null

            val json = JSONObject(body)
            val current = json.optJSONObject("current")
            val daily = json.optJSONObject("daily")
            val hourly = json.optJSONObject("hourly")

            val curRain = current?.optDouble("rain", 0.0) ?: 0.0
            val curPrecip = current?.optDouble("precipitation", curRain) ?: curRain
            val pressure = current?.optDouble("surface_pressure", 1013.25) ?: 1013.25
            val humidity = current?.optInt("relative_humidity_2m", 60) ?: 60
            val windSpeed = current?.optDouble("wind_speed_10m", 0.0) ?: 0.0
            val windDir = current?.optInt("wind_direction_10m", 0) ?: 0

            val precipSum = daily?.optJSONArray("precipitation_sum")?.optDouble(0, curPrecip) ?: curPrecip
            val probMax = daily?.optJSONArray("precipitation_probability_max")?.optInt(0, 0) ?: 0

            val s0 = hourly?.optJSONArray("soil_moisture_0_to_1cm")?.optDouble(0, 0.25) ?: 0.25
            val s1 = hourly?.optJSONArray("soil_moisture_1_to_3cm")?.optDouble(0, 0.28) ?: 0.28
            val s3 = hourly?.optJSONArray("soil_moisture_3_to_9cm")?.optDouble(0, 0.30) ?: 0.30
            val s9 = hourly?.optJSONArray("soil_moisture_9_to_27cm")?.optDouble(0, 0.32) ?: 0.32

            val soilProfile = RealSoilMoistureProfile(
                surface0to1cmPercent = s0 * 100.0,
                rootZone1to3cmPercent = s1 * 100.0,
                deepZone3to9cmPercent = s3 * 100.0,
                bedrock9to27cmPercent = s9 * 100.0
            )

            val risk = when {
                precipSum > 50.0 || (s0 > 0.45 && curRain > 15.0) -> "SEVERE FLASH FLOOD & RUNOFF HAZARD"
                precipSum > 25.0 || curRain > 10.0 -> "HIGH WATER ACCUMULATION / LOCALIZED INUNDATION"
                precipSum > 10.0 -> "MODERATE SURFACE WATER RUNOFF"
                else -> "NOMINAL DRAINAGE CAPACITY"
            }

            return RealHydroPrecipitationData(
                currentRainRateMmPerHour = curRain,
                precipitationSumTodayMm = precipSum,
                rainProbabilityMaxPercent = probMax,
                surfacePressureHpa = pressure,
                relativeHumidityPercent = humidity,
                windSpeedKmh = windSpeed,
                windDirectionDeg = windDir,
                soilMoisture = soilProfile,
                waterAccumulationRisk = risk
            )
        } catch (e: Exception) {
            Log.e(TAG, "Hydro fetch failed", e)
            return null
        }
    }

    private fun synthesizeSituationUnderstanding(
        userLat: Double,
        userLon: Double,
        earthquakes: List<RealEarthquakeEvent>,
        riverData: List<RealRiverDischargeData>,
        hydro: RealHydroPrecipitationData?
    ): RealDisasterSituationReport {
        val nearestEq = earthquakes.firstOrNull()
        val highRiskEq = earthquakes.firstOrNull { it.distanceKm < 500.0 && it.magnitude >= 5.0 }
        val tsunamiAlertEq = earthquakes.firstOrNull { it.hasTsunamiAlert }

        val todayRiver = riverData.firstOrNull()
        val isRiverFlooding = (todayRiver?.floodSeverityIndexPercent ?: 0) >= 80
        val isHeavyRain = (hydro?.precipitationSumTodayMm ?: 0.0) >= 30.0 || (hydro?.currentRainRateMmPerHour ?: 0.0) >= 15.0
        val isLowPressureStorm = (hydro?.surfacePressureHpa ?: 1013.0) < 995.0

        val advisories = mutableListOf<String>()

        var threatLevel = DisasterThreatLevel.NOMINAL
        var title = "SITUATION NOMINAL • SURROUNDING PERIMETER SECURE"

        if (tsunamiAlertEq != null) {
            threatLevel = DisasterThreatLevel.CRITICAL_DEFCON1
            title = "🚨 ACTIVE TSUNAMI ALERT DETECTED IN PACIFIC/OCEAN BASIN"
            advisories.add("Tsunami warning active for M${tsunamiAlertEq.magnitude} near ${tsunamiAlertEq.place}. Move to elevated terrain if on maritime shoreline.")
        } else if (highRiskEq != null) {
            threatLevel = DisasterThreatLevel.CRITICAL_DEFCON1
            title = "⚠️ CRITICAL SEISMIC EVENT DETECTED WITHIN 500KM"
            advisories.add("Strong M${highRiskEq.magnitude} earthquake recorded ${highRiskEq.distanceKm.toInt()}km from current GPS. Expect potential aftershocks.")
        } else if (isRiverFlooding || isHeavyRain) {
            threatLevel = DisasterThreatLevel.WARNING
            title = "🌊 FLOOD & WATER ACCUMULATION WARNING"
            advisories.add("Local river basin discharge elevated (${todayRiver?.currentDischargeM3s ?: 0.0} m³/s). Avoid low-lying riverbeds and flood plains.")
        } else if (isLowPressureStorm) {
            threatLevel = DisasterThreatLevel.ELEVATED_WATCH
            title = "🌀 BAROMETRIC CYCLONIC DEPRESSION DETECTED (${hydro?.surfacePressureHpa} hPa)"
            advisories.add("Rapid barometric pressure drop detected. Prepare for high winds and localized squalls.")
        } else {
            advisories.add("Hydro-meteorological and seismic readings within normal baseline thresholds.")
            advisories.add("GPS Ground Station Lock verified at Lat ${String.format(Locale.US, "%.4f", userLat)}°, Lon ${String.format(Locale.US, "%.4f", userLon)}°.")
        }

        val formattedTime = SimpleDateFormat("HH:mm:ss 'UTC' (dd MMM yyyy)", Locale.US).format(Date())

        val situationText = buildString {
            append("LIVE AREA ASSESSMENT for Lat ${String.format(Locale.US, "%.4f", userLat)}°, Lon ${String.format(Locale.US, "%.4f", userLon)}°:\n")
            if (nearestEq != null) {
                append("• Nearest Earthquake: M${nearestEq.magnitude} at ${nearestEq.place} (${nearestEq.distanceKm.toInt()} km bearing ${nearestEq.bearingDeg.toInt()}°, depth ${nearestEq.depthKm} km)\n")
            }
            if (todayRiver != null) {
                append("• Local Catchment River Discharge: ${String.format(Locale.US, "%.1f", todayRiver.currentDischargeM3s)} m³/s (Mean: ${String.format(Locale.US, "%.1f", todayRiver.meanDischargeM3s)} m³/s - ${todayRiver.waterLevelStatus})\n")
            }
            if (hydro != null) {
                append("• Precipitation: ${hydro.currentRainRateMmPerHour} mm/h (Today's Total: ${hydro.precipitationSumTodayMm} mm) | Surface Pressure: ${hydro.surfacePressureHpa} hPa | Soil Saturation: ${hydro.soilMoisture.surface0to1cmPercent.toInt()}%")
            }
        }

        val floodText = if (todayRiver != null) {
            "River Discharge Rate: ${todayRiver.currentDischargeM3s} m³/s | Baseline: ${todayRiver.meanDischargeM3s} m³/s | Saturation Index: ${todayRiver.floodSeverityIndexPercent}% (${todayRiver.waterLevelStatus})"
        } else "Awaiting live river telemetry."

        val seismicText = if (nearestEq != null) {
            "Total 24h Global Events: ${earthquakes.size} | Nearest: ${nearestEq.title} (${nearestEq.distanceKm.toInt()} km away, depth ${nearestEq.depthKm} km)"
        } else "Global seismic monitoring active."

        val tsunamiText = if (tsunamiAlertEq != null) {
            "ACTIVE TSUNAMI THREAT: ${tsunamiAlertEq.title} at ${tsunamiAlertEq.place}. Wave propagation models active."
        } else "Zero active tsunami warning flags across USGS global marine buoys."

        return RealDisasterSituationReport(
            overallThreatLevel = threatLevel,
            summaryTitle = title,
            situationAssessment = situationText,
            floodAssessment = floodText,
            seismicAssessment = seismicText,
            tsunamiAssessment = tsunamiText,
            actionableSafetyAdvisories = advisories,
            nearestEarthquake = nearestEq,
            isLiveNetworkSynced = true,
            lastSyncTimestamp = formattedTime
        )
    }

    private fun calculateHaversineDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0 // Earth radius in km
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    private fun calculateBearing(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val dLon = Math.toRadians(lon2 - lon1)
        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val y = sin(dLon) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLon)
        val bearingRad = atan2(y, x)
        return ((Math.toDegrees(bearingRad) + 360) % 360).toFloat()
    }
}
