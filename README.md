INSHAKE
An autonomous personal AI assistant Android application built with Kotlin and Jetpack Compose (Material 3). INSHAKE combines low-latency conversational AI, voice interaction, on-device automation, developer tooling, vision/media studios, and system telemetry modules in a single workspace.
Core Modules & Features
1. AI Brain, Voice & Fast-Path Execution
Chat & Voice Console (ChatVoiceScreen): Streaming Gemini responses, voice input/TTS output, attachment handling, and rapid local fast-path intent matching (MaxFastPathMatcher) for instant device actions.
Model Selector & Self-Healing Auto-Switch (AiModelOption): Supports Autonomous Auto-Switch (AUTO), Gemini 3.1 Flash-Lite, Gemini 3.5 Flash, Gemini Flash Latest, and Gemini 3.1 Pro with automatic fallback cascading on rate-limit/timeout/busy errors (429/503) and toggleable Fast Thinking mode.
Wake Word & Background Assistant Services: Picovoice Porcupine wake-word detection (WakeWordService, VoiceLockedWakeService), floating AI HUD (FloatingAiService, FloatModeHud), voice interaction service (InshakeVoiceInteractionService), and foreground service lifecycle management (InshakeForegroundService, InshakeBootReceiver).
2. Developer & Hardware Studios
AI Coder Studio (AICoderStudioTab, CoderWorkspace, AIRefactorStudioDialog): Virtual workspace, code generation/refactoring, file management, and test suite generation/export.
Arduino & Microcontroller Studio (ArduinoMicrocontrollerStudioView, ArduinoHackerDeckStudio): Sketch editing, diagnostics, and hardware bridge workflows.
USB PC / ADB Bridge (VsCodeBridgeScreen, UsbConnectionManager, UsbVsCodeBridge, AdbMacroDeckView): USB connection monitoring and ADB macro/workspace tunneling.
3. Vision, Audio, Media & Navigation
Creative Studio (CreativeStudioScreen): Character/image workflows, Story-to-Video, and Veo 3 / Lyria studio integrations.
Live Sight Vision (LiveSightVisionScreen): CameraX live feed analysis (CameraVisionTool).
QR Studio (QrStudioScreen): QR code scanning and generation (QrCodeHelper).
Language Tutor (LanguageTutorScreen): Translation and vocabulary practice backed by Google ML Kit Translate and Room persistence.
Navigation Map (NavigationMapScreen): Location-aware navigation and path history (TraveledPathRecord).
4. Command, Security & Memory
Global Command & Hacker Deck (GlobalCommandScreen, HackerDeckScreen, HackerDeckOverlayScreen): System telemetry HUD, network diagnostics (NetworkAnalyzerEngine), RF spectrogram (RfSpectrogramScreen), geospatial threat heatmap, and cyber defense tools.
Memory Vault (MemoryVaultScreen): Persistent memory/notes storage protected by Android BiometricPrompt / device credentials and passcode verification.
AI Syndicate Council (AiSyndicateCouncilScreen): Multi-domain advisory proposals across health, wealth, and project tracks.
System Automation (InshakeAccessibilityService, InshakeNotificationListenerService, NotificationTriageService): App-level triage, call/SMS/alarm/calendar tools, and audit logging.
Tech Stack
Language & Build: Kotlin (2.2.10), Android Gradle Plugin (9.1.1), KSP (2.3.12)
UI: Jetpack Compose (compose-bom:2024.09.00), Material 3, Material Icons Extended, Coil Compose
Architecture: MVVM (InshakeViewModel), Kotlin Coroutines & StateFlow
Persistence: Room (2.7.0) with 21 entities (AppDatabase v19) + SharedPreferences for persisted user & model preferences
Networking: Retrofit (2.12.0), OkHttp (4.10.0), Moshi (1.15.2)
Device & ML APIs: CameraX (1.5.0), Play Services Location (21.3.0), AndroidX Biometric (1.2.0-alpha05), Picovoice Porcupine (3.0.2), Google ML Kit Translate (17.0.3)
Testing: JUnit 4, Kotlin Coroutines Test, Robolectric (4.16.1), Roborazzi (1.59.0)
Project Structure
Text
.
├── app/
│   ├── build.gradle.kts                 # App build config, Secrets plugin, dependencies
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml      # App entry, services, receivers & permissions
│       │   ├── java/com/example/
│       │   │   ├── MainActivity.kt      # Edge-to-edge host, biometrics, tab routing (0..12)
│       │   │   ├── data/                # Room database, DAOs, API clients, models, repositories
│       │   │   ├── system/              # Background services, wake word, sensors, tools
│       │   │   └── ui/                  # InshakeViewModel, screens, components, theme
│       │   └── res/                     # XML configs, strings, drawables, adaptive icons
│       └── test/                        # JVM unit & Robolectric/Roborazzi tests
├── gradle/libs.versions.toml            # Version catalog
├── build.gradle.kts                     # Root Gradle build file
├── settings.gradle.kts                  # Project settings (rootProject.name = "INSHAKE")
└── .env.example                         # Template for API keys loaded via Secrets plugin
Configuration & Setup
Prerequisites
Android Studio / Android SDK (compileSdk 36, targetSdk 35, minSdk 24)
JDK 11 (sourceCompatibility = JavaVersion.VERSION_11)
Environment Variables / API Keys
API keys are injected into BuildConfig by the Secrets Gradle Plugin from .env (or AI Studio Secrets):
Copy .env.example to .env in the project root (never commit .env):
Properties
GEMINI_API_KEY=your_gemini_api_key
MAPS_API_KEY=your_google_maps_api_key
Alternatively, configure your Gemini API key directly in the in-app API Key settings dialog.
Note on Google Services / Firebase: app/build.gradle.kts includes the com.google.gms.google-services plugin (MissingGoogleServicesStrategy.WARN) and Firebase AI / App Check libraries, while AI requests currently execute through Retrofit (GeminiApiService). If you enable Firebase services in the future, place your google-services.json inside app/.
Building & Testing
Run Gradle commands from the repository root:
Bash
# Build debug APK
gradle assembleDebug

# Run JVM unit & Robolectric tests
gradle :app:testDebugUnitTest
(Note: Use gradle directly if building inside a container where the Gradle wrapper script is not used, or ./gradlew in local environments with the wrapper configured.)
Permissions & Known Limitations
Runtime & Special Permissions: Launch checks request location, microphone, camera, and Android 13+ notifications (POST_NOTIFICATIONS). Advanced automation modules (Accessibility, Notification Listener, System Overlay SYSTEM_ALERT_WINDOW, Telephony/SMS, Usage Stats, Exact Alarms, USB host) require separate user grants or system settings approval.
Play Policy Notice: AndroidManifest.xml declares powerful device-control and querying permissions (QUERY_ALL_PACKAGES, REQUEST_INSTALL_PACKAGES, CALL_PHONE, SEND_SMS, READ_CALL_LOG, SYSTEM_ALERT_WINDOW) intended for personal assistant prototyping; publishing to Google Play would require trimming or justifying restricted permissions under default-handler policies.
Security & Storage: android:usesCleartextTraffic="true" and android:allowBackup="true" are currently enabled in AndroidManifest.xml (with network_security_config.xml permitting cleartext HTTP for local hardware bridges). Room persistence and SharedPreferences (including the vault passcode, which defaults to "0000" until changed) use standard app-private storage rather than SQLCipher / EncryptedSharedPreferences.
Database Migrations: AppDatabase is at schema version = 19 with fallbackToDestructiveMigration(dropAllTables = true) enabled; future schema increments should add explicit Migration objects to preserve stored data across upgrades.
