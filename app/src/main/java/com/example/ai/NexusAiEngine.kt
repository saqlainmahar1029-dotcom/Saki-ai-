package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.core.PublicFeedEntry
import com.example.data.BrandingConcept
import com.example.data.NicheOption
import com.example.data.ResearchFinding
import com.example.data.VideoFormat
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "NexusAiEngine"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val IMAGE_MODEL = "gemini-nano-banana-2.1"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class AssistantDecision(
    val action: String,
    val reply: String,
    val parameter: String,
)

data class GeneratedStoryBundle(
    val storyTitle: String,
    val hook: String,
    val characters: String,
    val fullScript: String,
    val scenesSummary: String,
)

data class GeneratedAudioEditBundle(
    val voiceDirection: String,
    val musicSfxPlan: String,
    val editingPlan: String,
)

data class GeneratedGrowthBundle(
    val thumbnailConcept: String,
    val seoTitle: String,
    val seoDescription: String,
    val seoTags: String,
    val hashtags: String,
)

data class GeneratedDailyReportContent(
    val summary: String,
    val highlights: String,
    val recommendations: String,
)

class NexusAiEngine {

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private fun buildTextModel(modelName: String, level: ThinkingLevel, systemText: String? = null): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = systemText?.let { content { text(it) } }
        )

    private fun buildJsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int = 6144,
        systemText: String? = null,
    ): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = maxTokens
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = systemText?.let { content { text(it) } }
        )

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun streamText(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String,
    ): String = runWithFallback(primary, fallback) { model ->
        val sb = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) sb.append(delta)
        }
        sb.toString()
    }

    // --- 1. Natural Language Owner Assistant (Roman Urdu / Urdu / English) ---

    private val assistantSchema = Schema.obj(
        properties = mapOf(
            "action" to Schema.enumeration(
                values = listOf(
                    "START_AUTOMATION",
                    "PAUSE_AUTOMATION",
                    "RESUME_AUTOMATION",
                    "STOP_AUTOMATION",
                    "RUN_RESEARCH",
                    "DISCOVER_NICHES",
                    "GENERATE_VIDEO",
                    "GENERATE_REPORT",
                    "SHOW_AGENTS_STATUS",
                    "SHOW_ANALYTICS",
                    "SHOW_CLOUD_STATUS",
                    "UPDATE_SCHEDULE",
                    "SAVE_MEMORY",
                    "GENERAL_REPLY"
                ),
                description = "Exact action for the orchestrator to execute."
            ),
            "reply" to Schema.string(description = "Helpful, concise response matching the owner's language (Roman Urdu, Urdu, or English). Never claim an unperformed video upload or MP4 render succeeded."),
            "parameter" to Schema.string(description = "Optional topic, schedule string, or memory note extracted from the command. Empty string if none.")
        )
    )

    private val assistantSystem = """
        You are NEXUS AI, an autonomous YouTube Intelligence & Production Assistant.
        Understand Roman Urdu (e.g., 'Jarvis, automation start karo', 'Research naye viral topics', 'Ek aur video generate karo', 'Production pause karo', 'Mujhe aaj ki report dikhao', 'Cloud server ka status batao'), Urdu, and English.
        Map commands to the exact action enum so the app executes real backend work.
        Be truthful: never claim a video MP4 was uploaded to YouTube Studio or claim fake analytics numbers.
    """.trimIndent()

    private val primaryAssistant by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, assistantSchema, 2048, assistantSystem) }
    private val fallbackAssistant by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, assistantSchema, 2048, assistantSystem) }

    suspend fun parseAssistantCommand(command: String, contextSummary: String): Result<AssistantDecision> = try {
        val raw = streamText(
            primaryAssistant,
            fallbackAssistant,
            "Current System Context:\n$contextSummary\n\nOwner Command: $command"
        )
        val json = JSONObject(raw)
        Result.success(
            AssistantDecision(
                action = json.optString("action", "GENERAL_REPLY"),
                reply = json.optString("reply", "Command received."),
                parameter = json.optString("parameter", "")
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "parseAssistantCommand failed", e)
        Result.failure(e)
    }

    // --- 2. Niche Discovery Intelligence ---

    private val nicheSchema = Schema.obj(
        properties = mapOf(
            "niches" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(),
                        "demandLevel" to Schema.string(),
                        "saturationLevel" to Schema.string(),
                        "difficulty" to Schema.string(),
                        "originalityOpportunity" to Schema.string(),
                        "policyCompatibility" to Schema.string(),
                        "summary" to Schema.string(),
                    )
                )
            )
        )
    )

    private val primaryNiche by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, nicheSchema, 6144) }
    private val fallbackNiche by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, nicheSchema, 6144) }

    suspend fun discoverNiches(language: String, publicHeadlines: List<PublicFeedEntry>): Result<List<NicheOption>> = try {
        val headlineBlock = if (publicHeadlines.isEmpty()) "No external RSS headlines returned."
        else publicHeadlines.joinToString("\n") { "- ${it.title} (${it.sourceName}, ${it.publishedDate})" }
        val prompt = """
            You are the NEXUS AI Niche Discovery Agent.
            Evaluate 5 high-potential YouTube niches suitable for original storytelling / documentary / animation content in $language.
            Include categories such as AI animated stories, 3D animated stories, mystery/suspense, emotional storytelling, or documentary.
            Ground demand observations honestly — DO NOT invent exact subscriber counts, view counts, or revenue numbers.
            Public RSS headlines for context:
            $headlineBlock
        """.trimIndent()
        val raw = streamText(primaryNiche, fallbackNiche, prompt)
        val arr = JSONObject(raw).getJSONArray("niches")
        val list = (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            NicheOption(
                name = o.optString("name"),
                demandLevel = o.optString("demandLevel"),
                saturationLevel = o.optString("saturationLevel"),
                difficulty = o.optString("difficulty"),
                originalityOpportunity = o.optString("originalityOpportunity"),
                policyCompatibility = o.optString("policyCompatibility"),
                summary = o.optString("summary"),
            )
        }
        Result.success(list)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "discoverNiches failed", e)
        Result.failure(e)
    }

    // --- 3. Channel Branding Assistant ---

    private val brandingSchema = Schema.obj(
        properties = mapOf(
            "concepts" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "channelName" to Schema.string(),
                        "handleSuggestion" to Schema.string(),
                        "tagline" to Schema.string(),
                        "description" to Schema.string(),
                        "keywords" to Schema.string(),
                        "brandColors" to Schema.string(),
                        "logoPrompt" to Schema.string(),
                        "bannerPrompt" to Schema.string(),
                        "thumbnailIdentity" to Schema.string(),
                        "positioning" to Schema.string(),
                    )
                )
            )
        )
    )

    private val primaryBranding by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, brandingSchema, 6144) }
    private val fallbackBranding by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, brandingSchema, 6144) }

    suspend fun generateBrandingConcepts(niche: String, language: String, existingChannel: String): Result<List<BrandingConcept>> = try {
        val prompt = """
            You are the NEXUS AI Channel Branding Agent.
            Create 3 original, commercial-grade YouTube channel brand identities for niche "$niche" targeting $language audiences.
            Current channel context: "$existingChannel".
            Provide clean handle suggestions (do NOT claim guaranteed availability), full YouTube About description, SEO keywords, cohesive brand hex palette, high-craft logo image prompt, banner image prompt, thumbnail identity rules, and content positioning.
        """.trimIndent()
        val raw = streamText(primaryBranding, fallbackBranding, prompt)
        val arr = JSONObject(raw).getJSONArray("concepts")
        val list = (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            BrandingConcept(
                channelName = o.optString("channelName"),
                handleSuggestion = o.optString("handleSuggestion"),
                tagline = o.optString("tagline"),
                description = o.optString("description"),
                keywords = o.optString("keywords"),
                brandColors = o.optString("brandColors"),
                logoPrompt = o.optString("logoPrompt"),
                bannerPrompt = o.optString("bannerPrompt"),
                thumbnailIdentity = o.optString("thumbnailIdentity"),
                positioning = o.optString("positioning"),
            )
        }
        Result.success(list)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "generateBrandingConcepts failed", e)
        Result.failure(e)
    }

    // --- 4. Research & Trend Synthesis ---

    private val researchSchema = Schema.obj(
        properties = mapOf(
            "findings" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "topic" to Schema.string(),
                        "category" to Schema.string(),
                        "summary" to Schema.string(),
                        "originalityAngle" to Schema.string(),
                        "demandSignal" to Schema.string(),
                        "saturationSignal" to Schema.string(),
                        "sourceTitle" to Schema.string(),
                        "sourceUrl" to Schema.string(),
                        "sourceDate" to Schema.string(),
                    )
                )
            )
        )
    )

    private val primaryResearch by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, researchSchema, 6144) }
    private val fallbackResearch by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, researchSchema, 6144) }

    suspend fun synthesizeResearch(
        niche: String,
        language: String,
        feeds: List<PublicFeedEntry>,
        previousTopics: List<String>,
    ): Result<List<ResearchFinding>> = try {
        val feedText = if (feeds.isEmpty()) "No live RSS items available."
        else feeds.joinToString("\n") { "- Title: ${it.title} | Source: ${it.sourceName} | Date: ${it.publishedDate} | URL: ${it.link}" }
        val prevText = if (previousTopics.isEmpty()) "None" else previousTopics.take(15).joinToString(", ")
        val prompt = """
            You are the NEXUS AI Research Agent and Trend Intelligence Agent.
            Analyze the public feed items below and produce 5 original YouTube video topic opportunities inside the locked niche "$niche" for $language audiences.
            Avoid repeating these previous topics: $prevText.
            Preserve real source titles, URLs, and dates when grounded in feed items; if proposing an evergreen creative angle, label sourceTitle as "Creative Trend Analysis".
            Never invent exact view/subscriber statistics or copy another creator's script.
            Public sources:
            $feedText
        """.trimIndent()
        val raw = streamText(primaryResearch, fallbackResearch, prompt)
        val arr = JSONObject(raw).getJSONArray("findings")
        val list = (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            ResearchFinding(
                topic = o.optString("topic"),
                category = o.optString("category"),
                summary = o.optString("summary"),
                originalityAngle = o.optString("originalityAngle"),
                demandSignal = o.optString("demandSignal"),
                saturationSignal = o.optString("saturationSignal"),
                sourceTitle = o.optString("sourceTitle"),
                sourceUrl = o.optString("sourceUrl"),
                sourceDate = o.optString("sourceDate"),
            )
        }
        Result.success(list)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "synthesizeResearch failed", e)
        Result.failure(e)
    }

    // --- 5. Production Pipeline Stage A: Story, Characters, Script, Scenes ---

    private val storySchema = Schema.obj(
        properties = mapOf(
            "storyTitle" to Schema.string(),
            "hook" to Schema.string(),
            "characters" to Schema.string(),
            "fullScript" to Schema.string(),
            "scenesSummary" to Schema.string(),
        )
    )

    private val primaryStory by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, storySchema, 8192) }
    private val fallbackStory by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, storySchema, 8192) }

    suspend fun generateStoryAndScript(
        topic: String,
        niche: String,
        format: VideoFormat,
        language: String,
        style: String,
        memoryContext: String,
    ): Result<GeneratedStoryBundle> = try {
        val prompt = """
            You are NEXUS AI Story Development, Character Design, and Scriptwriting Agents.
            Create a completely original, captivating ${format.label} (${format.ratio}) script on topic: "$topic".
            Niche: $niche | Language: $language | Editing Mood: $style.
            CRITICAL RULES:
            - No subtitles, no captions, no spoken-word text overlays inside the visual scenes.
            - Maintain character visual consistency across scenes.
            - Write natural spoken narration optimized for TTS/voiceover in $language.
            - Include a sharp opening hook (first 3 seconds for Shorts) and a memorable ending.
            - Respect persistent channel memory below:
            $memoryContext
        """.trimIndent()
        val raw = streamText(primaryStory, fallbackStory, prompt)
        val json = JSONObject(raw)
        Result.success(
            GeneratedStoryBundle(
                storyTitle = json.optString("storyTitle", topic),
                hook = json.optString("hook"),
                characters = json.optString("characters"),
                fullScript = json.optString("fullScript"),
                scenesSummary = json.optString("scenesSummary"),
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "generateStoryAndScript failed", e)
        Result.failure(e)
    }

    // --- 6. Production Pipeline Stage B: Voice, Music, SFX & FFmpeg Editing Plan ---

    private val audioEditSchema = Schema.obj(
        properties = mapOf(
            "voiceDirection" to Schema.string(),
            "musicSfxPlan" to Schema.string(),
            "editingPlan" to Schema.string(),
        )
    )

    private val primaryAudioEdit by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, audioEditSchema, 4096) }
    private val fallbackAudioEdit by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, audioEditSchema, 4096) }

    suspend fun generateAudioAndEditingPlan(
        storyTitle: String,
        scenesSummary: String,
        format: VideoFormat,
        language: String,
        style: String,
    ): Result<GeneratedAudioEditBundle> = try {
        val prompt = """
            You are NEXUS AI Voice Generation, Music, Sound Design, Animation, and Professional Editing Agents.
            Build a real, actionable production specification for "$storyTitle" (${format.ratio}, $language, style: $style).
            Provide:
            1) voiceDirection: narrator persona, tone, emotional beats, pacing, pronunciation tips.
            2) musicSfxPlan: original copyright-safe music cues, ambient layers, SFX timestamps.
            3) editingPlan: scene transitions, color grading LUT mood, smooth zoom/camera motion, speed ramps, and exact FFmpeg filtergraph parameters (NO subtitles, NO captions, NO text overlays; logo watermark only).
            Scenes:
            $scenesSummary
        """.trimIndent()
        val raw = streamText(primaryAudioEdit, fallbackAudioEdit, prompt)
        val json = JSONObject(raw)
        Result.success(
            GeneratedAudioEditBundle(
                voiceDirection = json.optString("voiceDirection"),
                musicSfxPlan = json.optString("musicSfxPlan"),
                editingPlan = json.optString("editingPlan"),
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "generateAudioAndEditingPlan failed", e)
        Result.failure(e)
    }

    // --- 7. Production Pipeline Stage C: Thumbnail & SEO ---

    private val growthSchema = Schema.obj(
        properties = mapOf(
            "thumbnailConcept" to Schema.string(),
            "seoTitle" to Schema.string(),
            "seoDescription" to Schema.string(),
            "seoTags" to Schema.string(),
            "hashtags" to Schema.string(),
        )
    )

    private val primaryGrowth by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, growthSchema, 4096) }
    private val fallbackGrowth by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, growthSchema, 4096) }

    suspend fun generateThumbnailAndSeo(
        storyTitle: String,
        hook: String,
        niche: String,
        language: String,
        brandColors: String,
    ): Result<GeneratedGrowthBundle> = try {
        val prompt = """
            You are NEXUS AI Thumbnail Intelligence Agent and SEO Agent.
            Generate original, non-clickbait thumbnail art direction and search-friendly YouTube metadata for:
            Title seed: "$storyTitle" | Niche: $niche | Language: $language | Brand Palette: $brandColors
            Hook: $hook
            Include composition, subject expression, contrast, lighting, and prompt text inside thumbnailConcept.
        """.trimIndent()
        val raw = streamText(primaryGrowth, fallbackGrowth, prompt)
        val json = JSONObject(raw)
        Result.success(
            GeneratedGrowthBundle(
                thumbnailConcept = json.optString("thumbnailConcept"),
                seoTitle = json.optString("seoTitle", storyTitle),
                seoDescription = json.optString("seoDescription"),
                seoTags = json.optString("seoTags"),
                hashtags = json.optString("hashtags"),
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "generateThumbnailAndSeo failed", e)
        Result.failure(e)
    }

    // --- 8. Comment Analysis (Auto-reply OFF by default) ---

    private val primaryComment by lazy {
        buildTextModel(
            PRIMARY_MODEL,
            ThinkingLevel.LOW,
            "Analyze YouTube comments accurately. Identify sentiment, potential spam, frequent questions, and suggest polite original replies. Remind that automatic replies stay OFF unless owner enables them."
        )
    }
    private val fallbackComment by lazy {
        buildTextModel(
            FALLBACK_MODEL,
            ThinkingLevel.MINIMAL,
            "Analyze YouTube comments accurately. Identify sentiment, potential spam, frequent questions, and suggest polite original replies."
        )
    }

    suspend fun analyzeComments(rawComments: String, language: String): Result<String> = try {
        val text = streamText(
            primaryComment,
            fallbackComment,
            "Respond in $language or English matching the input. Analyze these comments:\n$rawComments"
        )
        Result.success(text)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "analyzeComments failed", e)
        Result.failure(e)
    }

    // --- 9. Daily Intelligence Report ---

    private val reportSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(),
            "highlights" to Schema.string(),
            "recommendations" to Schema.string(),
        )
    )

    private val primaryReport by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, reportSchema, 4096) }
    private val fallbackReport by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, reportSchema, 4096) }

    suspend fun generateDailyReport(recordedTelemetry: String, language: String): Result<GeneratedDailyReportContent> = try {
        val prompt = """
            You are NEXUS AI Analytics & Daily Report Agent.
            Write a crisp, factual daily intelligence report strictly grounded in the recorded system data below.
            DO NOT invent views, subscribers, completed MP4 uploads, or revenue that are not present in the telemetry.
            Language: $language (or English).
            Telemetry:
            $recordedTelemetry
        """.trimIndent()
        val raw = streamText(primaryReport, fallbackReport, prompt)
        val json = JSONObject(raw)
        Result.success(
            GeneratedDailyReportContent(
                summary = json.optString("summary"),
                highlights = json.optString("highlights"),
                recommendations = json.optString("recommendations"),
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "generateDailyReport failed", e)
        Result.failure(e)
    }

    // --- 10. Optional Runtime Thumbnail Artwork Generation (Requires Firebase Blaze Plan) ---

    suspend fun generateThumbnailImage(prompt: String): Result<Bitmap> = try {
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(AspectRatio.LANDSCAPE_16x9)
                .setImageSize(ImageSize.SIZE_1K)
                .build()
        }
        val imageModel = Firebase.ai.generativeModel(
            modelName = IMAGE_MODEL,
            generationConfig = config,
        )
        val bitmap = withTimeout(60_000L) {
            val response = imageModel.generateContent(prompt)
            response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()?.image
        }
        if (bitmap != null) {
            Result.success(bitmap)
        } else {
            Result.failure(IllegalStateException("No image was returned. Note: Gemini image models require the Firebase Blaze plan."))
        }
    } catch (e: TimeoutCancellationException) {
        Result.failure(IllegalStateException("Image generation timed out after 60 seconds."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "generateThumbnailImage failed", e)
        Result.failure(
            IllegalStateException(
                e.localizedMessage
                    ?: "Image generation unavailable. Gemini image generation requires Firebase Blaze billing (not silently enabled)."
            )
        )
    }
}
