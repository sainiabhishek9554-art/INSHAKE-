package com.example.system

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.InshakeTheme

/**
 * AppBlockInterstitialActivity: Shown over screen when user opens a blocked app during focus hours.
 */
class AppBlockInterstitialActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val appName = intent.getStringExtra("EXTRA_APP_NAME") ?: "This App"
        val packageName = intent.getStringExtra("EXTRA_PACKAGE_NAME") ?: ""
        val remainingMinutes = intent.getLongExtra("EXTRA_REMAINING_MINUTES", 30L)
        val isFocusMode = intent.getBooleanExtra("EXTRA_IS_FOCUS_MODE", false)

        setContent {
            InshakeTheme {
                AppBlockInterstitialScreen(
                    appName = appName,
                    packageName = packageName,
                    remainingMinutes = remainingMinutes,
                    isFocusMode = isFocusMode,
                    onUnblockClicked = {
                        if (packageName.isNotBlank()) {
                            AppUsageManager.unblockApp(this, packageName)
                        } else {
                            AppUsageManager.stopFocusMode()
                        }
                        finish()
                    },
                    onReturnHomeClicked = {
                        InshakeAccessibilityService.performGlobalHome()
                        finish()
                    }
                )
            }
        }
    }
}

@Composable
fun AppBlockInterstitialScreen(
    appName: String,
    packageName: String,
    remainingMinutes: Long,
    isFocusMode: Boolean,
    onUnblockClicked: () -> Unit,
    onReturnHomeClicked: () -> Unit
) {
    val cyberDark = Color(0xFF070B14)
    val neonAmber = Color(0xFFFFB800)
    val cyanAccent = Color(0xFF00F0FF)

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("app_block_interstitial_screen"),
        color = cyberDark
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF0E1626))
                    .border(
                        width = 1.5.dp,
                        brush = Brush.horizontalGradient(listOf(neonAmber, cyanAccent)),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Header Icon
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(neonAmber.copy(alpha = 0.15f))
                        .border(1.dp, neonAmber, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isFocusMode) Icons.Default.Shield else Icons.Default.Lock,
                        contentDescription = "Blocked App Icon",
                        tint = neonAmber,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = if (isFocusMode) "FOCUS MODE ACTIVE" else "APP PAUSED BY INSHAKE",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = neonAmber,
                    letterSpacing = 2.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = appName,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.HourglassTop,
                        contentDescription = null,
                        tint = cyanAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "$remainingMinutes minutes remaining in block session",
                        fontSize = 14.sp,
                        color = cyanAccent,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Take a breath. You scheduled this quiet window to stay focused and present.",
                    fontSize = 14.sp,
                    color = Color(0xFF90A4AE),
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(28.dp))

                // Actions
                Button(
                    onClick = onReturnHomeClicked,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("app_block_return_home_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cyanAccent,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = "GO TO HOME SCREEN",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        letterSpacing = 1.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = onUnblockClicked,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("app_block_early_unblock_button"),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color(0xFFFF8A80)
                    ),
                    border = ButtonDefaults.outlinedButtonBorder.copy(
                        brush = Brush.horizontalGradient(listOf(Color(0xFFFF8A80), Color(0xFFFF5252)))
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LockOpen,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "UNBLOCK NOW",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
