package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.copyTextToClipboard
import com.example.core.shareProductionBundle
import com.example.data.EDITING_STYLES
import com.example.data.JobStatus
import com.example.data.ProductionJob
import com.example.data.SUPPORTED_CONTENT_LANGUAGES
import com.example.data.VideoFormat
import com.example.ui.components.NexusActionButton3D
import com.example.ui.components.NexusGlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.GraphiteSurface
import com.example.ui.theme.MetallicMuted
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.Obsidian
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.PureIce
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.Ultraviolet
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.ImageGenState

@Composable
fun StudioScreen(
    jobs: List<ProductionJob>,
    defaultLanguage: String,
    isBusy: Boolean,
    speakingId: String?,
    imageGenState: ImageGenState,
    onGenerateJob: (topic: String, format: VideoFormat, language: String, style: String) -> Unit,
    onRetryJob: (ProductionJob) -> Unit,
    onDeleteJob: (String) -> Unit,
    onSpeakNarration: (id: String, text: String, language: String) -> Unit,
    onGenerateThumbnailImage: (prompt: String) -> Unit,
    onResetImageGen: () -> Unit,
) {
    var selectedJobId by remember { mutableStateOf<String?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var pickedMediaUri by remember { mutableStateOf<Uri?>(null) }

    val selectedJob = jobs.firstOrNull { it.id == selectedJobId }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        pickedMediaUri = uri
    }

    if (selectedJob != null) {
        BackHandler { selectedJobId = null; onResetImageGen() }
        JobDetailView(
            job = selectedJob,
            speakingId = speakingId,
            pickedMediaUri = pickedMediaUri,
            imageGenState = imageGenState,
            onBack = { selectedJobId = null; onResetImageGen() },
            onRetry = { onRetryJob(selectedJob) },
            onDelete = {
                onDeleteJob(selectedJob.id)
                selectedJobId = null
            },
            onSpeak = onSpeakNarration,
            onPickReferenceMedia = {
                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
            },
            onGenerateThumbnailImage = onGenerateThumbnailImage,
        )
        return
    }

    val previewStage = if (LocalInspectionMode.current) painterResource(R.drawable.img_nexus_studio_stage) else null

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                NexusGlassCard(padding = 0.dp, borderAccent = Ultraviolet, modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))) {
                        AsyncImage(
                            model = R.drawable.img_nexus_studio_stage,
                            contentDescription = "NEXUS Video Studio Stage",
                            placeholder = previewStage,
                            error = previewStage,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(150.dp),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(VoidBlack.copy(alpha = 0.25f), Obsidian.copy(alpha = 0.94f))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp),
                        ) {
                            Text("VIDEO STUDIO", style = MaterialTheme.typography.headlineMedium, color = PureIce)
                            Text(
                                "Scripts · Characters · Scenes · TTS Voice · FFmpeg Plan · SEO",
                                style = MaterialTheme.typography.bodySmall,
                                color = MetallicSilver,
                            )
                        }
                    }
                }
            }

            item {
                NexusGlassCard(borderAccent = StatusAmber.copy(alpha = 0.6f), padding = 12.dp, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Pipeline Honesty Notice: This app generates complete scripts, scene specs, voice narration playback (TTS), thumbnail prompts, SEO metadata, and exportable FFmpeg plans. Final MP4 video rendering and automated YouTube uploads require an external FFmpeg/OAuth cloud worker backend.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MetallicSilver,
                    )
                }
            }

            if (jobs.isEmpty()) {
                item {
                    NexusGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Production Queue Empty", style = MaterialTheme.typography.titleMedium, color = PureIce)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Tap + New Video to run Story, Script, Character, Audio, Editing, Thumbnail, and SEO agents for a fresh topic.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MetallicMuted,
                        )
                    }
                }
            }

            items(jobs, key = { it.id.ifBlank { it.dedupHash } }) { job ->
                val statusColor = when (job.statusEnum()) {
                    JobStatus.COMPLETED -> StatusEmerald
                    JobStatus.RUNNING -> ElectricCyan
                    JobStatus.FAILED -> StatusCrimson
                    JobStatus.RETRYING, JobStatus.PAUSED -> StatusAmber
                    JobStatus.QUEUED -> ElectricBlue
                }
                NexusGlassCard(
                    borderAccent = statusColor,
                    onClick = { selectedJobId = job.id },
                    modifier = Modifier.fillMaxWidth().testTag("production_job_card"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusPill("${job.formatEnum().ratio} · ${job.language}", Ultraviolet)
                        StatusPill(job.status, statusColor)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = job.storyTitle.ifBlank { job.topic },
                        style = MaterialTheme.typography.titleMedium,
                        color = PureIce,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = job.currentStage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MetallicMuted,
                        maxLines = 2,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { (job.progressPercent.toFloat() / 100f).coerceIn(0f, 1f) },
                        color = statusColor,
                        trackColor = GraphiteBorder,
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateDialog = true },
            containerColor = ElectricBlue,
            contentColor = PureIce,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("new_video_fab"),
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Create new video production")
        }
    }

    if (showCreateDialog) {
        CreateVideoJobDialog(
            defaultLanguage = defaultLanguage,
            isBusy = isBusy,
            onDismiss = { showCreateDialog = false },
            onCreate = { topic, format, language, style ->
                showCreateDialog = false
                onGenerateJob(topic, format, language, style)
            },
        )
    }
}

