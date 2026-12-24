package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Comment
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BrandingConcept
import com.example.data.ChannelProfile
import com.example.data.NicheOption
import com.example.data.ResearchFinding
import com.example.data.VideoFormat
import com.example.ui.components.NexusActionButton3D
import com.example.ui.components.NexusGlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.MetallicMuted
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.Obsidian
import com.example.ui.theme.PureIce
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.Ultraviolet

@Composable
fun ResearchScreen(
    profile: ChannelProfile?,
    findings: List<ResearchFinding>,
    niches: List<NicheOption>,
    branding: List<BrandingConcept>,
    commentAnalysisResult: String?,
    isBusy: Boolean,
    onRunResearch: (String) -> Unit,
    onRunNicheDiscovery: () -> Unit,
    onSelectNiche: (String) -> Unit,
    onRunBranding: () -> Unit,
    onApplyBranding: (BrandingConcept) -> Unit,
    onCreateJobFromTopic: (String, VideoFormat, String, String) -> Unit,
    onAnalyzeComments: (String) -> Unit,
) {
    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Trends", "Niches", "Branding", "Comments")
    var researchQuery by remember { mutableStateOf("") }
    var commentsInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        Text("INTELLIGENCE & RESEARCH", style = MaterialTheme.typography.headlineMedium, color = PureIce)
        Text("Real public RSS sources · Niche lock · Brand identity", style = MaterialTheme.typography.bodySmall, color = MetallicMuted)
        Spacer(modifier = Modifier.height(10.dp))

        // Segmented glass tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Obsidian)
                .border(1.dp, GraphiteBorder, RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            tabs.forEachIndexed { idx, label ->
                val selected = activeTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) ElectricBlue else Obsidian)
                        .clickable { activeTab = idx }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) PureIce else MetallicMuted,
                        maxLines = 1,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (activeTab) {
                0 -> {
                    item {
                        NexusGlassCard(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = researchQuery,
                                onValueChange = { researchQuery = it },
                                placeholder = { Text("Focus topic (blank uses locked niche)", style = MaterialTheme.typography.bodySmall, color = MetallicMuted) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ElectricCyan,
                                    unfocusedBorderColor = GraphiteBorder,
                                    focusedTextColor = PureIce,
                                    unfocusedTextColor = PureIce,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            NexusActionButton3D(
                                label = if (isBusy) "SCANNING PUBLIC SOURCES..." else "SCAN LIVE TRENDS & SYNTHESIZE",
                                icon = Icons.Filled.TravelExplore,
                                onClick = { onRunResearch(researchQuery) },
                                enabled = !isBusy,
                                isPrimary = true,
                                tag = "scan_trends_button",
                            )
                        }
                    }
                    if (findings.isEmpty()) {
                        item {
                            NexusGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("No research saved yet. Tap Scan Live Trends to pull real Google News public RSS headlines and generate original angles.", style = MaterialTheme.typography.bodySmall, color = MetallicMuted)
                            }
                        }
                    }
                    items(findings, key = { it.id.ifBlank { it.topic } }) { item ->
                        NexusGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                StatusPill(item.category.ifBlank { "TREND" }, ElectricCyan)
                                if (item.sourceDate.isNotBlank()) {
                                    Text(item.sourceDate.take(16), style = MaterialTheme.typography.labelSmall, color = MetallicMuted)
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(item.topic, style = MaterialTheme.typography.titleMedium, color = PureIce)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(item.summary, style = MaterialTheme.typography.bodySmall, color = MetallicSilver)
                            if (item.originalityAngle.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Originality Angle: ${item.originalityAngle}", style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
                            }
                            if (item.sourceTitle.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Source: ${item.sourceTitle}", style = MaterialTheme.typography.labelSmall, color = MetallicMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            NexusActionButton3D(
                                label = "PRODUCE SHORT FROM TOPIC",
                                icon = Icons.Filled.AutoAwesome,
                                onClick = { onCreateJobFromTopic(item.topic, VideoFormat.SHORT_9_16, profile?.contentLanguage ?: "English", "Cinematic") },
                                accentStart = Ultraviolet,
                                accentEnd = ElectricBlue,
                            )
                        }
                    }
                }
                1 -> {
                    item {
                        NexusGlassCard(borderAccent = ElectricCyan, modifier = Modifier.fillMaxWidth()) {
                            Text("LOCKED NICHE", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = profile?.selectedNiche?.ifBlank { "Not locked yet — select one below" } ?: "Not locked yet",
                                style = MaterialTheme.typography.titleLarge,
                                color = PureIce,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            NexusActionButton3D(
                                label = "DISCOVER & EVALUATE NICHES",
                                icon = Icons.Filled.AutoAwesome,
                                onClick = onRunNicheDiscovery,
                                enabled = !isBusy,
                                isPrimary = true,
                            )
                        }
                    }
                    items(niches, key = { it.id.ifBlank { it.name } }) { niche ->
                        val isLocked = profile?.selectedNiche == niche.name
                        NexusGlassCard(borderAccent = if (isLocked) StatusEmerald else GraphiteBorder, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(niche.name, style = MaterialTheme.typography.titleMedium, color = PureIce, modifier = Modifier.weight(1f))
                                if (isLocked) StatusPill("LOCKED", StatusEmerald)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(niche.summary, style = MaterialTheme.typography.bodySmall, color = MetallicSilver)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (niche.demandLevel.isNotBlank()) StatusPill("Demand: ${niche.demandLevel}", ElectricCyan)
                                if (niche.saturationLevel.isNotBlank()) StatusPill("Sat: ${niche.saturationLevel}", StatusAmber)
                            }
                            if (niche.originalityOpportunity.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Edge: ${niche.originalityOpportunity}", style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            NexusActionButton3D(
                                label = if (isLocked) "ACTIVE LOCKED NICHE" else "SELECT & LOCK NICHE",
                                icon = Icons.Filled.CheckCircle,
                                onClick = { onSelectNiche(niche.name) },
                                enabled = !isLocked,
                                accentStart = StatusEmerald,
                                accentEnd = ElectricBlue,
                            )
                        }
                    }
                }
                2 -> {
                    item {
                        NexusGlassCard(borderAccent = Ultraviolet, modifier = Modifier.fillMaxWidth()) {
                            Text("CHANNEL BRANDING ASSISTANT", style = MaterialTheme.typography.labelMedium, color = Ultraviolet)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Generates original channel names, handles (availability not guaranteed), About bio, keywords, logo/banner prompts, and color palette.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MetallicMuted,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            NexusActionButton3D(
                                label = "GENERATE BRAND IDENTITIES",
                                icon = Icons.Filled.Palette,
                                onClick = onRunBranding,
                                enabled = !isBusy,
                                isPrimary = true,
                                accentStart = Ultraviolet,
                                accentEnd = ElectricBlue,
                            )
                        }
                    }
                    items(branding, key = { it.id.ifBlank { it.channelName } }) { concept ->
                        NexusGlassCard(borderAccent = Ultraviolet, modifier = Modifier.fillMaxWidth()) {
                            Text(concept.channelName, style = MaterialTheme.typography.titleLarge, color = PureIce)
                            Text("${concept.handleSuggestion} · ${concept.tagline}", style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(concept.description, style = MaterialTheme.typography.bodySmall, color = MetallicSilver)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Colors: ${concept.brandColors}", style = MaterialTheme.typography.labelSmall, color = MetallicMuted)
                            Text("Keywords: ${concept.keywords}", style = MaterialTheme.typography.labelSmall, color = MetallicMuted)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Logo Prompt: ${concept.logoPrompt}", style = MaterialTheme.typography.bodySmall, color = MetallicSilver)
                            Text("Banner Prompt: ${concept.bannerPrompt}", style = MaterialTheme.typography.bodySmall, color = MetallicSilver)
                            Spacer(modifier = Modifier.height(10.dp))
                            NexusActionButton3D(
                                label = "APPLY BRAND PROFILE",
                                icon = Icons.Filled.CheckCircle,
                                onClick = { onApplyBranding(concept) },
                                accentStart = ElectricBlue,
                                accentEnd = Ultraviolet,
                            )
                        }
                    }
                }
                3 -> {
                    item {
                        NexusGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Comment, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("COMMENT INTELLIGENCE", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Paste viewer comments to analyze sentiment, spam risk, FAQs, and draft replies. Automatic replies stay OFF unless you enable them in Settings.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MetallicMuted,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = commentsInput,
                                onValueChange = { commentsInput = it },
                                minLines = 4,
                                placeholder = { Text("Paste comments here (one per line)...", style = MaterialTheme.typography.bodySmall, color = MetallicMuted) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ElectricCyan,
                                    unfocusedBorderColor = GraphiteBorder,
                                    focusedTextColor = PureIce,
                                    unfocusedTextColor = PureIce,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            NexusActionButton3D(
                                label = "ANALYZE COMMENTS",
                                icon = Icons.Filled.AutoAwesome,
                                onClick = { onAnalyzeComments(commentsInput) },
                                enabled = commentsInput.isNotBlank() && !isBusy,
                                isPrimary = true,
                            )
                        }
                    }
                    if (!commentAnalysisResult.isNullOrBlank()) {
                        item {
                            NexusGlassCard(borderAccent = StatusEmerald, modifier = Modifier.fillMaxWidth()) {
                                Text("ANALYSIS REPORT", style = MaterialTheme.typography.labelMedium, color = StatusEmerald)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(commentAnalysisResult, style = MaterialTheme.typography.bodySmall, color = PureIce)
                            }
                        }
                    }
                }
            }
        }
    }
}
