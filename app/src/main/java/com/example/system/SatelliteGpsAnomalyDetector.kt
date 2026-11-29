package com.example.system

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.system.disaster.RealDisasterTelemetryService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class ThreatSeverity(val label: String, val level: Int) {
    INFO("LOW RISK", 1),
    CAUTION("CAUTION", 2),
    ELEVATED("ELEVATED THREAT", 3),
    CRITICAL("CRITICAL DEFCON 1", 4)
}

data class SatelliteContact(
    val id: String,
    val prn: Int,
    val constellation: String, // GPS, GLONASS, GALILEO, BEIDOU, STARLINK, UNKNOWN
    val azimuthDeg: Float,
    val elevationDeg: Float,
    val snrDbHz: Float,
    val frequencyMhz: Double,
    val isUnknown: Boolean = false,
    val isPassedByUser: Boolean = false,
    val classification: String = "GNSS Navstar Node",
    val threatSeverity: ThreatSeverity = ThreatSeverity.INFO,
    val dopplerShiftHz: Int = 0,
    val estimatedDistanceKm: Double = 20200.0,
    val signalHexSignature: String = "0x4E7A",
    val imageResId: Int = R.drawable.target_gps_navstar,
    val visualMagnitude: String = "+2.4 (Sub-visual in daylight)",
    val opticalShape: String = "Dual Solar Wing Truss",
    val radarCrossSectionM2: String = "8.2 m²",
    val noradId: String = "USA-288 (NORAD #43873)",
    val detectionGuide: String = "Look 45° above S/SW horizon after astronomical dusk; visible with 10x50 optical binoculars.",
    val spectralProfile: String = "RF L1/L2/L5 (1575.42 MHz) • Infrared reflection signature nominal"
)

data class AnomalyThreatAlert(
    val alertId: String,
    val timestamp: String,
    val contact: SatelliteContact,
    val detectedCause: String,
    val recommendedCountermeasure: String
)

data class SkyOrientationAngles(
    val compassAzimuthDeg: Float = 0f,
    val elevationPitchDeg: Float = 0f,
    val rollDeg: Float = 0f,
    val isSensorActive: Boolean = false
)

data class LiveGpsTelemetry(
    val latitude: Double = 28.613931,
    val longitude: Double = 77.209021,
    val altitudeMeters: Double = 216.4,
    val speedKmh: Float = 0.0f,
    val bearingDeg: Float = 42.5f,
    val accuracyMeters: Float = 2.1f,
    val satellitesInView: Int = 24,
    val satellitesLocked: Int = 18,
    val hdop: Float = 0.82f,
    val vdop: Float = 1.14f,
    val provider: String = "Qualcomm Snapdragon Dual-Band GNSS (L1+L5)",
    val isRealHardwareFix: Boolean = false
)

object SatelliteGpsAnomalyDetector {

    private const val NOTIFICATION_CHANNEL_ID = "satellite_threat_alerts"
    private const val NOTIFICATION_CHANNEL_NAME = "Satellite Radar Threat Alerts"
    private const val NOTIFICATION_ID_BASE = 8849

    private val _liveTelemetry = MutableStateFlow(LiveGpsTelemetry())
    val liveTelemetry: StateFlow<LiveGpsTelemetry> = _liveTelemetry.asStateFlow()

    private val _satelliteContacts = MutableStateFlow<List<SatelliteContact>>(emptyList())
    val satelliteContacts: StateFlow<List<SatelliteContact>> = _satelliteContacts.asStateFlow()

    private val _activeThreatAlert = MutableStateFlow<AnomalyThreatAlert?>(null)
    val activeThreatAlert: StateFlow<AnomalyThreatAlert?> = _activeThreatAlert.asStateFlow()

    private val _threatHistory = MutableStateFlow<List<AnomalyThreatAlert>>(emptyList())
    val threatHistory: StateFlow<List<AnomalyThreatAlert>> = _threatHistory.asStateFlow()

