package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.MayaPersona
import com.example.data.ChatMessage
import com.example.system.AppTaskIntent
import com.example.ui.ActiveTimer
import com.example.ui.MayaUiState
import com.example.ui.components.MayaGlassCard
import com.example.ui.components.StatusPill
import com.example.ui.components.VoiceOrb
import com.example.ui.components.WaveformBar
import com.example.ui.theme.MayaThemeTokens
import com.example.voice.VoiceInputMode
import com.example.voice.VoicePhase

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssistantScreen(
    uiState: MayaUiState,
    hasMicPermission: Boolean,
    onRequestMicPermission: () -> Unit,
    onOrbClick: () -> Unit,
    onDraftChange: (String) -> Unit,
    onClearDraft: () -> Unit,
    onSendDraft: () -> Unit,
    onSendText: (String) -> Unit,
    onSelectVoiceMode: (VoiceInputMode) -> Unit,
    onSelectPersona: (MayaPersona) -> Unit,
    onToggleOfflineOnly: (Boolean) -> Unit,
    onToggleHandsFree: (Boolean) -> Unit,
    onStopSpeaking: () -> Unit,
    onCancelTimer: () -> Unit,
    onClearHistory: () -> Unit,
    onConfirmTask: () -> Unit,
    onCancelTask: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val tokens = MayaThemeTokens.colors
    var showPersonaSheet by remember { mutableStateOf(false) }
    val activePersona = uiState.preferences.mayaPersona
    val voiceMode = uiState.preferences.voiceInputMode
    val displayDraft = if (voiceMode == VoiceInputMode.LIVE_TYPE &&
        uiState.voicePhase == VoicePhase.LISTENING &&
        uiState.partialTranscript.isNotBlank()
    ) {
        val base = uiState.composerDraft.trimEnd()
        if (base.isEmpty()) uiState.partialTranscript else "$base ${uiState.partialTranscript}"
    } else {
        uiState.composerDraft
    }

    LaunchedEffect(uiState.messages.size, uiState.streamingReply.isNotEmpty()) {
        val total = uiState.messages.size + if (uiState.streamingReply.isNotEmpty()) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp)
        ) {
            // Top bar header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        StatusPill(
                            label = if (uiState.preferences.offlineOnlyMode) "LOCAL" else "HYBRID",
                            color = if (uiState.preferences.offlineOnlyMode) tokens.success else MaterialTheme.colorScheme.primary,
                            icon = if (uiState.preferences.offlineOnlyMode) Icons.Outlined.CloudOff else Icons.Default.Bolt,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onToggleOfflineOnly(!uiState.preferences.offlineOnlyMode) }
                                .testTag("mode_toggle_pill")
                        )
                    }
                    Text(
                        text = activePersona.tagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            if (!hasMicPermission && !uiState.preferences.handsFreeContinuous) {
                                onRequestMicPermission()
                            } else {
                                onToggleHandsFree(!uiState.preferences.handsFreeContinuous)
                            }
                        },
                        modifier = Modifier.testTag("hands_free_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = stringResource(R.string.cd_toggle_hands_free),
                            tint = if (uiState.preferences.handsFreeContinuous) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    if (uiState.messages.isNotEmpty()) {
                        IconButton(
                            onClick = onClearHistory,
                            modifier = Modifier.testTag("clear_history_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_clear_history),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Active Timer banner
            AnimatedVisibility(visible = uiState.activeTimer != null) {
                uiState.activeTimer?.let { timer ->
                    ActiveTimerBar(
                        timer = timer,
                        onCancel = onCancelTimer,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
            }

            // Main content area: Hero orb empty state OR conversation stream
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (uiState.messages.isEmpty() && uiState.streamingReply.isEmpty()) {
                    EmptyAssistantHero(
                        uiState = uiState,
                        hasMicPermission = hasMicPermission,
                        onRequestMicPermission = onRequestMicPermission,
                        onOrbClick = onOrbClick,
                        onQuickCommand = onSendText,
                        onOpenPersonaPicker = { showPersonaSheet = true }
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 6.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Compact live status chip when active
                        item(key = "active_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 2.dp),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                val badgeText = when {
                                    uiState.voicePhase == VoicePhase.LISTENING ->
                                        uiState.partialTranscript.ifBlank { stringResource(R.string.listening_label) }
                                    uiState.voicePhase == VoicePhase.SPEAKING -> stringResource(R.string.speaking_label)
                                    uiState.isGenerating -> stringResource(R.string.thinking_label)
                                    else -> "AES-256-GCM encrypted session"
                                }
                                StatusPill(
                                    label = badgeText,
                                    color = when (uiState.voicePhase) {
                                        VoicePhase.LISTENING -> MaterialTheme.colorScheme.primary
                                        VoicePhase.SPEAKING -> tokens.success
                                        VoicePhase.PROCESSING -> MaterialTheme.colorScheme.secondary
                                        VoicePhase.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    icon = Icons.Default.Lock,
                                    pulsingDot = uiState.voicePhase != VoicePhase.IDLE
                                )
                            }
                        }

                        items(uiState.messages, key = { it.id }) { message ->
                            MessageBubble(message = message)
                        }

                        if (uiState.streamingReply.isNotEmpty()) {
                            item(key = "streaming_bubble") {
                                MessageBubble(
                                    message = ChatMessage(
                                        id = -1L,
                                        role = "assistant",
                                        text = uiState.streamingReply + " ▍",
                                        cipherPreview = "Encrypting on completion…",
                                        isOfflineProcessed = false,
                                        latencyMs = 0L,
                                        engineLabel = "GEMINI",
                                        commandCategory = "chat",
                                        timestamp = System.currentTimeMillis()
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // High-Impact Action Confirmation Card
            AnimatedVisibility(
                visible = uiState.pendingConfirmation != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                uiState.pendingConfirmation?.let { pending ->
                    HighImpactConfirmationCard(
                        task = pending,
                        onConfirm = onConfirmTask,
                        onCancel = onCancelTask,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
            }

            // Bottom live voice waveform strip when listening or speaking
            AnimatedVisibility(
                visible = uiState.voicePhase != VoicePhase.IDLE,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                MayaGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            WaveformBar(
                                phase = uiState.voicePhase,
                                rmsLevel = uiState.rmsLevel
                            )
                            val label = when (uiState.voicePhase) {
                                VoicePhase.LISTENING -> uiState.partialTranscript.ifBlank { stringResource(R.string.listening_label) }
                                VoicePhase.PROCESSING -> stringResource(R.string.thinking_label)
                                VoicePhase.SPEAKING -> stringResource(R.string.speaking_label)
                                VoicePhase.IDLE -> ""
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        if (uiState.voicePhase == VoicePhase.SPEAKING) {
                            IconButton(onClick = onStopSpeaking) {
                                Icon(
                                    imageVector = Icons.Default.Stop,
                                    contentDescription = stringResource(R.string.cd_stop_speaking),
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            // Voice Input Mode Selector (Command / Live Type / Hands-Free)
            VoiceModeSelectorStrip(
                selectedMode = voiceMode,
                onSelectMode = { mode ->
                    if (!hasMicPermission && mode != VoiceInputMode.COMMAND) {
                        onRequestMicPermission()
                    }
                    onSelectVoiceMode(mode)
                },
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // Bottom Voice + Text Command Dock
            CommandComposerDock(
                draft = displayDraft,
                onDraftChange = onDraftChange,
                onClearDraft = onClearDraft,
                voicePhase = uiState.voicePhase,
                voiceMode = voiceMode,
                onSend = onSendDraft,
                onMicClick = {
                    if (!hasMicPermission) onRequestMicPermission() else onOrbClick()
                },
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }
    }

    if (showPersonaSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPersonaSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.persona_section_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.persona_section_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                MayaPersona.entries.forEach { persona ->
                    val selected = persona == activePersona
                    Surface(
                        onClick = {
                            onSelectPersona(persona)
                            showPersonaSheet = false
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else tokens.glassSurface,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else tokens.glassBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sheet_persona_${persona.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = personaIcon(persona),
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = persona.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = persona.tagline,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Active persona",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyAssistantHero(
    uiState: MayaUiState,
    hasMicPermission: Boolean,
    onRequestMicPermission: () -> Unit,
    onOrbClick: () -> Unit,
    onQuickCommand: (String) -> Unit,
    onOpenPersonaPicker: () -> Unit
) {
    val tokens = MayaThemeTokens.colors
    val persona = uiState.preferences.mayaPersona
    val suggestions = remember(persona) {
        persona.suggestions.map { s ->
            SuggestionItem(
                command = s.command,
                subtitle = s.subtitle,
                icon = suggestionIcon(s.iconKey)
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(6.dp))
            VoiceOrb(
                phase = uiState.voicePhase,
                rmsLevel = uiState.rmsLevel,
                onClick = { if (!hasMicPermission) onRequestMicPermission() else onOrbClick() },
                orbSize = 204.dp
            )
        }

        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                Text(
                    text = when (uiState.voicePhase) {
                        VoicePhase.LISTENING -> uiState.partialTranscript.ifBlank { "I'm listening…" }
                        VoicePhase.PROCESSING -> "Processing command…"
                        VoicePhase.SPEAKING -> "Speaking reply…"
                        VoicePhase.IDLE -> persona.emptyTitle
                    },
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = persona.emptySubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        label = persona.shortBadge,
                        color = MaterialTheme.colorScheme.tertiary,
                        icon = personaIcon(persona),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenPersonaPicker)
                            .testTag("persona_pill_button")
                    )
                    val activeModel = uiState.nlpModels.firstOrNull { it.isActive }
                    StatusPill(
                        label = activeModel?.shortBadge ?: "CORE",
                        color = MaterialTheme.colorScheme.primary,
                        icon = Icons.Default.Bolt
                    )
                    StatusPill(
                        label = uiState.encryptionStatus.algorithm,
                        color = tokens.success,
                        icon = Icons.Default.Lock
                    )
                }
            }
        }

        if (!hasMicPermission) {
            item {
                MayaGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MicOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.permission_mic_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.permission_mic_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = onRequestMicPermission,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("grant_mic_button")
                        ) {
                            Text(stringResource(R.string.permission_grant))
                        }
                    }
                }
            }
        }

        if (uiState.preferences.showQuickSuggestions) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SuggestionCard(
                            item = suggestions[0],
                            onClick = { onQuickCommand(suggestions[0].command) },
                            modifier = Modifier.weight(1f)
                        )
                        SuggestionCard(
                            item = suggestions[1],
                            onClick = { onQuickCommand(suggestions[1].command) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SuggestionCard(
                            item = suggestions[2],
                            onClick = { onQuickCommand(suggestions[2].command) },
                            modifier = Modifier.weight(1f)
                        )
                        SuggestionCard(
                            item = suggestions[3],
                            onClick = { onQuickCommand(suggestions[3].command) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

private data class SuggestionItem(
    val command: String,
    val subtitle: String,
    val icon: ImageVector
)

private fun personaIcon(persona: MayaPersona): ImageVector = when (persona) {
    MayaPersona.ALL_ROUNDER -> Icons.Default.AutoAwesome
    MayaPersona.STUDY_BUDDY -> Icons.Default.School
    MayaPersona.PRODUCTIVITY_COACH -> Icons.Default.Spa
    MayaPersona.CODING_HELPER -> Icons.Default.Code
    MayaPersona.CUSTOM -> Icons.Default.Terminal
}

private fun suggestionIcon(key: String): ImageVector = when (key) {
    "shield" -> Icons.Outlined.Shield
    "light" -> Icons.Outlined.Lightbulb
    "movie" -> Icons.Outlined.Movie
    "thermostat" -> Icons.Outlined.Thermostat
    "bolt" -> Icons.Default.Bolt
    "timer" -> Icons.Default.Timer
    "school" -> Icons.Default.School
    "spa" -> Icons.Default.Spa
    "code" -> Icons.Default.Code
    "hub" -> Icons.Default.Hub
    "memory" -> Icons.Default.Memory
    "terminal" -> Icons.Default.Terminal
    else -> Icons.Default.AutoAwesome
}

@Composable
private fun SuggestionCard(
    item: SuggestionItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.testTag("suggestion_chip"),
        shape = MaterialTheme.shapes.medium,
        color = MayaThemeTokens.colors.glassSurface,
        border = BorderStroke(1.dp, MayaThemeTokens.colors.glassBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = item.command,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MessageBubble(message: ChatMessage) {
    val tokens = MayaThemeTokens.colors
    var showCipher by remember { mutableStateOf(false) }

    val isUser = message.role == "user"
    val isError = message.role == "system_error"

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            onClick = { if (message.id > 0) showCipher = !showCipher },
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isUser) 20.dp else 6.dp,
                bottomEnd = if (isUser) 6.dp else 20.dp
            ),
            color = when {
                isUser -> MaterialTheme.colorScheme.primaryContainer
                isError -> MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                else -> tokens.glassSurface
            },
            border = BorderStroke(
                1.dp,
                when {
                    isUser -> MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                    isError -> MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                    else -> tokens.glassBorder
                }
            ),
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isError) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = if (showCipher) message.cipherPreview else message.text,
                        style = if (showCipher) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyLarge,
                        color = when {
                            isUser -> MaterialTheme.colorScheme.onPrimaryContainer
                            isError -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                    )
                }

                if (!isUser) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val badgeColor = when {
                            isError -> MaterialTheme.colorScheme.error
                            message.isOfflineProcessed -> tokens.success
                            else -> MaterialTheme.colorScheme.primary
                        }
                        Icon(
                            imageVector = when {
                                isError -> Icons.Outlined.ErrorOutline
                                message.isOfflineProcessed -> Icons.Default.Bolt
                                else -> Icons.Default.Cloud
                            },
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(12.dp)
                        )
                        val latencyLabel = if (message.latencyMs > 0) " · ${message.latencyMs}ms" else ""
                        Text(
                            text = "${message.engineLabel}$latencyLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = if (showCipher) "PLAIN" else "CIPHER",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HighImpactConfirmationCard(
    task: AppTaskIntent,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    MayaGlassCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Confirm Before Acting",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "${task.highImpactReason ?: "High-impact action"} · Target: ${task.targetApp.replaceFirstChar { it.uppercase() }}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Action: ${task.requestedAction}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("cancel_high_impact_button")
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = onConfirm,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("confirm_high_impact_button")
                ) {
                    Text(if (task.isInAppSubAction) "Open App" else "Confirm")
                }
            }
        }
    }
}

@Composable
private fun ActiveTimerBar(
    timer: ActiveTimer,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val minutes = timer.remainingSeconds / 60
    val seconds = timer.remainingSeconds % 60
    val formatted = "%02d:%02d".format(minutes, seconds)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Timer,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = timer.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = formatted,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            IconButton(onClick = onCancel) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cancel timer",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}

@Composable
private fun VoiceModeSelectorStrip(
    selectedMode: VoiceInputMode,
    onSelectMode: (VoiceInputMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MayaThemeTokens.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        VoiceInputMode.entries.forEach { mode ->
            val selected = mode == selectedMode
            val label = when (mode) {
                VoiceInputMode.COMMAND -> "Command"
                VoiceInputMode.LIVE_TYPE -> "Live Type"
                VoiceInputMode.HANDS_FREE -> "Hands-Free"
            }
            val icon = when (mode) {
                VoiceInputMode.COMMAND -> Icons.Default.Bolt
                VoiceInputMode.LIVE_TYPE -> Icons.Default.Mic
                VoiceInputMode.HANDS_FREE -> Icons.Default.GraphicEq
            }
            Surface(
                onClick = { onSelectMode(mode) },
                shape = RoundedCornerShape(50),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else tokens.glassSurface,
                border = BorderStroke(
                    1.dp,
                    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f) else tokens.glassBorder
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("voice_mode_${mode.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun CommandComposerDock(
    draft: String,
    onDraftChange: (String) -> Unit,
    onClearDraft: () -> Unit,
    voicePhase: VoicePhase,
    voiceMode: VoiceInputMode,
    onSend: () -> Unit,
    onMicClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isListening = voicePhase == VoicePhase.LISTENING
    val isLiveType = voiceMode == VoiceInputMode.LIVE_TYPE
    val wordCount = remember(draft) {
        draft.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }

    MayaGlassCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = when {
            isListening && isLiveType -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.85f)
            isListening -> MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
            else -> MayaThemeTokens.colors.glassBorder
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AnimatedVisibility(visible = isLiveType && (isListening || draft.isNotBlank())) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 10.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatusPill(
                        label = if (isListening) "LIVE VOICE TYPE" else "DICTATION READY",
                        color = if (isListening) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                        pulsingDot = isListening
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (wordCount > 0) {
                            Text(
                                text = "$wordCount word${if (wordCount == 1) "" else "s"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (draft.isNotBlank()) {
                            IconButton(
                                onClick = onClearDraft,
                                modifier = Modifier.testTag("clear_draft_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear dictated text",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = onMicClick,
                    shape = CircleShape,
                    color = when {
                        isListening && isLiveType -> MaterialTheme.colorScheme.tertiary
                        isListening -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.primaryContainer
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("mic_dock_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = stringResource(R.string.cd_toggle_mic),
                            tint = if (isListening) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = draft,
                    onValueChange = onDraftChange,
                    placeholder = {
                        Text(
                            text = if (isLiveType) "Tap mic to live voice type…" else stringResource(R.string.input_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = !isLiveType,
                    maxLines = if (isLiveType) 4 else 1,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.0f),
                        unfocusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.0f),
                        focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0f)
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { onSend() }),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("command_text_input")
                )

                Surface(
                    onClick = onSend,
                    enabled = draft.isNotBlank(),
                    shape = CircleShape,
                    color = if (draft.isNotBlank()) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("send_command_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = stringResource(R.string.cd_send_command),
                            tint = if (draft.isNotBlank()) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
