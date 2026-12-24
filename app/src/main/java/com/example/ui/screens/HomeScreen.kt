package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AgentExecutionStatus
import com.example.data.AgentState
import com.example.data.AutomationState
import com.example.data.ChannelProfile
import com.example.data.JobStatus
import com.example.data.ProductionJob
import com.example.data.ResearchFinding
import com.example.ui.components.NexusActionButton3D
import com.example.ui.components.NexusCore3D
import com.example.ui.components.NexusGlassCard
import com.example.ui.components.StatusPill
import com.example.ui.components.agentStatusColor
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.MetallicMuted
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.Obsidian
import com.example.ui.theme.PureIce
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusSlate
import com.example.ui.theme.Ultraviolet
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.NexusDestination

@Composable
fun HomeScreen(
    profile: ChannelProfile?,
    agents: List<AgentState>,
    jobs: List<ProductionJob>,
    research: List<ResearchFinding>,
    isBusy: Boolean,
    busyLabel: String,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onNavigate: (NexusDestination) -> Unit,
    onRunBranding: () -> Unit,
    onRunNicheDiscovery: () -> Unit,
) {
    val autoState = profile?.stateEnum() ?: AutomationState.IDLE
    val runningAgents = agents.count { it.statusEnum() == AgentExecutionStatus.RUNNING }
    val completedAgents = agents.count { it.statusEnum() == AgentExecutionStatus.COMPLETED }
    val totalAgents = agents.size.coerceAtLeast(22)
    val activeJob = jobs.firstOrNull { it.statusEnum() == JobStatus.RUNNING || it.statusEnum() == JobStatus.PAUSED }
        ?: jobs.firstOrNull()
    val completedJobs = jobs.count { it.statusEnum() == JobStatus.COMPLETED }
    val queuedJobs = jobs.count { it.statusEnum() == JobStatus.QUEUED }

    val previewBanner = if (LocalInspectionMode.current) painterResource(R.drawable.img_nexus_core_banner) else null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            NexusGlassCard(
                borderAccent = when (autoState) {
                    AutomationState.RUNNING -> ElectricCyan
                    AutomationState.PAUSED -> StatusAmber
                    else -> ElectricBlue
                },
                padding = 0.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                ) {
                    AsyncImage(
                        model = R.drawable.img_nexus_core_banner,
                        contentDescription = "NEXUS AI Core Backdrop",
                        placeholder = previewBanner,
                        error = previewBanner,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        VoidBlack.copy(alpha = 0.55f),
                                        VoidBlack.copy(alpha = 0.35f),
                                        Obsidian.copy(alpha = 0.94f),
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StatusPill(label = "CLOUD SYNCED", color = StatusEmerald)
                            StatusPill(
                                label = autoState.name,
                                color = when (autoState) {
                                    AutomationState.RUNNING -> ElectricCyan
                                    AutomationState.PAUSED -> StatusAmber
                                    AutomationState.STOPPED -> StatusCrimson
                                    AutomationState.IDLE -> ElectricBlue
                                },
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        NexusCore3D(
                            automationState = autoState,
                            activeAgentsCount = runningAgents.coerceAtLeast(if (autoState == AutomationState.RUNNING) 1 else completedAgents.coerceAtMost(22)),
                            totalAgentsCount = totalAgents,
                            size = 184.dp,
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = if (isBusy && busyLabel.isNotBlank()) busyLabel else (profile?.activeTaskSummary ?: "Standing by for START command"),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isBusy) ElectricCyan else MetallicSilver,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                NexusActionButton3D(
                    label = if (autoState == AutomationState.RUNNING) "ORCHESTRATOR RUNNING..." else "START AUTONOMOUS CYCLE",
                    icon = Icons.Filled.PlayArrow,
                    onClick = onStart,
                    enabled = autoState != AutomationState.RUNNING && !isBusy,
                    isPrimary = true,
                    accentStart = ElectricBlue,
                    accentEnd = Ultraviolet,
                    tag = "start_automation_button",
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    NexusActionButton3D(
                        label = "PAUSE",
                        icon = Icons.Filled.Pause,
                        onClick = onPause,
                        accentStart = StatusAmber,
                        accentEnd = StatusAmber,
                        tag = "pause_automation_button",
                        modifier = Modifier.weight(1f),
                    )
                    NexusActionButton3D(
                        label = "RESUME",
                        icon = Icons.Filled.Refresh,
                        onClick = onResume,
                        accentStart = StatusEmerald,
                        accentEnd = ElectricCyan,
                        tag = "resume_automation_button",
                        modifier = Modifier.weight(1f),
                    )
                    NexusActionButton3D(
                        label = "STOP",
                        icon = Icons.Filled.Stop,
                        onClick = onStop,
                        accentStart = StatusCrimson,
                        accentEnd = StatusCrimson,
                        tag = "stop_automation_button",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        item {
            NexusGlassCard(
                onClick = { onNavigate(NexusDestination.SETTINGS) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("CONNECTED CHANNEL", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = profile?.channelName ?: "Configure Channel",
                            style = MaterialTheme.typography.titleLarge,
                            color = PureIce,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = buildString {
                                append(profile?.channelHandle?.ifBlank { "No handle set" } ?: "No handle set")
                                append(" · ")
                                append(profile?.selectedNiche?.ifBlank { "Niche unlocked" } ?: "Niche unlocked")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MetallicMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    StatusPill(label = "${profile?.dailyTargetShorts ?: 2} SHORTS/DAY", color = Ultraviolet)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MetricChip("SUBS", "Unavailable*", Modifier.weight(1f))
                    MetricChip("VIEWS", "Unavailable*", Modifier.weight(1f))
                    MetricChip("LANG", profile?.contentLanguage ?: "English", Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "*YouTube Analytics OAuth backend required for live private channel stats.",
                    style = MaterialTheme.typography.labelSmall,
                    color = StatusSlate,
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SummaryStatCard("READY PACKAGES", completedJobs.toString(), ElectricCyan, Modifier.weight(1f)) {
                    onNavigate(NexusDestination.STUDIO)
                }
                SummaryStatCard("QUEUED", queuedJobs.toString(), ElectricBlue, Modifier.weight(1f)) {
                    onNavigate(NexusDestination.STUDIO)
                }
                SummaryStatCard("TRENDS", research.size.toString(), Ultraviolet, Modifier.weight(1f)) {
                    onNavigate(NexusDestination.RESEARCH)
                }
            }
        }

        item {
            NexusGlassCard(
                onClick = { onNavigate(NexusDestination.STUDIO) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.VideoLibrary, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ACTIVE PRODUCTION", style = MaterialTheme.typography.labelMedium, color = MetallicSilver)
                    }
                    if (activeJob != null) {
                        StatusPill(
                            activeJob.status,
                            when (activeJob.statusEnum()) {
                                JobStatus.COMPLETED -> StatusEmerald
                                JobStatus.RUNNING -> ElectricCyan
                                JobStatus.FAILED -> StatusCrimson
                                JobStatus.PAUSED, JobStatus.RETRYING -> StatusAmber
                                JobStatus.QUEUED -> ElectricBlue
                            },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (activeJob == null) {
                    Text(
                        text = "No production jobs yet. Tap START AUTONOMOUS CYCLE or open Video Studio to generate your first original script & production bundle.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MetallicMuted,
                    )
                } else {
                    Text(
                        text = activeJob.storyTitle.ifBlank { activeJob.topic },
                        style = MaterialTheme.typography.titleMedium,
                        color = PureIce,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${activeJob.formatEnum().label} (${activeJob.formatEnum().ratio}) · ${activeJob.language} · ${activeJob.currentStage}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MetallicMuted,
                        maxLines = 2,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { (activeJob.progressPercent.toFloat() / 100f).coerceIn(0f, 1f) },
                        color = ElectricCyan,
                        trackColor = GraphiteBorder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("AGENT CONSTELLATION (${agents.size}/22)", style = MaterialTheme.typography.labelMedium, color = MetallicSilver)
                    Text("$runningAgents running · $completedAgents completed", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(agents.take(10), key = { it.agentKey.ifBlank { it.id } }) { agent ->
                        val color = agentStatusColor(agent.statusEnum())
                        NexusGlassCard(
                            borderAccent = color,
                            padding = 12.dp,
                            onClick = { onNavigate(NexusDestination.AGENTS) },
                            modifier = Modifier.width(156.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(agent.status, style = MaterialTheme.typography.labelSmall, color = color)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = agent.displayName.removeSuffix(" Agent"),
                                style = MaterialTheme.typography.titleSmall,
                                color = PureIce,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text("Runs: ${agent.runCount}", style = MaterialTheme.typography.labelSmall, color = MetallicMuted)
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                NexusGlassCard(
                    onClick = {
                        onRunNicheDiscovery()
                        onNavigate(NexusDestination.RESEARCH)
                    },
                    borderAccent = ElectricBlue,
                    padding = 14.dp,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Discover Niche", style = MaterialTheme.typography.titleSmall, color = PureIce)
                    Text("AI demand & saturation scan", style = MaterialTheme.typography.bodySmall, color = MetallicMuted)
                }
                NexusGlassCard(
                    onClick = {
                        onRunBranding()
                        onNavigate(NexusDestination.RESEARCH)
                    },
                    borderAccent = Ultraviolet,
                    padding = 14.dp,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.Palette, contentDescription = null, tint = Ultraviolet, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Brand Studio", style = MaterialTheme.typography.titleSmall, color = PureIce)
                    Text("Name, handle, logo & banner", style = MaterialTheme.typography.bodySmall, color = MetallicMuted)
                }
            }
        }

        item {
            NexusGlassCard(borderAccent = GraphiteBorder, padding = 14.dp, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CloudDone, contentDescription = null, tint = StatusEmerald, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("CLOUD EXECUTION STATUS", style = MaterialTheme.typography.labelMedium, color = MetallicSilver)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Firestore cloud DB & Firebase AI Logic (Gemini) are live with zero manual API keys. Continuous 24/7 off-device FFmpeg rendering & YouTube Studio uploads require deploying a separate cloud worker backend.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MetallicMuted,
                )
            }
        }
    }
}

@Composable
private fun MetricChip(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Obsidian.copy(alpha = 0.8f))
            .border(1.dp, GraphiteBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MetallicMuted)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = PureIce,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SummaryStatCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    NexusGlassCard(
        borderAccent = accent,
        padding = 12.dp,
        onClick = onClick,
        modifier = modifier,
    ) {
        Icon(Icons.Filled.Bolt, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = value, style = MaterialTheme.typography.headlineMedium, color = PureIce)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MetallicMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
