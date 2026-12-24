package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AutomationState { IDLE, RUNNING, PAUSED, STOPPED }

enum class AgentExecutionStatus { WAITING, QUEUED, RUNNING, COMPLETED, FAILED, RETRYING, PAUSED }

enum class JobStatus { QUEUED, RUNNING, PAUSED, COMPLETED, FAILED, RETRYING }

enum class VideoFormat(val label: String, val ratio: String) {
    SHORT_9_16("YouTube Short", "9:16"),
    LONG_16_9("Long-Form Video", "16:9"),
    SQUARE_1_1("Square Cut", "1:1"),
}

val SUPPORTED_CONTENT_LANGUAGES = listOf(
    "English",
    "Urdu",
    "Hindi",
    "Sindhi",
    "Saraiki",
    "Arabic",
    "Spanish",
    "French",
)

val EDITING_STYLES = listOf(
    "Cinematic",
    "Fast-paced Shorts",
    "Emotional Storytelling",
    "Mystery & Suspense",
    "Documentary",
    "2D Animation",
    "3D Animation",
    "Realistic AI Drama",
)

val DEFAULT_PRIORITY_ORDER = listOf(
    "Owner commands",
    "Critical recovery tasks",
    "Scheduled publishing",
    "Active production jobs",
    "Research and analytics",
)

@Keep
@IgnoreExtraProperties
data class ChannelProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val channelName: String = "My YouTube Channel",
    val channelHandle: String = "",
    val channelId: String = "",
    val channelDescription: String = "",
    val selectedNiche: String = "",
    val contentLanguage: String = "English",
    val brandColors: String = "Obsidian #05070B, Electric Blue #3B82F6, Ultraviolet #8B5CF6",
    val thumbnailStyle: String = "High-contrast cinematic subject, bold focal lighting, clean composition",
    val automationState: String = AutomationState.IDLE.name,
    val dailyTargetShorts: Long = 2L,
    val autoPublishEnabled: Boolean = false,
    val autoCommentReplyEnabled: Boolean = false,
    val scheduleSummary: String = "2 Shorts/day (12:00 & 19:00 local)",
    val priorityOrder: List<String> = DEFAULT_PRIORITY_ORDER,
    val activeTaskSummary: String = "Standing by for START command",
    val publicSubscribers: String = "Unavailable (OAuth Analytics scope not linked)",
    val publicViews: String = "Unavailable (OAuth Analytics scope not linked)",
    @ServerTimestamp val lastSyncedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun stateEnum(): AutomationState =
        enumValues<AutomationState>().firstOrNull { it.name == automationState } ?: AutomationState.IDLE
}

@Keep
@IgnoreExtraProperties
data class AgentState(
    @DocumentId val id: String = "",
    val userId: String = "",
    val agentKey: String = "",
    val displayName: String = "",
    val roleSummary: String = "",
    val groupName: String = "Core",
    val status: String = AgentExecutionStatus.WAITING.name,
    val lastTask: String = "",
    val lastOutput: String = "",
    val lastError: String = "",
    val runCount: Long = 0L,
    val errorCount: Long = 0L,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun statusEnum(): AgentExecutionStatus =
        enumValues<AgentExecutionStatus>().firstOrNull { it.name == status } ?: AgentExecutionStatus.WAITING
}

@Keep
@IgnoreExtraProperties
data class ProductionJob(
    @DocumentId val id: String = "",
    val userId: String = "",
    val topic: String = "",
    val niche: String = "",
    val format: String = VideoFormat.SHORT_9_16.name,
    val language: String = "English",
    val editingStyle: String = "Cinematic",
    val status: String = JobStatus.QUEUED.name,
    val currentStage: String = "Queued",
    val progressPercent: Long = 0L,
    val priority: Long = 4L,
    val dedupHash: String = "",
    val storyTitle: String = "",
    val hook: String = "",
    val fullScript: String = "",
    val characters: String = "",
    val scenesSummary: String = "",
    val voiceDirection: String = "",
    val musicSfxPlan: String = "",
    val editingPlan: String = "",
    val thumbnailConcept: String = "",
    val seoTitle: String = "",
    val seoDescription: String = "",
    val seoTags: String = "",
    val hashtags: String = "",
    val scheduleSlot: String = "",
    val retryCount: Long = 0L,
    val errorMessage: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun statusEnum(): JobStatus =
        enumValues<JobStatus>().firstOrNull { it.name == status } ?: JobStatus.QUEUED

    fun formatEnum(): VideoFormat =
        enumValues<VideoFormat>().firstOrNull { it.name == format } ?: VideoFormat.SHORT_9_16
}

