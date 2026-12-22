package com.example.ui.screens

import android.content.Context
import android.os.Build
import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.MayaDepthStyle
import com.example.ai.MayaLanguageStyle
import com.example.ai.MayaPersona
import com.example.ai.MayaToneStyle
import com.example.ui.MayaUiState
import com.example.ui.components.CustomShortcutsCard
import com.example.ui.components.MayaGlassCard
import com.example.ui.components.RuleScriptCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.MayaThemePreset
import com.example.ui.theme.MayaThemeTokens
import com.example.ui.theme.ThemeMode
import com.example.voice.VoiceInputMode

data class RuleScriptCallbacks(
    val onSelectTone: (MayaToneStyle) -> Unit,
    val onSelectDepth: (MayaDepthStyle) -> Unit,
    val onSelectLanguage: (MayaLanguageStyle) -> Unit,
    val onToggleSafety: (Boolean) -> Unit,
    val onToggleTruth: (Boolean) -> Unit,
    val onToggleFormatting: (Boolean) -> Unit,
    val onToggleAction: (Boolean) -> Unit,
    val onToggleAppActions: (Boolean) -> Unit,
    val onSaveScript: (String) -> Unit,
    val onResetScript: () -> Unit,
    val onCopyScript: (String) -> Unit
)

@Composable
fun SettingsScreen(
    uiState: MayaUiState,
    onSelectPreset: (MayaThemePreset) -> Unit,
    onSelectMode: (ThemeMode) -> Unit,
    onSelectPersona: (MayaPersona) -> Unit,
    onSaveCustomPersona: (String) -> Unit,
    ruleScriptCallbacks: RuleScriptCallbacks,
    onSelectVoiceMode: (VoiceInputMode) -> Unit,
    onToggleAmbientGlow: (Boolean) -> Unit,
    onToggleOfflineSpeech: (Boolean) -> Unit,
    onToggleHandsFree: (Boolean) -> Unit,
    onToggleTts: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleSuggestions: (Boolean) -> Unit,
    onAddCustomCommand: (String, String, String) -> Unit,
    onDeleteCustomCommand: (Long) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onNavigateBack)

    val context = LocalContext.current
    val accessibilityManager = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
    val isAccessibilityEnabled = accessibilityManager?.isEnabled == true
    val isTouchExplorationEnabled = accessibilityManager?.isTouchExplorationEnabled == true
    val prefs = uiState.preferences
    val tokens = MayaThemeTokens.colors
    var customDraft by remember(prefs.customPersonaInstruction) {
        mutableStateOf(prefs.customPersonaInstruction)
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = stringResource(R.string.themes_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Customize appearance, voice engine, and hands-free behavior",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Live miniature theme preview card
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                        Color.Transparent,
                                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
                                    )
                                )
                            )
                            .padding(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = prefs.themePreset.displayName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                StatusPill(
                                    label = prefs.themeMode.label.uppercase(),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .background(MaterialTheme.colorScheme.secondary, RoundedCornerShape(10.dp))
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(10.dp))
                                )
                            }
                        }
                    }
                }
            }

            // Appearance mode segmented selector
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Appearance Mode",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = prefs.themeMode == mode,
                                onClick = { onSelectMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size),
                                modifier = Modifier.testTag("theme_mode_${mode.id}")
                            ) {
                                Text(mode.label)
                            }
                        }
                    }
                }
            }

            // Color palettes grid (2x2)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Color Palette",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PaletteCard(
                            preset = MayaThemePreset.AURORA,
                            selected = prefs.themePreset == MayaThemePreset.AURORA,
                            onClick = { onSelectPreset(MayaThemePreset.AURORA) },
                            modifier = Modifier.weight(1f)
                        )
                        PaletteCard(
                            preset = MayaThemePreset.EMERALD,
                            selected = prefs.themePreset == MayaThemePreset.EMERALD,
                            onClick = { onSelectPreset(MayaThemePreset.EMERALD) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PaletteCard(
                            preset = MayaThemePreset.AMBER,
                            selected = prefs.themePreset == MayaThemePreset.AMBER,
                            onClick = { onSelectPreset(MayaThemePreset.AMBER) },
                            modifier = Modifier.weight(1f)
                        )
                        PaletteCard(
                            preset = MayaThemePreset.VIOLET,
                            selected = prefs.themePreset == MayaThemePreset.VIOLET,
                            onClick = { onSelectPreset(MayaThemePreset.VIOLET) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Who Maya Is (Persona)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column {
                        Text(
                            text = stringResource(R.string.persona_section_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.persona_section_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PersonaCard(
                            persona = MayaPersona.ALL_ROUNDER,
                            selected = prefs.mayaPersona == MayaPersona.ALL_ROUNDER,
                            onClick = { onSelectPersona(MayaPersona.ALL_ROUNDER) },
                            modifier = Modifier.weight(1f)
                        )
                        PersonaCard(
                            persona = MayaPersona.STUDY_BUDDY,
                            selected = prefs.mayaPersona == MayaPersona.STUDY_BUDDY,
                            onClick = { onSelectPersona(MayaPersona.STUDY_BUDDY) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PersonaCard(
                            persona = MayaPersona.PRODUCTIVITY_COACH,
                            selected = prefs.mayaPersona == MayaPersona.PRODUCTIVITY_COACH,
                            onClick = { onSelectPersona(MayaPersona.PRODUCTIVITY_COACH) },
                            modifier = Modifier.weight(1f)
                        )
                        PersonaCard(
                            persona = MayaPersona.CODING_HELPER,
                            selected = prefs.mayaPersona == MayaPersona.CODING_HELPER,
                            onClick = { onSelectPersona(MayaPersona.CODING_HELPER) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    PersonaCard(
                        persona = MayaPersona.CUSTOM,
                        selected = prefs.mayaPersona == MayaPersona.CUSTOM,
                        onClick = { onSelectPersona(MayaPersona.CUSTOM) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (prefs.mayaPersona == MayaPersona.CUSTOM) {
                        MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = customDraft,
                                    onValueChange = { customDraft = it.take(400) },
                                    label = { Text(stringResource(R.string.persona_custom_label)) },
                                    placeholder = { Text(stringResource(R.string.persona_custom_placeholder)) },
                                    minLines = 2,
                                    maxLines = 4,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("custom_persona_input")
                                )
                                Button(
                                    onClick = { onSaveCustomPersona(customDraft) },
                                    enabled = customDraft.isNotBlank(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("save_custom_persona_button")
                                ) {
                                    Text(stringResource(R.string.persona_save_custom))
                                }
                            }
                        }
                    }
                }
            }

            // Structured Rule Script Builder
            item {
                RuleScriptCard(
                    persona = prefs.mayaPersona,
                    customPersonaNote = prefs.customPersonaInstruction,
                    config = prefs.ruleConfig,
                    onSelectTone = ruleScriptCallbacks.onSelectTone,
                    onSelectDepth = ruleScriptCallbacks.onSelectDepth,
                    onSelectLanguage = ruleScriptCallbacks.onSelectLanguage,
                    onToggleSafety = ruleScriptCallbacks.onToggleSafety,
                    onToggleTruth = ruleScriptCallbacks.onToggleTruth,
                    onToggleFormatting = ruleScriptCallbacks.onToggleFormatting,
                    onToggleAction = ruleScriptCallbacks.onToggleAction,
                    onToggleAppActions = ruleScriptCallbacks.onToggleAppActions,
                    onSaveScript = ruleScriptCallbacks.onSaveScript,
                    onResetScript = ruleScriptCallbacks.onResetScript,
                    onCopyScript = ruleScriptCallbacks.onCopyScript
                )
            }

            // Custom Voice Shortcuts (Room DB)
            item {
                CustomShortcutsCard(
                    shortcuts = uiState.customCommands,
                    onAddShortcut = onAddCustomCommand,
                    onDeleteShortcut = onDeleteCustomCommand
                )
            }

            // Voice & Visual Toggles
            item {
                Text(
                    text = "Voice & Assistant",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Voice Input Mode",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        VoiceInputMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = prefs.voiceInputMode == mode,
                                onClick = { onSelectVoiceMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(index, VoiceInputMode.entries.size),
                                modifier = Modifier.testTag("settings_voice_mode_${mode.id}")
                            ) {
                                Text(mode.label, maxLines = 1)
                            }
                        }
                    }
                }
            }
            item {
                MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        ToggleRow(
                            icon = Icons.Default.Mic,
                            title = "Prefer Offline Voice Recognition",
                            subtitle = "Prioritize on-device speech packs for speed & privacy",
                            checked = prefs.preferOfflineSpeech,
                            onCheckedChange = onToggleOfflineSpeech
                        )
                        ToggleDivider()
                        ToggleRow(
                            icon = Icons.Default.GraphicEq,
                            title = "Hands-Free Continuous Loop",
                            subtitle = "Automatically resume listening after Maya replies",
                            checked = prefs.handsFreeContinuous,
                            onCheckedChange = onToggleHandsFree
                        )
                        ToggleDivider()
                        ToggleRow(
                            icon = Icons.Default.RecordVoiceOver,
                            title = "Spoken Replies (TTS)",
                            subtitle = "Read assistant responses aloud automatically",
                            checked = prefs.ttsEnabled,
                            onCheckedChange = onToggleTts
                        )
                        ToggleDivider()
                        ToggleRow(
                            icon = Icons.Default.AutoAwesome,
                            title = "Ambient Atmospheric Glow",
                            subtitle = "Render dynamic theme radial lighting & orb halos",
                            checked = prefs.ambientGlowEnabled,
                            onCheckedChange = onToggleAmbientGlow
                        )
                        ToggleDivider()
                        ToggleRow(
                            icon = Icons.Default.TipsAndUpdates,
                            title = "Quick Suggestion Cards",
                            subtitle = "Show starter smart home commands on home screen",
                            checked = prefs.showQuickSuggestions,
                            onCheckedChange = onToggleSuggestions
                        )
                        ToggleDivider()
                        ToggleRow(
                            icon = Icons.Default.Vibration,
                            title = "Haptic Feedback",
                            subtitle = "Tactile pulse on voice and device toggles",
                            checked = prefs.hapticsEnabled,
                            onCheckedChange = onToggleHaptics
                        )
                    }
                }
            }

            // Device Accessibility Settings shortcut card
            item {
                val buttonCd = stringResource(R.string.cd_open_accessibility_settings)
                MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccessibilityNew,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.accessibility_card_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = stringResource(R.string.accessibility_card_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        DiagnosticLine(
                            label = "Accessibility Services",
                            value = when {
                                isTouchExplorationEnabled -> "TalkBack / Touch Active"
                                isAccessibilityEnabled -> "Enabled"
                                else -> "Standard"
                            },
                            ok = isAccessibilityEnabled || isTouchExplorationEnabled
                        )
                        Button(
                            onClick = onOpenAccessibilitySettings,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_accessibility_settings_button")
                                .semantics { contentDescription = buttonCd }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(text = stringResource(R.string.open_accessibility_settings))
                        }
                    }
                }
            }

            // Engine diagnostics card
            item {
                MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Cloud,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Engine Diagnostics",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        DiagnosticLine(
                            label = "SpeechRecognizer",
                            value = if (uiState.isSpeechAvailable) "Available" else "Unavailable",
                            ok = uiState.isSpeechAvailable
                        )
                        DiagnosticLine(
                            label = "Local Command Engine",
                            value = "Ready (<10ms)",
                            ok = true
                        )
                        DiagnosticLine(
                            label = "Firebase AI Logic",
                            value = if (uiState.isCloudConfigured) "Provisioned" else "Pending setup",
                            ok = uiState.isCloudConfigured
                        )
                        DiagnosticLine(
                            label = "Device CPU ABI",
                            value = Build.SUPPORTED_ABIS.firstOrNull() ?: "universal",
                            ok = true
                        )
                        DiagnosticLine(
                            label = "Supported ABIs",
                            value = "32/64-bit ARM & x86/x86_64",
                            ok = true
                        )
                        DiagnosticLine(
                            label = "Android OS",
                            value = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                            ok = true
                        )
                        if (!uiState.isCloudConfigured) {
                            Text(
                                text = "Cloud AI requires Firebase provisioning. Offline voice recognition, smart home controls, timers, and encrypted storage work fully without it.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun PaletteCard(
    preset: MayaThemePreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.testTag("theme_preset_${preset.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MayaThemeTokens.colors.glassSurface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) preset.swatchPrimary else MayaThemeTokens.colors.glassBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(preset.swatchPrimary)
                            .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(preset.swatchSecondary)
                            .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(preset.swatchSurface)
                            .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    )
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected theme",
                        tint = preset.swatchPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = preset.displayName,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = preset.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
private fun ToggleDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}

@Composable
private fun DiagnosticLine(label: String, value: String, ok: Boolean) {
    val tokens = MayaThemeTokens.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = if (ok) tokens.success else tokens.warning
        )
    }
}

@Composable
private fun PersonaCard(
    persona: MayaPersona,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val icon = when (persona) {
        MayaPersona.ALL_ROUNDER -> Icons.Default.AutoAwesome
        MayaPersona.STUDY_BUDDY -> Icons.Default.School
        MayaPersona.PRODUCTIVITY_COACH -> Icons.Default.Spa
        MayaPersona.CODING_HELPER -> Icons.Default.Code
        MayaPersona.CUSTOM -> Icons.Default.Terminal
    }
    Surface(
        onClick = onClick,
        modifier = modifier.testTag("persona_card_${persona.id}"),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MayaThemeTokens.colors.glassSurface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MayaThemeTokens.colors.glassBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected persona",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = persona.displayName,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = persona.tagline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
