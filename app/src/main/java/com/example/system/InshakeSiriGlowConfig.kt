package com.example.system

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.components.OrbVisualState

/**
 * Advanced Configuration parameters for the INSHAKE Siri-Style Ambient Screen Glow Border.
 * Single Color Monochromatic Palette: 6 Light to Dark Harmonious Shades of Orange.
 *
 * Shade 1 (Darkest): Deep Burnt Amber (#7A1C00)
 * Shade 2 (Deep):    Rust Tangerine (#B83D00)
 * Shade 3 (Rich):    Warm Amber Orange (#E65100)
 * Shade 4 (Vibrant): Pure Electric Orange (#FF6D00)
 * Shade 5 (Bright):  Golden Sunset Glow (#FF9E40)
 * Shade 6 (Light):   Luminous Peach Core (#FFD199)
 */
data class SiriGlowConfig(
    // Geometry & Layout
    val cornerRadiusDp: Dp = 34.dp,
    val edgeInsetDp: Dp = 1.5.dp,
    val strokeWidthDp: Dp = 6.dp,
    val glowBlurRadiusDp: Dp = 18.dp,

    // Animation Timings (ms)
    val loopDurationMs: Int = 2600,
    val pulseDurationMs: Int = 1300,

    // Opacity & Intensity Bounds
    val baseAlpha: Float = 0.90f,
    val pulseMinAlpha: Float = 0.65f,
    val pulseMaxAlpha: Float = 1.0f,
    val isRmsAudioReactive: Boolean = true,

    // 🚀 ADVANCED NEXT-GEN TECH SWITCHES
    val isAgslShaderEnabled: Boolean = true,              // Android 13+ GPU RuntimeShader
    val isPunchHoleFlareEnabled: Boolean = true,          // Front camera dynamic aura flare
    val isAmbientLuxAdaptive: Boolean = true,             // Real-time Lux sensor luminance scaling
    val isOledAntiBurnInEnabled: Boolean = true,          // Sub-pixel anti-burn-in harmonic jitter
    val isDualBeamCouncilMode: Boolean = false,           // Dual counter-rotating waves for Multi-AI Council
    val chromaticAberrationIntensity: Float = 0.035f,     // Subtle warm optical dispersion
    val punchHoleTopOffsetDp: Dp = 26.dp,                 // Camera punch hole vertical center
    val punchHoleRadiusDp: Dp = 14.dp,                    // Camera punch hole aura radius

    // 6-Shade Pure Orange Monochromatic Palette
    // LISTENING: Smooth continuous flow across all 6 light-to-dark orange shades
    val listeningColors: List<Color> = listOf(
        Color(0xFFFF6D00), // Shade 4: Pure Vibrant Orange
        Color(0xFFFF9E40), // Shade 5: Bright Golden Orange
        Color(0xFFFFD199), // Shade 6: Luminous Light Peach
        Color(0xFF7A1C00), // Shade 1: Deep Burnt Amber
        Color(0xFFB83D00), // Shade 2: Rust Tangerine
        Color(0xFFE65100), // Shade 3: Warm Amber Orange
        Color(0xFFFF6D00)
    ),

    // PROCESSING / THINKING: Amber to bright golden orange flow
    val thinkingColors: List<Color> = listOf(
        Color(0xFFFF9E40), // Shade 5: Bright Golden Sunset
        Color(0xFFFFD199), // Shade 6: Light Peach Highlight
        Color(0xFFFF6D00), // Shade 4: Pure Vibrant Orange
        Color(0xFFE65100), // Shade 3: Warm Amber Orange
        Color(0xFFB83D00), // Shade 2: Rust Tangerine
        Color(0xFFFF9E40)
    ),

    // SPEAKING: Luminous core expanding into rich fiery orange shades
    val speakingColors: List<Color> = listOf(
        Color(0xFFFFD199), // Shade 6: Luminous Light Peach
        Color(0xFFFF6D00), // Shade 4: Pure Vibrant Orange
        Color(0xFFFF9E40), // Shade 5: Bright Golden Orange
        Color(0xFFE65100), // Shade 3: Warm Amber Orange
        Color(0xFF7A1C00), // Shade 1: Deep Burnt Amber
        Color(0xFFFFD199)
    ),

    // LOOKING (Camera / Vision Stream): Optical White into Light Peach & Vibrant Orange
    val lookingColors: List<Color> = listOf(
        Color(0xFFFFFFFF),
        Color(0xFFFFD199),
        Color(0xFFFF9E40),
        Color(0xFFFF6D00),
        Color(0xFFFFFFFF)
    )
) {
    /**
     * Resolves the active gradient colors based on INSHAKE's visual/voice state.
     */
    fun getColorsForState(state: OrbVisualState): List<Color> {
        return when (state) {
            OrbVisualState.LISTENING -> listeningColors
            OrbVisualState.PROCESSING -> thinkingColors
            OrbVisualState.SPEAKING -> speakingColors
            OrbVisualState.LOOKING -> lookingColors
            OrbVisualState.CLOSING -> listOf(Color(0xFFFF6D00), Color(0xFF7A1C00), Color(0xFFFF9E40))
            OrbVisualState.IDLE -> listOf(Color.Transparent, Color.Transparent)
        }
    }

    companion object {
        val DEFAULT = SiriGlowConfig()

        val HIGH_VIBRANCY = SiriGlowConfig(
            strokeWidthDp = 8.dp,
            glowBlurRadiusDp = 24.dp,
            loopDurationMs = 2000,
            baseAlpha = 1.0f,
            pulseMinAlpha = 0.75f,
            pulseMaxAlpha = 1.0f,
            chromaticAberrationIntensity = 0.05f
        )

        val BATTERY_SAVER = SiriGlowConfig(
            strokeWidthDp = 4.dp,
            glowBlurRadiusDp = 12.dp,
            loopDurationMs = 3500,
            isAgslShaderEnabled = false,
            isPunchHoleFlareEnabled = false,
            isAmbientLuxAdaptive = false
        )

        val SUBTLE_WHISPER = SiriGlowConfig(
            strokeWidthDp = 3.dp,
            glowBlurRadiusDp = 10.dp,
            baseAlpha = 0.65f,
            pulseMinAlpha = 0.40f,
            pulseMaxAlpha = 0.75f,
            loopDurationMs = 3200
        )
    }
}
