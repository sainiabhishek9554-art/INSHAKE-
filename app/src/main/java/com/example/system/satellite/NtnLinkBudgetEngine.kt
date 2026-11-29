package com.example.system.satellite

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.log10
import kotlin.math.sqrt
import kotlin.random.Random

enum class SatelliteOrbitClass(val label: String, val altitudeKm: Float, val typicalDelayMs: Float) {
    LEO_550("LEO (550 km - Starlink / OneWeb)", 550f, 15f),
    MEO_20000("MEO (20,200 km - GPS / O3b)", 20200f, 120f),
    GEO_35786("GEO (35,786 km - Inmarsat / ViaSat)", 35786f, 260f)
}

enum class FrequencyBand(val label: String, val centerFreqGhz: Float) {
    S_BAND_NTN("S-Band (3GPP n256: 2.0 GHz)", 2.0f),
    L_BAND_MSS("L-Band (3GPP n255: 1.6 GHz)", 1.6f),
    KU_BAND("Ku-Band (12.5 GHz)", 12.5f),
    KA_BAND("Ka-Band (28.0 GHz)", 28.0f)
}

data class NtnLinkCalculation(
    val freeSpacePathLossDb: Float,
    val atmosphericGasLossDb: Float,
    val rainAttenuationDb: Float,
    val totalPathLossDb: Float,
    val txEirpDbw: Float,
    val rxGtDbK: Float,
    val carrierToNoiseRatioCn0DbHz: Float,
    val ebN0MarginDb: Float,
    val linkMarginStatus: String // "ROBUST CLOSURE", "MARGINAL (+1.4 dB)", "LINK CLOSURE FAILED"
)

data class TacticalBurstSosPacket(
    val sequenceNumber: Int,
    val timestamp: String,
    val latitude: Double,
    val longitude: Double,
    val altitudeM: Double,
    val defconStatus: String,
    val messageText: String,
    val cryptographicHashHex: String,
    val compressedPayloadHex: String,
    val modulationScheme: String, // "pi/2-BPSK (Rel-17 Narrowband NTN)"
    val uplinkSuccessAck: Boolean = true
)

object NtnLinkBudgetEngine {

    private val _selectedOrbit = MutableStateFlow(SatelliteOrbitClass.LEO_550)
    val selectedOrbit: StateFlow<SatelliteOrbitClass> = _selectedOrbit.asStateFlow()

    private val _selectedBand = MutableStateFlow(FrequencyBand.S_BAND_NTN)
    val selectedBand: StateFlow<FrequencyBand> = _selectedBand.asStateFlow()

    private val _elevationAngleDeg = MutableStateFlow(45f) // 10 to 90 degrees
    val elevationAngleDeg: StateFlow<Float> = _elevationAngleDeg.asStateFlow()

    private val _isSevereRainstorm = MutableStateFlow(false)
    val isSevereRainstorm: StateFlow<Boolean> = _isSevereRainstorm.asStateFlow()

    private val _linkResult = MutableStateFlow(calculateLinkBudget(SatelliteOrbitClass.LEO_550, FrequencyBand.S_BAND_NTN, 45f, false))
    val linkResult: StateFlow<NtnLinkCalculation> = _linkResult.asStateFlow()

    private val _recentSosPackets = MutableStateFlow<List<TacticalBurstSosPacket>>(emptyList())
    val recentSosPackets: StateFlow<List<TacticalBurstSosPacket>> = _recentSosPackets.asStateFlow()

    private var packetCounter = 101

    fun updateParameters(orbit: SatelliteOrbitClass, band: FrequencyBand, elevation: Float, rain: Boolean) {
        _selectedOrbit.value = orbit
        _selectedBand.value = band
        _elevationAngleDeg.value = elevation
        _isSevereRainstorm.value = rain
        _linkResult.value = calculateLinkBudget(orbit, band, elevation, rain)
    }

