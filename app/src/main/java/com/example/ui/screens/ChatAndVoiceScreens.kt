package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ai.JarvisAiService
import com.example.core.UiState
import com.example.data.ChatMessage
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.ui.components.JarvisAiCoreOrb
import com.example.ui.components.JarvisGlassCard
import com.example.ui.components.JarvisModuleTopBar
import com.example.ui.components.JarvisStatusPill
import com.example.ui.components.JarvisVoiceWaveform
import com.example.ui.theme.CrimsonCritical
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldTelemetry
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassNavy
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.QuantumViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.AssistantPhase

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiChatScreen(
    strings: AppStrings,
    chatState: UiState<List<ChatMessage>>,
    streamingReply: String,
    isThinking: Boolean,
    isSpeaking: Boolean,
    onSendPrompt: (String) -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onClearHistory: () -> Unit,
    onBack: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val messages = (chatState as? UiState.Success)?.data.orEmpty()

    LaunchedEffect(messages.size, streamingReply.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        JarvisModuleTopBar(
            title = strings.chat,
            subtitle = strings.ttsPoweredBy,
            onBack = onBack,
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isSpeaking) {
                        IconButton(onClick = onStopSpeaking) {
                            Icon(Icons.Default.Stop, contentDescription = strings.stopSpeaking, tint = CrimsonCritical)
                        }
                    }
                    if (messages.isNotEmpty()) {
                        IconButton(onClick = onClearHistory) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = strings.delete, tint = TextSecondary)
                        }
                    }
                }
            }
        )

        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                strings.quickPromptBriefing,
                strings.quickPromptTask,
                strings.quickPromptIdea
            ).forEach { chipPrompt ->
                AssistChip(
                    onClick = { onSendPrompt(chipPrompt) },
                    label = { Text(chipPrompt, maxLines = 1) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = GlassSurface,
                        labelColor = CyanGlow
                    ),
                    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.35f))
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("chat_message_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty() && streamingReply.isBlank()) {
                item {
                    JarvisGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = strings.appTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = ElectricBlue
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = strings.askJarvisHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                val isUser = msg.role == "user"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isUser) ElectricBlue.copy(alpha = 0.2f) else GlassNavy.copy(alpha = 0.85f),
                        border = BorderStroke(
                            1.dp,
                            if (isUser) ElectricBlue.copy(alpha = 0.6f) else QuantumViolet.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.fillMaxWidth(0.88f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextPrimary
                            )
                            if (!isUser) {
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(
                                        onClick = {
                                            if (isSpeaking) onStopSpeaking() else onSpeakText(msg.text)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = strings.speakResponse,
                                            tint = ElectricBlue,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (isSpeaking) strings.stopSpeaking else strings.speakResponse,
                                            color = ElectricBlue,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (streamingReply.isNotBlank() || isThinking) {
                item {
                    JarvisGlassCard(
                        modifier = Modifier.fillMaxWidth(0.9f),
                        glowColor = QuantumViolet
                    ) {
                        Text(
                            text = streamingReply.ifBlank { strings.statusThinking },
                            style = MaterialTheme.typography.bodyLarge,
                            color = CyanGlow
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text(strings.askJarvisHint, color = TextMuted) },
                maxLines = 3,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricBlue,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = ElectricBlue
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input_field")
            )
            FilledIconButton(
                onClick = {
                    if (input.isNotBlank() && !isThinking) {
                        onSendPrompt(input.trim())
                        input = ""
                    }
                },
                enabled = !isThinking && input.isNotBlank(),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = ElectricBlue,
                    contentColor = VoidBlack
                ),
                modifier = Modifier
                    .size(52.dp)
                    .testTag("chat_send_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.send)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceAssistantScreen(
    strings: AppStrings,
    language: AppLanguage,
    phase: AssistantPhase,
    waveAmplitude: Float,
    isListening: Boolean,
    isSpeaking: Boolean,
    handsFree: Boolean,
    partialTranscript: String,
    lastReply: String,
    voiceError: String?,
    selectedVoice: String,
    onSelectVoice: (String) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onToggleHandsFree: () -> Unit,
    onSpeakAgain: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onClearError: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var pendingHandsFreeRequest by remember { mutableStateOf(false) }
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            if (pendingHandsFreeRequest) {
                onToggleHandsFree()
            } else {
                onStartListening()
            }
        }
        pendingHandsFreeRequest = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        JarvisModuleTopBar(
            title = strings.voice,
            subtitle = strings.ttsPoweredBy,
            onBack = onBack
        )

        Spacer(Modifier.height(8.dp))

        JarvisStatusPill(
            phase = phase,
            label = when (phase) {
                AssistantPhase.IDLE -> strings.statusOnline
                AssistantPhase.LISTENING -> strings.listeningNow
                AssistantPhase.THINKING -> strings.statusThinking
                AssistantPhase.SPEAKING -> strings.statusSpeaking
            }
        )

        Spacer(Modifier.height(20.dp))

        JarvisAiCoreOrb(
            phase = phase,
            amplitude = waveAmplitude,
            size = 160.dp,
            onClick = {
                if (isListening || handsFree) {
                    onStopListening()
                } else if (hasMicPermission) {
                    onStartListening()
                } else {
                    pendingHandsFreeRequest = false
                    micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
        )

        Spacer(Modifier.height(14.dp))

        Box(modifier = Modifier.padding(horizontal = 24.dp)) {
            JarvisVoiceWaveform(
                amplitude = waveAmplitude,
                active = phase != AssistantPhase.IDLE,
                accentColor = if (isListening) EmeraldTelemetry else ElectricBlue
            )
        }

        Spacer(Modifier.height(14.dp))

        JarvisGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            if (partialTranscript.isNotBlank()) {
                Text(
                    text = partialTranscript,
                    style = MaterialTheme.typography.titleMedium,
                    color = ElectricBlue,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
            }
            if (lastReply.isNotBlank()) {
                Text(
                    text = lastReply,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Button(
                        onClick = { if (isSpeaking) onStopSpeaking() else onSpeakAgain(lastReply) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricBlue.copy(alpha = 0.2f),
                            contentColor = ElectricBlue
                        )
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isSpeaking) strings.stopSpeaking else strings.speakResponse)
                    }
                }
            } else {
                Text(
                    text = strings.tapToSpeak,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (!voiceError.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onClearError) {
                    Text(voiceError, color = CrimsonCritical, textAlign = TextAlign.Center)
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Language & Gemini TTS Voice Profile Selector
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = lang == language,
                        onClick = { onSelectLanguage(lang) },
                        label = { Text(lang.nativeLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricBlue.copy(alpha = 0.22f),
                            selectedLabelColor = ElectricBlue
                        )
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                JarvisAiService.AVAILABLE_VOICES.forEach { voice ->
                    FilterChip(
                        selected = voice == selectedVoice,
                        onClick = { onSelectVoice(voice) },
                        label = { Text(voice) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = QuantumViolet.copy(alpha = 0.28f),
                            selectedLabelColor = CyanGlow
                        )
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))

        Text(
            text = strings.wakeWordHint,
            style = MaterialTheme.typography.labelSmall,
            color = if (handsFree) EmeraldTelemetry else CyanGlow,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledIconButton(
                onClick = {
                    if (isListening || handsFree) {
                        onStopListening()
                    } else if (hasMicPermission) {
                        onStartListening()
                    } else {
                        pendingHandsFreeRequest = false
                        micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = if (isListening) CrimsonCritical else ElectricBlue,
                    contentColor = VoidBlack
                ),
                shape = CircleShape,
                modifier = Modifier
                    .size(68.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("voice_mic_button")
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Default.MicOff else Icons.Default.Mic,
                    contentDescription = strings.tapToSpeak,
                    modifier = Modifier.size(30.dp)
                )
            }

            Button(
                onClick = {
                    if (handsFree) {
                        onToggleHandsFree()
                    } else if (hasMicPermission) {
                        onToggleHandsFree()
                    } else {
                        pendingHandsFreeRequest = true
                        micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (handsFree) EmeraldTelemetry else GlassSurface,
                    contentColor = if (handsFree) VoidBlack else ElectricBlue
                ),
                border = BorderStroke(1.dp, if (handsFree) EmeraldTelemetry else ElectricBlue.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("voice_hands_free_button")
            ) {
                Icon(
                    imageVector = Icons.Default.GraphicEq,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (handsFree) strings.handsFreeDisable else strings.handsFreeEnable,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
