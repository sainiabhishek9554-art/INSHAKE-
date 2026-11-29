package com.example.data.model

import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Enums and Data Models for Veo 3 Video Generation & Lyria AI Music Studio
 */

enum class VideoGenerationType(val title: String, val badge: String) {
    STORY_ANIMATION("Story & Characters Film", "STORY & CAST"),
    TEXT_TO_VIDEO_BLOG("Blog & Article Explainer", "BLOG / ARTICLE"),
    TEXT_TO_VIDEO_SCRIPT("Cinematic Movie Trailer", "CINEMATIC 4K"),
    RETRO_80S_VIDEO("Trendy 80s Retro Video", "TRENDY 80S"),
    SOCIAL_REEL_SHORT("Social Reel / Short (9:16)", "REELS & TIKTOK"),
    PRODUCT_DYNAMIC_AD("Product 3D Commercial", "PRODUCT AD"),
    CHARACTER_PORTRAIT_ANIMATE("Alive Portrait Animation", "ANIMATE PHOTO"),
    CINEMATIC_LANDSCAPE("Cinematic Landscape", "LANDSCAPE"),
    CUSTOM_MOTION("Custom Motion Synthesis", "PRO MOTION")
}

enum class VideoStylePreset(val displayName: String, val description: String) {
    AUTO_MATCH("Auto-Match Prompt", "Matches the exact visual style described in your prompt"),
    TRENDY_80S_VINTAGE("Trendy 80s Retro Vintage", "1980s retro aesthetic, neon laser grid backdrop, 35mm warm film grain, Polaroid glow, authentic vintage 80s look"),
    NATURAL_REALISTIC("Natural & Realistic", "Photorealistic lighting, natural colors, authentic real-world details"),
    CINEMATIC_4K("Cinematic 4K Master", "Anamorphic lens flare, shallow depth of field, blockbuster movie grade"),
    COMMERCIAL_PRODUCT_AD("Commercial Studio Ad", "Clean studio lighting, soft shadows, 4K glossy product showcase"),
    CYBERPUNK_NEON("Cyberpunk Neon", "Futuristic neon lights, chromatic aberration, dark sci-fi aesthetic"),
    ANIME_3D("Anime 3D Motion", "Vibrant cel-shaded aesthetic, dynamic speed lines, fluid animation"),
    RETRO_SCI_FI("Retro Sci-Fi Synth", "80s synthwave CRT glow, VHS scanlines, vintage retro futurism"),
    DYNAMIC_MOTION("Dynamic Motion Graphics", "Fast kinetic typography, burst transitions, high-energy ad cuts")
}

enum class CameraMotionType(val displayName: String, val description: String) {
    ORBIT_360("Orbit 360°", "Smooth circular camera rotation around the subject"),
    DOLLY_ZOOM_IN("Dolly Zoom In", "Dramatic cinematic zoom pushing toward the focal point"),
    DOLLY_ZOOM_OUT("Dolly Zoom Out", "Expansive reveal pulling back from the subject"),
    CRANE_UP("Crane Up", "Vertical rising camera movement with wide downward angle"),
    PAN_HORIZONTAL("Cinematic Pan", "Smooth horizontal tracking pan across the scene"),
    FPV_FLYTHROUGH("FPV Flythrough", "High-speed first-person dynamic drone flight"),
    CYBER_WARP("Cyber Glitch Warp", "Fast holographic distortion and matrix warp zoom")
}

enum class MusicMood(val displayName: String, val emoji: String) {
    CYBERPUNK("Cyberpunk Dark Synth", "⚡"),
    EUPHORIC("Euphoric Uplifting", "✨"),
    LO_FI_RELAX("Chill Lo-Fi Study", "☕"),
    CINEMATIC_EPIC("Cinematic Orchestral", "🎬"),
    DARK_INDUSTRIAL("Dark Industrial Bass", "🔥"),
    NEON_FUNK("Neon Funk Groove", "🕺"),
    RETRO_80S("Retro 80s Synthwave", "🕹️"),
    AMBIENT_DREAM("Ambient Space Dream", "🌌"),
    COMMERCIAL_JINGLE("Catchy Brand Jingle", "🔔")
}

enum class MusicGenre(val displayName: String) {
    SYNTHWAVE("Synthwave"),
    EDM_HOUSE("EDM House"),
    LO_FI_BEATS("Lo-Fi Beats"),
    ORCHESTRAL("Epic Orchestral"),
    COMMERCIAL_JINGLE("Brand Jingle"),
    CHIPTUNE_8BIT("8-Bit Chiptune"),
    CYBER_ROCK("Cyber Rock"),
    AMBIENT("Ambient Soundscape")
}

/**
 * Voice Types & Vocal Personas for Lyria AI Music and Narration
 */
