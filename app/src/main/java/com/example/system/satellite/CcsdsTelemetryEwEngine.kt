package com.example.system.satellite

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

enum class ModulationType(val label: String, val constellationPoints: Int) {
    BPSK("BPSK (1 bit/sym)", 2),
    QPSK("QPSK (2 bit/sym)", 4),
    OQPSK("Offset-QPSK", 4),
    PSK8("8-PSK (3 bit/sym)", 8),
    APSK16("16-APSK (DVB-S2X)", 16)
}

enum class JammingCountermeasureMode(val label: String, val isSecure: Boolean) {
    STANDARD_CIVILIAN_DOWNLINK("CLEAR UNENCRYPTED DOWNLINK", false),
    DSSS_DIRECT_SEQUENCE("DSSS SPREAD SPECTRUM ENGAGED", true),
    FAST_FREQUENCY_HOPPING("FAST FREQ-HOPPING (1200 hops/s)", true),
    CHIRP_SPREAD_SPECTRUM("CHIRP LPI/LPD STEALTH LINK", true)
}

data class CcsdsAosFrame(
    val spacecraftId: Int, // SCID
    val virtualChannelId: Int, // VCID
    val masterFrameCount: Long,
    val virtualChannelFrameCount: Long,
    val payloadHexSnippet: String,
    val reedSolomonStatus: String, // "CLEAN", "1-BIT CORRECTED", "UNCORRECTABLE"
    val bitErrorRate: Double,
    val timestamp: String
)

data class SpacecraftHousekeeping(
    val busVoltageV: Float = 28.4f,
    val solarArrayPowerWatts: Float = 3450f,
    val batterySocPercent: Float = 88.6f,
    val reactionWheel1Rpm: Float = 1420f,
    val reactionWheel2Rpm: Float = -1180f,
    val reactionWheel3Rpm: Float = 940f,
    val reactionWheel4Rpm: Float = -320f,
    val starTrackerLocked: Boolean = true,
    val sunSensorAngleDeg: Float = 34.2f,
    val hydrazineTankPressureBar: Float = 22.4f,
    val twtaRfAmplifierTempC: Float = 42.1f,
    val batteryPackTempC: Float = 18.5f,
    val payloadStatus: String = "ACTIVE_NOMINAL"
)

data class IqScatterPoint(
    val i: Float,
    val q: Float,
    val isNoisy: Boolean = false
)

object CcsdsTelemetryEwEngine {

    private val _housekeeping = MutableStateFlow(SpacecraftHousekeeping())
    val housekeeping: StateFlow<SpacecraftHousekeeping> = _housekeeping.asStateFlow()

    private val _latestFrame = MutableStateFlow(
        CcsdsAosFrame(
            spacecraftId = 42,
            virtualChannelId = 3,
            masterFrameCount = 148209L,
            virtualChannelFrameCount = 42018L,
            payloadHexSnippet = "1ACF FC1D 082A B901 F3A0 4C19 EE82",
            reedSolomonStatus = "CLEAN_VALID",
            bitErrorRate = 1.2e-7,
            timestamp = "LIVE DECODE"
        )
    )
    val latestFrame: StateFlow<CcsdsAosFrame> = _latestFrame.asStateFlow()

    private val _modulation = MutableStateFlow(ModulationType.QPSK)
    val modulation: StateFlow<ModulationType> = _modulation.asStateFlow()

    private val _countermeasure = MutableStateFlow(JammingCountermeasureMode.STANDARD_CIVILIAN_DOWNLINK)
    val countermeasure: StateFlow<JammingCountermeasureMode> = _countermeasure.asStateFlow()

    private val _iqPoints = MutableStateFlow<List<IqScatterPoint>>(generateIqPoints(ModulationType.QPSK, false))
    val iqPoints: StateFlow<List<IqScatterPoint>> = _iqPoints.asStateFlow()

    private val _isUplinkJammingActive = MutableStateFlow(false)
    val isUplinkJammingActive: StateFlow<Boolean> = _isUplinkJammingActive.asStateFlow()

    fun setModulation(mod: ModulationType) {
        _modulation.value = mod
        _iqPoints.value = generateIqPoints(mod, _isUplinkJammingActive.value)
    }

