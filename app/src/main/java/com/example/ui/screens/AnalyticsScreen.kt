package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.core.PublicFeedEntry
import com.example.data.AgentState
import com.example.data.DailyReport
import com.example.data.JobStatus
import com.example.data.ProductionJob
import com.example.data.ResearchFinding
import com.example.ui.components.NexusActionButton3D
import com.example.ui.components.NexusGlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.MetallicMuted
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.PureIce
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.Ultraviolet

@Composable
fun AnalyticsScreen(
    jobs: List<ProductionJob>,
    agents: List<AgentState>,
    research: List<ResearchFinding>,
    reports: List<DailyReport>,
    publicChannelVideos: List<PublicFeedEntry>,
    isBusy: Boolean,
    onGenerateDailyReport: () -> Unit,
    onBack: () -> Unit,
) {
    val completed = jobs.count { it.statusEnum() == JobStatus.COMPLETED }
    val queued = jobs.count { it.statusEnum() == JobStatus.QUEUED }
    val running = jobs.count { it.statusEnum() == JobStatus.RUNNING }
    val failed = jobs.count { it.statusEnum() == JobStatus.FAILED }
    val totalAgentRuns = agents.sumOf { it.runCount }

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Home", tint = PureIce)
                }
                Column {
                    Text("ANALYTICS & REPORTS", style = MaterialTheme.typography.headlineMedium, color = PureIce)
                    Text("Real recorded pipeline telemetry — zero invented metrics", style = MaterialTheme.typography.bodySmall, color = MetallicMuted)
                }
            }
        }

        // Honest YouTube Analytics API availability card
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricBox("VIEWS", "Unavailable", "OAuth API needed", StatusAmber, Modifier.weight(1f))
                MetricBox("SUBSCRIBERS", "Unavailable", "OAuth API needed", StatusAmber, Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricBox("WATCH TIME", "Unavailable", "OAuth API needed", StatusAmber, Modifier.weight(1f))
                MetricBox("EST. REVENUE", "Unavailable", "YPP + OAuth", StatusAmber, Modifier.weight(1f))
            }
        }

        // Real Recorded Pipeline Distribution Chart
        item {
            NexusGlassCard(borderAccent = ElectricBlue, modifier = Modifier.fillMaxWidth()) {
                Text("RECORDED PRODUCTION PIPELINE", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Total jobs: ${jobs.size} · Research saved: ${research.size} · Total agent runs: $totalAgentRuns",
                    style = MaterialTheme.typography.bodySmall,
                    color = MetallicSilver,
                )
                Spacer(modifier = Modifier.height(14.dp))
                val maxVal = listOf(completed, queued, running, failed, 1).max().toFloat()
                val bars = listOf(
                    Triple("DONE", completed, StatusEmerald),
                    Triple("QUEUED", queued, ElectricBlue),
                    Triple("ACTIVE", running, ElectricCyan),
                    Triple("FAILED", failed, StatusCrimson),
                )
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                ) {
                    val slotW = size.width / bars.size
                    val barW = slotW * 0.48f
                    bars.forEachIndexed { idx, (_, count, color) ->
                        val ratio = (count.toFloat() / maxVal).coerceIn(0f, 1f)
                        val barH = (size.height - 16.dp.toPx()) * ratio
                        val x = idx * slotW + (slotW - barW) / 2f
                        // Track
                        drawRoundRect(
                            color = GraphiteBorder.copy(alpha = 0.4f),
                            topLeft = Offset(x, 0f),
                            size = Size(barW, size.height - 12.dp.toPx()),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                        )
                        // Bar
                        if (barH > 0f) {
                            drawRoundRect(
                                brush = Brush.verticalGradient(listOf(color, color.copy(alpha = 0.45f))),
                                topLeft = Offset(x, (size.height - 12.dp.toPx()) - barH),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                            )
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    bars.forEach { (label, count, color) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$count", style = MaterialTheme.typography.titleSmall, color = color)
                            Text(label, style = MaterialTheme.typography.labelSmall, color = MetallicMuted)
                        }
                    }
                }
            }
        }

        // Public YouTube RSS Uploads (if linked in Settings)
        if (publicChannelVideos.isNotEmpty()) {
            item {
                NexusGlassCard(borderAccent = ElectricCyan, modifier = Modifier.fillMaxWidth()) {
                    Text("RECENT PUBLIC CHANNEL UPLOADS (RSS)", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                    Spacer(modifier = Modifier.height(6.dp))
                    publicChannelVideos.forEach { vid ->
                        Text("• ${vid.title} (${vid.publishedDate.take(10)})", style = MaterialTheme.typography.bodySmall, color = PureIce)
                    }
                }
            }
        }

        // Daily Intelligence Report generator
        item {
            NexusActionButton3D(
                label = if (isBusy) "COMPILING REPORT..." else "GENERATE DAILY INTELLIGENCE REPORT",
                icon = Icons.Filled.Summarize,
                onClick = onGenerateDailyReport,
                enabled = !isBusy,
                isPrimary = true,
                accentStart = ElectricBlue,
                accentEnd = Ultraviolet,
                tag = "generate_daily_report_button",
            )
        }

        items(reports, key = { it.id.ifBlank { it.reportDate } }) { report ->
            NexusGlassCard(borderAccent = Ultraviolet, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("DAILY REPORT", style = MaterialTheme.typography.labelMedium, color = Ultraviolet)
                    StatusPill(report.reportDate, ElectricCyan)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(report.summary, style = MaterialTheme.typography.bodySmall, color = PureIce)
                if (report.highlights.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Highlights:\n${report.highlights}", style = MaterialTheme.typography.bodySmall, color = MetallicSilver)
                }
                if (report.errorsSummary.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Errors & Recovery:\n${report.errorsSummary}", style = MaterialTheme.typography.bodySmall, color = StatusAmber)
                }
                if (report.recommendations.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Recommendations:\n${report.recommendations}", style = MaterialTheme.typography.bodySmall, color = StatusEmerald)
                }
            }
        }

        // Monetization Readiness Guidance
        item {
            NexusGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("MONETIZATION READINESS", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "The owner personally submits monetization applications inside YouTube Studio. Standard YPP eligibility requires 1,000 subscribers plus either 4,000 public watch hours (12 months) or 10M valid public Shorts views (90 days), original policy-compliant content, and zero active strikes. NEXUS AI monitors your creative originality and policy fit without guaranteeing approval.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MetallicMuted,
                )
            }
        }
    }
}

@Composable
private fun MetricBox(
    label: String,
    value: String,
    hint: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    NexusGlassCard(borderAccent = accent.copy(alpha = 0.5f), modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MetallicMuted)
        Spacer(modifier = Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, color = accent)
        Text(hint, style = MaterialTheme.typography.labelSmall, color = MetallicSilver)
    }
}
