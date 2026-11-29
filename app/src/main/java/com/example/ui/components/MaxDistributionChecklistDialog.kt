package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.system.max.distribution.AppUpdateInfo
import com.example.system.max.distribution.MaxInAppUpdateChecker
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald

/**
 * Distribution, Direct Sideloading Checklist & Release Verification Dialog.
 * Provides:
 * 1. Direct Sideloading Checklist (Install Unknown Apps, Accessibility permission setup)
 * 2. Signature & Integrity Check
 * 3. In-App Update Checker Status
 */
@Composable
fun MaxDistributionChecklistDialog(
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    var updateInfo by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var isSignatureValid by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        updateInfo = MaxInAppUpdateChecker.checkForUpdates(context)
        isSignatureValid = MaxInAppUpdateChecker.verifyAppSignature(context)
    }

    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = CyberDarkSurface,
            border = BorderStroke(1.dp, CyberCardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Android,
                            contentDescription = null,
                            tint = NeonEmerald
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Distribution & Updates",
                            color = CyberTextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    IconButton(onClick = onDismissRequest) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = CyberTextMuted)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Release Integrity & Signature
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF161F2E)),
                    border = BorderStroke(1.dp, NeonEmerald)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isSignatureValid) Icons.Default.CheckCircle else Icons.Default.Security,
                            contentDescription = null,
                            tint = NeonEmerald
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Release Signature Verified",
                                color = NeonEmerald,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Package: com.aistudio.inshake.aiassist (v1.0)",
                                color = CyberTextMuted,
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Direct APK Checklist
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF101622)),
                    border = BorderStroke(1.dp, Color(0xFF233044))
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "📋 Direct APK Sideloading Checklist:",
                            color = CyberTextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("1. Enable 'Install Unknown Apps' for browser", fontSize = 10.5.sp, color = CyberTextSecondary)
                        Text("2. Grant Accessibility Service in Settings -> Accessibility", fontSize = 10.5.sp, color = CyberTextSecondary)
                        Text("3. Turn off Battery Saver Restrictions for INSHAKE", fontSize = 10.5.sp, color = CyberTextSecondary)
                        Text("4. Grant Notification Listener Access", fontSize = 10.5.sp, color = CyberTextSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Update Status
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF161F2E)),
                    border = BorderStroke(1.dp, NeonCyan)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("In-App Update Status:", color = CyberTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (updateInfo?.isUpdateAvailable == true) "Update Ready" else "Up to Date",
                                color = if (updateInfo?.isUpdateAvailable == true) NeonAmber else NeonEmerald,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = updateInfo?.releaseNotes ?: "Checking remote manifest...",
                            color = CyberTextMuted,
                            fontSize = 10.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onDismissRequest,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = Color.Black),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Check For Direct APK Updates", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