    private fun calculateLinkBudget(
        orbit: SatelliteOrbitClass,
        band: FrequencyBand,
        elevDeg: Float,
        rain: Boolean
    ): NtnLinkCalculation {
        // Slant distance calculation based on elevation angle
        val earthRadiusKm = 6371f
        val h = orbit.altitudeKm
        val elevRad = Math.toRadians(elevDeg.toDouble())
        val slantRangeKm = (sqrt(
            (earthRadiusKm * kotlin.math.sin(elevRad)).let { it * it } + 2 * earthRadiusKm * h + h * h
        ) - earthRadiusKm * kotlin.math.sin(elevRad)).toFloat()

        // FSPL (dB) = 20*log10(d_km) + 20*log10(f_MHz) + 32.45
        val fMhz = band.centerFreqGhz * 1000f
        val fspl = (20 * log10(slantRangeKm.toDouble()) + 20 * log10(fMhz.toDouble()) + 32.45).toFloat()

        // Atmospheric and tropospheric gas loss
        val gasLoss = (0.08f * band.centerFreqGhz * (1f / kotlin.math.sin(elevRad).coerceAtLeast(0.15))).toFloat()

        // Rain attenuation (ITU-R P.618 model approximation)
        val rainLoss = if (rain) {
            when (band) {
                FrequencyBand.L_BAND_MSS -> 0.4f
                FrequencyBand.S_BAND_NTN -> 1.2f
                FrequencyBand.KU_BAND -> 6.8f
                FrequencyBand.KA_BAND -> 18.5f
            }
        } else {
            0.1f
        }

        val totalLoss = fspl + gasLoss + rainLoss

        // Typical 3GPP Rel-17 Handset EIRP (23 dBm = -7 dBW)
        val handsetEirpDbw = 23f - 30f // -7 dBW (200 mW handheld RF power)
        // Satellite G/T (e.g. +18.5 dB/K for LEO phased array)
        val satelliteGt = when (orbit) {
            SatelliteOrbitClass.LEO_550 -> 16.5f
            SatelliteOrbitClass.MEO_20000 -> 12.0f
            SatelliteOrbitClass.GEO_35786 -> 8.5f
        }

        // Boltzmann constant k = -228.6 dBW/(Hz*K)
        // C/N0 = EIRP - TotalLoss + G/T + 228.6
        val cn0 = handsetEirpDbw - totalLoss + satelliteGt + 228.6f

        // For NB-IoT / NTN 15 kHz subcarrier spacing (required Eb/N0 ~ 4.5 dB)
        val requiredEbN0 = 4.5f
        val bitrateDb = 10 * log10(15000.0).toFloat() // ~41.76 dB
        val availableEbN0 = cn0 - bitrateDb
        val margin = availableEbN0 - requiredEbN0

        val marginStatus = when {
            margin > 6.0f -> "ROBUST LINK CLOSURE (+${String.format(Locale.US, "%.1f", margin)} dB)"
            margin > 0.0f -> "MARGINAL CLOSURE (+${String.format(Locale.US, "%.1f", margin)} dB)"
            else -> "LINK FAILED (${String.format(Locale.US, "%.1f", margin)} dB DEFICIT)"
        }

        return NtnLinkCalculation(
            freeSpacePathLossDb = fspl,
            atmosphericGasLossDb = gasLoss,
            rainAttenuationDb = rainLoss,
            totalPathLossDb = totalLoss,
            txEirpDbw = handsetEirpDbw,
            rxGtDbK = satelliteGt,
            carrierToNoiseRatioCn0DbHz = cn0,
            ebN0MarginDb = margin,
            linkMarginStatus = marginStatus
        )
    }

    fun transmitTacticalSosPacket(
        lat: Double,
        lon: Double,
        altitude: Double,
        defcon: String,
        msg: String
    ): TacticalBurstSosPacket {
        val sdf = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
        val timestamp = sdf.format(Date())

        val rawPayload = "SOS|${String.format(Locale.US, "%.5f", lat)}|${String.format(Locale.US, "%.5f", lon)}|${String.format(Locale.US, "%.0f", altitude)}m|$defcon|$msg"
        val md = MessageDigest.getInstance("SHA-256")
        val hash = md.digest(rawPayload.toByteArray()).take(4).joinToString("") { "%02X".format(it) }

        // Hex compressed bitstream representation
        val hexPayload = "534F 53" + hash + Random.nextInt(1000, 9999).toString(16).uppercase()

        val packet = TacticalBurstSosPacket(
            sequenceNumber = packetCounter++,
            timestamp = timestamp,
            latitude = lat,
            longitude = lon,
            altitudeM = altitude,
            defconStatus = defcon,
            messageText = msg,
            cryptographicHashHex = hash,
            compressedPayloadHex = hexPayload,
            modulationScheme = "π/2-BPSK (3GPP Rel-17 Narrowband D2D)",
            uplinkSuccessAck = _linkResult.value.ebN0MarginDb > -1.0f
        )

        val updated = _recentSosPackets.value.toMutableList()
        updated.add(0, packet)
        if (updated.size > 20) {
            updated.removeAt(updated.size - 1)
        }
        _recentSosPackets.value = updated
        return packet
    }
}