enum class LyriaVoiceType(
    val id: String,
    val displayName: String,
    val gender: String,
    val description: String,
    val geminiVoiceName: String,
    val emoji: String
) {
    NONE("none", "Instrumental (No Vocals)", "None", "Pure instrumental soundtrack", "", "🎵"),
    PUCK_ENERGETIC("puck", "Puck (Energetic & Dynamic)", "Male", "Playful, punchy, dynamic vocal performance", "Puck", "⚡"),
    CHARON_DEEP("charon", "Charon (Deep Cinematic)", "Male", "Authoritative, resonant, deep cinematic movie trailer voice", "Charon", "🎬"),
    KORE_SOOTHING("kore", "Kore (Warm & Soothing)", "Female", "Calm, warm, comforting and soothing voice", "Kore", "🌸"),
    FENRIR_BOLD("fenrir", "Fenrir (Bold & Powerful)", "Male", "Intense, commanding, powerful dramatic tone", "Fenrir", "🐺"),
    AOEDE_MELODIC("aoede", "Aoede (Lyrical & Melodic)", "Female", "Melodic, musical, clear poetic singing style", "Aoede", "🎶"),
    LEDA_YOUTHFUL("leda", "Leda (Youthful & Bright)", "Female", "Bright, upbeat, optimistic pop vocalist", "Aoede", "✨"),
    ORUS_RESONANT("orus", "Orus (Resonant Baritone)", "Male", "Deep resonant baritone, rich acoustic timbre", "Charon", "🎙️"),
    ZEPHYR_AIRY("zephyr", "Zephyr (Airy & Soft)", "Female", "Delicate, breathy indie acoustic style", "Kore", "🍃"),
    VOCODER_ROBOTIC("vocoder", "Cyber Vocoder (Auto-Tune)", "Synthetic", "Daft Punk style robotic vocoder synth lead", "Puck", "🤖"),
    ANGELIC_CHOIR("choir", "Angelic Choral Ensemble", "Ensemble", "Ethereal multi-voice choral harmony chanting", "Aoede", "🕊️"),
    COMMERCIAL_ANNOUNCER("commercial", "Commercial Announcer", "Punchy", "High-energy advertising voiceover with bright clarity", "Puck", "📢"),
    WHISPER_ASMR("whisper", "Intimate Whisper (ASMR)", "Subtle", "Soft, close-mic whisper with stereo reverb", "Kore", "🤫"),
    RADIO_VINTAGE("vintage", "Retro Analog Radio", "Vintage", "Warm 1940s/80s bandpass radio broadcast voice", "Charon", "📻"),
    CYBER_RAP_FLOW("rap", "Cyber Rap MC", "Rhythmic", "Punchy rhythmic hip-hop flow delivery", "Fenrir", "🎤"),
    SOULFUL_R_AND_B("soul", "Soulful R&B Vocalist", "Expressive", "Smooth, expressive neo-soul vocal style with vibrato", "Aoede", "🎷");

    val genderDescription: String get() = "$gender • $description"

    companion object {
        val KORE_WARM: LyriaVoiceType get() = KORE_SOOTHING
    }
}

enum class VocalDeliveryStyle(val displayName: String, val description: String) {
    SUNG_MELODY("Sung Melodic Chorus", "Sings harmonic vocal lines matching the song key"),
    CINEMATIC_NARRATION("Cinematic Voiceover", "Deep atmospheric movie-trailer narration"),
    SPOKEN_RHYTHM("Spoken Word / Rap Flow", "Rhythmic vocal cadence aligned with the BPM"),
    CHORAL_CHANTING("Choral Harmony Chanting", "Multi-layered ethereal vocal chants"),
    ROBOTIC_VOCODER("Synthesized Vocoder", "Hard-tuned electronic robotic vocal lead")
}

enum class AIEngineProvider(val displayName: String, val subtitle: String, val badge: String) {
    OPEN_SOURCE_NEURAL("Open-Source AI (Llama 3 / Mistral / Flux)", "Free community open-source generative AI", "OPEN SOURCE"),
    GEMINI_ENTERPRISE("Google Gemini 2.5 / 3.5 Studio", "Google DeepMind Multimodal Engine", "GOOGLE AI"),
    HYBRID_AUTO("Hybrid Smart Director", "Open-Source priority with Gemini fallback", "RECOMMENDED")
}

data class StoryCharacter(
    val id: String,
    val name: String,
    val role: String, // e.g. "Feisty Protagonist", "Comedic Giant Rival", "Locality Setting"
    val species: String, // e.g. "Tiny Field Rat", "Big Fluffy Ginger Cat", "Sunnyvale Locality"
    val personality: String,
    val description: String,
    val avatarPrompt: String,
    val avatarBase64: String? = null,
    val voicePersona: String = "Playful",
    val catchphrase: String = ""
)

data class StoryNarrative(
    val title: String,
    val genre: String = "Children's Animated Story",
    val targetAudience: String = "Children & Family",
    val synopsis: String,
    val fullStoryText: String,
    val moralLesson: String = "",
    val characters: List<StoryCharacter> = emptyList()
)

