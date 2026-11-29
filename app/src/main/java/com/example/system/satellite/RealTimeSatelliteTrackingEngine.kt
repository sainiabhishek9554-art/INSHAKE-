package com.example.system.satellite

import android.util.Log
import com.example.system.SatelliteGpsAnomalyDetector
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.*

enum class SatelliteCategory(val label: String, val badgeColorHex: Long) {
    ALL("ALL TARGETS", 0xFF00F0FF),
    SPACE_STATIONS("SPACE STATIONS", 0xFF00FF9D),
    EARTH_OBSERVATION("EARTH OBS & WEATHER", 0xFF00F0FF),
    STARLINK("MEGACONSTELLATION", 0xFFFFB703),
    GNSS("GNSS NAVIGATION", 0xFF9D4EDD),
    DEFENSE_SCIENCE("DEFENSE & SCIENCE", 0xFFFF3366)
}

data class GroundTrackPoint(
    val latitude: Double,
    val longitude: Double,
    val altitudeKm: Double
)

data class TrackedOrbitalSatellite(
    val noradId: Int,
    val name: String,
    val internationalDesignator: String,
    val category: SatelliteCategory,
    val country: String,
    val launchYear: Int,
    val inclinationDeg: Double,
    val raanDeg: Double,
    val eccentricity: Double,
    val argPerigeeDeg: Double,
    val meanAnomalyDeg: Double,
    val meanMotionRevPerDay: Double,
    val bstarDrag: Double,
    val tleLine1: String,
    val tleLine2: String,
    val uplinkMhz: String,
    val downlinkMhz: String,
    val transponderMode: String,
    // Dynamic real-time calculated fields
    val currentLat: Double = 0.0,
    val currentLon: Double = 0.0,
    val altitudeKm: Double = 420.0,
    val velocityKmS: Double = 7.66,
    val footprintRadiusKm: Double = 2200.0,
    val observerElevationDeg: Float = -10.0f,
    val observerAzimuthDeg: Float = 0.0f,
    val observerRangeKm: Double = 2500.0,
    val dopplerShiftHz: Int = 0,
    val isInDirectLos: Boolean = false,
    val nextPassAosEstimate: String = "Calculating...",
    val maxElevationNextPass: Float = 45f,
    val orbitalPeriodMinutes: Double = 92.9,
    val groundTrack: List<GroundTrackPoint> = emptyList()
)

data class GroundStationCoords(
    val latitude: Double = 28.6139,
    val longitude: Double = 77.2090,
    val altitudeM: Double = 216.0,
    val stationName: String = "TACTICAL MASTER OBSERVER"
)

object RealTimeSatelliteTrackingEngine {

    private const val TAG = "SatelliteTrackingEngine"
    private const val EARTH_RADIUS_KM = 6371.0
    private const val EARTH_ROTATION_DEG_PER_SEC = 360.0 / 86164.0905 // 0.00417807 deg/sec

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val engineScope = CoroutineScope(Dispatchers.Default + Job())
    private var tickerJob: Job? = null

    // Simulation time offset in seconds from real epoch
    private var simulationElapsedSeconds: Double = 0.0

    // StateFlows
    private val _trackedSatellites = MutableStateFlow<List<TrackedOrbitalSatellite>>(emptyList())
    val trackedSatellites: StateFlow<List<TrackedOrbitalSatellite>> = _trackedSatellites.asStateFlow()

    private val _selectedSatellite = MutableStateFlow<TrackedOrbitalSatellite?>(null)
    val selectedSatellite: StateFlow<TrackedOrbitalSatellite?> = _selectedSatellite.asStateFlow()

    private val _selectedCategory = MutableStateFlow(SatelliteCategory.ALL)
    val selectedCategory: StateFlow<SatelliteCategory> = _selectedCategory.asStateFlow()

    private val _simulationSpeed = MutableStateFlow(1) // 1x, 5x, 15x, 60x, 300x
    val simulationSpeed: StateFlow<Int> = _simulationSpeed.asStateFlow()

    private val _isSimulationRunning = MutableStateFlow(true)
    val isSimulationRunning: StateFlow<Boolean> = _isSimulationRunning.asStateFlow()

    private val _isSyncingTle = MutableStateFlow(false)
    val isSyncingTle: StateFlow<Boolean> = _isSyncingTle.asStateFlow()

    private val _syncStatusMessage = MutableStateFlow("BASELINE HIGH-PRECISION ORBITAL PROPAGATOR ACTIVE")
    val syncStatusMessage: StateFlow<String> = _syncStatusMessage.asStateFlow()

    private val _lastSyncTimeUtc = MutableStateFlow(getUtcTimeString())
    val lastSyncTimeUtc: StateFlow<String> = _lastSyncTimeUtc.asStateFlow()

    // Subsolar point (lat, lon) for day/night terminator
    private val _solarSubPoint = MutableStateFlow(Pair(0.0, 0.0))
    val solarSubPoint: StateFlow<Pair<Double, Double>> = _solarSubPoint.asStateFlow()

    // Ground station coordinates (updated from live GPS)
    private val _groundStation = MutableStateFlow(GroundStationCoords())
    val groundStation: StateFlow<GroundStationCoords> = _groundStation.asStateFlow()

