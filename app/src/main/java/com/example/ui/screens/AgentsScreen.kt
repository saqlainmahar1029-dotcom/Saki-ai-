package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AgentExecutionStatus
import com.example.data.AgentState
import com.example.data.AutomationState
import com.example.ui.components.NexusActionButton3D
import com.example.ui.components.NexusCore3D
import com.example.ui.components.NexusGlassCard
import com.example.ui.components.StatusPill
import com.example.ui.components.agentStatusColor
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MetallicMuted
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.PureIce
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.Ultraviolet

@Composable
fun AgentsScreen(
    agents: List<AgentState>,
    automationState: AutomationState,
    isBusy: Boolean,
    onTriggerAgent: (AgentState) -> Unit,
) {
    val running = agents.count { it.statusEnum() == AgentExecutionStatus.RUNNING }
    val completed = agents.count { it.statusEnum() == AgentExecutionStatus.COMPLETED }
    val failed = agents.count { it.statusEnum() == AgentExecutionStatus.FAILED }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            NexusGlassCard(borderAccent = ElectricCyan, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("22 AI AGENTS", style = MaterialTheme.typography.headlineMedium, color = PureIce)
                        Text("Live Firestore execution states — zero simulation", style = MaterialTheme.typography.bodySmall, color = MetallicMuted)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill("$running RUN", ElectricCyan)
                            StatusPill("$completed DONE", StatusEmerald)
                            if (failed > 0) StatusPill("$failed ERR", StatusCrimson)
                        }
                    }
                    NexusCore3D(
                        automationState = automationState,
                        activeAgentsCount = running.coerceAtLeast(completed.coerceAtMost(22)),
                        totalAgentsCount = agents.size.coerceAtLeast(22),
                        size = 104.dp,
                    )
                }
            }
        }

        val grouped = agents.groupBy { it.groupName.ifBlank { "Core" } }
        grouped.forEach { (group, list) ->
            item {
                Text(
                    text = group.uppercase() + " (${list.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = Ultraviolet,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            items(list, key = { it.agentKey.ifBlank { it.id } }) { agent ->
                val color = agentStatusColor(agent.statusEnum())
                NexusGlassCard(borderAccent = color, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${agent.sortOrder}. ${agent.displayName}",
                                style = MaterialTheme.typography.titleSmall,
                                color = PureIce,
                            )
                            Text(
                                text = agent.roleSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MetallicMuted,
                            )
                        }
                        StatusPill(agent.status, color)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Runs: ${agent.runCount} · Errors: ${agent.errorCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MetallicSilver,
                        )
                        NexusActionButton3D(
                            label = "RUN",
                            icon = Icons.Filled.PlayArrow,
                            onClick = { onTriggerAgent(agent) },
                            enabled = !isBusy,
                            accentStart = ElectricBlue,
                            accentEnd = Ultraviolet,
                        )
                    }

                    if (agent.lastOutput.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Output: ${agent.lastOutput}",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusEmerald,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (agent.lastError.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Error: ${agent.lastError}",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusCrimson,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
