package com.example.system.satellite

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sqrt
import kotlin.random.Random

enum class ConjunctionSeverity(val label: String, val colorHex: Long) {
    NOMINAL_CLEAR("NOMINAL DISTANCE", 0xFF10B981),
    MONITORED_PROXIMITY("MONITORED PROXIMITY", 0xFFF59E0B),
    CLOSE_ENCOUNTER("CLOSE APPROACH HAZARD", 0xFFEF4444),
    RED_CRITICAL_CAM("CRITICAL: MANEUVER REQUIRED", 0xFFDC2626)
}

data class ConjunctionEvent(
    val id: String,
    val primaryTargetName: String,
    val primaryTargetNoradId: Int,
    val secondaryChaserName: String,
    val secondaryNoradId: Int,
    val secondaryType: String, // "SPACE DEBRIS", "ROCKET BODY", "ACTIVE SATELLITE", "ASAT FRAGMENT"
    val timeToClosestApproachSec: Long,
    val missDistanceMeters: Float,
    val radialMissM: Float,
    val inTrackMissM: Float,
    val crossTrackMissM: Float,
    val relativeVelocityKmS: Float,
    val collisionProbabilityPc: Double,
    val combinedHardBodyRadiusM: Float,
    val severity: ConjunctionSeverity,
    val recommendedBurnDeltaVMps: Float = 0.42f,
    val recommendedBurnDirection: String = "POS-IN-TRACK (+V)"
)

data class AsatSimulationState(
    val isSimulationActive: Boolean = false,
    val targetSatellite: String = "TARGET-SAT-71",
    val generatedFragmentsCount: Int = 1420,
    val hazardousDebrisAltitudeKm: Float = 580f,
    val affectedOrbitalPlanes: Int = 6,
    val increasedCollisionRiskFactor: Float = 14.8f
)

object OrbitalConjunctionEngine {

    private val _conjunctionEvents = MutableStateFlow<List<ConjunctionEvent>>(emptyList())
    val conjunctionEvents: StateFlow<List<ConjunctionEvent>> = _conjunctionEvents.asStateFlow()

    private val _asatState = MutableStateFlow(AsatSimulationState())
    val asatState: StateFlow<AsatSimulationState> = _asatState.asStateFlow()

    private val _camManeuverExecuted = MutableStateFlow<String?>(null)
    val camManeuverExecuted: StateFlow<String?> = _camManeuverExecuted.asStateFlow()

    init {
        loadBaselineConjunctions()
    }

    fun loadBaselineConjunctions() {
        val events = listOf(
            ConjunctionEvent(
                id = "CDM-2026-0881",
                primaryTargetName = "ISS (ZVEZDA / HARMONY)",
                primaryTargetNoradId = 25544,
                secondaryChaserName = "COSMOS 2251 DEBRIS #33814",
                secondaryNoradId = 33814,
                secondaryType = "SPACE DEBRIS",
                timeToClosestApproachSec = 2840,
                missDistanceMeters = 340f,
                radialMissM = 45f,
                inTrackMissM = 310f,
                crossTrackMissM = 120f,
                relativeVelocityKmS = 14.2f,
                collisionProbabilityPc = 4.8e-4,
                combinedHardBodyRadiusM = 42.0f,
                severity = ConjunctionSeverity.RED_CRITICAL_CAM,
                recommendedBurnDeltaVMps = 0.85f,
                recommendedBurnDirection = "PROGRADE (+V THRUST)"
            ),
            ConjunctionEvent(
                id = "CDM-2026-0882",
                primaryTargetName = "STARLINK-4821",
                primaryTargetNoradId = 51230,
                secondaryChaserName = "FENGYUN-1C ASAT DEBRIS",
                secondaryNoradId = 29750,
                secondaryType = "ASAT FRAGMENT",
                timeToClosestApproachSec = 8400,
                missDistanceMeters = 820f,
                radialMissM = 110f,
                inTrackMissM = 780f,
                crossTrackMissM = 240f,
                relativeVelocityKmS = 11.6f,
                collisionProbabilityPc = 1.2e-5,
                combinedHardBodyRadiusM = 3.5f,
                severity = ConjunctionSeverity.CLOSE_ENCOUNTER,
                recommendedBurnDeltaVMps = 0.32f,
                recommendedBurnDirection = "RADIAL-OUT (+R)"
            ),
            ConjunctionEvent(
                id = "CDM-2026-0883",
                primaryTargetName = "SENTINEL-2A (COPERNICUS)",
                primaryTargetNoradId = 40697,
                secondaryChaserName = "SL-16 R/B (ROCKET STAGE)",
                secondaryNoradId = 22285,
                secondaryType = "ROCKET BODY",
                timeToClosestApproachSec = 19400,
                missDistanceMeters = 2450f,
                radialMissM = 320f,
                inTrackMissM = 2300f,
                crossTrackMissM = 650f,
                relativeVelocityKmS = 9.8f,
                collisionProbabilityPc = 3.1e-7,
                combinedHardBodyRadiusM = 8.2f,
                severity = ConjunctionSeverity.MONITORED_PROXIMITY,
                recommendedBurnDeltaVMps = 0.15f,
                recommendedBurnDirection = "RETROGRADE (-V)"
            ),
            ConjunctionEvent(
                id = "CDM-2026-0884",
                primaryTargetName = "HUBBLE SPACE TELESCOPE",
                primaryTargetNoradId = 20580,
                secondaryChaserName = "IRIDIUM 33 DEBRIS",
                secondaryNoradId = 33780,
                secondaryType = "SPACE DEBRIS",
                timeToClosestApproachSec = 34200,
                missDistanceMeters = 6120f,
                radialMissM = 890f,
                inTrackMissM = 5800f,
                crossTrackMissM = 1400f,
                relativeVelocityKmS = 13.4f,
                collisionProbabilityPc = 8.5e-9,
                combinedHardBodyRadiusM = 7.0f,
                severity = ConjunctionSeverity.NOMINAL_CLEAR,
                recommendedBurnDeltaVMps = 0.0f,
                recommendedBurnDirection = "NO BURN REQUIRED"
            )
        )
        _conjunctionEvents.value = events
    }