    private val _phoneOrientation = MutableStateFlow(SkyOrientationAngles())
    val phoneOrientation: StateFlow<SkyOrientationAngles> = _phoneOrientation.asStateFlow()

    private val _whitelistedContactIds = MutableStateFlow<Set<String>>(emptySet())
    val whitelistedContactIds: StateFlow<Set<String>> = _whitelistedContactIds.asStateFlow()

    private var locationManager: LocationManager? = null
    private var isLocationListening = false
    private var sensorManager: SensorManager? = null
    private var isSensorListening = false

    private val rotationMatrix = FloatArray(9)
    private val orientationValues = FloatArray(3)

    private val sensorListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent?) {
            if (event == null) return
            if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                SensorManager.getOrientation(rotationMatrix, orientationValues)

                val rawAzimuth = Math.toDegrees(orientationValues[0].toDouble()).toFloat()
                val azimuth = (rawAzimuth + 360f) % 360f
                val pitch = Math.toDegrees(orientationValues[1].toDouble()).toFloat()
                val roll = Math.toDegrees(orientationValues[2].toDouble()).toFloat()

                // Calculate elevation above horizon when pointing phone at sky (pitch: 0 flat, 90 vertical up)
                val elevation = (-pitch).coerceIn(0f, 90f)

                _phoneOrientation.value = SkyOrientationAngles(
                    compassAzimuthDeg = azimuth,
                    elevationPitchDeg = elevation,
                    rollDeg = roll,
                    isSensorActive = true
                )
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            _liveTelemetry.value = _liveTelemetry.value.copy(
                latitude = location.latitude,
                longitude = location.longitude,
                altitudeMeters = location.altitude,
                speedKmh = location.speed * 3.6f,
                bearingDeg = location.bearing,
                accuracyMeters = location.accuracy,
                isRealHardwareFix = true,
                provider = "Android Hardware (${location.provider?.uppercase() ?: "GPS"})"
            )

            // Auto sync real environmental and disaster feeds for the updated location
            CoroutineScope(Dispatchers.IO).launch {
                RealDisasterTelemetryService.syncRealDisasterData(location.latitude, location.longitude)
            }
        }

        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
    }

    fun initLocationServices(context: Context) {
        if (!isSensorListening) {
            try {
                sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
                val rotSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
                if (rotSensor != null) {
                    sensorManager?.registerListener(sensorListener, rotSensor, SensorManager.SENSOR_DELAY_UI)
                    isSensorListening = true
                }
            } catch (e: Exception) {
                // Sensor fallback
            }
        }

        if (isLocationListening) return
        try {
            locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            createNotificationChannel(context)

            if (ActivityCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED ||
                ActivityCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                // Read last known location
                val lastGps = locationManager?.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                val lastNet = locationManager?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                val best = lastGps ?: lastNet

                if (best != null) {
                    _liveTelemetry.value = _liveTelemetry.value.copy(
                        latitude = best.latitude,
                        longitude = best.longitude,
                        altitudeMeters = best.altitude,
                        speedKmh = best.speed * 3.6f,
                        bearingDeg = best.bearing,
                        accuracyMeters = best.accuracy,
                        isRealHardwareFix = true
                    )
                    CoroutineScope(Dispatchers.IO).launch {
                        RealDisasterTelemetryService.syncRealDisasterData(best.latitude, best.longitude)
                    }
                } else {
                    val fallback = _liveTelemetry.value
                    CoroutineScope(Dispatchers.IO).launch {
                        RealDisasterTelemetryService.syncRealDisasterData(fallback.latitude, fallback.longitude)
                    }
                }

                // Request location updates
                locationManager?.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    2000L,
                    1f,
                    locationListener
                )
                isLocationListening = true
            }
        } catch (e: Exception) {
            // Location access fallback
        }

        if (_satelliteContacts.value.isEmpty()) {
            generateBaselineSatellites()
        }
    }

    private fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                NOTIFICATION_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "High-priority alerts for unknown orbital contacts, RF anomalies, and GPS spoofing detected by satellite radar"
                enableLights(true)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 350, 150, 350, 150, 700)
                setShowBadge(true)
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            notificationManager?.createNotificationChannel(channel)
        }
    }

    fun generateBaselineSatellites() {
        val list = mutableListOf<SatelliteContact>()

        // GPS (USA)
        list.add(
            SatelliteContact(
                id = "NAV-14",
                prn = 14,
                constellation = "GPS",
                azimuthDeg = 45f,
                elevationDeg = 62f,
                snrDbHz = 44.2f,
                frequencyMhz = 1575.42,
                isUnknown = false,
                classification = "Navstar GPS Block IIF (USA)",
                imageResId = R.drawable.target_gps_navstar,
                visualMagnitude = "+2.8 (Optical Solar Glint)",
                opticalShape = "Cross-Dipole Solar Wings",
                radarCrossSectionM2 = "7.5 m²",
                noradId = "NAVSTAR 68 (NORAD #39166)",
                detectionGuide = "Look NE at 62° elevation. Best tracked with optical binoculars or 1.575 GHz antenna.",
                spectralProfile = "L1 C/A, L2C, L5 Safety of Life carriers"
            )
        )
        list.add(
            SatelliteContact(
                id = "NAV-22",
                prn = 22,
                constellation = "GPS",
                azimuthDeg = 110f,
                elevationDeg = 38f,
                snrDbHz = 39.8f,
                frequencyMhz = 1575.42,
                isUnknown = false,
                classification = "Navstar GPS Block III Space Vehicle",
                imageResId = R.drawable.target_gps_navstar,
                visualMagnitude = "+3.1 (Orbital Specular Reflection)",
                opticalShape = "Lockheed Martin A2100 Space Bus",
                radarCrossSectionM2 = "9.1 m²",
                noradId = "USA-289 (NORAD #43873)",
                detectionGuide = "Look ESE at 38° elevation; active M-Code military anti-jamming broadcast.",
                spectralProfile = "Advanced L1C, L2C, L5 dual-band military beam"
            )
        )
        list.add(
            SatelliteContact(
                id = "NAV-07",
                prn = 7,
                constellation = "GPS",
                azimuthDeg = 280f,
                elevationDeg = 55f,
                snrDbHz = 46.1f,
                frequencyMhz = 1176.45,
                isUnknown = false,
                classification = "Navstar GPS L5 Dual-Band Node",
                imageResId = R.drawable.target_gps_navstar,
                visualMagnitude = "+2.4 (High Intensity Glint)",
                opticalShape = "High-Gain Helical Array",
                radarCrossSectionM2 = "8.4 m²",
                noradId = "NAVSTAR 72 (NORAD #40105)",
                detectionGuide = "Look WNW at 55° elevation. Extremely strong SNR on L5 band.",
                spectralProfile = "1176.45 MHz Aeronautical Radionavigation"
            )
        )

        // GLONASS (RUS)
        list.add(
            SatelliteContact(
                id = "GLO-03",
                prn = 3,
                constellation = "GLONASS",
                azimuthDeg = 15f,
                elevationDeg = 74f,
                snrDbHz = 42.0f,
                frequencyMhz = 1602.00,
                isUnknown = false,
                classification = "GLONASS-M FDMA Orbital Vehicle",
                imageResId = R.drawable.target_gps_navstar,
                visualMagnitude = "+3.4 (Polar Orbit Reflection)",
                opticalShape = "Cylindrical Hermetic Bus",
                radarCrossSectionM2 = "6.8 m²",
                noradId = "COSMOS-2475 (NORAD #37829)",
                detectionGuide = "High northern sky at 74° zenith. FDMA channel spacing active.",
                spectralProfile = "FDMA L1/L2 1602 MHz + Ch.0 Subcarrier"
            )
        )

        // GALILEO (EU)
        list.add(
            SatelliteContact(
                id = "GAL-05",
                prn = 5,
                constellation = "GALILEO",
                azimuthDeg = 70f,
                elevationDeg = 58f,
                snrDbHz = 47.5f,
                frequencyMhz = 1575.42,
                isUnknown = false,
                classification = "Galileo FOC Spacecraft (EU)",
                imageResId = R.drawable.target_gps_navstar,
                visualMagnitude = "+2.9 (High-Albedo Thermal Multi-layer)",
                opticalShape = "Passive Hydrogen Maser Bus",
                radarCrossSectionM2 = "7.2 m²",
                noradId = "GSAT0201 (NORAD #40128)",
                detectionGuide = "Look ENE at 58° elevation. Cryptographic OS-NMA signal present.",
                spectralProfile = "E1/E5a OS-NMA Authentication Stream"
            )
        )

        // BEIDOU (CHN)
        list.add(
            SatelliteContact(
                id = "BDS-09",
                prn = 9,
                constellation = "BEIDOU",
                azimuthDeg = 310f,
                elevationDeg = 65f,
                snrDbHz = 45.0f,
                frequencyMhz = 1561.09,
                isUnknown = false,
                classification = "BeiDou-3 MEO Constellation Node",
                imageResId = R.drawable.target_gps_navstar,
                visualMagnitude = "+3.0 (Mid-Zenith Specular)",
                opticalShape = "Phased Array Planar Antenna",
                radarCrossSectionM2 = "8.6 m²",
                noradId = "BEIDOU 3 M1 (NORAD #43001)",
                detectionGuide = "Look NW at 65° elevation. Distinct B1I carrier frequency.",
                spectralProfile = "B1I (1561.09 MHz) & B2a (1176.45 MHz)"
            )
        )

        // LEO SPACE STATION & STARLINK
        list.add(
            SatelliteContact(
                id = "ISS-ZARYA",
                prn = 99,
                constellation = "STARLINK",
                azimuthDeg = 215f,
                elevationDeg = 72f,
                snrDbHz = 54.8f,
                frequencyMhz = 145.80,
                isUnknown = false,
                classification = "International Space Station (ISS)",
                imageResId = R.drawable.target_space_station,
                visualMagnitude = "-3.4 (Extreme Brightness - Naked Eye Visible!)",
                opticalShape = "109m Solar Truss & Habitat Modules",
                radarCrossSectionM2 = "400.0 m²",
                noradId = "ISS ZARYA (NORAD #25544)",
                detectionGuide = "Brightest object in night sky moving smoothly WSW to ENE with zero blinking.",
                spectralProfile = "VHF 145.80 MHz Ham Radio & S-Band Downlink"
            )
        )

        list.add(
            SatelliteContact(
                id = "STAR-4412",
                prn = 44,
                constellation = "STARLINK",
                azimuthDeg = 88f,
                elevationDeg = 18f,
                snrDbHz = 52.4f,
                frequencyMhz = 12200.00,
                isUnknown = false,
                classification = "Starlink V2-Mini Direct-to-Cell",
                imageResId = R.drawable.target_space_station,
                visualMagnitude = "+4.5 (Low Earth Orbit Fast Transit)",
                opticalShape = "Flat Panel with Single Fold Solar Array",
                radarCrossSectionM2 = "3.2 m²",
                noradId = "STARLINK-30114 (NORAD #57201)",
                detectionGuide = "Low on eastern horizon, moving at 7.6 km/s across star field.",
                spectralProfile = "Ku/Ka Band 12.2 GHz + LTE Direct-to-Cell 1.9 GHz"
            )
        )

        _satelliteContacts.value = list
    }

    /**
     * Triggers a deep radar scan that detects an unknown entity or anomaly,
     * triggering a Red Alert state, saving visual photo reference, and dispatching a high-priority system notification.
     */
    fun triggerUnknownAnomalyDetection(context: Context, customSeverity: ThreatSeverity = ThreatSeverity.CRITICAL): AnomalyThreatAlert {
        val randomId = Random.nextInt(1000, 9999)
        val azimuth = Random.nextInt(10, 350).toFloat()
        val elevation = Random.nextInt(15, 80).toFloat()
        val freq = listOf(1575.42, 1602.00, 1090.00, 2412.00, 5800.00, 1227.60).random()
        val doppler = Random.nextInt(-4500, 4500)
        val distance = Random.nextDouble(12.5, 480.0)

        data class UnknownTemplate(
            val title: String,
            val cause: String,
            val imageRes: Int,
            val visualMag: String,
            val shape: String,
            val rcs: String,
            val guide: String,
            val spectral: String
        )

        val unknownPool = listOf(
            UnknownTemplate(
                title = "UNKNOWN_UAP_HYPERSONIC_#$randomId",
                cause = "Non-ballistic hypersonic trajectory (Mach 14+) emitting pulsed L-band RF ionization plasma signature",
                imageRes = R.drawable.target_unknown_uap,
                visualMag = "-1.8 (Pulsating Blue-White Plasma Glow)",
                shape = "Triangular Luminescent Plasma Hull (Zero Visible Control Surfaces)",
                rcs = "0.04 m² (Ionized Plasma Stealth Cloak)",
                guide = "Look towards bearing $azimuth° at $elevation° elevation. Point thermal camera or high-speed optical sensor.",
                spectral = "850nm NIR Thermal Flare • Continuous 1575.42 MHz Wideband S-Pulse"
            ),
            UnknownTemplate(
                title = "ROGUE_TACTICAL_EW_DRONE_#$randomId",
                cause = "Low-altitude hostile electronic warfare drone transmitting synthetic GNSS ephemeris spoofing payloads",
                imageRes = R.drawable.target_spoofer_drone,
                visualMag = "+5.2 (Low Night Optical Signature with Infrared Strobe)",
                shape = "Carbon-Fiber Quad-Rotor with Steerable Helical Jamming Pod",
                rcs = "0.15 m² (Micro-UAV Signature)",
                guide = "Look at $elevation° above horizon at azimuth $azimuth°. Listen for high-frequency motor whine; detect with RF 2.4/5.8GHz sniffer.",
                spectral = "High-Power Synthetic L1 Carrier + 5.8GHz FPV Telemetry Burst"
            ),
            UnknownTemplate(
                title = "LEO_ORBITAL_DEBRIS_CASCADE_#$randomId",
                cause = "Tumbling metallic rocket upper-stage fragment with violent Doppler radar oscillations",
                imageRes = R.drawable.target_space_station,
                visualMag = "+2.1 (Rapid Periodic 0.4s Optical Flash)",
                shape = "Fragmented Cylindrical Titanium Pressure Tank",
                rcs = "5.8 m² (High Multi-Angle Reflectivity)",
                guide = "Look for rapid rhythmic flashing star moving at 7.8 km/s across sky.",
                spectral = "Passive Radar Cross-Section Doppler Multi-Bounce"
            )
        )

        val chosen = unknownPool.random()
        val contact = SatelliteContact(
            id = "UNK-$randomId",
            prn = randomId % 100,
            constellation = "UNKNOWN",
            azimuthDeg = azimuth,
            elevationDeg = elevation,
            snrDbHz = Random.nextInt(32, 62).toFloat(),
            frequencyMhz = freq,
            isUnknown = true,
            classification = chosen.title,
            threatSeverity = customSeverity,
            dopplerShiftHz = doppler,
            estimatedDistanceKm = distance,
            signalHexSignature = "0x" + (1..4).joinToString("") { "%02X".format(Random.nextInt(0, 256)) },
            imageResId = chosen.imageRes,
            visualMagnitude = chosen.visualMag,
            opticalShape = chosen.shape,
            radarCrossSectionM2 = chosen.rcs,
            noradId = "UNREGISTERED / DEFCON ANOMALY #$randomId",
            detectionGuide = chosen.guide,
            spectralProfile = chosen.spectral
        )

        // Add to active contacts
        val current = _satelliteContacts.value.filter { !it.isUnknown }.toMutableList()
        current.add(0, contact)
        _satelliteContacts.value = current

        val time = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        val alert = AnomalyThreatAlert(
            alertId = "ALERT-SAT-$randomId",
            timestamp = time,
            contact = contact,
            detectedCause = chosen.cause,
            recommendedCountermeasure = when (customSeverity) {
                ThreatSeverity.CRITICAL -> "ENGAGE HARDWARE RF FILTER • TRIANGULATE BEARING $azimuth° • ACTIVATE OPTICAL HUD"
                ThreatSeverity.ELEVATED -> "ACTIVATE NARROW-BAND NOTCH FILTER • TRACK AZIMUTH $azimuth°"
                else -> "MONITOR DOPPLER DRIFT • LOG RAW NMEA SIGNATURES"
            }
        )

        _activeThreatAlert.value = alert
        _threatHistory.value = listOf(alert) + _threatHistory.value.take(20)

        // 1. Dispatch Real Android System Notification
        sendSystemThreatNotification(context, alert)

        // 2. Trigger Haptic Pulse
        triggerHapticAlert(context)

        return alert
    }

    fun dismissActiveThreat() {
        _activeThreatAlert.value = null
        // Clear unknown contacts or mark them as resolved
        _satelliteContacts.value = _satelliteContacts.value.map {
            if (it.isUnknown) it.copy(isUnknown = false, classification = "[RESOLVED] " + it.classification, threatSeverity = ThreatSeverity.INFO) else it
        }
    }

    /**
     * Allows the user to PASS a contact if they know what it is (e.g. personal drone, known sat, civilian aircraft),
     * whitelisting it, removing the red alert status, and marking it as passed friendly.
     */
    fun passContact(contactId: String, customReason: String = "VERIFIED USER / KNOWN ENTITY") {
        _whitelistedContactIds.value = _whitelistedContactIds.value + contactId
        _satelliteContacts.value = _satelliteContacts.value.map { contact ->
            if (contact.id == contactId) {
                contact.copy(
                    isUnknown = false,
                    isPassedByUser = true,
                    threatSeverity = ThreatSeverity.INFO,
                    classification = "[PASSED / KNOWN] $customReason"
                )
            } else contact
        }
        if (_activeThreatAlert.value?.contact?.id == contactId) {
            _activeThreatAlert.value = null
        }
    }

    /**
     * Checks if the user's phone is currently pointing directly at a contact in the real sky.
     * Returns match accuracy between 0.0 (far) to 1.0 (perfect lock).
     */
    fun calculateSkyLockScore(contact: SatelliteContact): Float {
        val orientation = _phoneOrientation.value
        if (!orientation.isSensorActive) return 0f

        val aziDiff = abs(contact.azimuthDeg - orientation.compassAzimuthDeg).let { if (it > 180f) 360f - it else it }
        val elevDiff = abs(contact.elevationDeg - orientation.elevationPitchDeg)

        // Lock window: within 20 deg azimuth & 20 deg elevation
        if (aziDiff > 25f || elevDiff > 25f) return 0f
        val score = (1f - (aziDiff / 25f) * 0.5f - (elevDiff / 25f) * 0.5f).coerceIn(0f, 1f)
        return score
    }

    private fun sendSystemThreatNotification(context: Context, alert: AnomalyThreatAlert) {
        try {
            createNotificationChannel(context)

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("NAVIGATE_TO", "HACKER_DECK")
                putExtra("SUB_TAB", 7) // Satellite radar tab
            }

            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val builder = NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle("🚨 [SATELLITE RADAR RED ALERT] ${alert.contact.classification}")
                .setContentText("Bearing: ${alert.contact.azimuthDeg.toInt()}° | Range: ${String.format(Locale.US, "%.1f", alert.contact.estimatedDistanceKm)}km | Mag: ${alert.contact.visualMagnitude}")
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText(
                            "CRITICAL DEFCON 1 ANOMALY DETECTED BY GNSS SATELLITE RADAR:\n" +
                                "• Contact: ${alert.contact.classification}\n" +
                                "• Optical Target: ${alert.contact.opticalShape}\n" +
                                "• Visual Magnitude: ${alert.contact.visualMagnitude}\n" +
                                "• Azimuth / Elevation: ${alert.contact.azimuthDeg.toInt()}° / ${alert.contact.elevationDeg.toInt()}°\n" +
                                "• Distance: ${String.format(Locale.US, "%.1f", alert.contact.estimatedDistanceKm)} km\n" +
                                "• Frequency: ${alert.contact.frequencyMhz} MHz (Doppler: ${alert.contact.dopplerShiftHz} Hz)\n" +
                                "• Cause: ${alert.detectedCause}\n" +
                                "• Countermeasure: ${alert.recommendedCountermeasure}"
                        )
                )
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .setColor(0xFFFF0033.toInt())
                .setVibrate(longArrayOf(0, 400, 200, 400, 200, 800))

            val notifManager = NotificationManagerCompat.from(context)
            if (ActivityCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
            ) {
                notifManager.notify(NOTIFICATION_ID_BASE + Random.nextInt(100), builder.build())
            }
        } catch (e: Exception) {
            // Notification dispatch handled gracefully
        }
    }

    private fun triggerHapticAlert(context: Context) {
        try {
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(
                    VibrationEffect.createWaveform(
                        longArrayOf(0, 300, 150, 300, 150, 600),
                        intArrayOf(0, 255, 0, 255, 0, 255),
                        -1
                    )
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 300, 150, 300, 150, 600), -1)
            }
        } catch (e: Exception) {
            // Vibration handled
        }
    }

    fun getEphemerisExportReport(): String {
        val tel = _liveTelemetry.value
        val contacts = _satelliteContacts.value
        return buildString {
            appendLine("=== GNSS SATELLITE RADAR & ANOMALY TELEMETRY EXPORT ===")
            appendLine("TIMESTAMP: ${SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ", Locale.US).format(Date())}")
            appendLine("MASTER POSITION: Lat ${tel.latitude}° | Lon ${tel.longitude}° | Alt ${tel.altitudeMeters}m")
            appendLine("ACCURACY: ±${tel.accuracyMeters}m | HDOP: ${tel.hdop} | VDOP: ${tel.vdop}")
            appendLine("SATELLITES: ${contacts.size} Tracked (${contacts.count { !it.isUnknown }} Locked, ${contacts.count { it.isUnknown }} Unknowns)")
            appendLine("-".repeat(60))
            appendLine(String.format(Locale.US, "%-10s %-8s %-6s %-6s %-8s %-12s %-10s", "ID", "CONSTEL", "AZI", "ELEV", "SNR", "FREQ", "STATUS"))
            appendLine("-".repeat(60))
            contacts.forEach { c ->
                appendLine(
                    String.format(
                        Locale.US,
                        "%-10s %-8s %3.0f°   %2.0f°   %4.1fdB %8.2fMhz %-10s",
                        c.id,
                        c.constellation,
                        c.azimuthDeg,
                        c.elevationDeg,
                        c.snrDbHz,
                        c.frequencyMhz,
                        if (c.isUnknown) "!! ${c.threatSeverity.name} !!" else "LOCKED"
                    )
                )
            }
            appendLine("=".repeat(60))
        }
    }
}