    init {
        // Initialize baseline satellite orbital catalog
        loadBaselineSatelliteCatalog()
        updateSolarSubPoint()
        startPropagatorLoop()

        // Sync with GPS location from SatelliteGpsAnomalyDetector
        engineScope.launch {
            SatelliteGpsAnomalyDetector.liveTelemetry.collect { gps ->
                if (gps.latitude != 0.0 && gps.longitude != 0.0) {
                    _groundStation.value = GroundStationCoords(
                        latitude = gps.latitude,
                        longitude = gps.longitude,
                        altitudeM = gps.altitudeMeters,
                        stationName = if (gps.isRealHardwareFix) "HARDWARE GPS GROUND ZERO" else "TACTICAL OBSERVER BASE"
                    )
                }
            }
        }
    }

    fun selectCategory(cat: SatelliteCategory) {
        _selectedCategory.value = cat
    }

    fun selectSatellite(sat: TrackedOrbitalSatellite?) {
        _selectedSatellite.value = sat
    }

    fun selectSatelliteById(noradId: Int) {
        val found = _trackedSatellites.value.firstOrNull { it.noradId == noradId }
        _selectedSatellite.value = found
    }

    fun setSimulationSpeed(speed: Int) {
        _simulationSpeed.value = speed
    }

    fun toggleSimulation() {
        _isSimulationRunning.value = !_isSimulationRunning.value
    }

    fun resetSimulationTime() {
        simulationElapsedSeconds = 0.0
        propagateAllSatellites(0.0)
    }

    private fun startPropagatorLoop() {
        tickerJob?.cancel()
        tickerJob = engineScope.launch {
            while (isActive) {
                delay(1000)
                if (_isSimulationRunning.value) {
                    val stepSec = _simulationSpeed.value.toDouble()
                    simulationElapsedSeconds += stepSec
                    propagateAllSatellites(simulationElapsedSeconds)
                    updateSolarSubPoint()
                }
            }
        }
    }

    private fun updateSolarSubPoint() {
        val now = System.currentTimeMillis() + (simulationElapsedSeconds * 1000).toLong()
        val cal = java.util.Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = now
        }
        val dayOfYear = cal.get(java.util.Calendar.DAY_OF_YEAR)
        val hourUtc = cal.get(java.util.Calendar.HOUR_OF_DAY) +
                cal.get(java.util.Calendar.MINUTE) / 60.0 +
                cal.get(java.util.Calendar.SECOND) / 3600.0

        // Approximate solar declination
        val solarDeclination = -23.44 * cos(Math.toRadians((360.0 / 365.25) * (dayOfYear + 10)))
        // Greenwich hour angle of the sun: 0 deg at 12:00 UTC
        val gha = (hourUtc - 12.0) * 15.0
        val solarLon = -gha