    fun executeCollisionAvoidanceManeuver(eventId: String) {
        val current = _conjunctionEvents.value.map { event ->
            if (event.id == eventId) {
                event.copy(
                    missDistanceMeters = event.missDistanceMeters + 4200f,
                    radialMissM = event.radialMissM + 800f,
                    collisionProbabilityPc = 1.0e-8,
                    severity = ConjunctionSeverity.NOMINAL_CLEAR
                )
            } else {
                event
            }
        }
        _conjunctionEvents.value = current
        _camManeuverExecuted.value = "CAM BURN EXECUTED FOR $eventId: Orbital altitude raised by 4.2 km. Pc dropped to 1.0e-8."
    }

    fun triggerAsatBreakupSimulation() {
        _asatState.value = AsatSimulationState(
            isSimulationActive = true,
            targetSatellite = "COSMOS-DECOMMISSIONED-71",
            generatedFragmentsCount = 2180,
            hazardousDebrisAltitudeKm = 620f,
            affectedOrbitalPlanes = 8,
            increasedCollisionRiskFactor = 28.5f
        )
        // Add new simulated ASAT conjunction hazard
        val asatEvent = ConjunctionEvent(
            id = "ASAT-SIM-${Random.nextInt(1000, 9999)}",
            primaryTargetName = "ISS (EXPEDITION CREW)",
            primaryTargetNoradId = 25544,
            secondaryChaserName = "ASAT DEBRIS CLOUD CLUSTER #ALPHA",
            secondaryNoradId = 99801,
            secondaryType = "ASAT FRAGMENT",
            timeToClosestApproachSec = 1420,
            missDistanceMeters = 180f,
            radialMissM = 22f,
            inTrackMissM = 160f,
            crossTrackMissM = 45f,
            relativeVelocityKmS = 15.1f,
            collisionProbabilityPc = 1.8e-3,
            combinedHardBodyRadiusM = 45.0f,
            severity = ConjunctionSeverity.RED_CRITICAL_CAM,
            recommendedBurnDeltaVMps = 1.25f,
            recommendedBurnDirection = "EMERGENCY EVASIVE BOOST"
        )
        val list = _conjunctionEvents.value.toMutableList()
        list.add(0, asatEvent)
        _conjunctionEvents.value = list
    }

    fun clearAsatSimulation() {
        _asatState.value = AsatSimulationState(isSimulationActive = false)
        loadBaselineConjunctions()
        _camManeuverExecuted.value = null
    }

    fun exportCdmReport(): String {
        val events = _conjunctionEvents.value
        val sb = StringBuilder()
        sb.appendLine("=================================================================")
        sb.appendLine("💥 CARA ORBITAL CONJUNCTION DATA MESSAGE (CDM) TELEMETRY EXPORT")
        sb.appendLine("=================================================================")
        sb.appendLine("TIMESTAMP: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS z", Locale.US).format(Date())}")
        sb.appendLine("TRACKED CONJUNCTIONS: ${events.size} Active Space Approaches")
        sb.appendLine("ASAT DRILL ACTIVE: ${_asatState.value.isSimulationActive}")
        sb.appendLine("-----------------------------------------------------------------")
        events.forEach { ev ->
            sb.appendLine("ID: ${ev.id} | SEVERITY: ${ev.severity.label}")
            sb.appendLine("  • Primary: ${ev.primaryTargetName} (NORAD #${ev.primaryTargetNoradId})")
            sb.appendLine("  • Secondary: ${ev.secondaryChaserName} (NORAD #${ev.secondaryNoradId}) [${ev.secondaryType}]")
            sb.appendLine("  • Time to TCA: ${ev.timeToClosestApproachSec / 60} min ${ev.timeToClosestApproachSec % 60} sec")
            sb.appendLine("  • Total Miss Distance: ${String.format(Locale.US, "%.1f", ev.missDistanceMeters)} m (Radial: ${ev.radialMissM}m, In-Track: ${ev.inTrackMissM}m, Cross-Track: ${ev.crossTrackMissM}m)")
            sb.appendLine("  • Relative Encounter Speed: ${String.format(Locale.US, "%.2f", ev.relativeVelocityKmS)} km/s (${String.format(Locale.US, "%.0f", ev.relativeVelocityKmS * 3600f)} km/h)")
            sb.appendLine("  • Probability of Collision (Pc): ${ev.collisionProbabilityPc}")
            sb.appendLine("  • Recommended CAM: ΔV = ${ev.recommendedBurnDeltaVMps} m/s | ${ev.recommendedBurnDirection}")
            sb.appendLine("-----------------------------------------------------------------")
        }
        return sb.toString()
    }
}
