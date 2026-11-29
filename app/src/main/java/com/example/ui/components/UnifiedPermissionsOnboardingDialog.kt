package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.system.AppUsageManager
import com.example.system.InshakeSettingsController
import com.example.system.PermissionBroker

data class ProtectedPermissionItem(
    val id: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val isGranted: Boolean,
    val onGrantClick: (Context) -> Unit
)

@Composable
fun UnifiedPermissionsOnboardingDialog(
    onDismiss: () -> Unit,
    onAllPermissionsConfigured: () -> Unit = onDismiss
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var usageStatsGranted by remember { mutableStateOf(false) }
    var writeSettingsGranted by remember { mutableStateOf(false) }
    var notifListenerGranted by remember { mutableStateOf(false) }
    var accessibilityGranted by remember { mutableStateOf(false) }
    var dndGranted by remember { mutableStateOf(false) }
    var overlayGranted by remember { mutableStateOf(false) }

    fun refreshPermissions() {
        usageStatsGranted = AppUsageManager.hasUsageStatsPermission(context)
        writeSettingsGranted = InshakeSettingsController.canWriteSystemSettings(context)
        notifListenerGranted = PermissionBroker.isNotificationListenerEnabled(context)
        accessibilityGranted = PermissionBroker.isAccessibilityServiceEnabled(context)
        dndGranted = InshakeSettingsController.isDndAccessGranted(context)
        overlayGranted = PermissionBroker.canDrawOverlays(context)
    }

    LaunchedEffect(Unit) {
        refreshPermissions()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val permissionsList = listOf(
        ProtectedPermissionItem(
            id = "usage_stats",
            title = "Usage Access",
            description = "Unlocks screen time breakdown, app usage metrics, and focus mode blocks.",
            icon = Icons.Default.HourglassBottom,
            isGranted = usageStatsGranted,
            onGrantClick = { ctx -> AppUsageManager.openUsageAccessSettings(ctx) }
        ),
        ProtectedPermissionItem(
            id = "write_settings",
            title = "Write System Settings",
            description = "Unlocks scheduled brightness curves, night dimming, and auto-rotate controls.",
            icon = Icons.Default.BrightnessMedium,
            isGranted = writeSettingsGranted,
            onGrantClick = { ctx -> InshakeSettingsController.openWriteSettingsPermission(ctx) }
        ),
        ProtectedPermissionItem(
            id = "notification_listener",
            title = "Notification Access",
            description = "Unlocks missed message summarization, urgent OTP alerts, and auto-clearing spam.",
            icon = Icons.Default.NotificationsActive,
            isGranted = notifListenerGranted,
            onGrantClick = { ctx ->
                try {
                    val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    ctx.startActivity(intent)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        ),
        ProtectedPermissionItem(
            id = "accessibility_service",
            title = "Accessibility Copilot",
            description = "Unlocks instant blocked app interception, focus interstitials, and global navigation.",
            icon = Icons.Default.AccessibilityNew,
            isGranted = accessibilityGranted,
            onGrantClick = { ctx ->
                try {
                    val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    ctx.startActivity(intent)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        ),
        ProtectedPermissionItem(
            id = "dnd_access",
            title = "Do Not Disturb Policy",
            description = "Unlocks scheduled quiet hours and automated DND windows with contact exceptions.",
            icon = Icons.Default.DoNotDisturbOn,
            isGranted = dndGranted,
            onGrantClick = { ctx -> InshakeSettingsController.openDndAccessSettings(ctx) }
        ),
        ProtectedPermissionItem(
            id = "overlay_window",
            title = "Display Over Other Apps",
            description = "Unlocks the floating AI HUD orb and full-screen focus interstitials.",
            icon = Icons.Default.Layers,
            isGranted = overlayGranted,
            onGrantClick = { ctx ->
                try {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${ctx.packageName}")
                    ).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    ctx.startActivity(intent)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        )
    )

    val grantedCount = permissionsList.count { it.isGranted }
    val totalCount = permissionsList.size

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .clip(RoundedCornerShape(24.dp))
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF00F0FF), Color(0xFF7000FF))
                    ),
                    shape = RoundedCornerShape(24.dp)
                )
                .testTag("unified_permissions_dialog"),
            color = Color(0xFF070B14)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF00F0FF).copy(alpha = 0.15f))
                                .border(1.dp, Color(0xFF00F0FF), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = Color(0xFF00F0FF),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "SYSTEM INTEGRATIONS",
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = Color(0xFF00F0FF),
                                letterSpacing = 2.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Unified Permissions Hub",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    IconButton(onClick = { refreshPermissions() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            tint = Color(0xFF00F0FF)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Progress Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0F172A))
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Granted: $grantedCount of $totalCount permissions",
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace,
                            color = if (grantedCount == totalCount) Color(0xFF00E676) else Color(0xFFFFB800),
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${(grantedCount * 100) / totalCount}% Active",
                            fontSize = 12.sp,
                            color = Color(0xFF90A4AE),
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Permission Items List
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(permissionsList, key = { it.id }) { item ->
                        PermissionHubItemCard(item = item, context = context)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Action Footer
                Button(
                    onClick = {
                        onAllPermissionsConfigured()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("permissions_hub_continue_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF00F0FF),
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (grantedCount == totalCount) "ALL CAPABILITIES ACTIVE • DONE" else "CONTINUE TO INSHAKE",
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
fun PermissionHubItemCard(
    item: ProtectedPermissionItem,
    context: Context
) {
    val cardBg = if (item.isGranted) Color(0xFF0D1B2A) else Color(0xFF131D2E)
    val borderColor = if (item.isGranted) Color(0xFF00E676).copy(alpha = 0.4f) else Color(0xFFFFB800).copy(alpha = 0.4f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(cardBg)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (item.isGranted) Color(0xFF00E676).copy(alpha = 0.15f)
                        else Color(0xFFFFB800).copy(alpha = 0.15f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = if (item.isGranted) Color(0xFF00E676) else Color(0xFFFFB800),
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    if (item.isGranted) {
                        Text(
                            text = "ACTIVE",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF00E676),
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.description,
                    fontSize = 12.sp,
                    color = Color(0xFFB0BEC5),
                    lineHeight = 16.sp
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            if (item.isGranted) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Granted",
                    tint = Color(0xFF00E676),
                    modifier = Modifier.size(24.dp)
                )
            } else {
                Button(
                    onClick = { item.onGrantClick(context) },
                    modifier = Modifier
                        .height(36.dp)
                        .testTag("grant_permission_${item.id}"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFFB800),
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "GRANT",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
