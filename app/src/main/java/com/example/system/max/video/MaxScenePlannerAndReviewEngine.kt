package com.example.system.max.video

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.Base64
import android.util.Log
import com.example.data.api.GeminiApiClient
import com.example.data.api.VeoVideoService
import com.example.data.model.CameraMotionType
import com.example.data.model.TextToVideoScriptRequest
import com.example.data.model.VeoVideoProject
import com.example.data.model.VideoGenerationType
import com.example.data.model.VideoScene
import com.example.data.model.VideoStylePreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.UUID

/**
 * Individual Scene Plan in the pre-render review pipeline.
 */
data class ScenePlanItem(
    val id: String = UUID.randomUUID().toString().take(8),
    val sceneNumber: Int,
    val title: String,
    val visualPrompt: String,
    val cameraMovement: String = "Cinematic Orbit 360",
    val durationSec: Int = 3,
    val narrationText: String = "",
    val characterNames: List<String> = emptyList(),
    val thumbnailPreviewBase64: String? = null,
    val isApproved: Boolean = true
)

/**
 * Entire Pre-Render Video Project Plan awaiting user approval.
 */
data class VideoProjectPlan(
    val id: String = UUID.randomUUID().toString().take(8),
    val topic: String,
    val title: String,
    val stylePreset: VideoStylePreset = VideoStylePreset.CINEMATIC_4K,
    val totalDurationSec: Int = 8,
    val scenes: List<ScenePlanItem> = emptyList(),
    val charactersInvolved: List<String> = emptyList(),
    val isApprovedForRender: Boolean = false,
    val status: String = "Awaiting Scene Review"
)

/**
 * Phase 5 Video Engine: Scene Planner & Interactive Pre-Render Review Engine.
 * Generates scene-by-scene script breakdowns with quick preview thumbnails before rendering,
 * allowing the user to review, edit, and approve rather than rendering blind.
 */
class MaxScenePlannerAndReviewEngine private constructor(private val context: Context) {

    companion object {
        private const val TAG = "MaxScenePlanner"
        @Volatile private var instance: MaxScenePlannerAndReviewEngine? = null

        fun getInstance(context: Context): MaxScenePlannerAndReviewEngine {
            return instance ?: synchronized(this) {
                instance ?: MaxScenePlannerAndReviewEngine(context.applicationContext).also { instance = it }
            }
        }
    }

    private val consistencyStore = MaxCharacterConsistencyStore.getInstance(context)
    private val memoryBridge = MaxVideoProjectMemoryBridge.getInstance(context)

    private val _currentPlan = MutableStateFlow<VideoProjectPlan?>(null)
    val currentPlan: StateFlow<VideoProjectPlan?> = _currentPlan.asStateFlow()

    private val _isPlanning = MutableStateFlow(false)
    val isPlanning: StateFlow<Boolean> = _isPlanning.asStateFlow()

    /**
     * Creates a structured scene-by-scene review plan for any video prompt.
     */
    suspend fun planVideoScenes(
        topic: String,
        style: VideoStylePreset = VideoStylePreset.CINEMATIC_4K
    ): VideoProjectPlan = withContext(Dispatchers.Default) {
        _isPlanning.value = true
        Log.i(TAG, "Planning video scenes for: '$topic' in style ${style.displayName}")

        // 1. Recall past user preferences and character lore from Phase 1 Memory
        val memoryPreferences = memoryBridge.recallVideoPreferences()
        val detectedCharacters = memoryBridge.detectCharactersInTopic(topic)

        // Ensure character consistency profiles exist for all detected characters
        val characterProfiles = detectedCharacters.map { charName ->
            consistencyStore.getOrCreateProfile(charName, topic, style.displayName)
        }

        // 2. Generate structured scene breakdown
        val scenes = generateSceneBreakdown(topic, style, characterProfiles)

        val plan = VideoProjectPlan(
            topic = topic,
            title = "🎬 ${topic.take(30).trim().capitalize()} - Pre-Render Plan",
            stylePreset = style,
            totalDurationSec = scenes.sumOf { it.durationSec }.coerceIn(6, 12),
            scenes = scenes,
            charactersInvolved = characterProfiles.map { it.name },
            status = "Ready for Review"
        )

        _currentPlan.value = plan
        _isPlanning.value = false
        Log.i(TAG, "Generated ${scenes.size} scenes for project plan (${plan.id}).")
        return@withContext plan
    }

    private fun generateSceneBreakdown(
        topic: String,
        style: VideoStylePreset,
        characters: List<CharacterVisualProfile>
    ): List<ScenePlanItem> {
        val charSummary = if (characters.isNotEmpty()) {
            "Featuring: ${characters.joinToString(", ") { it.name }}"
        } else "Ambient Scene"

        val scenes = mutableListOf<ScenePlanItem>()

        // Scene 1: Establishing Shot
        val s1Prompt = consistencyStore.enrichScenePromptWithCharacters(
            "Establishing cinematic shot: $topic. High detail, atmospheric volumetric lighting, $style style."
        )
        scenes.add(
            ScenePlanItem(
                sceneNumber = 1,
                title = "Scene 1: Establishing Vista",
                visualPrompt = s1Prompt,
                cameraMovement = "Slow Cinematic Pan Forward",
                durationSec = 3,
                narrationText = "In a world of technological wonder, the journey begins with $topic.",
                characterNames = characters.map { it.name },
                thumbnailPreviewBase64 = generatePlaceholderThumbnail("Scene 1: $topic", "#00E5FF")
            )
        )

        // Scene 2: Core Action / Character Focus
        val s2Prompt = consistencyStore.enrichScenePromptWithCharacters(
            "Dynamic focal action: $topic with ${characters.joinToString { it.name }}. Expressive cinematography, fluid motion, pristine particle effects."
        )
        scenes.add(
            ScenePlanItem(
                sceneNumber = 2,
                title = "Scene 2: Core Action & Interaction",
                visualPrompt = s2Prompt,
                cameraMovement = "Orbit 360 with Dynamic Depth",
                durationSec = 3,
                narrationText = "Every detail comes to life as the story unfolds.",
                characterNames = characters.map { it.name },
                thumbnailPreviewBase64 = generatePlaceholderThumbnail("Scene 2: Action", "#00FF66")
            )
        )

        // Scene 3: Climax / Resolution
        val s3Prompt = consistencyStore.enrichScenePromptWithCharacters(
            "Dramatic grand finale: $topic. Epic scale, cinematic lens flare, beautiful lighting crescendo."
        )
        scenes.add(
            ScenePlanItem(
                sceneNumber = 3,
                title = "Scene 3: Dramatic Climax",
                visualPrompt = s3Prompt,
                cameraMovement = "Crane Boom Up & Slow Pull-Back",
                durationSec = 3,
                narrationText = "And thus, another milestone is forged.",
                characterNames = characters.map { it.name },
                thumbnailPreviewBase64 = generatePlaceholderThumbnail("Scene 3: Climax", "#BD00FF")
            )
        )

        return scenes
    }

