package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.AssistantMessage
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
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.Ultraviolet

private val QUICK_COMMANDS = listOf(
    "Automation start karo",
    "Research naye viral topics",
    "Mujhe aaj ki report dikhao",
    "Ek aur video generate karo",
    "Production pause karo",
    "Automation resume karo",
    "AI agents ka status dikhao",
    "Cloud server ka status batao",
)

@Composable
fun AssistantScreen(
    messages: List<AssistantMessage>,
    isBusy: Boolean,
    busyLabel: String,
    onSendCommand: (String) -> Unit,
) {
    val context = LocalContext.current
    var inputText by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    var voiceStatus by remember { mutableStateOf<String?>(null) }

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }

    DisposableEffect(speechRecognizer) {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                voiceStatus = "Listening (English / Urdu / Roman Urdu)..."
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                isListening = false
            }
            override fun onError(error: Int) {
                isListening = false
                voiceStatus = "Voice input unavailable or cancelled."
            }
            override fun onResults(results: Bundle?) {
                isListening = false
                voiceStatus = null
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!spoken.isNullOrBlank()) {
                    inputText = spoken
                    onSendCommand(spoken)
                    inputText = ""
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!partial.isNullOrBlank()) inputText = partial
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        onDispose {
            speechRecognizer?.destroy()
        }
    }

    val startVoiceCapture: () -> Unit = {
        val recognizer = speechRecognizer
        if (recognizer == null) {
            voiceStatus = "On-device SpeechRecognizer is not available."
        } else if (isListening) {
            recognizer.stopListening()
            isListening = false
            voiceStatus = null
        } else {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak command in English or Urdu")
            }
            recognizer.startListening(intent)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceCapture()
        } else {
            voiceStatus = "Microphone permission denied. Type your command below."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("AI COMMAND ASSISTANT", style = MaterialTheme.typography.headlineMedium, color = PureIce)
                Text("Roman Urdu · Urdu · English · Executes real actions", style = MaterialTheme.typography.bodySmall, color = MetallicMuted)
            }
            StatusPill(
                label = if (isBusy) "ACTIVE" else "READY",
                color = if (isBusy) ElectricCyan else StatusEmerald,
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Quick command chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
        ) {
            items(QUICK_COMMANDS) { cmd ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(GraphiteSurface.copy(alpha = 0.85f))
                        .border(1.dp, GraphiteBorder, RoundedCornerShape(50))
                        .clickable(enabled = !isBusy) { onSendCommand(cmd) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(cmd, style = MaterialTheme.typography.labelSmall, color = MetallicSilver)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Conversation list
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 6.dp),
        ) {
            if (messages.isEmpty()) {
                item {
                    NexusGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("NEXUS AI Ready", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Speak or type commands in English, Urdu, or Roman Urdu. Every command triggers real orchestrator actions—starting cycles, running research, creating video scripts, or compiling daily reports.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MetallicSilver,
                        )
                    }
                }
            }
            items(messages, key = { it.id.ifBlank { "${it.sender}_${it.text.hashCode()}" } }) { msg ->
                val isUser = msg.sender == "USER"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 310.dp)
                            .clip(
                                RoundedCornerShape(
                                    topStart = 18.dp,
                                    topEnd = 18.dp,
                                    bottomStart = if (isUser) 18.dp else 4.dp,
                                    bottomEnd = if (isUser) 4.dp else 18.dp,
                                )
                            )
                            .background(
                                if (isUser) {
                                    Brush.horizontalGradient(listOf(ElectricBlue, Ultraviolet))
                                } else {
                                    Brush.verticalGradient(listOf(GraphiteSurface, ObsidianElevated))
                                }
                            )
                            .border(
                                width = 1.dp,
                                color = if (isUser) ElectricCyan.copy(alpha = 0.4f) else GraphiteBorder,
                                shape = RoundedCornerShape(
                                    topStart = 18.dp,
                                    topEnd = 18.dp,
                                    bottomStart = if (isUser) 18.dp else 4.dp,
                                    bottomEnd = if (isUser) 4.dp else 18.dp,
                                ),
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Column {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = PureIce,
                            )
                            if (msg.executedAction.isNotBlank() && !isUser) {
                                Spacer(modifier = Modifier.height(6.dp))
                                StatusPill(
                                    label = msg.executedAction,
                                    color = if (msg.executedAction.startsWith("ERROR")) StatusCrimson else StatusEmerald,
                                )
                            }
                        }
                    }
                }
            }
            if (isBusy) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = ElectricCyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(busyLabel.ifBlank { "Executing command..." }, style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    }
                }
            }
        }

        if (voiceStatus != null) {
            Text(
                text = voiceStatus.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = ElectricCyan,
                modifier = Modifier.padding(vertical = 4.dp),
            )
        }

        // Input Dock
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(
                onClick = {
                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                    if (granted) startVoiceCapture() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                },
                modifier = Modifier
                    .testTag("voice_command_button")
                    .clip(CircleShape)
                    .background(if (isListening) StatusCrimson.copy(alpha = 0.25f) else ObsidianElevated)
                    .border(1.dp, if (isListening) StatusCrimson else GraphiteBorder, CircleShape),
            ) {
                Icon(
                    imageVector = when {
                        speechRecognizer == null -> Icons.Filled.MicOff
                        isListening -> Icons.Filled.Stop
                        else -> Icons.Filled.Mic
                    },
                    contentDescription = "Voice command",
                    tint = if (isListening) StatusCrimson else ElectricCyan,
                    modifier = Modifier.size(20.dp),
                )
            }

            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Type command (Roman Urdu / English)...", style = MaterialTheme.typography.bodySmall, color = MetallicMuted) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = GraphiteBorder,
                    focusedContainerColor = Obsidian,
                    unfocusedContainerColor = Obsidian,
                    focusedTextColor = PureIce,
                    unfocusedTextColor = PureIce,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("assistant_command_input"),
            )

            IconButton(
                onClick = {
                    val cmd = inputText.trim()
                    if (cmd.isNotBlank()) {
                        onSendCommand(cmd)
                        inputText = ""
                    }
                },
                enabled = inputText.isNotBlank() && !isBusy,
                modifier = Modifier
                    .testTag("assistant_send_button")
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(ElectricBlue, Ultraviolet))),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send command",
                    tint = PureIce,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