@Composable
private fun JobDetailView(
    job: ProductionJob,
    speakingId: String?,
    pickedMediaUri: Uri?,
    imageGenState: ImageGenState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onDelete: () -> Unit,
    onSpeak: (id: String, text: String, language: String) -> Unit,
    onPickReferenceMedia: () -> Unit,
    onGenerateThumbnailImage: (prompt: String) -> Unit,
) {
    val context = LocalContext.current
    val isSpeaking = speakingId == job.id

    val exportText = remember(job) {
        buildString {
            appendLine("NEXUS AI PRODUCTION PACKAGE")
            appendLine("Title: ${job.seoTitle.ifBlank { job.storyTitle.ifBlank { job.topic } }}")
            appendLine("Format: ${job.formatEnum().label} (${job.formatEnum().ratio}) | Language: ${job.language}")
            appendLine("Style: ${job.editingStyle}")
            appendLine("\n--- HOOK ---\n${job.hook}")
            appendLine("\n--- CHARACTERS ---\n${job.characters}")
            appendLine("\n--- FULL SCRIPT ---\n${job.fullScript}")
            appendLine("\n--- SCENES ---\n${job.scenesSummary}")
            appendLine("\n--- VOICE DIRECTION ---\n${job.voiceDirection}")
            appendLine("\n--- MUSIC & SFX ---\n${job.musicSfxPlan}")
            appendLine("\n--- FFMPEG / EDITING PLAN (NO SUBTITLES) ---\n${job.editingPlan}")
            appendLine("\n--- THUMBNAIL CONCEPT ---\n${job.thumbnailConcept}")
            appendLine("\n--- SEO DESCRIPTION ---\n${job.seoDescription}")
            appendLine("Tags: ${job.seoTags}")
            appendLine("Hashtags: ${job.hashtags}")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Studio", tint = PureIce)
                    }
                    Column {
                        Text(
                            text = job.storyTitle.ifBlank { job.topic },
                            style = MaterialTheme.typography.titleLarge,
                            color = PureIce,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${job.formatEnum().label} · ${job.language} · ${job.status}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan,
                        )
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete job", tint = StatusCrimson)
                }
            }
        }

        // Actions: Voice Narration TTS, Export, Copy, Reference Media
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NexusActionButton3D(
                    label = if (isSpeaking) "STOP VOICE" else "PLAY VOICE",
                    icon = if (isSpeaking) Icons.Filled.Stop else Icons.Filled.VolumeUp,
                    onClick = { onSpeak(job.id, job.fullScript.ifBlank { job.hook }, job.language) },
                    accentStart = ElectricBlue,
                    accentEnd = ElectricCyan,
                    enabled = job.fullScript.isNotBlank() || job.hook.isNotBlank(),
                    isPrimary = true,
                    modifier = Modifier.weight(1f),
                )
                NexusActionButton3D(
                    label = "EXPORT",
                    icon = Icons.Filled.Share,
                    onClick = { shareProductionBundle(context, job.storyTitle.ifBlank { job.topic }, exportText) },
                    accentStart = Ultraviolet,
                    accentEnd = ElectricBlue,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { copyTextToClipboard(context, "NEXUS SEO", "${job.seoTitle}\n\n${job.seoDescription}\n\n${job.hashtags}") },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy SEO", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onPickReferenceMedia,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pick Media", maxLines = 1)
                }
            }
            if (pickedMediaUri != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Attached reference media (Photo Picker): ${pickedMediaUri.lastPathSegment ?: pickedMediaUri}",
                    style = MaterialTheme.typography.labelSmall,
                    color = StatusEmerald,
                )
            }
        }

        if (job.statusEnum() == JobStatus.FAILED || job.errorMessage.isNotBlank()) {
            item {
                NexusGlassCard(borderAccent = StatusCrimson, modifier = Modifier.fillMaxWidth()) {
                    Text("ERROR RECOVERY (${job.retryCount}/5 retries)", style = MaterialTheme.typography.labelMedium, color = StatusCrimson)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(job.errorMessage.ifBlank { "Stage interrupted." }, style = MaterialTheme.typography.bodySmall, color = PureIce)
                    Spacer(modifier = Modifier.height(10.dp))
                    NexusActionButton3D(
                        label = "RETRY PIPELINE",
                        icon = Icons.Filled.Refresh,
                        onClick = onRetry,
                        enabled = job.retryCount < 5L,
                        accentStart = StatusAmber,
                        accentEnd = ElectricBlue,
                    )
                }
            }
        }

        // Optional Live Thumbnail Image Generation (transparently reports Blaze billing if blocked)
        if (job.thumbnailConcept.isNotBlank()) {
            item {
                NexusGlassCard(borderAccent = Ultraviolet, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Image, contentDescription = null, tint = Ultraviolet, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("THUMBNAIL ART DIRECTION", style = MaterialTheme.typography.labelMedium, color = Ultraviolet)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(job.thumbnailConcept, style = MaterialTheme.typography.bodySmall, color = MetallicSilver)
                    Spacer(modifier = Modifier.height(10.dp))
                    when (imageGenState) {
                        is ImageGenState.Idle -> {
                            OutlinedButton(
                                onClick = { onGenerateThumbnailImage(job.thumbnailConcept) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Generate AI Artwork (Requires Blaze Plan)")
                            }
                        }
                        is ImageGenState.Loading -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = ElectricCyan)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Generating thumbnail (30-60s)...", style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
                            }
                        }
                        is ImageGenState.Success -> {
                            Image(
                                bitmap = imageGenState.bitmap.asImageBitmap(),
                                contentDescription = "Generated Thumbnail Artwork",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(14.dp)),
                            )
                        }
                        is ImageGenState.Error -> {
                            Text(
                                text = "Unavailable: ${imageGenState.message}",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusAmber,
                            )
                        }
                    }
                }
            }
        }

        if (job.hook.isNotBlank()) item { SectionCard("OPENING HOOK", job.hook) }
        if (job.characters.isNotBlank()) item { SectionCard("CHARACTER CONSISTENCY SHEET", job.characters) }
        if (job.fullScript.isNotBlank()) item { SectionCard("ORIGINAL SCRIPT (${job.language})", job.fullScript) }
        if (job.scenesSummary.isNotBlank()) item { SectionCard("SCENE BREAKDOWN (NO SUBTITLES)", job.scenesSummary) }
        if (job.voiceDirection.isNotBlank()) item { SectionCard("VOICE DIRECTION", job.voiceDirection, Icons.Filled.GraphicEq) }
        if (job.musicSfxPlan.isNotBlank()) item { SectionCard("MUSIC & SOUND DESIGN", job.musicSfxPlan) }
        if (job.editingPlan.isNotBlank()) item { SectionCard("EDITING & FFMPEG TIMELINE SPEC", job.editingPlan) }
        if (job.seoTitle.isNotBlank() || job.seoDescription.isNotBlank()) {
            item {
                SectionCard(
                    "SEO METADATA",
                    "Title: ${job.seoTitle}\n\n${job.seoDescription}\n\nTags: ${job.seoTags}\nHashtags: ${job.hashtags}",
                )
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, body: String, icon: androidx.compose.ui.graphics.vector.ImageVector? = null) {
    NexusGlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(title, style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(body, style = MaterialTheme.typography.bodySmall, color = PureIce)
    }
}

@Composable
private fun CreateVideoJobDialog(
    defaultLanguage: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onCreate: (topic: String, format: VideoFormat, language: String, style: String) -> Unit,
) {
    var topic by remember { mutableStateOf("") }
    var format by remember { mutableStateOf(VideoFormat.SHORT_9_16) }
    var language by remember { mutableStateOf(defaultLanguage.ifBlank { "English" }) }
    var style by remember { mutableStateOf(EDITING_STYLES.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = { Text("New Autonomous Production", style = MaterialTheme.typography.titleLarge, color = PureIce) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Video Topic or Story Seed") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = GraphiteBorder,
                        focusedTextColor = PureIce,
                        unfocusedTextColor = PureIce,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Format", style = MaterialTheme.typography.labelSmall, color = MetallicSilver)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(VideoFormat.entries) { f ->
                        SelectableChip(f.ratio, format == f) { format = f }
                    }
                }
                Text("Language", style = MaterialTheme.typography.labelSmall, color = MetallicSilver)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SUPPORTED_CONTENT_LANGUAGES) { lang ->
                        SelectableChip(lang, language == lang) { language = lang }
                    }
                }
                Text("Editing Style", style = MaterialTheme.typography.labelSmall, color = MetallicSilver)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(EDITING_STYLES) { st ->
                        SelectableChip(st, style == st) { style = st }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onCreate(topic, format, language, style) },
                enabled = topic.isNotBlank() && !isBusy,
            ) {
                Text("GENERATE", color = ElectricCyan)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = MetallicMuted)
            }
        },
    )
}

@Composable
private fun SelectableChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) ElectricBlue else Obsidian)
            .border(1.dp, if (selected) ElectricCyan else GraphiteBorder, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = if (selected) PureIce else MetallicSilver)
    }
}
