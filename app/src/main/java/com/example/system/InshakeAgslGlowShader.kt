package com.example.system

import android.graphics.RuntimeShader
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.Color

/**
 * AGSL (Android Graphics Shading Language) Hardware GPU Shader Engine.
 * Implements real-time GPU fragment evaluation for the Siri Glow Edge Effect on Android 13+ (API 33+).
 *
 * True Rectangular Perimeter Flow:
 * - Computes analytical Signed Distance Field (SDF) of the display's rounded rectangular border.
 * - Computes exact linear arc-length parameterization along the 4 edges and 4 rounded corners.
 * - Glowing light packets glide linearly along Top -> Right -> Bottom -> Left rectangular border.
 * - Zero center rotation, zero radial sweeping: pure rectangular perimeter motion.
 * - Multi-tier soft Gaussian bloom and optical chromatic fringe dispersion.
 */
object InshakeAgslGlowShader {

    private const val TAG = "InshakeAgslShader"

    // AGSL Shader Source Code (Android 13+ / SkSL compatible)
    const val GLOW_SHADER_SRC = """
        uniform float2 u_resolution;
        uniform float u_time;
        uniform float u_travelProgress;
        uniform float u_strokeWidth;
        uniform float u_glowRadius;
        uniform float u_cornerRadius;
        uniform float u_edgeInset;
        uniform float u_alpha;
        uniform float u_audioBoost;
        uniform float u_chromaticAberration;
        uniform float4 u_color1;
        uniform float4 u_color2;
        uniform float4 u_color3;
        uniform float4 u_color4;
        uniform float u_isDualBeam;

        // Signed Distance Function for a 2D Rounded Box
        float sdRoundedBox(float2 p, float2 b, float r) {
            float2 q = abs(p) - b + float2(r, r);
            return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
        }

        // Computes exact linear arc-length coordinate (0.0 to 1.0) along the rounded rectangular perimeter.
        // Starts at top-left, moves clockwise: Top Edge -> Top-Right -> Right Edge -> Bottom-Right -> Bottom Edge -> Bottom-Left -> Left Edge -> Top-Left.
        float getPerimeterU(float2 p, float2 halfBox, float r) {
            float2 b = max(halfBox - float2(r, r), float2(0.001, 0.001));
            float L_h = 2.0 * b.x; // Top/Bottom straight segment length
            float L_v = 2.0 * b.y; // Left/Right straight segment length
            float L_c = 1.57079632679 * r; // Corner arc length (PI/2 * r)
            float totalP = 2.0 * L_h + 2.0 * L_v + 4.0 * L_c;

            if (totalP <= 0.001) return 0.0;

            float2 diff = p - clamp(p, -b, b);
            float distAlong = 0.0;

            if (p.y <= -b.y) {
                if (p.x < -b.x) {
                    // Top-left corner arc: angle from -PI to -PI/2
                    float a = atan(-diff.y, -diff.x);
                    float arcFrac = clamp((1.57079632679 - a) / 1.57079632679, 0.0, 1.0);
                    distAlong = totalP - (1.0 - arcFrac) * L_c;
                } else if (p.x > b.x) {
                    // Top-right corner arc
                    float a = atan(-diff.y, diff.x);
                    float arcFrac = clamp((1.57079632679 - a) / 1.57079632679, 0.0, 1.0);
                    distAlong = L_h + arcFrac * L_c;
                } else {
                    // Top edge (left to right)
                    distAlong = p.x + b.x;
                }
            } else if (p.y >= b.y) {
                if (p.x > b.x) {
                    // Bottom-right corner arc
                    float a = atan(diff.y, diff.x);
                    float arcFrac = clamp(a / 1.57079632679, 0.0, 1.0);
                    distAlong = L_h + L_c + L_v + arcFrac * L_c;
                } else if (p.x < -b.x) {
                    // Bottom-left corner arc
                    float a = atan(diff.y, -diff.x);
                    float arcFrac = clamp((1.57079632679 - a) / 1.57079632679, 0.0, 1.0);
                    distAlong = 2.0 * L_h + 2.0 * L_c + L_v + arcFrac * L_c;
                } else {
                    // Bottom edge (right to left)
                    distAlong = L_h + 2.0 * L_c + L_v + (b.x - p.x);
                }
            } else if (p.x >= b.x) {
                // Right edge (top to bottom)
                distAlong = L_h + L_c + (p.y + b.y);
            } else if (p.x <= -b.x) {
                // Left edge (bottom to top)
                distAlong = 2.0 * L_h + 3.0 * L_c + L_v + (b.y - p.y);
            } else {
                // Inside the screen: project to nearest edge
                float dTop = p.y + b.y;
                float dBottom = b.y - p.y;
                float dLeft = p.x + b.x;
                float dRight = b.x - p.x;
                float minD = min(min(dTop, dBottom), min(dLeft, dRight));
                if (minD == dTop) {
                    distAlong = p.x + b.x;
                } else if (minD == dRight) {
                    distAlong = L_h + L_c + (p.y + b.y);
                } else if (minD == dBottom) {
                    distAlong = L_h + 2.0 * L_c + L_v + (b.x - p.x);
                } else {
                    distAlong = 2.0 * L_h + 3.0 * L_c + L_v + (b.y - p.y);
                }
            }

            return clamp(distAlong / totalP, 0.0, 0.999999);
        }

        half4 main(float2 fragCoord) {
            float2 center = u_resolution * 0.5;
            float2 p = fragCoord - center;
            float effectiveCorner = max(u_cornerRadius, 4.0);
            float2 boxHalfSize = (u_resolution * 0.5) - float2(u_edgeInset + u_strokeWidth * 0.5, u_edgeInset + u_strokeWidth * 0.5);

            // Distance to rectangular rounded border path
            float dist = abs(sdRoundedBox(p, boxHalfSize, effectiveCorner));

            // Linear position along rectangular border (0.0 to 1.0)
            float u = getPerimeterU(p, boxHalfSize, effectiveCorner);

            // Primary traveling beam along rectangular perimeter
            float travelOffset1 = fract(u - u_travelProgress);
            float tailLen = 0.36; // Trailing tail covers ~36% of the screen border
            float streamer1 = 0.0;
            if (travelOffset1 < tailLen) {
                float normDist = travelOffset1 / tailLen;
                streamer1 = pow(1.0 - normDist, 2.2);
            }

            // Complementary traveling beam (offset by 50% along perimeter)
            float travelOffset2 = fract(u - u_travelProgress - 0.5);
            float streamer2 = 0.0;
            if (travelOffset2 < tailLen) {
                float normDist2 = travelOffset2 / tailLen;
                streamer2 = pow(1.0 - normDist2, 2.2) * 0.70;
            }

            float activeStreamer = max(streamer1, streamer2);

            // Dual-Beam Counter-Wave (if enabled for Council Mode)
            if (u_isDualBeam > 0.5) {
                float counterOffset = fract(u + u_travelProgress);
                if (counterOffset < tailLen) {
                    float counterNorm = counterOffset / tailLen;
                    float counterStreamer = pow(1.0 - counterNorm, 2.2) * 0.65;
                    activeStreamer = max(activeStreamer, counterStreamer);
                }
            }

            // Smooth 4-color gradient blend along the rectangular perimeter
            float colorPhase = fract(u + u_travelProgress * 0.15);
            float4 edgeColor;
            if (colorPhase < 0.25) {
                edgeColor = mix(u_color1, u_color2, colorPhase * 4.0);
            } else if (colorPhase < 0.50) {
                edgeColor = mix(u_color2, u_color3, (colorPhase - 0.25) * 4.0);
            } else if (colorPhase < 0.75) {
                edgeColor = mix(u_color3, u_color4, (colorPhase - 0.50) * 4.0);
            } else {
                edgeColor = mix(u_color4, u_color1, (colorPhase - 0.75) * 4.0);
            }

            // High-energy comet head glow enhancement right on the rectangular border
            float headBoost1 = exp(-travelOffset1 * 38.0);
            float headBoost2 = exp(-travelOffset2 * 38.0) * 0.70;
            float totalHeadBoost = max(headBoost1, headBoost2);

            // Multi-pass Gaussian bloom falloff along the rectangular border
            float effectiveStroke = u_strokeWidth + (u_audioBoost * 6.0);
            float core = smoothstep(effectiveStroke * 0.55, 0.0, dist);
            float innerGlow = exp(-dist / (u_glowRadius * 0.55)) * 0.90;
            float midBloom = exp(-dist / (u_glowRadius * 1.15)) * 0.55;
            float outerHalo = exp(-dist / (u_glowRadius * 2.40)) * 0.28;

            // Soft baseline ambient border + energetic traveling rectangular light streamer
            float ambientBase = (core * 0.35 + innerGlow * 0.30 + midBloom * 0.20);
            float travelingLight = (core * 1.4 + innerGlow * 1.1 + midBloom * 0.7 + outerHalo * 0.45) * activeStreamer;
            float cometHeadLight = (core * 1.8 + innerGlow * 1.5 + midBloom * 0.9) * totalHeadBoost;

            float intensity = (ambientBase * 0.40 + travelingLight * 1.15 + cometHeadLight * 0.85) * u_alpha;

            // Chromatic aberration at the outer perimeter edges
            float distR = dist * (1.0 + u_chromaticAberration);
            float distB = dist * (1.0 - u_chromaticAberration);
            float flareR = exp(-distR / (u_glowRadius * 0.8)) * 0.35 * u_alpha;
            float flareB = exp(-distB / (u_glowRadius * 0.8)) * 0.35 * u_alpha;

            // Comet head has luminous pure core highlight
            float3 headCoreWhite = float3(1.0, 1.0, 1.0) * totalHeadBoost * core * 0.75;
            float3 finalRgb = edgeColor.rgb * intensity + headCoreWhite + float3(flareR, 0.0, flareB) * activeStreamer;

            float finalAlpha = clamp((intensity + totalHeadBoost * 0.4) * edgeColor.a, 0.0, 1.0);
            return half4(finalRgb * finalAlpha, finalAlpha);
        }
    """

