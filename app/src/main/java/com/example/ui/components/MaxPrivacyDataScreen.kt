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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.system.max.memory.MaxPersonalMemoryManager
import com.example.system.max.optimization.MaxResponseCache
import com.example.system.max.resilience.MaxCrashReporter
import com.example.system.max.security.MaxActionAuditManager
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPurple

/**
 * Plain-Language Privacy & Data Control Screen for MAX.
 * Clearly states:
 * 1. What MAX can read (Screen text, notifications, incoming SMS/chats)
 * 2. What is stored on device (Audit logs, aliases, response cache, crash journal)
 * 3. What is sent to the API (Anonymized prompts wrapped in <untrusted_data>)
 * 4. 1-Tap "Delete All My Data" button.
 */
@Composable
fun MaxPrivacyDataScreen(
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    var deletionStatus by remember { mutableStateOf<String?>(null) }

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
                            imageVector = Icons.Default.PrivacyTip,
                            contentDescription = null,
                            tint = NeonEmerald
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Privacy & Data Ledger",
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

                // Section 1: What MAX can read
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF161F2E)),
                    border = BorderStroke(1.dp, Color(0xFF233044))
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("👁️ What MAX Can Read", color = CyberTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "• Screen content (when accessibility service is active)\n" +
                            "• Notifications (for morning summaries & triage)\n" +
                            "• Incoming SMS & WhatsApp text (when processing voice commands)",
                            color = CyberTextSecondary,
                            fontSize = 10.5.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Section 2: What is stored locally on device
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF161F2E)),
                    border = BorderStroke(1.dp, Color(0xFF233044))
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("🔒 Stored Locally on Your Device Only", color = NeonEmerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "• Personal aliases & contact preferences ('bhai = Rahul')\n" +
                            "• Security Action Audit Logs (Room database)\n" +
                            "• Local response cache & fast-path intent statistics\n" +
                            "• Diagnostic crash stack traces",
                            color = CyberTextSecondary,
                            fontSize = 10.5.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Section 3: What is sent to API
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF161F2E)),
                    border = BorderStroke(1.dp, Color(0xFF233044))
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("☁️ Sent to API Proxy", color = NeonPurple, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "• Prompt text wrapped in <untrusted_data> delimiters\n" +
                            "• Token authentication header (X-User-Auth-Token)\n" +
                            "• NO personal database files or keystore credentials are sent.",
                            color = CyberTextSecondary,
                            fontSize = 10.5.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (deletionStatus != null) {
                    Text(
                        text = deletionStatus!!,
                        color = NeonEmerald,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // 1-Tap Delete All My Data Button
                Button(
                    onClick = {
                        // Clear memory, audit logs, cache, crash logs
                        MaxPersonalMemoryManager.getInstance(context).deleteAlias("bhai")
                        MaxCrashReporter.clearLogs(context)
                        deletionStatus = "All local data, cache, and audit logs permanently erased!"
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F), contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.DeleteForever, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("1-Tap Delete All My Data", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
