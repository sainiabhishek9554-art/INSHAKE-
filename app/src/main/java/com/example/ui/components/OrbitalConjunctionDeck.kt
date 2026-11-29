package com.example.ui.components

import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CrisisAlert
import androidx.compose.material.icons.filled.Dangerous
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system.satellite.ConjunctionEvent
import com.example.system.satellite.ConjunctionSeverity
import com.example.system.satellite.OrbitalConjunctionEngine
import com.example.ui.InshakeViewModel
import com.example.ui.theme.CyberBlack
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import java.util.Locale

@Composable
fun OrbitalConjunctionDeck(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val conjunctions by OrbitalConjunctionEngine.conjunctionEvents.collectAsState()
    val asatState by OrbitalConjunctionEngine.asatState.collectAsState()
    val maneuverFeedback by OrbitalConjunctionEngine.camManeuverExecuted.collectAsState()

    var selectedEvent by remember { mutableStateOf<ConjunctionEvent?>(null) }
    val activeSelection = selectedEvent ?: conjunctions.firstOrNull()

    val infiniteTransition = rememberInfiniteTransition(label = "pulse_hazard")
    val hazardAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hazard_pulse"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("orbital_conjunction_deck"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. CARA MASTER OVERVIEW HEADER
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = if (asatState.isSimulationActive) Color(0xFF2E090F) else CyberDarkSurface,
            border = BorderStroke(1.5.dp, if (asatState.isSimulationActive) NeonCoral.copy(alpha = hazardAlpha) else CyberCardBorder)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(if (asatState.isSimulationActive) NeonCoral else NeonEmerald)
                        )
                        Text(
                            text = if (asatState.isSimulationActive) "💥 ASAT KINETIC BREAKUP ACTIVE" else "🛸 CARA ORBITAL CONJUNCTION RADAR",
                            color = if (asatState.isSimulationActive) NeonCoral else NeonCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Button(
                        onClick = {
                            viewModel.phoneController.hapticTick()
                            val report = OrbitalConjunctionEngine.exportCdmReport()
                            clipboard.setText(AnnotatedString(report))
                            Toast.makeText(context, "CDM Report copied to clipboard", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCyan.copy(alpha = 0.15f),
                            contentColor = NeonCyan
                        ),
                        border = BorderStroke(1.dp, NeonCyan),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("EXPORT CDM", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                }

                Text(
                    text = if (asatState.isSimulationActive) {
                        "Direct-ascent kinetic ASAT missile intercept confirmed. Target fragmented into ${asatState.generatedFragmentsCount} radar-tracked orbital debris pieces across ${asatState.affectedOrbitalPlanes} low-Earth orbital planes."
                    } else {
                        "Monitoring 18-spacecraft constellation against NORAD radar space debris catalog. Covariance ellipsoid & collision probability computed continuously."
                    },
                    color = CyberTextSecondary,
                    fontSize = 9.5.sp,
                    fontFamily = FontFamily.Monospace,
                    lineHeight = 13.sp
                )

                if (maneuverFeedback != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(6.dp),
                        color = NeonEmerald.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, NeonEmerald)
                    ) {
                        Text(
                            text = maneuverFeedback!!,
                            color = NeonEmerald,
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
            }
        }

        // 2. ENCOUNTER GEOMETRY & 2D COVARIANCE ELLIPSOID
        if (activeSelection != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = CyberDarkSurface,
                border = BorderStroke(1.dp, CyberCardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🎯 ENCOUNTER MISS GEOMETRY: ${activeSelection.id}",
                            color = NeonAmber,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "TCA in ${activeSelection.timeToClosestApproachSec / 60}m ${activeSelection.timeToClosestApproachSec % 60}s",
                            color = NeonCoral,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    // Interactive Canvas showing Primary Sat, Chaser Debris, and Covariance Ellipse
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(CyberBlack)
                            .border(BorderStroke(1.dp, CyberCardBorder), RoundedCornerShape(8.dp))
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val centerX = size.width / 2f
                            val centerY = size.height / 2f

                            // Draw reference grid
                            drawLine(Color(0xFF1E293B), Offset(0f, centerY), Offset(size.width, centerY), 1.dp.toPx())
                            drawLine(Color(0xFF1E293B), Offset(centerX, 0f), Offset(centerX, size.height), 1.dp.toPx())

                            // Covariance 1-sigma & 3-sigma ellipses
                            drawOval(
                                color = NeonAmber.copy(alpha = 0.25f),
                                topLeft = Offset(centerX - 85.dp.toPx(), centerY - 45.dp.toPx()),
                                size = androidx.compose.ui.geometry.Size(170.dp.toPx(), 90.dp.toPx()),
                                style = Stroke(
                                    width = 1.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                                )
                            )

                            // Primary Satellite (Center, Cyan dot)
                            drawCircle(color = NeonCyan, radius = 6.dp.toPx(), center = Offset(centerX, centerY))

                            // Chaser Debris Offset based on miss distance
                            val normDist = (activeSelection.missDistanceMeters / 1500f).coerceIn(0.15f, 0.85f)
                            val chaserX = centerX + normDist * 80.dp.toPx()
                            val chaserY = centerY - normDist * 35.dp.toPx()

                            // Relative vector line
                            drawLine(
                                color = NeonCoral.copy(alpha = 0.6f),
                                start = Offset(centerX, centerY),
                                end = Offset(chaserX, chaserY),
                                strokeWidth = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                            )

                            // Secondary Debris (Red circle)
                            drawCircle(
                                color = NeonCoral,
                                radius = 5.dp.toPx(),
                                center = Offset(chaserX, chaserY)
                            )
                        }

                        // Overlay labels inside canvas
                        Text(
                            text = "PRIMARY: ${activeSelection.primaryTargetName}",
                            color = NeonCyan,
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(6.dp)
                        )
                        Text(
                            text = "CHASER: ${activeSelection.secondaryChaserName}",
                            color = NeonCoral,
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                        )
                    }

                    // Key Encounter Parameters
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(6.dp),
                            color = CyberBlack,
                            border = BorderStroke(1.dp, CyberCardBorder)
                        ) {
                            Column(modifier = Modifier.padding(6.dp)) {
                                Text("MISS DISTANCE", color = CyberTextSecondary, fontSize = 7.5.sp, fontFamily = FontFamily.Monospace)
                                Text("${String.format(Locale.US, "%.0f", activeSelection.missDistanceMeters)} m", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                Text("Rad: ${activeSelection.radialMissM}m", color = CyberTextSecondary, fontSize = 7.sp, fontFamily = FontFamily.Monospace)
                            }
                        }

                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(6.dp),
                            color = CyberBlack,
                            border = BorderStroke(1.dp, CyberCardBorder)
                        ) {
                            Column(modifier = Modifier.padding(6.dp)) {
                                Text("COLLISION PROB (Pc)", color = CyberTextSecondary, fontSize = 7.5.sp, fontFamily = FontFamily.Monospace)
                                Text("${activeSelection.collisionProbabilityPc}", color = if (activeSelection.collisionProbabilityPc > 1e-4) NeonCoral else NeonEmerald, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                Text("Rel V: ${activeSelection.relativeVelocityKmS} km/s", color = CyberTextSecondary, fontSize = 7.sp, fontFamily = FontFamily.Monospace)
                            }
                        }

                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(6.dp),
                            color = CyberBlack,
                            border = BorderStroke(1.dp, CyberCardBorder)
                        ) {
                            Column(modifier = Modifier.padding(6.dp)) {
                                Text("SEVERITY", color = CyberTextSecondary, fontSize = 7.5.sp, fontFamily = FontFamily.Monospace)
                                Text(activeSelection.severity.label, color = Color(activeSelection.severity.colorHex), fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                Text("Hard Body: ${activeSelection.combinedHardBodyRadiusM}m", color = CyberTextSecondary, fontSize = 7.sp, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }

                    // Thruster CAM Burn Control
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                viewModel.phoneController.hapticTick()
                                OrbitalConjunctionEngine.executeCollisionAvoidanceManeuver(activeSelection.id)
                                Toast.makeText(context, "Maneuver Executed: ΔV = ${activeSelection.recommendedBurnDeltaVMps} m/s", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (activeSelection.severity == ConjunctionSeverity.RED_CRITICAL_CAM) NeonCoral else NeonCyan.copy(alpha = 0.2f),
                                contentColor = if (activeSelection.severity == ConjunctionSeverity.RED_CRITICAL_CAM) Color.Black else NeonCyan
                            ),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "EXECUTE CAM BURN (${activeSelection.recommendedBurnDeltaVMps} m/s)",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }

        // 3. TRACKED CONJUNCTION FEED & ASAT SIMULATOR TOGGLE
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = CyberDarkSurface,
            border = BorderStroke(1.dp, CyberCardBorder)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🛰️ ACTIVE CONJUNCTION DATA MESSAGES (CDMs)",
                        color = NeonCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    Button(
                        onClick = {
                            viewModel.phoneController.hapticTick()
                            if (asatState.isSimulationActive) {
                                OrbitalConjunctionEngine.clearAsatSimulation()
                                Toast.makeText(context, "ASAT drill reset", Toast.LENGTH_SHORT).show()
                            } else {
                                OrbitalConjunctionEngine.triggerAsatBreakupSimulation()
                                Toast.makeText(context, "Simulating kinetic ASAT missile intercept", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (asatState.isSimulationActive) NeonEmerald.copy(alpha = 0.2f) else NeonCoral.copy(alpha = 0.2f),
                            contentColor = if (asatState.isSimulationActive) NeonEmerald else NeonCoral
                        ),
                        border = BorderStroke(1.dp, if (asatState.isSimulationActive) NeonEmerald else NeonCoral),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(
                            text = if (asatState.isSimulationActive) "RESET DRILL" else "SIMULATE ASAT KILL",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                conjunctions.forEach { ev ->
                    val isSelected = ev.id == activeSelection?.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                viewModel.phoneController.hapticTick()
                                selectedEvent = ev
                            },
                        shape = RoundedCornerShape(6.dp),
                        color = if (isSelected) Color(0xFF162438) else CyberBlack,
                        border = BorderStroke(1.dp, if (isSelected) NeonCyan else CyberCardBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(ev.severity.colorHex))
                                    )
                                    Text(
                                        text = "${ev.primaryTargetName} ✕ ${ev.secondaryChaserName}",
                                        color = CyberTextPrimary,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                                Text(
                                    text = "Miss: ${String.format(Locale.US, "%.0f", ev.missDistanceMeters)}m | Rel V: ${ev.relativeVelocityKmS} km/s | TCA: ${ev.timeToClosestApproachSec / 60}m",
                                    color = CyberTextSecondary,
                                    fontSize = 8.5.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }

                            Text(
                                text = ev.severity.label,
                                color = Color(ev.severity.colorHex),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }
    }
}
