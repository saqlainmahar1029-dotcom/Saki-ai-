package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.NexusAiEngine
import com.example.core.PublicFeedEntry
import com.example.core.PublicFeedService
import com.example.data.AgentExecutionStatus
import com.example.data.AgentState
import com.example.data.AutomationState
import com.example.data.BrandingConcept
import com.example.data.ChannelProfile
import com.example.data.DailyReport
import com.example.data.ErrorLog
import com.example.data.JobStatus
import com.example.data.MemoryItem
import com.example.data.NicheOption
import com.example.data.ProductionJob
import com.example.data.ResearchFinding
import com.example.data.VideoFormat
import com.example.data.AssistantMessage
import com.example.data.makeDedupHash
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "NexusVM"
private const val STOP_TIMEOUT_MS = 5000L

sealed interface StreamState<out T> {
    data object Loading : StreamState<Nothing>
    data class Success<T>(val data: T) : StreamState<T>
    data class Error(val message: String) : StreamState<Nothing>
}

sealed interface ImageGenState {
    data object Idle : ImageGenState
    data object Loading : ImageGenState
    data class Success(val bitmap: Bitmap, val prompt: String) : ImageGenState
    data class Error(val message: String) : ImageGenState
}

enum class NexusDestination(val label: String) {
    HOME("Home"),
    ASSISTANT("Assistant"),
    STUDIO("Studio"),
    RESEARCH("Research"),
    AGENTS("Agents"),
    ANALYTICS("Analytics"),
    SETTINGS("Settings"),
}