    fun setCountermeasure(mode: JammingCountermeasureMode) {
        _countermeasure.value = mode
        if (mode.isSecure && _isUplinkJammingActive.value) {
            // Mitigate jamming through spread spectrum
            _latestFrame.value = _latestFrame.value.copy(
                reedSolomonStatus = "CORRECTED_SPREAD_SPECTRUM",
                bitErrorRate = 4.2e-6
            )
            _iqPoints.value = generateIqPoints(_modulation.value, isJammed = false)
        }
    }

    fun triggerUplinkJammingDrill() {
        _isUplinkJammingActive.value = true
        _iqPoints.value = generateIqPoints(_modulation.value, isJammed = true)
        _latestFrame.value = _latestFrame.value.copy(
            reedSolomonStatus = "UNCORRECTABLE_ERROR_BURST",
            bitErrorRate = 3.8e-2,
            payloadHexSnippet = "FF00 9A?? E2?? ???? CC18 DE44 ????",
            masterFrameCount = _latestFrame.value.masterFrameCount + 1
        )
    }

    fun clearJammingDrill() {
        _isUplinkJammingActive.value = false
        _countermeasure.value = JammingCountermeasureMode.STANDARD_CIVILIAN_DOWNLINK
        _iqPoints.value = generateIqPoints(_modulation.value, isJammed = false)
        _latestFrame.value = _latestFrame.value.copy(
            reedSolomonStatus = "CLEAN_VALID",
            bitErrorRate = 1.1e-7,
            payloadHexSnippet = "1ACF FC1D 082A B901 F3A0 4C19 EE82",
            masterFrameCount = _latestFrame.value.masterFrameCount + 10
        )
    }

    fun stepSimulation() {
        val hk = _housekeeping.value
        _housekeeping.value = hk.copy(
            busVoltageV = (28.2f + Random.nextFloat() * 0.4f),
            solarArrayPowerWatts = (3420f + Random.nextFloat() * 50f),
            batterySocPercent = (hk.batterySocPercent + (if (Random.nextBoolean()) 0.02f else -0.02f)).coerceIn(80f, 100f),
            reactionWheel1Rpm = hk.reactionWheel1Rpm + Random.nextFloat() * 4f - 2f,
            reactionWheel2Rpm = hk.reactionWheel2Rpm + Random.nextFloat() * 4f - 2f,
            twtaRfAmplifierTempC = 41.8f + Random.nextFloat() * 0.6f
        )
        val curFrame = _latestFrame.value
        val sdf = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
        _latestFrame.value = curFrame.copy(
            masterFrameCount = curFrame.masterFrameCount + 1,
            virtualChannelFrameCount = curFrame.virtualChannelFrameCount + 1,
            timestamp = sdf.format(Date())
        )
    }

    private fun generateIqPoints(mod: ModulationType, isJammed: Boolean): List<IqScatterPoint> {
        val list = mutableListOf<IqScatterPoint>()
        val noiseAmp = if (isJammed) 0.35f else 0.06f

        val idealAngles = when (mod) {
            ModulationType.BPSK -> listOf(0.0, Math.PI)
            ModulationType.QPSK, ModulationType.OQPSK -> listOf(Math.PI / 4, 3 * Math.PI / 4, 5 * Math.PI / 4, 7 * Math.PI / 4)
            ModulationType.PSK8 -> (0 until 8).map { it * Math.PI / 4 }
            ModulationType.APSK16 -> (0 until 12).map { it * Math.PI / 6 } + (0 until 4).map { it * Math.PI / 2 }
        }

        idealAngles.forEach { angle ->
            repeat(16) {
                val radius = 0.75f + (Random.nextFloat() - 0.5f) * noiseAmp
                val theta = angle + (Random.nextFloat() - 0.5f) * noiseAmp * 1.5f
                val i = (radius * kotlin.math.cos(theta)).toFloat().coerceIn(-1.1f, 1.1f)
                val q = (radius * kotlin.math.sin(theta)).toFloat().coerceIn(-1.1f, 1.1f)
                list.add(IqScatterPoint(i, q, isJammed))
            }
        }
        return list
    }
}
