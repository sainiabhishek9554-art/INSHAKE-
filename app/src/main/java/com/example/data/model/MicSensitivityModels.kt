package com.example.data.model

enum class MicNoiseProfile(
    val title: String,
    val thresholdDb: Float,
    val icon: String,
    val description: String,
    val noiseGateRatioPercent: Int
) {
    QUIET_STUDIO(
        title = "Quiet Studio",
        thresholdDb = 1.2f,
        icon = "🎙️",
        description = "High sensitivity, low noise gate. Best for quiet offices and soft speech.",
        noiseGateRatioPercent = 15
    ),
    BALANCED(
        title = "Balanced Room",
        thresholdDb = 3.0f,
        icon = "🏠",
        description = "Standard trigger sensitivity gate. Recommended for home and indoor speech.",
        noiseGateRatioPercent = 30
    ),
    NOISY_ENVIRONMENT(
        title = "Noisy Street / Traffic",
        thresholdDb = 5.5f,
        icon = "🚘",
        description = "High noise gate threshold. Filters out background street noise, wind, and ambient chatter.",
        noiseGateRatioPercent = 55
    ),
    EXTREME_NOISE(
        title = "Extreme Industrial",
        thresholdDb = 7.5f,
        icon = "🏭",
        description = "Maximum noise gate. Requires loud direct microphone speech to pass command trigger.",
        noiseGateRatioPercent = 75
    ),
    CUSTOM_CALIBRATED(
        title = "Ambient Calibrated",
        thresholdDb = 3.5f,
        icon = "⚙️",
        description = "Custom threshold computed from live 3-second ambient noise floor measurement.",
        noiseGateRatioPercent = 35
    )
}

data class MicSensitivityState(
    val thresholdDb: Float = 3.0f,
    val profile: MicNoiseProfile = MicNoiseProfile.BALANCED,
    val isNoiseSuppressionEnabled: Boolean = true,
    val isAecEnabled: Boolean = true,
    val calibratedNoiseFloorDb: Float = 1.2f,
    val isCalibrating: Boolean = false,
    val calibrationProgressFraction: Float = 0f,
    val currentRmsLevel: Float = 0f,
    val isTriggerActive: Boolean = false,
    val peakHoldRms: Float = 0f
)
