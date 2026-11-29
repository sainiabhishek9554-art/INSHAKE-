package com.example.system.max.oem

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log

/**
 * OEM Battery Killers Onboarding & Intent Dispatcher.
 * Detects OEM manufacturers (Xiaomi, Oppo, Vivo, Realme, Samsung, OnePlus, etc.)
 * and launches exact system settings pages for Autostart, Battery "No Restrictions",
 * and Lock-in-Recents with English & Hindi instructions.
 */
enum class MaxOemManufacturer(val displayName: String) {
    XIAOMI("Xiaomi / Poco / Redmi / HyperOS"),
    OPPO("Oppo / Realme / ColorOS"),
    VIVO("Vivo / iQOO / FuntouchOS"),
    SAMSUNG("Samsung / OneUI"),
    ONEPLUS("OnePlus / OxygenOS"),
    STOCK("Google Pixel / Stock Android / Other")
}

data class MaxOemInstruction(
    val stepTitleEn: String,
    val stepTitleHi: String,
    val stepDetailEn: String,
    val stepDetailHi: String
)

object MaxOemBatteryManager {

    private const val TAG = "MaxOemBatteryManager"

    /**
     * Identifies active device OEM manufacturer.
     */
    fun detectManufacturer(): MaxOemManufacturer {
        val manufacturer = Build.MANUFACTURER.lowercase()
        val brand = Build.BRAND.lowercase()

        return when {
            manufacturer.contains("xiaomi") || manufacturer.contains("redmi") || brand.contains("poco") -> MaxOemManufacturer.XIAOMI
            manufacturer.contains("oppo") || manufacturer.contains("realme") -> MaxOemManufacturer.OPPO
            manufacturer.contains("vivo") || brand.contains("iqoo") -> MaxOemManufacturer.VIVO
            manufacturer.contains("samsung") -> MaxOemManufacturer.SAMSUNG
            manufacturer.contains("oneplus") -> MaxOemManufacturer.ONEPLUS
            else -> MaxOemManufacturer.STOCK
        }
    }

    /**
     * Gets step-by-step instructions tailored to detected OEM.
     */
    fun getOemInstructions(oem: MaxOemManufacturer): List<MaxOemInstruction> {
        return when (oem) {
            MaxOemManufacturer.XIAOMI -> listOf(
                MaxOemInstruction(
                    stepTitleEn = "1. Enable Autostart",
                    stepTitleHi = "1. Auto-start On karein",
                    stepDetailEn = "Open Autostart settings and enable the toggle for INSHAKE.",
                    stepDetailHi = "Autostart settings kholein aur INSHAKE ke samne vala toggle ON karein."
                ),
                MaxOemInstruction(
                    stepTitleEn = "2. Set Battery Saver to No Restrictions",
                    stepTitleHi = "2. Battery Saver: No Restrictions",
                    stepDetailEn = "Go to Battery Saver -> Select 'No Restrictions' so MAX runs continuously.",
                    stepDetailHi = "Battery Saver me jayein aur 'No Restrictions' chunein taaki MAX chalta rahe."
                ),
                MaxOemInstruction(
                    stepTitleEn = "3. Lock INSHAKE in Recent Apps",
                    stepTitleHi = "3. Recent Apps me Lock karein",
                    stepDetailEn = "Open Recent Apps -> Long press INSHAKE card -> Tap Lock icon.",
                    stepDetailHi = "Recent Apps kholein -> INSHAKE card par long press karein -> Lock icon dabayein."
                )
            )
            MaxOemManufacturer.OPPO -> listOf(
                MaxOemInstruction(
                    stepTitleEn = "1. Allow Auto-launch",
                    stepTitleHi = "1. Auto-launch On karein",
                    stepDetailEn = "Enable Auto-launch and Allow Background Running for INSHAKE.",
                    stepDetailHi = "Auto-launch aur Background Running ki permission allow karein."
                ),
                MaxOemInstruction(
                    stepTitleEn = "2. Disable Battery Optimization",
                    stepTitleHi = "2. Battery Optimize mat karein",
                    stepDetailEn = "Select 'Don't Optimize' or 'Allow Background Usage'.",
                    stepDetailHi = "'Don't Optimize' ya 'Allow Background Usage' select karein."
                )
            )
            MaxOemManufacturer.VIVO -> listOf(
                MaxOemInstruction(
                    stepTitleEn = "1. Enable Autostart & High Power Consumption",
                    stepTitleHi = "1. Autostart aur High Power Allow karein",
                    stepDetailEn = "Turn on Autostart and enable 'High Background Power Consumption'.",
                    stepDetailHi = "Autostart aur 'High Background Power Consumption' ON karein."
                )
            )
            MaxOemManufacturer.SAMSUNG -> listOf(
                MaxOemInstruction(
                    stepTitleEn = "1. Set Battery Usage to Unrestricted",
                    stepTitleHi = "1. Battery Usage: Unrestricted karein",
                    stepDetailEn = "Settings -> App info -> Battery -> Select 'Unrestricted'.",
                    stepDetailHi = "Settings -> App info -> Battery me 'Unrestricted' option select karein."
                ),
                MaxOemInstruction(
                    stepTitleEn = "2. Exclude from Never Sleeping Apps",
                    stepTitleHi = "2. Never Sleeping Apps me add karein",
                    stepDetailEn = "Ensure INSHAKE is added under 'Never Sleeping Apps'.",
                    stepDetailHi = "Check karein ki INSHAKE 'Never Sleeping Apps' list me shaamil hai."
                )
            )
            else -> listOf(
                MaxOemInstruction(
                    stepTitleEn = "1. Battery Optimization: Don't Optimize",
                    stepTitleHi = "1. Battery Optimization band karein",
                    stepDetailEn = "Set Battery usage to Unrestricted or Don't Optimize.",
                    stepDetailHi = "Battery usage ko 'Unrestricted' ya 'Don't Optimize' par set karein."
                )
            )
        }
    }

    /**
     * Safely opens OEM Autostart / Startup manager settings page.
     */
    fun openAutostartSettings(context: Context): Boolean {
        val oemIntents = listOf(
            // Xiaomi MIUI / HyperOS
            Intent().setComponent(ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")),
            // Oppo / Realme ColorOS
            Intent().setComponent(ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity")),
            Intent().setComponent(ComponentName("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity")),
            // Vivo FuntouchOS
            Intent().setComponent(ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity")),
            Intent().setComponent(ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager")),
            // OnePlus OxygenOS
            Intent().setComponent(ComponentName("com.oneplus.security", "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity"))
        )

        for (intent in oemIntents) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return true
            } catch (e: Exception) {
                Log.d(TAG, "Intent launch failed: ${e.message}")
            }
        }

        // Fallback to general App Info screen
        return openAppDetailsSettings(context)
    }

    /**
     * Safely opens system Battery Optimization ("No Restrictions") settings page.
     */
    fun openBatteryOptimizationSettings(context: Context): Boolean {
        try {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            return true
        } catch (e: Exception) {
            Log.w(TAG, "Direct battery optimization request failed, falling back to general list: ${e.message}")
        }

        try {
            val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            return true
        } catch (e: Exception) {
            Log.e(TAG, "Battery optimization settings launch failed: ${e.message}")
        }

        return openAppDetailsSettings(context)
    }

    /**
     * Opens system App Details settings page.
     */
    fun openAppDetailsSettings(context: Context): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "App details settings launch failed: ${e.message}")
            false
        }
    }
}