@Keep
@IgnoreExtraProperties
data class ResearchFinding(
    @DocumentId val id: String = "",
    val userId: String = "",
    val topic: String = "",
    val category: String = "",
    val summary: String = "",
    val originalityAngle: String = "",
    val demandSignal: String = "",
    val saturationSignal: String = "",
    val sourceTitle: String = "",
    val sourceUrl: String = "",
    val sourceDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MemoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "Preference",
    val title: String = "",
    val content: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AssistantMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sender: String = "USER",
    val text: String = "",
    val executedAction: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DailyReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val reportDate: String = "",
    val summary: String = "",
    val highlights: String = "",
    val errorsSummary: String = "",
    val recommendations: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ErrorLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val source: String = "",
    val message: String = "",
    val recoveryAction: String = "",
    val resolved: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class NicheOption(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val demandLevel: String = "",
    val saturationLevel: String = "",
    val difficulty: String = "",
    val originalityOpportunity: String = "",
    val policyCompatibility: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BrandingConcept(
    @DocumentId val id: String = "",
    val userId: String = "",
    val channelName: String = "",
    val handleSuggestion: String = "",
    val tagline: String = "",
    val description: String = "",
    val keywords: String = "",
    val brandColors: String = "",
    val logoPrompt: String = "",
    val bannerPrompt: String = "",
    val thumbnailIdentity: String = "",
    val positioning: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

data class AgentDefinition(
    val key: String,
    val displayName: String,
    val roleSummary: String,
    val groupName: String,
    val sortOrder: Long,
)

val NEXUS_AGENTS_CATALOG: List<AgentDefinition> = listOf(
    AgentDefinition("main_intelligence", "Main Intelligence Agent", "Central orchestrator assigning tasks across all agents.", "Intelligence", 1),
    AgentDefinition("research", "Research Agent", "Gathers real public RSS & news sources and verifies angles.", "Intelligence", 2),
    AgentDefinition("trend_intelligence", "Trend Intelligence Agent", "Detects growing topics and filters saturated ideas.", "Intelligence", 3),
    AgentDefinition("niche_discovery", "Niche Discovery Agent", "Evaluates demand, saturation, difficulty & policy fit.", "Intelligence", 4),
    AgentDefinition("channel_branding", "Channel Branding Agent", "Creates names, handles, logos, banners & positioning.", "Intelligence", 5),
    AgentDefinition("story_development", "Story Development Agent", "Designs original story arcs, hooks, pacing & endings.", "Creative", 6),
    AgentDefinition("scriptwriting", "Scriptwriting Agent", "Writes multilingual narration and dialogue scripts.", "Creative", 7),
    AgentDefinition("character_design", "Character Design Agent", "Maintains consistent character sheets & visual traits.", "Creative", 8),
    AgentDefinition("image_generation", "Image Generation Agent", "Builds scene visual prompts (Blaze needed for Imagen render).", "Production", 9),
    AgentDefinition("video_generation", "Video Generation Agent", "Plans scene motion & modular video generation specs.", "Production", 10),
    AgentDefinition("animation", "Animation Agent", "Directs 2D/3D camera motion & environmental choreography.", "Production", 11),
    AgentDefinition("professional_editing", "Professional Editing Agent", "Generates FFmpeg/timeline editing, grading & zoom plans.", "Production", 12),
    AgentDefinition("voice_generation", "Voice Generation Agent", "Directs multilingual narration delivery & TTS playback.", "Audio", 13),
    AgentDefinition("music", "Music Agent", "Selects original mood-matched musical beds & cues.", "Audio", 14),
    AgentDefinition("sound_design", "Sound Design Agent", "Plans ambience, SFX timing & mix balance.", "Audio", 15),
    AgentDefinition("thumbnail", "Thumbnail Agent", "Crafts high-contrast original thumbnail art direction.", "Growth", 16),
    AgentDefinition("seo", "SEO Agent", "Builds titles, descriptions, tags & hashtags without clickbait.", "Growth", 17),
    AgentDefinition("publishing", "Publishing Agent", "Manages scheduling, dedup checks & upload readiness.", "Growth", 18),
    AgentDefinition("analytics", "Analytics Agent", "Tracks recorded pipeline stats & channel readiness.", "Growth", 19),
    AgentDefinition("memory", "Memory Agent", "Preserves niche, history, preferences & lessons learned.", "Operations", 20),
    AgentDefinition("cloud_scheduling", "Cloud Scheduling Agent", "Coordinates Firestore task queue & 2 Shorts/day cadence.", "Operations", 21),
    AgentDefinition("error_recovery", "Error Recovery Agent", "Monitors failures, retries up to 5x & logs recovery.", "Operations", 22),
)

fun makeDedupHash(topic: String, language: String, format: String): String {
    val norm = "${topic.trim().lowercase()}|${language.trim().lowercase()}|$format"
    return norm.hashCode().toUInt().toString(16).padStart(8, '0')
}
