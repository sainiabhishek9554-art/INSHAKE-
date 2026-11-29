package com.example.system.max.testing

/**
 * Manual Test Matrix for MAX Reliability & Multi-OEM Verification.
 * Provides a structured checklist per OEM manufacturer and Android OS version.
 */
data class TestCaseItem(
    val id: String,
    val category: String,
    val description: String,
    val expectedOutcome: String,
    val status: TestStatus = TestStatus.NOT_TESTED
)

enum class TestStatus {
    PASSED,
    FAILED,
    BLOCKED,
    NOT_TESTED
}

data class OemTestMatrixGroup(
    val oemName: String, // Samsung, Xiaomi, Pixel
    val androidVersions: List<String>, // Android 12, Android 13, Android 14/15
    val testCases: List<TestCaseItem>
)

object MaxManualTestMatrix {

    fun generateFullMatrix(): List<OemTestMatrixGroup> {
        val standardChecklist = listOf(
            TestCaseItem(
                id = "B-01",
                category = "OEM Battery",
                description = "Launch OEM Autostart settings page directly from MAX onboarding flow.",
                expectedOutcome = "Correct OEM Autostart activity opens without ActivityNotFoundException."
            ),
            TestCaseItem(
                id = "B-02",
                category = "OEM Battery",
                description = "Set Battery Optimization to 'No Restrictions' / 'Don't Optimize'.",
                expectedOutcome = "App remains active in background after 30+ minutes of screen off."
            ),
            TestCaseItem(
                id = "B-03",
                category = "Service Recovery",
                description = "Force kill MAX Foreground Service or Accessibility Service from Settings -> Stop.",
                expectedOutcome = "High-priority notification is dispatched informing user with tap-to-restore action."
            ),
            TestCaseItem(
                id = "B-04",
                category = "Accessibility Fallback",
                description = "Execute screen tap on app with dynamic or missing View IDs.",
                expectedOutcome = "4-Tier lookup falls back to Text -> Description -> Bounds and successfully performs action."
            ),
            TestCaseItem(
                id = "B-05",
                category = "Resilience",
                description = "Trigger Doze Mode or Low Memory pressure via ADB or heavy background tasks.",
                expectedOutcome = "Process frees transient memory without crashing; voice state restored."
            )
        )

        return listOf(
            OemTestMatrixGroup(
                oemName = "Xiaomi / Poco / Redmi (MIUI / HyperOS)",
                androidVersions = listOf("Android 12", "Android 13", "Android 14", "Android 15"),
                testCases = standardChecklist
            ),
            OemTestMatrixGroup(
                oemName = "Samsung Galaxy (OneUI 4 / 5 / 6)",
                androidVersions = listOf("Android 12", "Android 13", "Android 14", "Android 15"),
                testCases = standardChecklist
            ),
            OemTestMatrixGroup(
                oemName = "Google Pixel (Stock Android)",
                androidVersions = listOf("Android 12", "Android 13", "Android 14", "Android 15"),
                testCases = standardChecklist
            )
        )
    }
}