data class VideoScene(
    val sceneNumber: Int,
    val title: String,
    val shotDurationMs: Long = 3000L,
    val cameraMove: String,
    val visualPrompt: String,
    val frameBase64: String? = null,
    val caption: String = "",
    val voiceoverScript: String = ""
)

data class VeoVideoProject(
    val id: String,
    val title: String,
    val prompt: String,
    val type: VideoGenerationType,
    val stylePreset: VideoStylePreset,
    val cameraMotion: CameraMotionType,
    val aspectRatio: String = "16:9",
    val durationSec: Int = 8,
    val fps: Int = 30,
    val scriptText: String = "",
    val scenes: List<VideoScene> = emptyList(),
    val framesBase64: List<String> = emptyList(),
    val videoFilePath: String? = null,
    val videoUrl: String? = null,
    val audioTrackId: String? = null,
    val audioTitle: String? = null,
    val audioWavBase64: String? = null,
    val sourceImageBase64: String? = null,
    val voiceType: LyriaVoiceType = LyriaVoiceType.NONE,
    val storyNarrative: StoryNarrative? = null,
    val aiEngineUsed: String = "Veo 3.1 Generative Video",
    val createdAt: Long = System.currentTimeMillis()
)

data class LyriaMusicTrack(
    val id: String,
    val title: String,
    val prompt: String,
    val mood: MusicMood,
    val genre: MusicGenre,
    val bpm: Int = 120,
    val durationSec: Int = 15,
    val keySignature: String = "C Minor",
    val scale: String = "Pentatonic Cyber Minor",
    val instruments: List<String> = listOf("Lead Synthesizer", "808 Sub-Bass", "Drum Kit", "Atmospheric Pad"),
    val audioWavBytes: ByteArray? = null,
    val audioWavBase64: String? = null,
    val waveformSamples: List<Float> = emptyList(),
    val sourceImageBase64: String? = null,
    val isJingle: Boolean = false,
    val voiceType: LyriaVoiceType = LyriaVoiceType.NONE,
    val vocalLyrics: String = "",
    val vocalDelivery: VocalDeliveryStyle = VocalDeliveryStyle.SUNG_MELODY,
    val hasVocals: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as LyriaMusicTrack
        return id == other.id
    }

    override fun hashCode(): Int {
        return id.hashCode()
    }
}

data class TextToVideoScriptRequest(
    val topicOrScript: String,
    val stylePreset: VideoStylePreset = VideoStylePreset.AUTO_MATCH,
    val cameraMotion: CameraMotionType = CameraMotionType.ORBIT_360,
    val aspectRatio: String = "16:9",
    val durationSec: Int = 8,
    val targetPlatform: String = "All Formats",
    val includeMusic: Boolean = true,
    val musicMood: MusicMood = MusicMood.CYBERPUNK,
    val voiceType: LyriaVoiceType = LyriaVoiceType.CHARON_DEEP,
    val includeVoiceNarration: Boolean = true,
    val aiEngine: AIEngineProvider = AIEngineProvider.OPEN_SOURCE_NEURAL,
    val isStoryAndCharactersMode: Boolean = true,
    val storyAudience: String = "Children & Family",
    val videoType: VideoGenerationType = VideoGenerationType.STORY_ANIMATION
)

data class ImageToVideoRequest(
    val sourceImageBase64: String,
    val motionPrompt: String,
    val animationMode: VideoGenerationType = VideoGenerationType.PRODUCT_DYNAMIC_AD,
    val cameraMotion: CameraMotionType = CameraMotionType.ORBIT_360,
    val stylePreset: VideoStylePreset = VideoStylePreset.COMMERCIAL_PRODUCT_AD,
    val aspectRatio: String = "16:9",
    val durationSec: Int = 8,
    val dynamicLighting: Boolean = true,
    val particleEffects: Boolean = true,
    val includeMusic: Boolean = true,
    val musicMood: MusicMood = MusicMood.COMMERCIAL_JINGLE
)

data class GeneratedArtwork(
    val id: String = java.util.UUID.randomUUID().toString(),
    val title: String = "AI Artwork",
    val prompt: String,
    val base64Data: String,
    val aspectRatio: String = "1:1",
    val isHighQuality: Boolean = true,
    val mode: String = "BEST_QUALITY",
    val createdAt: Long = System.currentTimeMillis()
)

enum class ImageStudioMode(val title: String, val badge: String, val subtitle: String) {
    CHANGE_CLOTHES("Change Clothes", "WARDROBE", "Swap outfits, tailored suits, dresses & streetwear"),
    CHANGE_BACKGROUND("Change Background", "SCENERY", "Replace scenery with luxury studios, landscapes & sci-fi"),
    VIRTUAL_TRY_ON("Wear Given Clothes", "TRY-ON", "Wear specific garment image onto given person image"),
    QUANTUM_CREATE("Text to Image", "CREATE", "Synthesize high-fidelity images from detailed prompts"),
    PRO_CANVAS("Pro Canvas Retouch", "RETOUCH", "Fine-tune lighting, warmth, filters, and localized effects")
}

