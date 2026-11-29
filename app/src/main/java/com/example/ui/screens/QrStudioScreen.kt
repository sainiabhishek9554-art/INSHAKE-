package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ContactPage
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system.QrCodeHelper
import com.example.ui.InshakeViewModel
import com.example.ui.components.CyberCard
import com.example.ui.components.NeonBadge
import com.example.ui.theme.CyberBlack
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberCardSurface
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPurple

@Composable
fun QrStudioScreen(
    viewModel: InshakeViewModel,
    modifier: Modifier = Modifier
) {
    var qrPayload by remember { mutableStateOf("https://inshake.ai/sovereign-core") }
    var qrCategory by remember { mutableStateOf("URL") } // URL, UPI, WIFI, TEXT, CONTACT

    val qrBitmap = remember(qrPayload) {
        QrCodeHelper.generateStyledQrBitmap(qrPayload.ifBlank { "INSHAKE-EMPTY" })
    }

    val qrCategories = listOf(
        "URL" to Icons.Default.Language,
        "UPI Pay" to Icons.Default.AccountBalanceWallet,
        "Wi-Fi" to Icons.Default.Wifi,
        "Text" to Icons.Default.TextFields,
        "Contact" to Icons.Default.ContactPage
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBlack)
    ) {
        // Header
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = CyberDarkSurface,
            border = androidx.compose.foundation.BorderStroke(1.dp, CyberCardBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.QrCodeScanner,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "QR CODE & MATRIX STUDIO",
                        color = NeonCyan,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp
                    )
                }
                Text(
                    text = "Generate and encode encrypted cyber QR matrix patterns for instant sharing.",
                    color = CyberTextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // Category Chips
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(qrCategories) { (cat, icon) ->
                        val isSelected = cat == qrCategory
                        Surface(
                            modifier = Modifier
                                .testTag("qr_cat_$cat")
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    qrCategory = cat
                                    qrPayload = when (cat) {
                                        "UPI Pay" -> "upi://pay?pa=abhisheksaini@upi&pn=Abhishek%20Saini&cu=INR"
                                        "Wi-Fi" -> "WIFI:T:WPA;S:INSHAKE-5G;P:CyberShield2025;;"
                                        "Contact" -> "MECARD:N:Abhishek Saini;TEL:+919876543210;EMAIL:abhishek@inshake.ai;;"
                                        "Text" -> "INSHAKE Sovereign AI Assistant Matrix"
                                        else -> "https://inshake.ai/sovereign-core"
                                    }
                                },
                            color = if (isSelected) NeonCyan.copy(alpha = 0.2f) else CyberCardSurface,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSelected) NeonCyan else CyberCardBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(icon, contentDescription = null, tint = if (isSelected) NeonCyan else CyberTextSecondary, modifier = Modifier.size(14.dp))
                                Text(
                                    text = cat,
                                    color = if (isSelected) NeonCyan else CyberTextPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }

            // QR Code Cyber Matrix Canvas
            item {
                CyberCard(
                    borderColor = NeonCyan.copy(alpha = 0.6f),
                    glowColor = NeonCyan.copy(alpha = 0.12f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        NeonBadge("CYBER ENCODED QR MATRIX", color = NeonCyan)

                        // QR Matrix Frame
                        Surface(
                            modifier = Modifier
                                .size(240.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(2.dp, NeonCyan, RoundedCornerShape(16.dp)),
                            color = Color(0xFF0C1322)
                        ) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Generated QR Code",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(14.dp)
                            )
                        }

                        Text(
                            text = "Payload: $qrPayload",
                            color = CyberTextSecondary,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 2
                        )
                    }
                }
            }

            // Payload Input
            item {
                OutlinedTextField(
                    value = qrPayload,
                    onValueChange = { qrPayload = it },
                    label = { Text("QR Code Content / Payload", color = NeonCyan, fontSize = 11.sp) },
                    modifier = Modifier
                        .testTag("qr_payload_input")
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = CyberCardBorder,
                        focusedContainerColor = CyberCardSurface,
                        unfocusedContainerColor = CyberCardSurface,
                        focusedTextColor = CyberTextPrimary,
                        unfocusedTextColor = CyberTextPrimary
                    )
                )
            }

            // Share & Broadcast Action
            item {
                Button(
                    onClick = {
                        viewModel.phoneController.hapticTick()
                        viewModel.handleUserMessage("I generated a QR code with content: $qrPayload")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        tint = CyberBlack,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("SHARE & BROADCAST QR", color = CyberBlack, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
