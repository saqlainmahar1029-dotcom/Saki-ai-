package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class NexusRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with your Google account first.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, operation: OperationType, path: String): Flow<T> =
        catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val toLog = fsError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, operation, path)
            }
            throw error
        }

    // --- Real-Time Streams ---

    fun observeChannelProfile(uid: String): Flow<ChannelProfile?> =
        userDoc(uid).collection("channel_profile").document("active")
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(ChannelProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .logFirestoreErrors(uid, OperationType.GET, "users/$uid/channel_profile/active")

    fun observeAgents(uid: String): Flow<List<AgentState>> =
        userDoc(uid).collection("agents")
            .orderBy("sortOrder", Query.Direction.ASCENDING)
            .snapshots()
            .map { it.toObjects(AgentState::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, OperationType.LIST, "users/$uid/agents")

    fun observeJobs(uid: String): Flow<List<ProductionJob>> =
        userDoc(uid).collection("production_jobs")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(40)
            .snapshots()
            .map { it.toObjects(ProductionJob::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, OperationType.LIST, "users/$uid/production_jobs")

    fun observeResearch(uid: String): Flow<List<ResearchFinding>> =
        userDoc(uid).collection("research_findings")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(30)
            .snapshots()
            .map { it.toObjects(ResearchFinding::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, OperationType.LIST, "users/$uid/research_findings")

    fun observeMemories(uid: String): Flow<List<MemoryItem>> =
        userDoc(uid).collection("memories")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(50)
            .snapshots()
            .map { it.toObjects(MemoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, OperationType.LIST, "users/$uid/memories")

    fun observeMessages(uid: String): Flow<List<AssistantMessage>> =
        userDoc(uid).collection("assistant_messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limit(80)
            .snapshots()
            .map { it.toObjects(AssistantMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, OperationType.LIST, "users/$uid/assistant_messages")

    fun observeReports(uid: String): Flow<List<DailyReport>> =
        userDoc(uid).collection("daily_reports")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(15)
            .snapshots()
            .map { it.toObjects(DailyReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, OperationType.LIST, "users/$uid/daily_reports")

    fun observeErrors(uid: String): Flow<List<ErrorLog>> =
        userDoc(uid).collection("error_logs")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(30)
            .snapshots()
            .map { it.toObjects(ErrorLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, OperationType.LIST, "users/$uid/error_logs")

    fun observeNiches(uid: String): Flow<List<NicheOption>> =
        userDoc(uid).collection("niche_options")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(12)
            .snapshots()
            .map { it.toObjects(NicheOption::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, OperationType.LIST, "users/$uid/niche_options")

    fun observeBranding(uid: String): Flow<List<BrandingConcept>> =
        userDoc(uid).collection("branding_concepts")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(10)
            .snapshots()
            .map { it.toObjects(BrandingConcept::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, OperationType.LIST, "users/$uid/branding_concepts")

    // --- Initialization ---

    suspend fun bootstrapWorkspace(displayName: String?): Result<Unit> = runSafe(OperationType.WRITE, "bootstrap") {
        val uid = requireUserId()
        val profileRef = userDoc(uid).collection("channel_profile").document("active")
        val existingProfile = profileRef.get().await()
        if (!existingProfile.exists()) {
            val defaultName = displayName?.takeIf { it.isNotBlank() }?.let { "$it Studio" } ?: "My YouTube Channel"
            val payload = mapOf(
                "userId" to uid,
                "channelName" to defaultName.take(120),
                "channelHandle" to "",
                "channelId" to "",
                "channelDescription" to "",
                "selectedNiche" to "",
                "contentLanguage" to "English",
                "brandColors" to "Obsidian #05070B, Electric Blue #3B82F6, Ultraviolet #8B5CF6",
                "thumbnailStyle" to "Cinematic subject lighting, bold focal contrast, zero clutter",
                "automationState" to AutomationState.IDLE.name,
                "dailyTargetShorts" to 2L,
                "autoPublishEnabled" to false,
                "autoCommentReplyEnabled" to false,
                "scheduleSummary" to "2 Shorts/day (12:00 & 19:00 local)",
                "priorityOrder" to DEFAULT_PRIORITY_ORDER,
                "activeTaskSummary" to "Standing by for START command",
                "publicSubscribers" to "Unavailable (OAuth Analytics scope not linked)",
                "publicViews" to "Unavailable (OAuth Analytics scope not linked)",
                "lastSyncedAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            profileRef.set(payload).await()
        }

        val agentsSnap = userDoc(uid).collection("agents").get().await()
        if (agentsSnap.size() < NEXUS_AGENTS_CATALOG.size) {
            val existingKeys = agentsSnap.documents.map { it.id }.toSet()
            val batch = db.batch()
            NEXUS_AGENTS_CATALOG.forEach { def ->
                if (def.key !in existingKeys) {
                    val docRef = userDoc(uid).collection("agents").document(def.key)
                    batch.set(
                        docRef,
                        mapOf(
                            "userId" to uid,
                            "agentKey" to def.key,
                            "displayName" to def.displayName,
                            "roleSummary" to def.roleSummary.take(400),
                            "groupName" to def.groupName,
                            "status" to AgentExecutionStatus.WAITING.name,
                            "lastTask" to "",
                            "lastOutput" to "",
                            "lastError" to "",
                            "runCount" to 0L,
                            "errorCount" to 0L,
                            "sortOrder" to def.sortOrder,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
            }
            batch.commit().await()
        }
    }

    // --- Channel Profile Mutations ---

    suspend fun updateChannelProfile(fields: Map<String, Any?>): Result<Unit> =
        runSafe(OperationType.UPDATE, "channel_profile/active") {
            val uid = requireUserId()
            val cleaned = fields.filterValues { it != null }.toMutableMap()
            cleaned["updatedAt"] = FieldValue.serverTimestamp()
            userDoc(uid).collection("channel_profile").document("active").update(cleaned).await()
        }

    // --- Agent State Mutations ---

    suspend fun updateAgentState(
        agentKey: String,
        status: AgentExecutionStatus,
        lastTask: String? = null,
        lastOutput: String? = null,
        lastError: String? = null,
        incrementRun: Boolean = false,
        incrementError: Boolean = false,
    ): Result<Unit> = runSafe(OperationType.UPDATE, "agents/$agentKey") {
        val uid = requireUserId()
        val data = mutableMapOf<String, Any>(
            "status" to status.name,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (lastTask != null) data["lastTask"] = lastTask.take(400)
        if (lastOutput != null) data["lastOutput"] = lastOutput.take(4000)
        if (lastError != null) data["lastError"] = lastError.take(1500)
        if (incrementRun) data["runCount"] = FieldValue.increment(1L)
        if (incrementError) data["errorCount"] = FieldValue.increment(1L)
        userDoc(uid).collection("agents").document(agentKey).update(data).await()
    }

    // --- Production Job Mutations ---

    suspend fun createProductionJob(
        topic: String,
        niche: String,
        format: VideoFormat,
        language: String,
        editingStyle: String,
        priority: Long = 4L,
        scheduleSlot: String = "Next slot (auto)",
    ): Result<String> = runSafeResult(OperationType.CREATE, "production_jobs") {
        val uid = requireUserId()
        val docRef = userDoc(uid).collection("production_jobs").document()
        val dedupHash = makeDedupHash(topic, language, format.name)
        val payload = mapOf(
            "userId" to uid,
            "topic" to topic.trim().take(240),
            "niche" to niche.trim().take(150),
            "format" to format.name,
            "language" to language.trim().take(60),
            "editingStyle" to editingStyle.trim().take(120),
            "status" to JobStatus.QUEUED.name,
            "currentStage" to "Queued for orchestration",
            "progressPercent" to 0L,
            "priority" to priority.coerceIn(1L, 10L),
            "dedupHash" to dedupHash,
            "scheduleSlot" to scheduleSlot.take(120),
            "retryCount" to 0L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        docRef.set(payload).await()
        docRef.id
    }

    suspend fun updateProductionJob(jobId: String, fields: Map<String, Any?>): Result<Unit> =
        runSafe(OperationType.UPDATE, "production_jobs/$jobId") {
            val uid = requireUserId()
            require(jobId.isNotBlank()) { "Job ID required" }
            val cleaned = fields.filterValues { it != null }.toMutableMap()
            cleaned["updatedAt"] = FieldValue.serverTimestamp()
            userDoc(uid).collection("production_jobs").document(jobId).update(cleaned).await()
        }

    suspend fun deleteProductionJob(jobId: String): Result<Unit> =
        runSafe(OperationType.DELETE, "production_jobs/$jobId") {
            val uid = requireUserId()
            userDoc(uid).collection("production_jobs").document(jobId).delete().await()
        }

    // --- Research Findings ---

    suspend fun addResearchFinding(finding: ResearchFinding): Result<Unit> =
        runSafe(OperationType.CREATE, "research_findings") {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("research_findings").document()
            val payload = mapOf(
                "userId" to uid,
                "topic" to finding.topic.ifBlank { "Untitled Topic" }.take(240),
                "category" to finding.category.ifBlank { "Trend" }.take(100),
                "summary" to finding.summary.ifBlank { "No summary" }.take(3000),
                "originalityAngle" to finding.originalityAngle.take(1500),
                "demandSignal" to finding.demandSignal.take(500),
                "saturationSignal" to finding.saturationSignal.take(500),
                "sourceTitle" to finding.sourceTitle.take(300),
                "sourceUrl" to finding.sourceUrl.take(1000),
                "sourceDate" to finding.sourceDate.take(120),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
        }

    // --- Niche & Branding ---

    suspend fun addNicheOption(niche: NicheOption): Result<Unit> =
        runSafe(OperationType.CREATE, "niche_options") {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("niche_options").document()
            val payload = mapOf(
                "userId" to uid,
                "name" to niche.name.ifBlank { "Emerging Niche" }.take(140),
                "demandLevel" to niche.demandLevel.take(80),
                "saturationLevel" to niche.saturationLevel.take(80),
                "difficulty" to niche.difficulty.take(80),
                "originalityOpportunity" to niche.originalityOpportunity.take(800),
                "policyCompatibility" to niche.policyCompatibility.take(400),
                "summary" to niche.summary.ifBlank { "Evaluated opportunity" }.take(2000),
                "createdAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
        }

    suspend fun addBrandingConcept(concept: BrandingConcept): Result<Unit> =
        runSafe(OperationType.CREATE, "branding_concepts") {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("branding_concepts").document()
            val payload = mapOf(
                "userId" to uid,
                "channelName" to concept.channelName.ifBlank { "Nexus Channel" }.take(120),
                "handleSuggestion" to concept.handleSuggestion.take(100),
                "tagline" to concept.tagline.take(300),
                "description" to concept.description.ifBlank { "Original AI-assisted channel" }.take(2500),
                "keywords" to concept.keywords.take(800),
                "brandColors" to concept.brandColors.take(200),
                "logoPrompt" to concept.logoPrompt.take(1500),
                "bannerPrompt" to concept.bannerPrompt.take(1500),
                "thumbnailIdentity" to concept.thumbnailIdentity.take(800),
                "positioning" to concept.positioning.take(1000),
                "createdAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
        }

    // --- Memory ---

    suspend fun addMemory(category: String, title: String, content: String): Result<Unit> =
        runSafe(OperationType.CREATE, "memories") {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("memories").document()
            ref.set(
                mapOf(
                    "userId" to uid,
                    "category" to category.ifBlank { "Preference" }.take(80),
                    "title" to title.ifBlank { "Memory Entry" }.take(200),
                    "content" to content.ifBlank { "—" }.take(4000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun deleteMemory(memoryId: String): Result<Unit> =
        runSafe(OperationType.DELETE, "memories/$memoryId") {
            val uid = requireUserId()
            userDoc(uid).collection("memories").document(memoryId).delete().await()
        }

    // --- Assistant Messages ---

    suspend fun addMessage(sender: String, text: String, executedAction: String = ""): Result<Unit> =
        runSafe(OperationType.CREATE, "assistant_messages") {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("assistant_messages").document()
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "sender" to if (sender == "NEXUS") "NEXUS" else "USER",
                "text" to text.ifBlank { "—" }.take(8000),
                "createdAt" to FieldValue.serverTimestamp(),
            )
            if (executedAction.isNotBlank()) payload["executedAction"] = executedAction.take(300)
            ref.set(payload).await()
        }

    // --- Daily Reports ---

    suspend fun addDailyReport(report: DailyReport): Result<Unit> =
        runSafe(OperationType.CREATE, "daily_reports") {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("daily_reports").document()
            ref.set(
                mapOf(
                    "userId" to uid,
                    "reportDate" to report.reportDate.take(40),
                    "summary" to report.summary.ifBlank { "No recorded activity yet." }.take(6000),
                    "highlights" to report.highlights.take(6000),
                    "errorsSummary" to report.errorsSummary.take(3000),
                    "recommendations" to report.recommendations.take(4000),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    // --- Error Logs ---

    suspend fun logError(source: String, message: String, recoveryAction: String = "Queued retry inspection"): Result<Unit> =
        runSafe(OperationType.CREATE, "error_logs") {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("error_logs").document()
            ref.set(
                mapOf(
                    "userId" to uid,
                    "source" to source.ifBlank { "System" }.take(120),
                    "message" to message.ifBlank { "Unknown error" }.take(2000),
                    "recoveryAction" to recoveryAction.take(500),
                    "resolved" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun markErrorResolved(logId: String, resolution: String): Result<Unit> =
        runSafe(OperationType.UPDATE, "error_logs/$logId") {
            val uid = requireUserId()
            userDoc(uid).collection("error_logs").document(logId).update(
                mapOf(
                    "resolved" to true,
                    "recoveryAction" to resolution.take(500),
                )
            ).await()
        }

    // --- Helpers ---

    private suspend fun runSafe(op: OperationType, relativePath: String, block: suspend () -> Unit): Result<Unit> =
        try {
            block()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, op, "users/${auth.currentUser?.uid ?: "unauthenticated"}/$relativePath")
            Result.failure(e)
        }

    private suspend fun <T> runSafeResult(op: OperationType, relativePath: String, block: suspend () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, op, "users/${auth.currentUser?.uid ?: "unauthenticated"}/$relativePath")
            Result.failure(e)
        }
}