enum class StudioQualityMode(val displayName: String, val badge: String, val description: String) {
    ULTRA_HD_4K("4K Ultra HD", "BEST QUALITY", "Maximum fidelity with Gemini 3.1 Flash Image Preview, 4K clarity & texture sharpness"),
    STUDIO_MASTER_2K("2K Studio Master", "STUDIO", "Professional studio grade with 2K resolution & soft ambient lighting"),
    CINEMATIC_8K("8K Cinematic Masterpiece", "8K CINEMA", "Blockbuster lighting, hyper-detailed skin pores and fabric weave")
}

data class ClothingPreset(
    val title: String,
    val description: String,
    val prompt: String,
    val emoji: String
)

data class BackgroundPreset(
    val title: String,
    val description: String,
    val prompt: String,
    val emoji: String
)

/**
 * =====================================================================
 * AI CODER & ENTERPRISE PROJECT ARCHITECTURE STUDIO MODELS
 * =====================================================================
 */

enum class ProjectGenerationPhase(val label: String, val stepName: String) {
    IDLE("Ready", "Idle"),
    PHASE_1_PLANNING("Phase 1: Project Plan", "Designing Blueprint & Folder Tree"),
    PHASE_2_PER_FILE("Phase 2: Per-File Generation", "Writing Full Code Files"),
    PHASE_3_PACKAGING("Phase 3: Packaging & ZIP", "Zipping Project Archive"),
    COMPLETED("Complete", "Project Generated Successfully"),
    ERROR("Error", "Generation Failed")
}

data class ProjectPlanFileSpec(
    val path: String,
    val filename: String,
    val folder: String,
    val language: String,
    val category: String,
    val description: String,
    val isMainEntry: Boolean = false
)

data class ProjectPlanSpec(
    val projectName: String,
    val description: String,
    val stack: String,
    val frontendStack: String,
    val backendStack: String,
    val databaseStack: String,
    val securityAuth: String = "JWT Token + Role-Based Access Control",
    val features: List<String> = emptyList(),
    val treeDiagram: String = "",
    val files: List<ProjectPlanFileSpec> = emptyList(),
    val runInstructions: String = ""
)

data class ProjectGenerationProgress(
    val phase: ProjectGenerationPhase = ProjectGenerationPhase.IDLE,
    val currentFileIndex: Int = 0,
    val totalFiles: Int = 0,
    val currentFilePath: String = "",
    val currentFileName: String = "",
    val currentFileCategory: String = "",
    val currentFileSnippet: String = "",
    val plan: ProjectPlanSpec? = null,
    val statusMessage: String = "Ready to Architect & Code",
    val progressFraction: Float = 0f,
    val generatedFilesCount: Int = 0,
    val zipFileUri: android.net.Uri? = null,
    val zipFilePath: String? = null
)

enum class ProjectArchitectureType(
    val displayName: String,
    val subtitle: String,
    val defaultFrontend: String,
    val defaultBackend: String,
    val defaultDatabase: String,
    val emoji: String
) {
    ERP_ENTERPRISE(
        "Enterprise ERP System",
        "Inventory, HR, Accounting, Supply Chain & Reporting",
        "Next.js / React Modern Dashboard",
        "Kotlin Spring Boot / Ktor REST APIs",
        "PostgreSQL + Redis Cache",
        "🏢"
    ),
    POS_RETAIL(
        "POS Point of Sale Terminal",
        "Billing, Receipt Printing, Barcode, Stock & Offline Sync",
        "Compose Multiplatform / React Touch POS",
        "Python FastAPI / Node.js Microservice",
        "SQLite Local + PostgreSQL Cloud",
        "💳"
    ),
    MOBILE_APP(
        "Mobile App (Android / iOS)",
        "Native Jetpack Compose / Flutter Architecture",
        "Kotlin Jetpack Compose / Clean MVVM",
        "Node.js Express / Go Cloud Backend",
        "Room Database + Firebase",
        "📱"
    ),
    DESKTOP_SOFTWARE(
        "Cross-Platform Desktop Software",
        "Electron / Compose Desktop / C# WPF Application",
        "Compose Desktop / Electron UI",
        "Rust / C# Core System Engine",
        "Embedded SQLite / RocksDB",
        "💻"
    ),
    FULLSTACK_SAAS(
        "Full-Stack Cloud SaaS",
        "Authentication, Multi-tenancy, Stripe, Analytics",
        "TypeScript Next.js 14 / Tailwind CSS",
        "Serverless Node / Python FastAPI",
        "Supabase PostgreSQL + Prisma ORM",
        "☁️"
    ),
    MICROSERVICES_API(
        "Microservices & Gateway Cluster",
        "Docker, Kubernetes, Event Queue & JWT Gateway",
        "OpenAPI / Swagger Interactive UI",
        "Go / Spring Boot Microservices",
        "PostgreSQL + Apache Kafka + Redis",
        "⚡"
    ),
    IOT_EMBEDDED(
        "IoT & Hardware Telemetry Hub",
        "MQTT, Modbus, Sensor Visualizer & Actuator Controls",
        "Vue.js / WebSockets Live Canvas",
        "C++ / Python MicroPython Bridge",
        "TimescaleDB / InfluxDB",
        "📡"
    ),
    AUTOMATION_CLI(
        "Automation Script & CLI Tool",
        "DevOps pipelines, Data Scraping, Bot Runner",
        "Rich Terminal UI (BubbleTea / Rich)",
        "Python / Go Executable Binary",
        "File System / Local Cache",
        "🤖"
    )
}

