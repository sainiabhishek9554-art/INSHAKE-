package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.CommandCenterRepository
import com.example.data.repository.HackerDeckRepository
import com.example.data.repository.LanguageRepository
import com.example.system.PhoneSystemController
import com.example.system.QrCodeHelper
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun verifyAppName() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("INSHAKE", appName)
    }

    @Test
    fun verifyDialectLanguagesLoaded() {
        val languages = LanguageRepository.supportedLanguages
        assertTrue(languages.isNotEmpty())
        val haryanvi = languages.find { it.id == "haryanvi" }
        assertNotNull(haryanvi)
        assertTrue(haryanvi!!.commonSlangs.isNotEmpty())

        val punjabi = languages.find { it.id == "punjabi" }
        assertNotNull(punjabi)

        val upHindi = languages.find { it.id == "up_hindi" }
        assertNotNull(upHindi)

        val bhojpuri = languages.find { it.id == "bhojpuri" }
        assertNotNull(bhojpuri)
    }

    @Test
    fun verifyPhoneControllerAndStatus() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val controller = PhoneSystemController(app)
        val status = controller.getPhoneStatus()
        assertNotNull(status)
        assertTrue(status.batteryLevel in 0..100)
        assertNotNull(status.ipAddress)
    }

    @Test
    fun verifyQrGeneration() {
        val bitmap = QrCodeHelper.generateStyledQrBitmap("https://inshake.ai")
        assertNotNull(bitmap)
        assertEquals(512, bitmap.width)
        assertEquals(512, bitmap.height)
    }

    @Test
    fun verifyHackerDeckScan() {
        val diag = HackerDeckRepository.scanNetwork("192.168.1.105")
        assertNotNull(diag)
        assertEquals("192.168.1.105", diag.ipAddress)
        assertTrue(diag.openPorts.isNotEmpty())
    }

    @Test
    fun verifyCommandCenterNews() = runBlocking {
        val indiaNews = CommandCenterRepository.getNewsForCountry("India")
        assertTrue(indiaNews.isNotEmpty())
        assertTrue(CommandCenterRepository.liveCurrencies.isNotEmpty())
        assertTrue(CommandCenterRepository.stateAndCountryRegionalData.isNotEmpty())
    }

    @Test
    fun verifySystemTelemetryManager() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val telemetry = com.example.data.telemetry.SystemTelemetryManager(app)
        val cpu = telemetry.cpuTelemetry.value
        assertNotNull(cpu)
        assertTrue(cpu.coreUsages.isNotEmpty())

        val mem = telemetry.memoryTelemetry.value
        assertNotNull(mem)
        assertTrue(mem.systemTotalRamMb > 0)

        val net = telemetry.networkTelemetry.value
        assertNotNull(net)
        assertNotNull(net.ipAddress)

        // Test terminal command execution
        telemetry.executeTerminalCommand("sysinfo")
        val logs = telemetry.terminalLogs.value
        assertTrue(logs.isNotEmpty())
    }

    @Test
    fun verifyFloatingTelemetryHud() {
        val themes = com.example.ui.components.NeonGlowTheme.values()
        assertTrue(themes.isNotEmpty())
        assertEquals(4, themes.size)

        val modes = com.example.ui.components.HudDisplayMode.values()
        assertTrue(modes.contains(com.example.ui.components.HudDisplayMode.PILL))
        assertTrue(modes.contains(com.example.ui.components.HudDisplayMode.COMPACT))
        assertTrue(modes.contains(com.example.ui.components.HudDisplayMode.EXPANDED))

        val categories = com.example.ui.components.TelemetryCategory.values()
        assertTrue(categories.contains(com.example.ui.components.TelemetryCategory.SYSTEM_STATUS))
        assertTrue(categories.contains(com.example.ui.components.TelemetryCategory.NETWORK_LATENCY))
        assertTrue(categories.contains(com.example.ui.components.TelemetryCategory.AI_PROCESSING_LOAD))

        val app = ApplicationProvider.getApplicationContext<Application>()
        val telemetry = com.example.data.telemetry.SystemTelemetryManager(app)
        val ai = telemetry.aiTelemetry.value
        assertNotNull(ai)
        assertTrue(ai.npuLoadPercent > 0f)
        assertTrue(ai.tokenThroughputToksPerSec > 0f)
    }
}