    fun isSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun createRuntimeShader(): RuntimeShader? {
        return try {
            RuntimeShader(GLOW_SHADER_SRC)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to compile AGSL Glow Shader", e)
            null
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun updateShaderUniforms(
        shader: RuntimeShader,
        width: Float,
        height: Float,
        timeSeconds: Float,
        travelProgress: Float,
        strokeWidthPx: Float,
        glowRadiusPx: Float,
        cornerRadiusPx: Float,
        edgeInsetPx: Float,
        alpha: Float,
        audioBoost: Float,
        chromaticAberration: Float,
        colors: List<Color>,
        isDualBeam: Boolean
    ) {
        shader.setFloatUniform("u_resolution", width, height)
        shader.setFloatUniform("u_time", timeSeconds)
        shader.setFloatUniform("u_travelProgress", travelProgress.coerceIn(0f, 1f))
        shader.setFloatUniform("u_strokeWidth", strokeWidthPx)
        shader.setFloatUniform("u_glowRadius", glowRadiusPx)
        shader.setFloatUniform("u_cornerRadius", cornerRadiusPx)
        shader.setFloatUniform("u_edgeInset", edgeInsetPx)
        shader.setFloatUniform("u_alpha", alpha)
        shader.setFloatUniform("u_audioBoost", audioBoost)
        shader.setFloatUniform("u_chromaticAberration", chromaticAberration)
        shader.setFloatUniform("u_isDualBeam", if (isDualBeam) 1.0f else 0.0f)

        val c1 = colors.getOrNull(0) ?: Color(0xFFFF6D00)
        val c2 = colors.getOrNull(1) ?: Color(0xFFFF9E40)
        val c3 = colors.getOrNull(2) ?: Color(0xFFFFD199)
        val c4 = colors.getOrNull(3) ?: Color(0xFF7A1C00)

        shader.setColorUniform("u_color1", android.graphics.Color.valueOf(c1.red, c1.green, c1.blue, c1.alpha))
        shader.setColorUniform("u_color2", android.graphics.Color.valueOf(c2.red, c2.green, c2.blue, c2.alpha))
        shader.setColorUniform("u_color3", android.graphics.Color.valueOf(c3.red, c3.green, c3.blue, c3.alpha))
        shader.setColorUniform("u_color4", android.graphics.Color.valueOf(c4.red, c4.green, c4.blue, c4.alpha))
    }
}