    /**
     * Updates an individual scene's text/prompt during user review.
     */
    fun updateScene(sceneNumber: Int, newVisualPrompt: String, newNarration: String) {
        val plan = _currentPlan.value ?: return
        val updatedScenes = plan.scenes.map { scene ->
            if (scene.sceneNumber == sceneNumber) {
                scene.copy(
                    visualPrompt = consistencyStore.enrichScenePromptWithCharacters(newVisualPrompt),
                    narrationText = newNarration
                )
            } else {
                scene
            }
        }
        _currentPlan.value = plan.copy(scenes = updatedScenes)
    }

    /**
     * Toggles approval of a scene.
     */
    fun toggleSceneApproval(sceneNumber: Int, isApproved: Boolean) {
        val plan = _currentPlan.value ?: return
        val updatedScenes = plan.scenes.map { scene ->
            if (scene.sceneNumber == sceneNumber) scene.copy(isApproved = isApproved) else scene
        }
        _currentPlan.value = plan.copy(scenes = updatedScenes)
    }

    /**
     * Approves the full plan and converts it to a ready-to-render TextToVideoScriptRequest.
     */
    fun approveAndCreateRenderRequest(): TextToVideoScriptRequest? {
        val plan = _currentPlan.value ?: return null
        _currentPlan.value = plan.copy(isApprovedForRender = true, status = "Approved & Rendering")

        // Persist project and character preferences to Phase 1 memory
        memoryBridge.recordCompletedVideoProject(plan.title, plan.topic, plan.stylePreset.displayName)

        val fullCombinedScript = plan.scenes
            .filter { it.isApproved }
            .joinToString("\n\n") { "Scene ${it.sceneNumber} (${it.title}): ${it.visualPrompt} [Narration: ${it.narrationText}]" }

        return TextToVideoScriptRequest(
            topicOrScript = fullCombinedScript,
            stylePreset = plan.stylePreset,
            cameraMotion = CameraMotionType.ORBIT_360,
            aspectRatio = "16:9",
            durationSec = plan.totalDurationSec.coerceIn(5, 8),
            includeMusic = true,
            videoType = VideoGenerationType.STORY_ANIMATION
        )
    }

    /**
     * Renders an approved project directly using the Veo Video synthesis engine.
     */
    suspend fun renderApprovedProject(plan: VideoProjectPlan): Result<VeoVideoProject> = withContext(Dispatchers.IO) {
        _currentPlan.value = plan.copy(isApprovedForRender = true, status = "Rendering Synthesized Video")
        memoryBridge.recordCompletedVideoProject(plan.title, plan.topic, plan.stylePreset.displayName)

        val fullScript = plan.scenes
            .filter { it.isApproved }
            .joinToString("\n\n") { "Scene ${it.sceneNumber} (${it.title}): ${it.visualPrompt}" }

        val request = TextToVideoScriptRequest(
            topicOrScript = fullScript.ifBlank { plan.topic },
            stylePreset = plan.stylePreset,
            cameraMotion = CameraMotionType.ORBIT_360,
            aspectRatio = "16:9",
            durationSec = plan.totalDurationSec.coerceIn(5, 8),
            includeMusic = true,
            videoType = VideoGenerationType.STORY_ANIMATION
        )

        VeoVideoService.generateTextToVideo(context, request) { _, _ -> }
    }

    /**
     * Synthesizes a high-contrast cybernetic preview thumbnail banner.
     */
    private fun generatePlaceholderThumbnail(label: String, hexColor: String): String {
        try {
            val bitmap = Bitmap.createBitmap(320, 180, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.parseColor("#0D1117"))

            val paint = Paint().apply {
                color = Color.parseColor(hexColor)
                style = Paint.Style.STROKE
                strokeWidth = 4f
                isAntiAlias = true
            }
            canvas.drawRect(8f, 8f, 312f, 172f, paint)

            val textPaint = Paint().apply {
                color = Color.WHITE
                textSize = 18f
                isFakeBoldText = true
                isAntiAlias = true
            }
            canvas.drawText(label.take(24), 20f, 95f, textPaint)

            val subPaint = Paint().apply {
                color = Color.parseColor("#8B949E")
                textSize = 12f
                isAntiAlias = true
            }
            canvas.drawText("PREVIEW THUMBNAIL", 20f, 125f, subPaint)

            val baos = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 90, baos)
            return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        } catch (e: Exception) {
            return ""
        }
    }
}