class NexusViewModel(
    private val repository: com.example.data.NexusRepository,
    private val currentUserId: String,
    private val userDisplayName: String?,
    private val userEmail: String?,
    private val aiEngine: NexusAiEngine = NexusAiEngine(),
    private val feedService: PublicFeedService = PublicFeedService(),
) : ViewModel() {

    private val _currentDestination = MutableStateFlow(NexusDestination.HOME)
    val currentDestination: StateFlow<NexusDestination> = _currentDestination.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _busyLabel = MutableStateFlow("")
    val busyLabel: StateFlow<String> = _busyLabel.asStateFlow()

    private val _commentAnalysisResult = MutableStateFlow<String?>(null)
    val commentAnalysisResult: StateFlow<String?> = _commentAnalysisResult.asStateFlow()

    private val _publicChannelVideos = MutableStateFlow<List<PublicFeedEntry>>(emptyList())
    val publicChannelVideos: StateFlow<List<PublicFeedEntry>> = _publicChannelVideos.asStateFlow()

    private val _imageGenState = MutableStateFlow<ImageGenState>(ImageGenState.Idle)
    val imageGenState: StateFlow<ImageGenState> = _imageGenState.asStateFlow()

    private var automationLoopJob: Job? = null

    val channelProfileState: StateFlow<StreamState<ChannelProfile?>> =
        repository.observeChannelProfile(currentUserId).toStreamState("channel_profile")

    val agentsState: StateFlow<StreamState<List<AgentState>>> =
        repository.observeAgents(currentUserId).toStreamState("agents")

    val jobsState: StateFlow<StreamState<List<ProductionJob>>> =
        repository.observeJobs(currentUserId).toStreamState("production_jobs")

    val researchState: StateFlow<StreamState<List<ResearchFinding>>> =
        repository.observeResearch(currentUserId).toStreamState("research_findings")

    val memoriesState: StateFlow<StreamState<List<MemoryItem>>> =
        repository.observeMemories(currentUserId).toStreamState("memories")

    val messagesState: StateFlow<StreamState<List<AssistantMessage>>> =
        repository.observeMessages(currentUserId).toStreamState("assistant_messages")

    val reportsState: StateFlow<StreamState<List<DailyReport>>> =
        repository.observeReports(currentUserId).toStreamState("daily_reports")

    val errorsState: StateFlow<StreamState<List<ErrorLog>>> =
        repository.observeErrors(currentUserId).toStreamState("error_logs")

    val nichesState: StateFlow<StreamState<List<NicheOption>>> =
        repository.observeNiches(currentUserId).toStreamState("niche_options")

    val brandingState: StateFlow<StreamState<List<BrandingConcept>>> =
        repository.observeBranding(currentUserId).toStreamState("branding_concepts")

    val ownerEmailLabel: String
        get() = userEmail ?: "Connected Google Account"

    init {
        viewModelScope.launch {
            repository.bootstrapWorkspace(userDisplayName).onFailure { e ->
                _bannerMessage.value = "Workspace sync warning: ${e.localizedMessage ?: "Failed to initialize"}"
            }
        }
    }

    private fun <T> Flow<T>.toStreamState(label: String): StateFlow<StreamState<T>> =
        map<T, StreamState<T>> { StreamState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(TAG, "Stream error on $label", root)
                emit(StreamState.Error(root.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = StreamState.Loading,
            )

    fun navigate(destination: NexusDestination) {
        _currentDestination.value = destination
    }

    fun dismissBanner() {
        _bannerMessage.value = null
    }

    private fun profileOrNull(): ChannelProfile? =
        (channelProfileState.value as? StreamState.Success)?.data

    private fun jobsOrEmpty(): List<ProductionJob> =
        (jobsState.value as? StreamState.Success)?.data.orEmpty()

    private fun agentsOrEmpty(): List<AgentState> =
        (agentsState.value as? StreamState.Success)?.data.orEmpty()

    private fun researchOrEmpty(): List<ResearchFinding> =
        (researchState.value as? StreamState.Success)?.data.orEmpty()

    private fun memoriesOrEmpty(): List<MemoryItem> =
        (memoriesState.value as? StreamState.Success)?.data.orEmpty()

    private fun errorsOrEmpty(): List<ErrorLog> =
        (errorsState.value as? StreamState.Success)?.data.orEmpty()

    // --- AUTOMATION CONTROLS (START / PAUSE / RESUME / STOP) ---

    fun startAutomation() {
        if (automationLoopJob?.isActive == true) {
            _bannerMessage.value = "Automation orchestrator is already running."
            return
        }
        automationLoopJob = viewModelScope.launch {
            try {
                _isBusy.value = true
                _busyLabel.value = "Activating NEXUS AI Orchestrator..."
                repository.updateChannelProfile(
                    mapOf(
                        "automationState" to AutomationState.RUNNING.name,
                        "activeTaskSummary" to "Orchestrator active: scanning trends & preparing next video",
                    )
                )
                repository.updateAgentState(
                    "main_intelligence",
                    AgentExecutionStatus.RUNNING,
                    lastTask = "Autonomous cycle started",
                    incrementRun = true,
                )
                repository.updateAgentState(
                    "cloud_scheduling",
                    AgentExecutionStatus.RUNNING,
                    lastTask = "Scheduling pipeline slot (target ${profileOrNull()?.dailyTargetShorts ?: 2} Shorts/day)",
                    incrementRun = true,
                )

                // Step 1: Real public research & trend scan
                val profile = profileOrNull()
                val niche = profile?.selectedNiche?.takeIf { it.isNotBlank() } ?: "AI Animated Storytelling"
                val lang = profile?.contentLanguage?.takeIf { it.isNotBlank() } ?: "English"

                val researchOk = executeResearchInternal(niche, lang)
                if (!researchOk) {
                    repository.updateAgentState("main_intelligence", AgentExecutionStatus.FAILED, lastError = "Research stage failed")
                    repository.updateChannelProfile(
                        mapOf(
                            "automationState" to AutomationState.PAUSED.name,
                            "activeTaskSummary" to "Paused after research error — retry available",
                        )
                    )
                    return@launch
                }

                // Step 2: Check for queued/paused job first, otherwise pick fresh topic from research
                val pending = jobsOrEmpty().firstOrNull {
                    it.statusEnum() == JobStatus.QUEUED || it.statusEnum() == JobStatus.PAUSED
                }
                val jobId = if (pending != null) {
                    pending.id
                } else {
                    val freshTopic = researchOrEmpty().firstOrNull()?.topic
                        ?: "Original $niche Mystery Story"
                    val res = createJobWithDedup(
                        topic = freshTopic,
                        niche = niche,
                        format = VideoFormat.SHORT_9_16,
                        language = lang,
                        style = "Cinematic",
                        priority = 4L,
                    )
                    res.getOrElse { err ->
                        _bannerMessage.value = err.localizedMessage ?: "Failed to queue job"
                        return@launch
                    }
                }

                // Step 3: Execute real multi-agent production pipeline
                runProductionPipeline(jobId)

                repository.updateAgentState(
                    "main_intelligence",
                    AgentExecutionStatus.COMPLETED,
                    lastOutput = "Completed autonomous research + full production package for job $jobId.",
                )
                repository.updateAgentState(
                    "cloud_scheduling",
                    AgentExecutionStatus.COMPLETED,
                    lastOutput = "Production package stored in Firestore cloud database. External FFmpeg/OAuth uploader required for final MP4 publish.",
                )
                repository.updateChannelProfile(
                    mapOf(
                        "automationState" to AutomationState.IDLE.name,
                        "activeTaskSummary" to "Cycle complete — production package ready in Studio",
                    )
                )
                _bannerMessage.value = "Autonomous cycle completed! New production package ready in Studio."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "startAutomation error", e)
                repository.logError("Main Intelligence Agent", e.localizedMessage ?: "Orchestration failed")
                repository.updateAgentState("main_intelligence", AgentExecutionStatus.FAILED, lastError = e.localizedMessage, incrementError = true)
                repository.updateChannelProfile(
                    mapOf(
                        "automationState" to AutomationState.PAUSED.name,
                        "activeTaskSummary" to "Error recovery active: ${e.localizedMessage?.take(80)}",
                    )
                )
                _bannerMessage.value = "Automation error: ${e.localizedMessage ?: "Unknown failure"}"
            } finally {
                _isBusy.value = false
                _busyLabel.value = ""
            }
        }
    }

    fun pauseAutomation() {
        automationLoopJob?.cancel()
        automationLoopJob = null
        viewModelScope.launch {
            _isBusy.value = false
            _busyLabel.value = ""
            repository.updateChannelProfile(
                mapOf(
                    "automationState" to AutomationState.PAUSED.name,
                    "activeTaskSummary" to "Paused safely by owner — pending work preserved",
                )
            )
            repository.updateAgentState("main_intelligence", AgentExecutionStatus.PAUSED, lastTask = "Paused by owner")
            jobsOrEmpty().filter { it.statusEnum() == JobStatus.RUNNING }.forEach { job ->
                repository.updateProductionJob(job.id, mapOf("status" to JobStatus.PAUSED.name, "currentStage" to "Paused by owner"))
            }
            _bannerMessage.value = "Automation paused safely. Pending tasks are preserved."
        }
    }

    fun resumeAutomation() {
        val pausedOrQueued = jobsOrEmpty().firstOrNull {
            it.statusEnum() == JobStatus.PAUSED || it.statusEnum() == JobStatus.QUEUED
        }
        if (pausedOrQueued != null) {
            automationLoopJob?.cancel()
            automationLoopJob = viewModelScope.launch {
                _isBusy.value = true
                _busyLabel.value = "Resuming ${pausedOrQueued.topic}..."
                try {
                    repository.updateChannelProfile(
                        mapOf(
                            "automationState" to AutomationState.RUNNING.name,
                            "activeTaskSummary" to "Resumed: ${pausedOrQueued.topic.take(60)}",
                        )
                    )
                    runProductionPipeline(pausedOrQueued.id)
                    repository.updateChannelProfile(
                        mapOf(
                            "automationState" to AutomationState.IDLE.name,
                            "activeTaskSummary" to "Resumed job complete — ready in Studio",
                        )
                    )
                    _bannerMessage.value = "Resumed job completed!"
                } finally {
                    _isBusy.value = false
                    _busyLabel.value = ""
                }
            }
        } else {
            startAutomation()
        }
    }

    fun stopAutomation() {
        automationLoopJob?.cancel()
        automationLoopJob = null
        viewModelScope.launch {
            _isBusy.value = false
            _busyLabel.value = ""
            repository.updateChannelProfile(
                mapOf(
                    "automationState" to AutomationState.STOPPED.name,
                    "activeTaskSummary" to "Stopped by owner — no new jobs scheduled",
                )
            )
            repository.updateAgentState("main_intelligence", AgentExecutionStatus.WAITING, lastTask = "Stopped by owner")
            repository.updateAgentState("cloud_scheduling", AgentExecutionStatus.WAITING, lastTask = "Stopped by owner")
            _bannerMessage.value = "Automation stopped safely."
        }
    }

    // --- RESEARCH & TRENDS ---

    fun runResearchScan(customQuery: String = "") {
        viewModelScope.launch {
            _isBusy.value = true
            _busyLabel.value = "Scanning public trends & synthesizing..."
            try {
                val profile = profileOrNull()
                val niche = customQuery.ifBlank { profile?.selectedNiche?.ifBlank { "AI Storytelling" } ?: "AI Storytelling" }
                val lang = profile?.contentLanguage?.ifBlank { "English" } ?: "English"
                val ok = executeResearchInternal(niche, lang)
                if (ok) _bannerMessage.value = "Research complete! New grounded topic ideas saved."
            } finally {
                _isBusy.value = false
                _busyLabel.value = ""
            }
        }
    }

    private suspend fun executeResearchInternal(niche: String, language: String): Boolean {
        _busyLabel.value = "Fetching public RSS feeds for $niche..."
        repository.updateAgentState("research", AgentExecutionStatus.RUNNING, lastTask = "Public RSS scan: $niche", incrementRun = true)
        repository.updateAgentState("trend_intelligence", AgentExecutionStatus.RUNNING, lastTask = "Evaluating saturation & originality", incrementRun = true)

        val feedResult = feedService.fetchPublicNewsTrends("$niche YouTube")
        val feeds = feedResult.getOrElse {
            repository.logError("Public RSS Feed", it.localizedMessage ?: "RSS fetch failed", "Proceeding with AI trend synthesis")
            emptyList()
        }

        val previousTopics = (researchOrEmpty().map { it.topic } + jobsOrEmpty().map { it.topic }).distinct()
        val synthesis = aiEngine.synthesizeResearch(niche, language, feeds, previousTopics)
        return synthesis.fold(
            onSuccess = { items ->
                items.forEach { repository.addResearchFinding(it) }
                val summary = "Saved ${items.size} original topics (${feeds.size} live RSS items scanned)."
                repository.updateAgentState("research", AgentExecutionStatus.COMPLETED, lastOutput = summary)
                repository.updateAgentState("trend_intelligence", AgentExecutionStatus.COMPLETED, lastOutput = items.firstOrNull()?.topic ?: summary)
                repository.addMemory("Research", "Research Scan: $niche", summary)
                true
            },
            onFailure = { e ->
                repository.logError("Research Agent", e.localizedMessage ?: "Synthesis failed")
                repository.updateAgentState("research", AgentExecutionStatus.FAILED, lastError = e.localizedMessage, incrementError = true)
                repository.updateAgentState("trend_intelligence", AgentExecutionStatus.FAILED, lastError = e.localizedMessage, incrementError = true)
                _bannerMessage.value = "Research failed: ${e.localizedMessage ?: "Unknown error"}"
                false
            }
        )
    }

    fun fetchPublicChannelUploads(channelId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            _busyLabel.value = "Fetching public YouTube RSS feed..."
            try {
                feedService.fetchYouTubeChannelFeed(channelId).fold(
                    onSuccess = { entries ->
                        _publicChannelVideos.value = entries
                        repository.updateChannelProfile(mapOf("channelId" to channelId.trim()))
                        _bannerMessage.value = "Fetched ${entries.size} recent public videos via YouTube RSS."
                    },
                    onFailure = { e ->
                        _bannerMessage.value = e.localizedMessage ?: "Unable to fetch YouTube RSS feed."
                    }
                )
            } finally {
                _isBusy.value = false
                _busyLabel.value = ""
            }
        }
    }

    // --- NICHE DISCOVERY ---

    fun runNicheDiscovery() {
        viewModelScope.launch {
            _isBusy.value = true
            _busyLabel.value = "Analyzing high-potential YouTube niches..."
            repository.updateAgentState("niche_discovery", AgentExecutionStatus.RUNNING, lastTask = "Evaluating demand & saturation", incrementRun = true)
            try {
                val lang = profileOrNull()?.contentLanguage?.ifBlank { "English" } ?: "English"
                val headlines = feedService.fetchPublicNewsTrends("trending YouTube story niches $lang").getOrDefault(emptyList())
                aiEngine.discoverNiches(lang, headlines).fold(
                    onSuccess = { options ->
                        options.forEach { repository.addNicheOption(it) }
                        repository.updateAgentState("niche_discovery", AgentExecutionStatus.COMPLETED, lastOutput = "Generated ${options.size} niche recommendations.")
                        _bannerMessage.value = "Discovered ${options.size} evaluated niches!"
                    },
                    onFailure = { e ->
                        repository.logError("Niche Discovery Agent", e.localizedMessage ?: "Failed")
                        repository.updateAgentState("niche_discovery", AgentExecutionStatus.FAILED, lastError = e.localizedMessage, incrementError = true)
                        _bannerMessage.value = "Niche discovery failed: ${e.localizedMessage}"
                    }
                )
            } finally {
                _isBusy.value = false
                _busyLabel.value = ""
            }
        }
    }

    fun selectAndLockNiche(nicheName: String) {
        viewModelScope.launch {
            repository.updateChannelProfile(mapOf("selectedNiche" to nicheName))
            repository.addMemory("Niche Lock", "Selected Channel Niche", "Owner locked active niche to: $nicheName")
            _bannerMessage.value = "Locked channel niche to \"$nicheName\"."
        }
    }

    // --- CHANNEL BRANDING ASSISTANT ---

    fun runBrandingGeneration() {
        viewModelScope.launch {
            _isBusy.value = true
            _busyLabel.value = "Designing brand identities..."
            repository.updateAgentState("channel_branding", AgentExecutionStatus.RUNNING, lastTask = "Generating logo/banner/identity concepts", incrementRun = true)
            try {
                val profile = profileOrNull()
                val niche = profile?.selectedNiche?.ifBlank { "AI Animated Storytelling" } ?: "AI Animated Storytelling"
                val lang = profile?.contentLanguage?.ifBlank { "English" } ?: "English"
                val existing = "${profile?.channelName.orEmpty()} ${profile?.channelHandle.orEmpty()}"
                aiEngine.generateBrandingConcepts(niche, lang, existing).fold(
                    onSuccess = { concepts ->
                        concepts.forEach { repository.addBrandingConcept(it) }
                        repository.updateAgentState("channel_branding", AgentExecutionStatus.COMPLETED, lastOutput = "Created ${concepts.size} brand concepts.")
                        _bannerMessage.value = "Generated ${concepts.size} channel branding identities!"
                    },
                    onFailure = { e ->
                        repository.logError("Channel Branding Agent", e.localizedMessage ?: "Failed")
                        repository.updateAgentState("channel_branding", AgentExecutionStatus.FAILED, lastError = e.localizedMessage, incrementError = true)
                        _bannerMessage.value = "Branding generation failed: ${e.localizedMessage}"
                    }
                )
            } finally {
                _isBusy.value = false
                _busyLabel.value = ""
            }
        }
    }

    fun applyBrandingConcept(concept: BrandingConcept) {
        viewModelScope.launch {
            repository.updateChannelProfile(
                mapOf(
                    "channelName" to concept.channelName,
                    "channelHandle" to concept.handleSuggestion,
                    "channelDescription" to concept.description,
                    "brandColors" to concept.brandColors,
                    "thumbnailStyle" to concept.thumbnailIdentity,
                )
            )
            repository.addMemory("Brand Identity", concept.channelName, "Handle: ${concept.handleSuggestion}\nColors: ${concept.brandColors}\nTagline: ${concept.tagline}")
            _bannerMessage.value = "Applied \"${concept.channelName}\" as active brand profile (apply manually inside YouTube Studio until OAuth write backend is connected)."
        }
    }

    // --- VIDEO PRODUCTION PIPELINE ---

    private suspend fun createJobWithDedup(
        topic: String,
        niche: String,
        format: VideoFormat,
        language: String,
        style: String,
        priority: Long = 4L,
    ): Result<String> {
        val hash = makeDedupHash(topic, language, format.name)
        val duplicate = jobsOrEmpty().any { it.dedupHash == hash && it.statusEnum() != JobStatus.FAILED }
        if (duplicate) {
            return Result.failure(IllegalStateException("Duplicate prevention blocked re-queueing \"$topic\"."))
        }
        return repository.createProductionJob(topic, niche, format, language, style, priority)
    }

    fun generateVideoJob(
        topic: String,
        format: VideoFormat,
        language: String,
        style: String,
    ) {
        viewModelScope.launch {
            val cleanTopic = topic.trim()
            if (cleanTopic.isBlank()) {
                _bannerMessage.value = "Enter a video topic first."
                return@launch
            }
            val niche = profileOrNull()?.selectedNiche?.ifBlank { "General Storytelling" } ?: "General Storytelling"
            val createRes = createJobWithDedup(cleanTopic, niche, format, language, style, priority = 1L)
            val jobId = createRes.getOrElse { err ->
                _bannerMessage.value = err.localizedMessage ?: "Duplicate job skipped"
                return@launch
            }
            _isBusy.value = true
            _busyLabel.value = "Running 22-agent production pipeline..."
            try {
                runProductionPipeline(jobId)
            } finally {
                _isBusy.value = false
                _busyLabel.value = ""
            }
        }
    }

    fun retryJob(job: ProductionJob) {
        if (job.retryCount >= 5L) {
            _bannerMessage.value = "Maximum 5 retries reached for this job."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            _busyLabel.value = "Retrying job (attempt ${job.retryCount + 1}/5)..."
            repository.updateAgentState("error_recovery", AgentExecutionStatus.RETRYING, lastTask = "Retrying ${job.topic}", incrementRun = true)
            repository.updateProductionJob(
                job.id,
                mapOf(
                    "status" to JobStatus.RETRYING.name,
                    "retryCount" to (job.retryCount + 1L),
                    "errorMessage" to "",
                )
            )
            try {
                runProductionPipeline(job.id)
                repository.updateAgentState("error_recovery", AgentExecutionStatus.COMPLETED, lastOutput = "Recovered job ${job.topic}")
            } finally {
                _isBusy.value = false
                _busyLabel.value = ""
            }
        }
    }

    fun deleteJob(jobId: String) {
        viewModelScope.launch {
            repository.deleteProductionJob(jobId)
        }
    }

    private suspend fun runProductionPipeline(jobId: String) {
        val job = jobsOrEmpty().firstOrNull { it.id == jobId }
            ?: run {
                // Newly created document may still be propagating in StateFlow; fetch fallback defaults
                null
            }
        val topic = job?.topic ?: "Original Story"
        val niche = job?.niche?.ifBlank { profileOrNull()?.selectedNiche.orEmpty() } ?: "Storytelling"
        val format = job?.formatEnum() ?: VideoFormat.SHORT_9_16
        val language = job?.language?.ifBlank { profileOrNull()?.contentLanguage.orEmpty() } ?: "English"
        val style = job?.editingStyle?.ifBlank { "Cinematic" } ?: "Cinematic"
        val brandColors = profileOrNull()?.brandColors.orEmpty()
        val memoryContext = memoriesOrEmpty().take(8).joinToString("\n") { "- ${it.title}: ${it.content.take(180)}" }

        // STAGE A: Story, Script & Character Design
        _busyLabel.value = "Writing original story, characters & script..."
        repository.updateProductionJob(jobId, mapOf("status" to JobStatus.RUNNING.name, "currentStage" to "Story, Characters & Script", "progressPercent" to 20L))
        listOf("story_development", "scriptwriting", "character_design").forEach {
            repository.updateAgentState(it, AgentExecutionStatus.RUNNING, lastTask = topic, incrementRun = true)
        }

        val storyRes = aiEngine.generateStoryAndScript(topic, niche, format, language, style, memoryContext)
        val story = storyRes.getOrElse { e ->
            markPipelineFailure(jobId, "Scriptwriting Agent", e.localizedMessage ?: "Story generation failed")
            return
        }
        repository.updateProductionJob(
            jobId,
            mapOf(
                "storyTitle" to story.storyTitle,
                "hook" to story.hook,
                "characters" to story.characters,
                "fullScript" to story.fullScript,
                "scenesSummary" to story.scenesSummary,
                "currentStage" to "Voice, Music & Editing Plan",
                "progressPercent" to 55L,
            )
        )
        repository.updateAgentState("story_development", AgentExecutionStatus.COMPLETED, lastOutput = story.hook)
        repository.updateAgentState("scriptwriting", AgentExecutionStatus.COMPLETED, lastOutput = "${story.fullScript.length} chars script written in $language")
        repository.updateAgentState("character_design", AgentExecutionStatus.COMPLETED, lastOutput = story.characters.take(600))

        // STAGE B: Audio, Music, SFX, Video/Animation & FFmpeg Editing Plan
        _busyLabel.value = "Directing voice, music, SFX & FFmpeg timeline..."
        listOf("image_generation", "video_generation", "animation", "professional_editing", "voice_generation", "music", "sound_design").forEach {
            repository.updateAgentState(it, AgentExecutionStatus.RUNNING, lastTask = story.storyTitle, incrementRun = true)
        }
        val audioEditRes = aiEngine.generateAudioAndEditingPlan(story.storyTitle, story.scenesSummary, format, language, style)
        val audioEdit = audioEditRes.getOrElse { e ->
            markPipelineFailure(jobId, "Editing & Audio Agent", e.localizedMessage ?: "Audio/editing stage failed")
            return
        }
        repository.updateProductionJob(
            jobId,
            mapOf(
                "voiceDirection" to audioEdit.voiceDirection,
                "musicSfxPlan" to audioEdit.musicSfxPlan,
                "editingPlan" to audioEdit.editingPlan,
                "currentStage" to "Thumbnail & SEO Optimization",
                "progressPercent" to 82L,
            )
        )
        repository.updateAgentState("voice_generation", AgentExecutionStatus.COMPLETED, lastOutput = audioEdit.voiceDirection.take(600))
        repository.updateAgentState("music", AgentExecutionStatus.COMPLETED, lastOutput = audioEdit.musicSfxPlan.take(400))
        repository.updateAgentState("sound_design", AgentExecutionStatus.COMPLETED, lastOutput = "SFX timing ready")
        repository.updateAgentState("professional_editing", AgentExecutionStatus.COMPLETED, lastOutput = audioEdit.editingPlan.take(600))
        repository.updateAgentState("animation", AgentExecutionStatus.COMPLETED, lastOutput = "Camera motion choreography ready")
        repository.updateAgentState("image_generation", AgentExecutionStatus.COMPLETED, lastOutput = "Scene prompts prepared (Blaze required for live Imagen render)")
        repository.updateAgentState("video_generation", AgentExecutionStatus.COMPLETED, lastOutput = "Modular video timeline spec ready (external FFmpeg/GPU worker required for MP4)")

        // STAGE C: Thumbnail & SEO & Publishing Readiness
        _busyLabel.value = "Optimizing thumbnail & SEO metadata..."
        listOf("thumbnail", "seo", "publishing", "memory").forEach {
            repository.updateAgentState(it, AgentExecutionStatus.RUNNING, lastTask = story.storyTitle, incrementRun = true)
        }
        val growthRes = aiEngine.generateThumbnailAndSeo(story.storyTitle, story.hook, niche, language, brandColors)
        val growth = growthRes.getOrElse { e ->
            markPipelineFailure(jobId, "Thumbnail & SEO Agent", e.localizedMessage ?: "SEO/thumbnail stage failed")
            return
        }

        repository.updateProductionJob(
            jobId,
            mapOf(
                "thumbnailConcept" to growth.thumbnailConcept,
                "seoTitle" to growth.seoTitle,
                "seoDescription" to growth.seoDescription,
                "seoTags" to growth.seoTags,
                "hashtags" to growth.hashtags,
                "status" to JobStatus.COMPLETED.name,
                "currentStage" to "Production package ready (TTS + export ready)",
                "progressPercent" to 100L,
            )
        )
        repository.updateAgentState("thumbnail", AgentExecutionStatus.COMPLETED, lastOutput = growth.thumbnailConcept.take(600))
        repository.updateAgentState("seo", AgentExecutionStatus.COMPLETED, lastOutput = growth.seoTitle)
        repository.updateAgentState("publishing", AgentExecutionStatus.COMPLETED, lastOutput = "Queued metadata ready; YouTube Studio upload requires server OAuth backend.")
        repository.addMemory("Production History", story.storyTitle, "Niche: $niche | Language: $language | Format: ${format.label} | Hook: ${story.hook.take(200)}")
        repository.updateAgentState("memory", AgentExecutionStatus.COMPLETED, lastOutput = "Saved continuity record for ${story.storyTitle}")
        _bannerMessage.value = "Completed full production package for \"${story.storyTitle}\"."
    }

    private suspend fun markPipelineFailure(jobId: String, source: String, message: String) {
        repository.updateProductionJob(
            jobId,
            mapOf(
                "status" to JobStatus.FAILED.name,
                "currentStage" to "Failed at $source",
                "errorMessage" to message,
            )
        )
        repository.logError(source, message, "Tap Retry in Video Studio (up to 5 retries)")
        repository.updateAgentState("error_recovery", AgentExecutionStatus.FAILED, lastError = message, incrementError = true)
        _bannerMessage.value = "$source failed: $message"
    }

    // --- OPTIONAL THUMBNAIL IMAGE GENERATION (Honest Blaze error surfacing) ---

    fun attemptThumbnailImageGen(prompt: String) {
        viewModelScope.launch {
            _imageGenState.value = ImageGenState.Loading
            aiEngine.generateThumbnailImage(prompt).fold(
                onSuccess = { bmp ->
                    _imageGenState.value = ImageGenState.Success(bmp, prompt)
                },
                onFailure = { e ->
                    _imageGenState.value = ImageGenState.Error(e.localizedMessage ?: "Image generation unavailable.")
                }
            )
        }
    }

    fun resetImageGen() {
        _imageGenState.value = ImageGenState.Idle
    }

    // --- NATURAL LANGUAGE ASSISTANT (Roman Urdu / Urdu / English) ---

    fun sendAssistantCommand(rawInput: String) {
        val text = rawInput.trim()
        if (text.isBlank()) return
        viewModelScope.launch {
            repository.addMessage("USER", text)
            _isBusy.value = true
            _busyLabel.value = "NEXUS AI reasoning..."
            try {
                val p = profileOrNull()
                val ctx = """
                    Channel: ${p?.channelName ?: "Unlinked"} | Niche: ${p?.selectedNiche?.ifBlank { "Not locked" } ?: "Not locked"}
                    Automation State: ${p?.automationState ?: "IDLE"} | Daily Target: ${p?.dailyTargetShorts ?: 2} Shorts/day
                    Jobs Total: ${jobsOrEmpty().size} (Completed: ${jobsOrEmpty().count { it.statusEnum() == JobStatus.COMPLETED }}, Failed: ${jobsOrEmpty().count { it.statusEnum() == JobStatus.FAILED }})
                    Agents Running: ${agentsOrEmpty().count { it.statusEnum() == AgentExecutionStatus.RUNNING }} | Research Saved: ${researchOrEmpty().size}
                    Unresolved Errors: ${errorsOrEmpty().count { !it.resolved }}
                """.trimIndent()

                val decisionRes = aiEngine.parseAssistantCommand(text, ctx)
                val decision = decisionRes.getOrElse { e ->
                    repository.addMessage("NEXUS", "Error executing command: ${e.localizedMessage ?: "AI unavailable"}", "ERROR")
                    return@launch
                }

                // Execute REAL action
                val actionBadge = when (decision.action) {
                    "START_AUTOMATION" -> {
                        startAutomation()
                        "EXECUTED: START_AUTOMATION"
                    }
                    "PAUSE_AUTOMATION" -> {
                        pauseAutomation()
                        "EXECUTED: PAUSE_AUTOMATION"
                    }
                    "RESUME_AUTOMATION" -> {
                        resumeAutomation()
                        "EXECUTED: RESUME_AUTOMATION"
                    }
                    "STOP_AUTOMATION" -> {
                        stopAutomation()
                        "EXECUTED: STOP_AUTOMATION"
                    }
                    "RUN_RESEARCH" -> {
                        runResearchScan(decision.parameter)
                        "EXECUTED: RUN_RESEARCH"
                    }
                    "DISCOVER_NICHES" -> {
                        runNicheDiscovery()
                        navigate(NexusDestination.RESEARCH)
                        "EXECUTED: DISCOVER_NICHES"
                    }
                    "GENERATE_VIDEO" -> {
                        val topic = decision.parameter.ifBlank {
                            researchOrEmpty().firstOrNull()?.topic ?: "Fresh ${p?.selectedNiche?.ifBlank { "Story" } ?: "Story"} Idea"
                        }
                        generateVideoJob(topic, VideoFormat.SHORT_9_16, p?.contentLanguage ?: "English", "Cinematic")
                        navigate(NexusDestination.STUDIO)
                        "EXECUTED: GENERATE_VIDEO"
                    }
                    "GENERATE_REPORT" -> {
                        generateDailyReport()
                        navigate(NexusDestination.ANALYTICS)
                        "EXECUTED: GENERATE_REPORT"
                    }
                    "SHOW_AGENTS_STATUS" -> {
                        navigate(NexusDestination.AGENTS)
                        "NAVIGATED: AI_AGENTS"
                    }
                    "SHOW_ANALYTICS" -> {
                        navigate(NexusDestination.ANALYTICS)
                        "NAVIGATED: ANALYTICS"
                    }
                    "SHOW_CLOUD_STATUS" -> {
                        "STATUS: Firestore Live · Firebase AI Logic Ready · External MP4 Worker Not Deployed"
                    }
                    "UPDATE_SCHEDULE" -> {
                        if (decision.parameter.isNotBlank()) {
                            repository.updateChannelProfile(mapOf("scheduleSummary" to decision.parameter))
                            "UPDATED: SCHEDULE"
                        } else "SCHEDULE_UNCHANGED"
                    }
                    "SAVE_MEMORY" -> {
                        if (decision.parameter.isNotBlank()) {
                            repository.addMemory("Owner Command", "Saved Instruction", decision.parameter)
                            "SAVED: MEMORY"
                        } else "MEMORY_UNCHANGED"
                    }
                    else -> "DIRECT_RESPONSE"
                }

                repository.addMessage("NEXUS", decision.reply, actionBadge)
            } finally {
                _isBusy.value = false
                _busyLabel.value = ""
            }
        }
    }

    // --- MANUAL SINGLE AGENT RUN ---

    fun triggerAgent(agent: AgentState) {
        when (agent.agentKey) {
            "research", "trend_intelligence" -> runResearchScan()
            "niche_discovery" -> runNicheDiscovery()
            "channel_branding" -> runBrandingGeneration()
            "analytics" -> generateDailyReport()
            "main_intelligence", "cloud_scheduling" -> startAutomation()
            "story_development", "scriptwriting", "character_design",
            "image_generation", "video_generation", "animation",
            "professional_editing", "voice_generation", "music",
            "sound_design", "thumbnail", "seo", "publishing" -> {
                val p = profileOrNull()
                val topic = researchOrEmpty().firstOrNull()?.topic ?: "Fresh ${p?.selectedNiche?.ifBlank { "Story" } ?: "Story"}"
                generateVideoJob(topic, VideoFormat.SHORT_9_16, p?.contentLanguage ?: "English", "Cinematic")
            }
            "memory" -> viewModelScope.launch {
                repository.addMemory("System Check", "Memory Snapshot", "Agents active: ${agentsOrEmpty().size}, Jobs: ${jobsOrEmpty().size}, Findings: ${researchOrEmpty().size}")
                repository.updateAgentState("memory", AgentExecutionStatus.COMPLETED, lastOutput = "Snapshot recorded.", incrementRun = true)
                _bannerMessage.value = "Memory Agent recorded current workspace snapshot."
            }
            "error_recovery" -> viewModelScope.launch {
                val failed = jobsOrEmpty().firstOrNull { it.statusEnum() == JobStatus.FAILED && it.retryCount < 5L }
                if (failed != null) {
                    retryJob(failed)
                } else {
                    repository.updateAgentState("error_recovery", AgentExecutionStatus.COMPLETED, lastOutput = "No eligible failed jobs pending retry.", incrementRun = true)
                    _bannerMessage.value = "Error Recovery Agent: system clean."
                }
            }
        }
    }

    // --- COMMENTS & ANALYTICS REPORTS ---

    fun analyzeComments(rawComments: String) {
        if (rawComments.isBlank()) return
        viewModelScope.launch {
            _isBusy.value = true
            _busyLabel.value = "Analyzing audience comments..."
            try {
                val lang = profileOrNull()?.contentLanguage ?: "English"
                aiEngine.analyzeComments(rawComments, lang).fold(
                    onSuccess = { _commentAnalysisResult.value = it },
                    onFailure = { _bannerMessage.value = "Comment analysis failed: ${it.localizedMessage}" }
                )
            } finally {
                _isBusy.value = false
                _busyLabel.value = ""
            }
        }
    }

    fun generateDailyReport() {
        viewModelScope.launch {
            _isBusy.value = true
            _busyLabel.value = "Compiling daily intelligence report..."
            repository.updateAgentState("analytics", AgentExecutionStatus.RUNNING, lastTask = "Compiling daily report", incrementRun = true)
            try {
                val p = profileOrNull()
                val jobs = jobsOrEmpty()
                val agents = agentsOrEmpty()
                val findings = researchOrEmpty()
                val errs = errorsOrEmpty()
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                val telemetry = """
                    Date: $today
                    Channel: ${p?.channelName ?: "Unlinked"} | Niche: ${p?.selectedNiche?.ifBlank { "Unset" }} | Language: ${p?.contentLanguage ?: "English"}
                    Automation State: ${p?.automationState ?: "IDLE"} | Daily Target: ${p?.dailyTargetShorts ?: 2} Shorts/day
                    Recorded Production Jobs: ${jobs.size} total (${jobs.count { it.statusEnum() == JobStatus.COMPLETED }} completed, ${jobs.count { it.statusEnum() == JobStatus.FAILED }} failed, ${jobs.count { it.statusEnum() == JobStatus.QUEUED }} queued)
                    Recorded Research Findings: ${findings.size}
                    Recent Job Topics: ${jobs.take(5).joinToString("; ") { "${it.storyTitle.ifBlank { it.topic }} [${it.status}]" }}
                    Agents Executed Total Runs: ${agents.sumOf { it.runCount }} | Agent Errors: ${agents.sumOf { it.errorCount }}
                    Recorded Error Logs: ${errs.size} (${errs.count { !it.resolved }} unresolved)
                    YouTube Analytics API Metrics: Unavailable (server-side OAuth Analytics scope not yet connected)
                """.trimIndent()

                aiEngine.generateDailyReport(telemetry, p?.contentLanguage ?: "English").fold(
                    onSuccess = { gen ->
                        repository.addDailyReport(
                            DailyReport(
                                reportDate = today,
                                summary = gen.summary,
                                highlights = gen.highlights,
                                errorsSummary = if (errs.isEmpty()) "No recorded errors." else errs.take(5).joinToString("\n") { "• ${it.source}: ${it.message}" },
                                recommendations = gen.recommendations,
                            )
                        )
                        repository.updateAgentState("analytics", AgentExecutionStatus.COMPLETED, lastOutput = "Generated report for $today")
                        _bannerMessage.value = "Daily Intelligence Report generated for $today."
                    },
                    onFailure = { e ->
                        repository.updateAgentState("analytics", AgentExecutionStatus.FAILED, lastError = e.localizedMessage, incrementError = true)
                        _bannerMessage.value = "Report generation failed: ${e.localizedMessage}"
                    }
                )
            } finally {
                _isBusy.value = false
                _busyLabel.value = ""
            }
        }
    }

    // --- SETTINGS & MEMORY ---

    fun updateChannelIdentity(name: String, handle: String, channelId: String, description: String) {
        viewModelScope.launch {
            repository.updateChannelProfile(
                mapOf(
                    "channelName" to name.trim().ifBlank { "My YouTube Channel" },
                    "channelHandle" to handle.trim(),
                    "channelId" to channelId.trim(),
                    "channelDescription" to description.trim(),
                )
            )
            _bannerMessage.value = "Channel profile updated in Firestore."
        }
    }

    fun updateProductionPreferences(language: String, dailyTarget: Long, schedule: String, autoReply: Boolean) {
        viewModelScope.launch {
            repository.updateChannelProfile(
                mapOf(
                    "contentLanguage" to language,
                    "dailyTargetShorts" to dailyTarget.coerceIn(1L, 20L),
                    "scheduleSummary" to schedule.trim().take(300),
                    "autoCommentReplyEnabled" to autoReply,
                )
            )
            _bannerMessage.value = "Preferences synced to cloud."
        }
    }

    fun addMemory(category: String, title: String, content: String) {
        if (title.isBlank() || content.isBlank()) return
        viewModelScope.launch {
            repository.addMemory(category, title, content)
            _bannerMessage.value = "Saved to permanent AI memory."
        }
    }

    fun deleteMemory(memoryId: String) {
        viewModelScope.launch {
            repository.deleteMemory(memoryId)
        }
    }

    fun resolveError(logId: String) {
        viewModelScope.launch {
            repository.markErrorResolved(logId, "Marked resolved by owner")
        }
    }

    companion object {
        fun provideFactory(
            repository: com.example.data.NexusRepository,
            currentUserId: String,
            userDisplayName: String?,
            userEmail: String?,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                NexusViewModel(repository, currentUserId, userDisplayName, userEmail)
            }
        }
    }
}
