package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.ChannelProfile
import com.example.data.ErrorLog
import com.example.data.MemoryItem
import com.example.data.SUPPORTED_CONTENT_LANGUAGES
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
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.Ultraviolet

@Composable
fun SettingsScreen(
    ownerEmail: String,
    profile: ChannelProfile?,
    memories: List<MemoryItem>,
    errors: List<ErrorLog>,
    onUpdateChannel: (name: String, handle: String, channelId: String, description: String) -> Unit,
    onFetchPublicRss: (channelId: String) -> Unit,
    onUpdatePrefs: (language: String, dailyTarget: Long, schedule: String, autoReply: Boolean) -> Unit,
    onAddMemory: (category: String, title: String, content: String) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onResolveError: (String) -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var name by remember(profile?.channelName) { mutableStateOf(profile?.channelName.orEmpty()) }
    var handle by remember(profile?.channelHandle) { mutableStateOf(profile?.channelHandle.orEmpty()) }
    var channelId by remember(profile?.channelId) { mutableStateOf(profile?.channelId.orEmpty()) }
    var description by remember(profile?.channelDescription) { mutableStateOf(profile?.channelDescription.orEmpty()) }

    var language by remember(profile?.contentLanguage) { mutableStateOf(profile?.contentLanguage ?: "English") }
    var dailyTarget by remember(profile?.dailyTargetShorts) { mutableStateOf((profile?.dailyTargetShorts ?: 2L).toString()) }
    var schedule by remember(profile?.scheduleSummary) { mutableStateOf(profile?.scheduleSummary ?: "2 Shorts/day (12:00 & 19:00 local)") }
    var autoReply by remember(profile?.autoCommentReplyEnabled) { mutableStateOf(profile?.autoCommentReplyEnabled ?: false) }

    var memTitle by remember { mutableStateOf("") }
    var memContent by remember { mutableStateOf("") }

    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    var notifGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notifGranted = granted
    }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        micGranted = granted
    }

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
                    Text("SETTINGS & MEMORY", style = MaterialTheme.typography.headlineMedium, color = PureIce)
                    Text(ownerEmail, style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
                }
            }
        }

        // Connected Channel Profile
        item {
            NexusGlassCard(borderAccent = ElectricBlue, modifier = Modifier.fillMaxWidth()) {
                Text("ACTIVE YOUTUBE CHANNEL", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Channel Name") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan, unfocusedBorderColor = GraphiteBorder, focusedTextColor = PureIce, unfocusedTextColor = PureIce),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = handle,
                    onValueChange = { handle = it },
                    label = { Text("Handle (e.g. @mychannel)") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan, unfocusedBorderColor = GraphiteBorder, focusedTextColor = PureIce, unfocusedTextColor = PureIce),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = channelId,
                    onValueChange = { channelId = it },
                    label = { Text("Public Channel ID (UC... for RSS uploads)") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan, unfocusedBorderColor = GraphiteBorder, focusedTextColor = PureIce, unfocusedTextColor = PureIce),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Channel Bio / Description") },
                    minLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan, unfocusedBorderColor = GraphiteBorder, focusedTextColor = PureIce, unfocusedTextColor = PureIce),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NexusActionButton3D(
                        label = "SAVE CHANNEL",
                        icon = Icons.Filled.Save,
                        onClick = { onUpdateChannel(name, handle, channelId, description) },
                        isPrimary = true,
                        modifier = Modifier.weight(1f),
                    )
                    NexusActionButton3D(
                        label = "SYNC RSS",
                        icon = Icons.Filled.Sync,
                        onClick = { onFetchPublicRss(channelId) },
                        enabled = channelId.isNotBlank(),
                        accentStart = Ultraviolet,
                        accentEnd = ElectricBlue,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Production Preferences
        item {
            NexusGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("PRODUCTION PREFERENCES", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Primary Content Language", style = MaterialTheme.typography.labelSmall, color = MetallicSilver)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SUPPORTED_CONTENT_LANGUAGES) { lang ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (language == lang) ElectricBlue else Obsidian)
                                .border(1.dp, if (language == lang) ElectricCyan else GraphiteBorder, RoundedCornerShape(50))
                                .clickable { language = lang }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(lang, style = MaterialTheme.typography.labelSmall, color = if (language == lang) PureIce else MetallicSilver)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = dailyTarget,
                    onValueChange = { dailyTarget = it.filter(Char::isDigit).take(2) },
                    label = { Text("Daily Target Shorts (Default: 2)") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan, unfocusedBorderColor = GraphiteBorder, focusedTextColor = PureIce, unfocusedTextColor = PureIce),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = schedule,
                    onValueChange = { schedule = it },
                    label = { Text("Publishing Schedule") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan, unfocusedBorderColor = GraphiteBorder, focusedTextColor = PureIce, unfocusedTextColor = PureIce),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto Comment Replies", style = MaterialTheme.typography.titleSmall, color = PureIce)
                        Text("OFF by default for safety", style = MaterialTheme.typography.labelSmall, color = MetallicMuted)
                    }
                    Switch(checked = autoReply, onCheckedChange = { autoReply = it })
                }
                Spacer(modifier = Modifier.height(8.dp))
                NexusActionButton3D(
                    label = "SAVE PREFERENCES",
                    icon = Icons.Filled.Save,
                    onClick = { onUpdatePrefs(language, dailyTarget.toLongOrNull() ?: 2L, schedule, autoReply) },
                    accentStart = ElectricBlue,
                    accentEnd = Ultraviolet,
                )
            }
        }

        // Permanent AI Memory
        item {
            NexusGlassCard(borderAccent = Ultraviolet, modifier = Modifier.fillMaxWidth()) {
                Text("PERMANENT AI MEMORY (${memories.size})", style = MaterialTheme.typography.labelMedium, color = Ultraviolet)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = memTitle,
                    onValueChange = { memTitle = it },
                    label = { Text("Memory Title") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan, unfocusedBorderColor = GraphiteBorder, focusedTextColor = PureIce, unfocusedTextColor = PureIce),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = memContent,
                    onValueChange = { memContent = it },
                    label = { Text("Rule, Preference, or Continuity Note") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan, unfocusedBorderColor = GraphiteBorder, focusedTextColor = PureIce, unfocusedTextColor = PureIce),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                NexusActionButton3D(
                    label = "ADD MEMORY",
                    icon = Icons.Filled.Add,
                    onClick = {
                        onAddMemory("Owner Rule", memTitle, memContent)
                        memTitle = ""
                        memContent = ""
                    },
                    enabled = memTitle.isNotBlank() && memContent.isNotBlank(),
                    accentStart = Ultraviolet,
                    accentEnd = ElectricBlue,
                )
            }
        }

        items(memories.take(15), key = { it.id.ifBlank { it.title } }) { mem ->
            NexusGlassCard(padding = 12.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        StatusPill(mem.category, ElectricCyan)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(mem.title, style = MaterialTheme.typography.titleSmall, color = PureIce)
                        Text(mem.content, style = MaterialTheme.typography.bodySmall, color = MetallicMuted)
                    }
                    IconButton(onClick = { onDeleteMemory(mem.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete memory", tint = StatusCrimson, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Permission Management Layer
        item {
            NexusGlassCard(borderAccent = StatusEmerald, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Security, contentDescription = null, tint = StatusEmerald, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("PERMISSIONS & CAPABILITIES", style = MaterialTheme.typography.labelMedium, color = StatusEmerald)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Microphone (Voice Commands)", style = MaterialTheme.typography.bodySmall, color = PureIce)
                    if (micGranted) StatusPill("GRANTED", StatusEmerald)
                    else OutlinedButton(onClick = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) }) { Text("Grant") }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Notifications (Job Alerts)", style = MaterialTheme.typography.bodySmall, color = PureIce)
                    if (notifGranted) StatusPill("GRANTED", StatusEmerald)
                    else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        OutlinedButton(onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                            Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Grant")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("Media Selection: Zero-permission Android Photo Picker enabled (no broad gallery permission requested).", style = MaterialTheme.typography.bodySmall, color = MetallicMuted)
            }
        }

        // Honest Free-Tier & Infrastructure Matrix
        item {
            NexusGlassCard(borderAccent = StatusAmber.copy(alpha = 0.6f), modifier = Modifier.fillMaxWidth()) {
                Text("INFRASTRUCTURE & COST POLICY", style = MaterialTheme.typography.labelMedium, color = StatusAmber)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "• Live (Free Tier): Firebase Auth (Google Sign-In), Firestore Cloud DB, Firebase AI Logic (gemini-4-hydrogen & gemini-3.5-flash-lite), App Check, Google News/YouTube public RSS, on-device TTS & SpeechRecognizer.\n" +
                        "• Paid/External Required (NOT silently enabled): Gemini image generation (Firebase Blaze plan), 24/7 off-device FFmpeg/Blender MP4 cloud worker, YouTube Data API OAuth upload/analytics server backend.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MetallicSilver,
                )
            }
        }

        // Error Recovery Log
        if (errors.isNotEmpty()) {
            item {
                Text("ERROR RECOVERY LOG (${errors.size})", style = MaterialTheme.typography.labelMedium, color = StatusCrimson)
            }
            items(errors.take(10), key = { it.id }) { err ->
                NexusGlassCard(borderAccent = if (err.resolved) StatusEmerald else StatusCrimson, padding = 12.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(err.source, style = MaterialTheme.typography.titleSmall, color = PureIce)
                        StatusPill(if (err.resolved) "RESOLVED" else "OPEN", if (err.resolved) StatusEmerald else StatusCrimson)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(err.message, style = MaterialTheme.typography.bodySmall, color = MetallicSilver)
                    if (!err.resolved) {
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(onClick = { onResolveError(err.id) }) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mark Resolved")
                        }
                    }
                }
            }
        }

        // Sign Out
        item {
            NexusActionButton3D(
                label = "DISCONNECT & SIGN OUT",
                icon = Icons.AutoMirrored.Filled.Logout,
                onClick = onSignOut,
                accentStart = StatusCrimson,
                accentEnd = StatusCrimson,
                tag = "sign_out_button",
            )
        }
    }
}