data class ArchitectureDecision(
    val category: String, // e.g. "Framework & Runtime", "Database & Normalization", "Security & Auth", "Concurrency & State", "Testing Strategy", "Resilience & Fault-Tolerance"
    val title: String,
    val decision: String,
    val rationale: String,
    val tradeOffs: String,
    val edgeCasesCovered: String
)

data class DeepThinkingStep(
    val stepNumber: Int,
    val phase: String, // "Problem Breakdown", "Domain Modeling", "Architecture & Stack Trade-Offs", "Schema & API Contracts", "Test-Driven Synthesis", "Production Hardening"
    val thoughtDetail: String,
    val keyConclusion: String
)

data class ProjectTestExecutionResult(
    val suiteName: String,
    val totalTests: Int,
    val passedTests: Int,
    val failedTests: Int,
    val durationMs: Long,
    val coveragePercentage: Int,
    val testLogs: List<String>,
    val allPassed: Boolean = true
)

data class GeneratedProjectFile(
    val path: String, // e.g. "backend/src/main/kotlin/com/erp/controller/InventoryController.kt"
    val filename: String,
    val folder: String,
    val language: String, // "kotlin", "typescript", "python", "sql", "json", "yaml", "html", "css", "bash", "rust", "go", "cpp"
    val category: String, // "Frontend UI", "Backend API", "Database", "DevOps & Config", "Tests & QA", "Docs"
    val description: String,
    val content: String,
    val isMainEntry: Boolean = false,
    val isTestFile: Boolean = path.contains("test", ignoreCase = true) || filename.contains("Test", ignoreCase = true) || category.contains("Test", ignoreCase = true)
) {
    val lineCount: Int get() = content.lines().size
    val sizeInBytes: Long get() = content.toByteArray(Charsets.UTF_8).size.toLong()
}