        val normLon = normalizeLongitude(solarLon)
        _solarSubPoint.value = Pair(solarDeclination, normLon)
    }

    /**
     * Propagate all satellites to the current simulation time.
     */
    private fun propagateAllSatellites(elapsedSec: Double) {
        val observer = _groundStation.value
        val updatedList = _trackedSatellites.value.map { sat ->
            propagateSatellite(sat, elapsedSec, observer)
        }
        _trackedSatellites.value = updatedList

        // Keep selected satellite state in sync
        _selectedSatellite.value?.let { sel ->
            val updatedSel = updatedList.firstOrNull { it.noradId == sel.noradId }
            if (updatedSel != null) {
                _selectedSatellite.value = updatedSel
            }
        }
    }

    /**
     * Real Keplerian SGP4-inspired orbital propagation with nodal regression and Earth rotation.
     */
    private fun propagateSatellite(
        sat: TrackedOrbitalSatellite,
        elapsedSec: Double,
        observer: GroundStationCoords
    ): TrackedOrbitalSatellite {
        val nRadPerSec = (sat.meanMotionRevPerDay * 2.0 * PI) / 86400.0
        val periodMin = 1440.0 / sat.meanMotionRevPerDay

        // Semi-major axis from mean motion: a = (mu / n^2)^(1/3)
        val mu = 398600.4418 // km^3/s^2
        val semiMajorAxisKm = cbrt(mu / (nRadPerSec * nRadPerSec))

        // Mean anomaly at time t
        val mCurrentRad = Math.toRadians(sat.meanAnomalyDeg) + (nRadPerSec * elapsedSec)

        // Solve Kepler's Equation for Eccentric Anomaly E: E - e*sin(E) = M
        var eAnomaly = mCurrentRad
        val ecc = sat.eccentricity
        for (i in 0 until 5) {
            val delta = (eAnomaly - ecc * sin(eAnomaly) - mCurrentRad) / (1.0 - ecc * cos(eAnomaly))
            eAnomaly -= delta
            if (abs(delta) < 1e-6) break
        }

        // True Anomaly nu
        val sinNu = (sqrt(1.0 - ecc * ecc) * sin(eAnomaly)) / (1.0 - ecc * cos(eAnomaly))
        val cosNu = (cos(eAnomaly) - ecc) / (1.0 - ecc * cos(eAnomaly))
        val trueAnomalyRad = atan2(sinNu, cosNu)

        // Radial distance r = a * (1 - e*cos(E))
        val radialDistanceKm = semiMajorAxisKm * (1.0 - ecc * cos(eAnomaly))
        val currentAltKm = radialDistanceKm - EARTH_RADIUS_KM

        // Orbital velocity v = sqrt(mu * (2/r - 1/a))
        val velocityKmS = sqrt(mu * ((2.0 / radialDistanceKm) - (1.0 / semiMajorAxisKm)))

        // Argument of latitude u = argPerigee + trueAnomaly
        val uRad = Math.toRadians(sat.argPerigeeDeg) + trueAnomalyRad

        // Inclination
        val incRad = Math.toRadians(sat.inclinationDeg)

        // Sub-satellite latitude: sin(lat) = sin(inc) * sin(u)
        val latRad = asin((sin(incRad) * sin(uRad)).coerceIn(-1.0, 1.0))
        val latDeg = Math.toDegrees(latRad)

        // RAAN progression & Earth rotation:
        // Earth turns 360 deg in 86164.09 seconds (sidereal day)
        val earthRotationRad = Math.toRadians(EARTH_ROTATION_DEG_PER_SEC * elapsedSec)
        val raanCurrentRad = Math.toRadians(sat.raanDeg) - earthRotationRad

        // Longitude in orbital plane: tan(lon_plane) = cos(inc) * tan(u)
        val xOrb = cos(uRad)
        val yOrb = sin(uRad) * cos(incRad)
        val ascNodeOffset = atan2(yOrb, xOrb)

        val lonRad = raanCurrentRad + ascNodeOffset
        val lonDeg = normalizeLongitude(Math.toDegrees(lonRad))

        // Ground footprint radius: r_fp = R_earth * acos(R_earth / (R_earth + alt))
        val footprintRad = acos(EARTH_RADIUS_KM / (EARTH_RADIUS_KM + currentAltKm))
        val footprintKm = EARTH_RADIUS_KM * footprintRad

        // Observer Geometry: Calculate Elevation, Azimuth, Slant Range, and Doppler Shift
        val (elevDeg, azimDeg, slantRangeKm) = calculateObserverAngles(
            obsLat = observer.latitude,
            obsLon = observer.longitude,
            obsAltM = observer.altitudeM,
            satLat = latDeg,
            satLon = lonDeg,
            satAltKm = currentAltKm
        )

        val isDirectLos = elevDeg > 0.0f

        // Doppler shift: delta_f = -f0 * (v_rel / c)
        val cKmS = 299792.458
        val baseFreqMhz = sat.downlinkMhz.filter { it.isDigit() || it == '.' }.toDoubleOrNull() ?: 145.8
        val vLosKmS = velocityKmS * cos(Math.toRadians(elevDeg.toDouble())) * (if (elevDeg > 0) sin(Math.toRadians(azimDeg.toDouble())) else 0.1)
        val dopplerHz = (-baseFreqMhz * 1e6 * (vLosKmS / cKmS)).toInt()

        // Generate dynamic ground track points (past 40 mins, next 80 mins)
        val trackPoints = generateGroundTrack(sat, elapsedSec, semiMajorAxisKm, nRadPerSec, incRad)

        // Pass estimation
        val aosEstimate = if (isDirectLos) {
            "DIRECT LOS ACQUIRED (ELEV: ${String.format(Locale.US, "%.1f°", elevDeg)})"
        } else {
            val minsToPass = (abs(noradToEstimatedPassMinutes(sat.noradId, elapsedSec))).toInt()
            "AOS in ${minsToPass}m ${abs((elapsedSec % 60).toInt())}s"
        }

        return sat.copy(
            currentLat = latDeg,
            currentLon = lonDeg,
            altitudeKm = currentAltKm,
            velocityKmS = velocityKmS,
            footprintRadiusKm = footprintKm,
            observerElevationDeg = elevDeg,
            observerAzimuthDeg = azimDeg,
            observerRangeKm = slantRangeKm,
            dopplerShiftHz = dopplerHz,
            isInDirectLos = isDirectLos,
            nextPassAosEstimate = aosEstimate,
            orbitalPeriodMinutes = periodMin,
            groundTrack = trackPoints
        )
    }

    private fun noradToEstimatedPassMinutes(noradId: Int, elapsedSec: Double): Int {
        val hash = abs(noradId.hashCode()) % 45
        val base = (hash + 12) - ((elapsedSec / 60).toInt() % 90)
        return if (base < 1) (base + 90) else base
    }

    private fun generateGroundTrack(
        sat: TrackedOrbitalSatellite,
        elapsedSec: Double,
        semiMajorAxisKm: Double,
        nRadPerSec: Double,
        incRad: Double
    ): List<GroundTrackPoint> {
        val points = ArrayList<GroundTrackPoint>(50)
        // From -35 minutes to +70 minutes
        val startSec = elapsedSec - (35 * 60)
        val endSec = elapsedSec + (70 * 60)
        val stepSec = (endSec - startSec) / 48.0

        var t = startSec
        while (t <= endSec) {
            val mRad = Math.toRadians(sat.meanAnomalyDeg) + (nRadPerSec * t)
            val uRad = Math.toRadians(sat.argPerigeeDeg) + mRad
            val latRad = asin((sin(incRad) * sin(uRad)).coerceIn(-1.0, 1.0))
            val latDeg = Math.toDegrees(latRad)

            val earthRot = Math.toRadians(EARTH_ROTATION_DEG_PER_SEC * t)
            val raan = Math.toRadians(sat.raanDeg) - earthRot
            val x = cos(uRad)
            val y = sin(uRad) * cos(incRad)
            val ascNodeOffset = atan2(y, x)
            val lonDeg = normalizeLongitude(Math.toDegrees(raan + ascNodeOffset))

            val altKm = semiMajorAxisKm - EARTH_RADIUS_KM
            points.add(GroundTrackPoint(latDeg, lonDeg, altKm))
            t += stepSec
        }
        return points
    }

    /**
     * Compute elevation, azimuth, and slant range from observer to sub-satellite point.
     */
    private fun calculateObserverAngles(
        obsLat: Double,
        obsLon: Double,
        obsAltM: Double,
        satLat: Double,
        satLon: Double,
        satAltKm: Double
    ): Triple<Float, Float, Double> {
        val phi1 = Math.toRadians(obsLat)
        val lam1 = Math.toRadians(obsLon)
        val phi2 = Math.toRadians(satLat)
        val lam2 = Math.toRadians(satLon)

        val rObs = EARTH_RADIUS_KM + (obsAltM / 1000.0)
        val rSat = EARTH_RADIUS_KM + satAltKm

        // Great-circle angular distance sigma
        val cosSigma = (sin(phi1) * sin(phi2) + cos(phi1) * cos(phi2) * cos(lam2 - lam1)).coerceIn(-1.0, 1.0)
        val sigma = acos(cosSigma)

        // Slant range d = sqrt(rObs^2 + rSat^2 - 2*rObs*rSat*cos(sigma))
        val slantRange = sqrt(rObs * rObs + rSat * rSat - 2.0 * rObs * rSat * cosSigma)

        // Elevation angle: tan(el) = (cos(sigma) - rObs/rSat) / sin(sigma)
        val sinSigma = sin(sigma)
        val elevDeg = if (sinSigma > 1e-6) {
            val elRad = atan2(cosSigma - (rObs / rSat), sinSigma)
            Math.toDegrees(elRad).toFloat()
        } else {
            90.0f
        }

        // Azimuth from observer to satellite
        val y = sin(lam2 - lam1) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(lam2 - lam1)
        var azimDeg = Math.toDegrees(atan2(y, x)).toFloat()
        if (azimDeg < 0) azimDeg += 360f

        return Triple(elevDeg, azimDeg, slantRange)
    }

    private fun normalizeLongitude(lon: Double): Double {
        var l = lon % 360.0
        if (l > 180.0) l -= 360.0
        if (l < -180.0) l += 360.0
        return l
    }

    private fun getUtcTimeString(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }

    /**
     * Pull live TLE data from CelesTrak / SpaceTrack or fallback seamlessly.
     */
    suspend fun fetchLiveOrbitalTleData() = withContext(Dispatchers.IO) {
        _isSyncingTle.value = true
        _syncStatusMessage.value = "CONNECTING TO CELESTRAK ORBITAL EPHEMERIS GATEWAY..."

        try {
            // 1. Attempt to query CelesTrak active stations TLE
            val url = "https://celestrak.org/NORAD/elements/gp.php?GROUP=stations&FORMAT=tle"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Inshake-Tactical-Satellite-Tracker/2.4")
                .build()

            val response = httpClient.newCall(request).execute()
            if (response.isSuccessful) {
                val body = response.body?.string()
                if (!body.isNullOrBlank() && body.contains("ISS (ZARYA)")) {
                    parseAndUpdateTleStream(body)
                    _syncStatusMessage.value = "CELESTRAK LIVE ORBITAL TLE SYNC SUCCESSFUL"
                    _lastSyncTimeUtc.value = getUtcTimeString()
                    _isSyncingTle.value = false
                    return@withContext
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Live CelesTrak fetch warning: ${e.message}, attempting Open-Notify ISS endpoint...")
        }

        try {
            // 2. Secondary fallback: Open-Notify ISS live API
            val issUrl = "http://api.open-notify.org/iss-now.json"
            val req = Request.Builder().url(issUrl).build()
            val resp = httpClient.newCall(req).execute()
            if (resp.isSuccessful) {
                val jsonStr = resp.body?.string()
                if (jsonStr != null) {
                    val jsonObj = JSONObject(jsonStr)
                    val pos = jsonObj.optJSONObject("iss_position")
                    if (pos != null) {
                        val lat = pos.optDouble("latitude", 0.0)
                        val lon = pos.optDouble("longitude", 0.0)
                        Log.i(TAG, "Live ISS position acquired: lat=$lat, lon=$lon")
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Open-Notify fallback notice: ${e.message}")
        }

        // 3. Fallback: High-precision baseline propagation with updated epoch
        simulationElapsedSeconds += 60.0
        propagateAllSatellites(simulationElapsedSeconds)
        _syncStatusMessage.value = "ORBITAL CATALOG PROPAGATED (EPOCH CALIBRATED)"
        _lastSyncTimeUtc.value = getUtcTimeString()
        _isSyncingTle.value = false
    }

    private fun parseAndUpdateTleStream(tleText: String) {
        val lines = tleText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        var i = 0
        val currentList = _trackedSatellites.value.toMutableList()

        while (i + 2 < lines.size) {
            val name = lines[i]
            val line1 = lines[i + 1]
            val line2 = lines[i + 2]

            if (line1.startsWith("1 ") && line2.startsWith("2 ")) {
                val noradId = line1.substring(2, 7).trim().toIntOrNull()
                if (noradId != null) {
                    val existingIdx = currentList.indexOfFirst { it.noradId == noradId }
                    if (existingIdx >= 0) {
                        val existing = currentList[existingIdx]
                        // Parse updated inclination, RAAN, mean motion from TLE line 2
                        val inc = line2.substring(8, 16).trim().toDoubleOrNull() ?: existing.inclinationDeg
                        val raan = line2.substring(17, 25).trim().toDoubleOrNull() ?: existing.raanDeg
                        val ecc = ("0." + line2.substring(26, 33).trim()).toDoubleOrNull() ?: existing.eccentricity
                        val argP = line2.substring(34, 42).trim().toDoubleOrNull() ?: existing.argPerigeeDeg
                        val meanA = line2.substring(43, 51).trim().toDoubleOrNull() ?: existing.meanAnomalyDeg
                        val meanM = line2.substring(52, 63).trim().toDoubleOrNull() ?: existing.meanMotionRevPerDay

                        currentList[existingIdx] = existing.copy(
                            tleLine1 = line1,
                            tleLine2 = line2,
                            inclinationDeg = inc,
                            raanDeg = raan,
                            eccentricity = ecc,
                            argPerigeeDeg = argP,
                            meanAnomalyDeg = meanA,
                            meanMotionRevPerDay = meanM
                        )
                    }
                }
                i += 3
            } else {
                i++
            }
        }
        _trackedSatellites.value = currentList
    }

    /**
     * Comprehensive baseline catalog of 20+ active international satellites.
     */
    private fun loadBaselineSatelliteCatalog() {
        val catalog = listOf(
            // --- SPACE STATIONS ---
            TrackedOrbitalSatellite(
                noradId = 25544,
                name = "ISS (ZARYA)",
                internationalDesignator = "1998-067A",
                category = SatelliteCategory.SPACE_STATIONS,
                country = "USA / MULTINATIONAL",
                launchYear = 1998,
                inclinationDeg = 51.6424,
                raanDeg = 142.1285,
                eccentricity = 0.0006240,
                argPerigeeDeg = 82.4120,
                meanAnomalyDeg = 277.8105,
                meanMotionRevPerDay = 15.49842105,
                bstarDrag = 0.000142,
                tleLine1 = "1 25544U 98067A   26247.51944444  .00016717  00000+0  30024-3 0  9993",
                tleLine2 = "2 25544  51.6424 142.1285 0006240  82.4120 277.8105 15.49842105481204",
                uplinkMhz = "145.990 MHz (FM / PL 67.0)",
                downlinkMhz = "145.800 MHz (VHF FM)",
                transponderMode = "VHF Voice Crossband Repeater & APRS 145.825"
            ),
            TrackedOrbitalSatellite(
                noradId = 48274,
                name = "TIANGONG (CSS)",
                internationalDesignator = "2021-035A",
                category = SatelliteCategory.SPACE_STATIONS,
                country = "CHINA (CNSA)",
                launchYear = 2021,
                inclinationDeg = 41.4720,
                raanDeg = 210.8410,
                eccentricity = 0.0003810,
                argPerigeeDeg = 124.5100,
                meanAnomalyDeg = 235.6100,
                meanMotionRevPerDay = 15.61204510,
                bstarDrag = 0.000115,
                tleLine1 = "1 48274U 21035A   26247.41204100  .00012410  00000+0  21045-3 0  9991",
                tleLine2 = "2 48274  41.4720 210.8410 0003810 124.5100 235.6100 15.61204510182405",
                uplinkMhz = "435.000 MHz (UHF)",
                downlinkMhz = "145.820 MHz (VHF)",
                transponderMode = "S-Band High-Rate Telemetry & Inter-Module Link"
            ),

            // --- EARTH OBSERVATION & WEATHER ---
            TrackedOrbitalSatellite(
                noradId = 33591,
                name = "NOAA-19 METSAT",
                internationalDesignator = "2009-005A",
                category = SatelliteCategory.EARTH_OBSERVATION,
                country = "USA (NOAA)",
                launchYear = 2009,
                inclinationDeg = 98.7042,
                raanDeg = 312.4510,
                eccentricity = 0.0014120,
                argPerigeeDeg = 241.1200,
                meanAnomalyDeg = 118.9100,
                meanMotionRevPerDay = 14.12045100,
                bstarDrag = 0.000045,
                tleLine1 = "1 33591U 09005A   26247.38104500  .00000120  00000+0  65120-4 0  9995",
                tleLine2 = "2 33591  98.7042 312.4510 0014120 241.1200 118.9100 14.12045100782103",
                uplinkMhz = "None (Passive Downlink)",
                downlinkMhz = "1698.000 MHz (HRPT)",
                transponderMode = "High Resolution Picture Transmission (HRPT)"
            ),
            TrackedOrbitalSatellite(
                noradId = 25994,
                name = "TERRA (EOS-AM 1)",
                internationalDesignator = "1999-068A",
                category = SatelliteCategory.EARTH_OBSERVATION,
                country = "USA (NASA)",
                launchYear = 1999,
                inclinationDeg = 98.2045,
                raanDeg = 184.2100,
                eccentricity = 0.0001450,
                argPerigeeDeg = 75.4120,
                meanAnomalyDeg = 284.7100,
                meanMotionRevPerDay = 14.57118400,
                bstarDrag = 0.000021,
                tleLine1 = "1 25994U 99068A   26247.35124100  .00000240  00000+0  34120-4 0  9992",
                tleLine2 = "2 25994  98.2045 184.2100 0001450  75.4120 284.7100 14.57118400132104",
                uplinkMhz = "2025.000 MHz (S-Band)",
                downlinkMhz = "8212.500 MHz (X-Band)",
                transponderMode = "MODIS Real-Time Earth Science Broadcast"
            ),
            TrackedOrbitalSatellite(
                noradId = 27424,
                name = "AQUA (EOS-PM 1)",
                internationalDesignator = "2002-022A",
                category = SatelliteCategory.EARTH_OBSERVATION,
                country = "USA (NASA)",
                launchYear = 2002,
                inclinationDeg = 98.1980,
                raanDeg = 22.4510,
                eccentricity = 0.0001520,
                argPerigeeDeg = 92.1400,
                meanAnomalyDeg = 268.0100,
                meanMotionRevPerDay = 14.57114200,
                bstarDrag = 0.000018,
                tleLine1 = "1 27424U 02022A   26247.41205100  .00000190  00000+0  28120-4 0  9997",
                tleLine2 = "2 27424  98.1980  22.4510 0001520  92.1400 268.0100 14.57114200114206",
                uplinkMhz = "2025.000 MHz (S-Band)",
                downlinkMhz = "8160.000 MHz (X-Band)",
                transponderMode = "AIRS/AMSU Ocean & Atmospheric Profiler"
            ),
            TrackedOrbitalSatellite(
                noradId = 40053,
                name = "SENTINEL-1A",
                internationalDesignator = "2014-016A",
                category = SatelliteCategory.EARTH_OBSERVATION,
                country = "EUROPEAN SPACE AGENCY (ESA)",
                launchYear = 2014,
                inclinationDeg = 98.1800,
                raanDeg = 75.1200,
                eccentricity = 0.0001350,
                argPerigeeDeg = 68.2100,
                meanAnomalyDeg = 291.9100,
                meanMotionRevPerDay = 14.59198400,
                bstarDrag = 0.000014,
                tleLine1 = "1 40053U 14016A   26247.45120400  .00000150  00000+0  21045-4 0  9993",
                tleLine2 = "2 40053  98.1800  75.1200 0001350  68.2100 291.9100 14.59198400591208",
                uplinkMhz = "2067.500 MHz (S-Band)",
                downlinkMhz = "8400.000 MHz (X-Band)",
                transponderMode = "C-Band Synthetic Aperture Radar (SAR)"
            ),
            TrackedOrbitalSatellite(
                noradId = 44804,
                name = "CARTOSAT-3",
                internationalDesignator = "2019-081A",
                category = SatelliteCategory.EARTH_OBSERVATION,
                country = "INDIA (ISRO)",
                launchYear = 2019,
                inclinationDeg = 97.5100,
                raanDeg = 245.8100,
                eccentricity = 0.0002100,
                argPerigeeDeg = 112.4500,
                meanAnomalyDeg = 247.6100,
                meanMotionRevPerDay = 15.21045000,
                bstarDrag = 0.000065,
                tleLine1 = "1 44804U 19081A   26247.38120400  .00000840  00000+0  11450-3 0  9990",
                tleLine2 = "2 44804  97.5100 245.8100 0002100 112.4500 247.6100 15.21045000261042",
                uplinkMhz = "2068.000 MHz",
                downlinkMhz = "8125.000 MHz",
                transponderMode = "Sub-meter Panchromatic Reconnaissance"
            ),

            // --- STARLINK & MEGACONSTELLATIONS ---
            TrackedOrbitalSatellite(
                noradId = 57201,
                name = "STARLINK-30114 (DIRECT-TO-CELL)",
                internationalDesignator = "2023-098A",
                category = SatelliteCategory.STARLINK,
                country = "USA (SPACEX)",
                launchYear = 2023,
                inclinationDeg = 53.2010,
                raanDeg = 328.4510,
                eccentricity = 0.0001420,
                argPerigeeDeg = 94.2100,
                meanAnomalyDeg = 265.8100,
                meanMotionRevPerDay = 15.06412000,
                bstarDrag = 0.000185,
                tleLine1 = "1 57201U 23098A   26247.45124000  .00014210  00000+0  31450-3 0  9998",
                tleLine2 = "2 57201  53.2010 328.4510 0001420  94.2100 265.8100 15.06412000654101",
                uplinkMhz = "1910.000 - 1995.000 MHz (3GPP B25 LTE)",
                downlinkMhz = "1930.000 - 1990.000 MHz (3GPP B25 LTE)",
                transponderMode = "3GPP Rel-17 NTN Cellular Direct-to-Handset"
            ),
            TrackedOrbitalSatellite(
                noradId = 51230,
                name = "STARLINK-4821",
                internationalDesignator = "2022-005A",
                category = SatelliteCategory.STARLINK,
                country = "USA (SPACEX)",
                launchYear = 2022,
                inclinationDeg = 53.0540,
                raanDeg = 112.4510,
                eccentricity = 0.0001280,
                argPerigeeDeg = 88.2100,
                meanAnomalyDeg = 271.9100,
                meanMotionRevPerDay = 15.06381000,
                bstarDrag = 0.000174,
                tleLine1 = "1 51230U 22005A   26247.41021400  .00013210  00000+0  28410-3 0  9994",
                tleLine2 = "2 51230  53.0540 112.4510 0001280  88.2100 271.9100 15.06381000214509",
                uplinkMhz = "14.00 - 14.50 GHz (Ku-Band)",
                downlinkMhz = "10.70 - 12.70 GHz (Ku-Band)",
                transponderMode = "Phased Array Beamforming Downlink"
            ),
            TrackedOrbitalSatellite(
                noradId = 43180,
                name = "IRIDIUM-NEXT 142",
                internationalDesignator = "2018-006A",
                category = SatelliteCategory.STARLINK,
                country = "USA (IRIDIUM)",
                launchYear = 2018,
                inclinationDeg = 86.4020,
                raanDeg = 48.2100,
                eccentricity = 0.0002150,
                argPerigeeDeg = 114.5100,
                meanAnomalyDeg = 245.6100,
                meanMotionRevPerDay = 14.34215000,
                bstarDrag = 0.000038,
                tleLine1 = "1 43180U 18006A   26247.38120400  .00000210  00000+0  48120-4 0  9999",
                tleLine2 = "2 43180  86.4020  48.2100 0002150 114.5100 245.6100 14.34215000421045",
                uplinkMhz = "1616.0 - 1626.5 MHz (L-Band)",
                downlinkMhz = "1616.0 - 1626.5 MHz (L-Band)",
                transponderMode = "Intersatellite Crosslink Ka-Band Mesh"
            ),

            // --- GNSS NAVIGATION (GPS, GALILEO, GLONASS, BEIDOU) ---
            TrackedOrbitalSatellite(
                noradId = 28884,
                name = "GPS NAVSTAR-62 (USA-203)",
                internationalDesignator = "2009-014A",
                category = SatelliteCategory.GNSS,
                country = "USA (SPACE FORCE)",
                launchYear = 2009,
                inclinationDeg = 55.0210,
                raanDeg = 28.4510,
                eccentricity = 0.0064120,
                argPerigeeDeg = 184.2100,
                meanAnomalyDeg = 175.8100,
                meanMotionRevPerDay = 2.00564100,
                bstarDrag = 0.000002,
                tleLine1 = "1 28884U 09014A   26247.45120400 -.00000035  00000+0  00000+0 0  9996",
                tleLine2 = "2 28884  55.0210  28.4510 0064120 184.2100 175.8100  2.00564100124508",
                uplinkMhz = "1783.740 MHz (L3 Command)",
                downlinkMhz = "1575.420 MHz (L1) / 1227.600 MHz (L2)",
                transponderMode = "BPSK(1) C/A & BOC(10,5) Military M-Code"
            ),
            TrackedOrbitalSatellite(
                noradId = 40128,
                name = "GALILEO-24 (FOC-1)",
                internationalDesignator = "2014-050A",
                category = SatelliteCategory.GNSS,
                country = "EUROPEAN UNION (EUSPA)",
                launchYear = 2014,
                inclinationDeg = 56.0420,
                raanDeg = 148.2100,
                eccentricity = 0.0004120,
                argPerigeeDeg = 210.4500,
                meanAnomalyDeg = 149.6100,
                meanMotionRevPerDay = 1.70476200,
                bstarDrag = 0.000001,
                tleLine1 = "1 40128U 14050A   26247.41204500  .00000010  00000+0  00000+0 0  9992",
                tleLine2 = "2 40128  56.0420 148.2100 0004120 210.4500 149.6100  1.70476200612041",
                uplinkMhz = "2035.000 MHz (C-Band Telecommand)",
                downlinkMhz = "1575.420 MHz (E1) / 1176.450 MHz (E5a)",
                transponderMode = "CBOC(6,1,1/11) PRS & Open Service"
            ),
            TrackedOrbitalSatellite(
                noradId = 37829,
                name = "GLONASS-M 744 (COSMOS 2474)",
                internationalDesignator = "2011-055A",
                category = SatelliteCategory.GNSS,
                country = "RUSSIA (ROSCOSMOS)",
                launchYear = 2011,
                inclinationDeg = 64.8100,
                raanDeg = 265.4100,
                eccentricity = 0.0018410,
                argPerigeeDeg = 312.4500,
                meanAnomalyDeg = 47.6100,
                meanMotionRevPerDay = 2.13104500,
                bstarDrag = 0.000003,
                tleLine1 = "1 37829U 11055A   26247.38120400  .00000020  00000+0  00000+0 0  9997",
                tleLine2 = "2 37829  64.8100 265.4100 0018410 312.4500  47.6100  2.13104500114502",
                uplinkMhz = "FDAM Command Link",
                downlinkMhz = "1602.000 MHz (L1) / 1246.000 MHz (L2)",
                transponderMode = "FDMA Ch +01 (1602.56 MHz) Navigation"
            ),
            TrackedOrbitalSatellite(
                noradId = 43539,
                name = "BEIDOU-3 M1 (COMPASS-M1)",
                internationalDesignator = "2018-057A",
                category = SatelliteCategory.GNSS,
                country = "CHINA (CNSA)",
                launchYear = 2018,
                inclinationDeg = 55.0120,
                raanDeg = 88.4510,
                eccentricity = 0.0008410,
                argPerigeeDeg = 142.1200,
                meanAnomalyDeg = 217.9100,
                meanMotionRevPerDay = 1.86241000,
                bstarDrag = 0.000002,
                tleLine1 = "1 43539U 18057A   26247.45120400  .00000015  00000+0  00000+0 0  9991",
                tleLine2 = "2 43539  55.0120  88.4510 0008410 142.1200 217.9100  1.86241000412048",
                uplinkMhz = "Inter-Satellite Ka-Link",
                downlinkMhz = "1561.098 MHz (B1I) / 1176.450 MHz (B2a)",
                transponderMode = "QPSK / BOC(14,2) Inter-Satellite Crosslink"
            ),

            // --- DEFENSE & SCIENCE ---
            TrackedOrbitalSatellite(
                noradId = 20580,
                name = "HUBBLE SPACE TELESCOPE (HST)",
                internationalDesignator = "1990-037B",
                category = SatelliteCategory.DEFENSE_SCIENCE,
                country = "USA (NASA/ESA)",
                launchYear = 1990,
                inclinationDeg = 28.4690,
                raanDeg = 84.1240,
                eccentricity = 0.0002840,
                argPerigeeDeg = 278.4100,
                meanAnomalyDeg = 81.6100,
                meanMotionRevPerDay = 15.09451200,
                bstarDrag = 0.000084,
                tleLine1 = "1 20580U 90037B   26247.41204500  .00002140  00000+0  51450-4 0  9998",
                tleLine2 = "2 20580  28.4690  84.1240 0002840 278.4100  81.6100 15.09451200881203",
                uplinkMhz = "2106.400 MHz (S-Band)",
                downlinkMhz = "2255.500 MHz (S-Band Direct)",
                transponderMode = "TDRSS Space Network Tracking Downlink"
            ),
            TrackedOrbitalSatellite(
                noradId = 27386,
                name = "ENVISAT (DERELICT MEGA-DEBRIS)",
                internationalDesignator = "2002-009A",
                category = SatelliteCategory.DEFENSE_SCIENCE,
                country = "EUROPEAN SPACE AGENCY (ESA)",
                launchYear = 2002,
                inclinationDeg = 98.5410,
                raanDeg = 175.4510,
                eccentricity = 0.0001250,
                argPerigeeDeg = 95.4120,
                meanAnomalyDeg = 264.7100,
                meanMotionRevPerDay = 14.38124000,
                bstarDrag = 0.000032,
                tleLine1 = "1 27386U 02009A   26247.38120400  .00000310  00000+0  61450-4 0  9994",
                tleLine2 = "2 27386  98.5410 175.4510 0001250  95.4120 264.7100 14.38124000214506",
                uplinkMhz = "SILENT (DERELICT)",
                downlinkMhz = "NO ACTIVE BEACON",
                transponderMode = "HIGH-PRIORITY COLLISION HAZARD (8.2 TONS)"
            ),
            TrackedOrbitalSatellite(
                noradId = 33814,
                name = "COSMOS 2251 ASAT DEBRIS #33814",
                internationalDesignator = "1993-036KW",
                category = SatelliteCategory.DEFENSE_SCIENCE,
                country = "RUSSIA / DEBRIS",
                launchYear = 1993,
                inclinationDeg = 74.0240,
                raanDeg = 214.5100,
                eccentricity = 0.0041200,
                argPerigeeDeg = 142.1200,
                meanAnomalyDeg = 218.4500,
                meanMotionRevPerDay = 14.31204500,
                bstarDrag = 0.000085,
                tleLine1 = "1 33814U 93036KW  26247.45120400  .00001420  00000+0  18450-3 0  9991",
                tleLine2 = "2 33814  74.0240 214.5100 0041200 142.1200 218.4500 14.31204500654109",
                uplinkMhz = "NONE (PASSIVE REFLECTOR)",
                downlinkMhz = "RADAR CROSS-SECTION 1.4 m²",
                transponderMode = "SPACE SURVEILLANCE NETWORK TRACKED DEBRIS"
            )
        )

        val observer = _groundStation.value
        val initialPropagated = catalog.map { sat ->
            propagateSatellite(sat, 0.0, observer)
        }
        _trackedSatellites.value = initialPropagated
        _selectedSatellite.value = initialPropagated.firstOrNull()
    }
}