data class GeneratedProjectArchitecture(
    val id: String = java.util.UUID.randomUUID().toString(),
    val projectName: String,
    val tagline: String,
    val projectType: ProjectArchitectureType,
    val targetPlatform: String,
    val userIdeaPrompt: String,
    val architectureSummary: String,
    val frontendStack: String,
    val backendStack: String,
    val databaseStack: String,
    val securityAndAuth: String,
    val folderTreeDiagram: String,
    val files: List<GeneratedProjectFile>,
    val runAndBuildInstructions: String,
    val deepThinkingSteps: List<DeepThinkingStep> = emptyList(),
    val architectureDecisions: List<ArchitectureDecision> = emptyList(),
    val testExecutionResult: ProjectTestExecutionResult? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val aiEngine: String = "Gemini Deep Thinking AI Coder Brain"
) {
    /**
     * Retrieves unique folders in this project.
     */
    fun getAllFolders(): List<String> {
        return files.map { it.folder }.distinct().sorted()
    }

    /**
     * Retrieves files located within a specific folder.
     */
    fun getFilesForFolder(folderPath: String): List<GeneratedProjectFile> {
        return files.filter { it.folder == folderPath }
    }

    /**
     * Retrieves all test files.
     */
    fun getTestFiles(): List<GeneratedProjectFile> {
        return files.filter { it.isTestFile }
    }

    /**
     * Calculates total lines of code across all files in the project.
     */
    fun calculateTotalLines(): Int {
        return files.sumOf { it.lineCount }
    }

    /**
     * Calculates total project uncompressed payload size in bytes.
     */
    fun calculateTotalBytes(): Long {
        return files.sumOf { it.sizeInBytes }
    }

    /**
     * Returns an updated architecture with modified content for a specific file path.
     */
    fun updateFileContent(filePath: String, newContent: String): GeneratedProjectArchitecture {
        val updatedFiles = files.map { file ->
            if (file.path == filePath) {
                file.copy(content = newContent)
            } else {
                file
            }
        }
        return copy(files = updatedFiles)
    }

    /**
     * Compresses the entire virtual file tree into a standard .ZIP archive byte array.
     * Prevents any ZipException duplicate entry errors by deduplicating file paths.
     */
    fun generateZipByteArray(): ByteArray {
        val baos = java.io.ByteArrayOutputStream()
        java.util.zip.ZipOutputStream(baos).use { zos ->
            val addedPaths = HashSet<String>()

            // Add all project source files
            files.forEach { file ->
                val normalizedPath = file.path.removePrefix("/").replace('\\', '/').trim()
                if (normalizedPath.isNotBlank() && addedPaths.add(normalizedPath.lowercase())) {
                    val entry = java.util.zip.ZipEntry(normalizedPath)
                    zos.putNextEntry(entry)
                    zos.write(file.content.toByteArray(Charsets.UTF_8))
                    zos.closeEntry()
                }
            }

            // Also include README.md if not explicitly present
            if (addedPaths.add("readme.md")) {
                val readmeEntry = java.util.zip.ZipEntry("README.md")
                zos.putNextEntry(readmeEntry)
                val readmeContent = buildString {
                    appendLine("# $projectName")
                    appendLine("> $tagline")
                    appendLine()
                    appendLine("## Architecture Summary")
                    appendLine(architectureSummary)
                    appendLine()
                    appendLine("## Tech Stack")
                    appendLine("- **Frontend:** $frontendStack")
                    appendLine("- **Backend:** $backendStack")
                    appendLine("- **Database:** $databaseStack")
                    appendLine("- **Security:** $securityAndAuth")
                    appendLine()
                    appendLine("## Directory Structure")
                    appendLine("```")
                    appendLine(folderTreeDiagram)
                    appendLine("```")
                    appendLine()
                    appendLine("## Build & Run Instructions")
                    appendLine(runAndBuildInstructions)
                    appendLine()
                    appendLine("---")
                    appendLine("Generated by INSHAKE AI Coder Deep Thinking Engine on ${java.util.Date(createdAt)}")
                }
                zos.write(readmeContent.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }

            // Include executable setup script if not explicitly present
            if (addedPaths.add("setup_project.sh")) {
                val setupScriptEntry = java.util.zip.ZipEntry("setup_project.sh")
                zos.putNextEntry(setupScriptEntry)
                zos.write(exportAsShellScript().toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
        }
        return baos.toByteArray()
    }

    /**
     * Writes the project ZIP archive directly to a target destination File on disk.
     */
    fun writeZipToFile(destinationFile: java.io.File): java.io.File {
        destinationFile.parentFile?.mkdirs()
        val zipBytes = generateZipByteArray()
        destinationFile.writeBytes(zipBytes)
        return destinationFile
    }

    /**
     * Bundles all files in a specific folder with exact headers for single-click copying.
     */
    fun exportFolderAsBundle(folderPath: String): String {
        val folderFiles = getFilesForFolder(folderPath)
        return buildString {
            appendLine("================================================================================")
            appendLine("📁 FOLDER BUNDLE: $folderPath")
            appendLine("📦 PROJECT: $projectName")
            appendLine("📄 TOTAL FILES: ${folderFiles.size}")
            appendLine("================================================================================")
            appendLine()
            folderFiles.forEach { file ->
                appendLine("--------------------------------------------------------------------------------")
                appendLine("📄 FILE: ${file.path}")
                appendLine("📌 LANGUAGE: ${file.language.uppercase()} | CATEGORY: ${file.category}")
                appendLine("📝 DESCRIPTION: ${file.description}")
                appendLine("--------------------------------------------------------------------------------")
                appendLine(file.content)
                appendLine()
            }
        }
    }

    /**
     * Bundles the ENTIRE project (every file, exact folder, configs, schemas) for single-click copying.
     */
    fun exportEntireProjectAsBundle(): String {
        return buildString {
            appendLine("################################################################################")
            appendLine("# 🚀 COMPLETE PROJECT ARCHITECTURE & FILES BUNDLE")
            appendLine("# Project Name : $projectName")
            appendLine("# Tagline      : $tagline")
            appendLine("# Type         : ${projectType.displayName}")
            appendLine("# Tech Stack   : Frontend: $frontendStack | Backend: $backendStack | DB: $databaseStack")
            appendLine("# Total Files  : ${files.size} across ${getAllFolders().size} directories")
            appendLine("# Generated by : INSHAKE AI Coder Brain ($aiEngine)")
            appendLine("################################################################################")
            appendLine()
            appendLine("================================================================================")
            appendLine("🌳 DIRECTORY STRUCTURE:")
            appendLine("================================================================================")
            appendLine(folderTreeDiagram)
            appendLine()
            appendLine("================================================================================")
            appendLine("🚀 BUILD & RUN INSTRUCTIONS:")
            appendLine("================================================================================")
            appendLine(runAndBuildInstructions)
            appendLine()
            appendLine("================================================================================")
            appendLine("📦 PROJECT FILES MANIFEST (${files.size} FILES):")
            appendLine("================================================================================")
            files.forEachIndexed { index, file ->
                appendLine()
                appendLine("================================================================================")
                appendLine("FILE [${index + 1}/${files.size}]: ${file.path}")
                appendLine("Language : ${file.language.uppercase()}")
                appendLine("Category : ${file.category}")
                appendLine("Purpose  : ${file.description}")
                appendLine("================================================================================")
                appendLine(file.content)
                appendLine("--- [END OF FILE: ${file.path}] ---")
            }
        }
    }

    /**
     * Generates a shell extraction bash script that creates all directories and writes all files automatically.
     */
    fun exportAsShellScript(): String {
        return buildString {
            appendLine("#!/usr/bin/env bash")
            appendLine("# Automated Project Scaffolder for: $projectName")
            appendLine("set -e")
            appendLine("echo '⚡ Scaffolding project: $projectName...'")
            appendLine()
            getAllFolders().forEach { folder ->
                if (folder.isNotEmpty()) {
                    appendLine("mkdir -p \"$folder\"")
                }
            }
            appendLine()
            files.forEach { file ->
                val safeDelimiter = "EOF_INSHAKE_${file.filename.replace(Regex("[^a-zA-Z0-9]"), "_")}"
                appendLine("cat << '$safeDelimiter' > \"${file.path}\"")
                appendLine(file.content)
                appendLine(safeDelimiter)
                appendLine("echo '✓ Created ${file.path}'")
                appendLine()
            }
            appendLine("echo '🎉 Project $projectName successfully generated with all files!'")
        }
    }

    /**
     * Converts this architecture model into a Room Database entity for auto-saving.
     */
    fun toEntity(): SavedCoderProjectEntity {
        val filesArr = org.json.JSONArray()
        files.forEach { file ->
            val obj = org.json.JSONObject()
            obj.put("path", file.path)
            obj.put("filename", file.filename)
            obj.put("folder", file.folder)
            obj.put("language", file.language)
            obj.put("category", file.category)
            obj.put("description", file.description)
            obj.put("content", file.content)
            obj.put("isMainEntry", file.isMainEntry)
            obj.put("isTestFile", file.isTestFile)
            filesArr.put(obj)
        }

        val deepThinkingArr = org.json.JSONArray()
        deepThinkingSteps.forEach { step ->
            val obj = org.json.JSONObject()
            obj.put("stepNumber", step.stepNumber)
            obj.put("phase", step.phase)
            obj.put("thoughtDetail", step.thoughtDetail)
            obj.put("keyConclusion", step.keyConclusion)
            deepThinkingArr.put(obj)
        }

        val decisionsArr = org.json.JSONArray()
        architectureDecisions.forEach { dec ->
            val obj = org.json.JSONObject()
            obj.put("category", dec.category)
            obj.put("title", dec.title)
            obj.put("decision", dec.decision)
            obj.put("rationale", dec.rationale)
            obj.put("tradeOffs", dec.tradeOffs)
            obj.put("edgeCasesCovered", dec.edgeCasesCovered)
            decisionsArr.put(obj)
        }

        val testResultObj = if (testExecutionResult != null) {
            val obj = org.json.JSONObject()
            obj.put("suiteName", testExecutionResult.suiteName)
            obj.put("totalTests", testExecutionResult.totalTests)
            obj.put("passedTests", testExecutionResult.passedTests)
            obj.put("failedTests", testExecutionResult.failedTests)
            obj.put("durationMs", testExecutionResult.durationMs)
            obj.put("coveragePercentage", testExecutionResult.coveragePercentage)
            obj.put("allPassed", testExecutionResult.allPassed)
            val logsArr = org.json.JSONArray()
            testExecutionResult.testLogs.forEach { logsArr.put(it) }
            obj.put("testLogs", logsArr)
            obj.toString()
        } else {
            ""
        }

        return SavedCoderProjectEntity(
            id = id,
            projectName = projectName,
            tagline = tagline,
            projectType = projectType.name,
            targetPlatform = targetPlatform,
            userIdeaPrompt = userIdeaPrompt,
            architectureSummary = architectureSummary,
            frontendStack = frontendStack,
            backendStack = backendStack,
            databaseStack = databaseStack,
            securityAndAuth = securityAndAuth,
            folderTreeDiagram = folderTreeDiagram,
            runAndBuildInstructions = runAndBuildInstructions,
            filesJson = filesArr.toString(),
            deepThinkingJson = deepThinkingArr.toString(),
            decisionsJson = decisionsArr.toString(),
            testResultJson = testResultObj,
            createdAt = createdAt,
            lastModifiedAt = System.currentTimeMillis(),
            aiEngine = aiEngine
        )
    }

    companion object {
        fun fromEntity(entity: SavedCoderProjectEntity): GeneratedProjectArchitecture {
            val filesList = mutableListOf<GeneratedProjectFile>()
            try {
                val filesArr = org.json.JSONArray(entity.filesJson)
                for (i in 0 until filesArr.length()) {
                    val obj = filesArr.getJSONObject(i)
                    filesList.add(
                        GeneratedProjectFile(
                            path = obj.optString("path", "file_$i.txt"),
                            filename = obj.optString("filename", "file_$i.txt"),
                            folder = obj.optString("folder", ""),
                            language = obj.optString("language", "text"),
                            category = obj.optString("category", "Source"),
                            description = obj.optString("description", ""),
                            content = obj.optString("content", ""),
                            isMainEntry = obj.optBoolean("isMainEntry", false),
                            isTestFile = obj.optBoolean("isTestFile", false)
                        )
                    )
                }
            } catch (e: Exception) {
                // Ignore parse errors on corrupted entries
            }

            val deepThinkingList = mutableListOf<DeepThinkingStep>()
            try {
                if (entity.deepThinkingJson.isNotBlank()) {
                    val dtArr = org.json.JSONArray(entity.deepThinkingJson)
                    for (i in 0 until dtArr.length()) {
                        val obj = dtArr.getJSONObject(i)
                        deepThinkingList.add(
                            DeepThinkingStep(
                                stepNumber = obj.optInt("stepNumber", i + 1),
                                phase = obj.optString("phase", "Reasoning"),
                                thoughtDetail = obj.optString("thoughtDetail", ""),
                                keyConclusion = obj.optString("keyConclusion", "")
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                // Ignore
            }

            val decisionsList = mutableListOf<ArchitectureDecision>()
            try {
                if (entity.decisionsJson.isNotBlank()) {
                    val decArr = org.json.JSONArray(entity.decisionsJson)
                    for (i in 0 until decArr.length()) {
                        val obj = decArr.getJSONObject(i)
                        decisionsList.add(
                            ArchitectureDecision(
                                category = obj.optString("category", "Architecture"),
                                title = obj.optString("title", ""),
                                decision = obj.optString("decision", ""),
                                rationale = obj.optString("rationale", ""),
                                tradeOffs = obj.optString("tradeOffs", ""),
                                edgeCasesCovered = obj.optString("edgeCasesCovered", "")
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                // Ignore
            }

            var testResult: ProjectTestExecutionResult? = null
            try {
                if (entity.testResultJson.isNotBlank()) {
                    val obj = org.json.JSONObject(entity.testResultJson)
                    val logsArr = obj.optJSONArray("testLogs") ?: org.json.JSONArray()
                    val logsList = mutableListOf<String>()
                    for (i in 0 until logsArr.length()) {
                        logsList.add(logsArr.getString(i))
                    }
                    testResult = ProjectTestExecutionResult(
                        suiteName = obj.optString("suiteName", "Automated Suite"),
                        totalTests = obj.optInt("totalTests", 0),
                        passedTests = obj.optInt("passedTests", 0),
                        failedTests = obj.optInt("failedTests", 0),
                        durationMs = obj.optLong("durationMs", 0L),
                        coveragePercentage = obj.optInt("coveragePercentage", 90),
                        testLogs = logsList,
                        allPassed = obj.optBoolean("allPassed", true)
                    )
                }
            } catch (e: Exception) {
                // Ignore
            }

            val pType = try {
                ProjectArchitectureType.valueOf(entity.projectType)
            } catch (e: Exception) {
                ProjectArchitectureType.ERP_ENTERPRISE
            }

            return GeneratedProjectArchitecture(
                id = entity.id,
                projectName = entity.projectName,
                tagline = entity.tagline,
                projectType = pType,
                targetPlatform = entity.targetPlatform,
                userIdeaPrompt = entity.userIdeaPrompt,
                architectureSummary = entity.architectureSummary,
                frontendStack = entity.frontendStack,
                backendStack = entity.backendStack,
                databaseStack = entity.databaseStack,
                securityAndAuth = entity.securityAndAuth,
                folderTreeDiagram = entity.folderTreeDiagram,
                files = filesList,
                runAndBuildInstructions = entity.runAndBuildInstructions,
                deepThinkingSteps = deepThinkingList,
                architectureDecisions = decisionsList,
                testExecutionResult = testResult,
                createdAt = entity.createdAt,
                aiEngine = entity.aiEngine
            )
        }
    }
}

/**
 * Result of an AI-driven multi-file refactoring operation.
 */
data class ProjectRefactorResult(
    val updatedProject: GeneratedProjectArchitecture,
    val modifiedFiles: List<GeneratedProjectFile>,
    val newFiles: List<GeneratedProjectFile>,
    val refactorSummary: String,
    val diffHighlights: List<String>,
    val commandApplied: String,
    val timestamp: Long = System.currentTimeMillis()
)

