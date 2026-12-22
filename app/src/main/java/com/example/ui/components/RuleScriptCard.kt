package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.MayaDepthStyle
import com.example.ai.MayaLanguageStyle
import com.example.ai.MayaPersona
import com.example.ai.MayaRuleConfig
import com.example.ai.MayaRuleScriptBuilder
import com.example.ai.MayaToneStyle

@Composable
fun RuleScriptCard(
    persona: MayaPersona,
    customPersonaNote: String,
    config: MayaRuleConfig,
    onSelectTone: (MayaToneStyle) -> Unit,
    onSelectDepth: (MayaDepthStyle) -> Unit,
    onSelectLanguage: (MayaLanguageStyle) -> Unit,
    onToggleSafety: (Boolean) -> Unit,
    onToggleTruth: (Boolean) -> Unit,
    onToggleFormatting: (Boolean) -> Unit,
    onToggleAction: (Boolean) -> Unit,
    onToggleAppActions: (Boolean) -> Unit,
    onSaveScript: (String) -> Unit,
    onResetScript: () -> Unit,
    onCopyScript: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val generatedScript = remember(
        persona,
        customPersonaNote,
        config.toneStyle,
        config.depthStyle,
        config.languageStyle,
        config.ruleSafety,
        config.ruleTruthClarity,
        config.ruleFormattingPacing,
        config.ruleActionFollowThrough,
        config.ruleAppActions
    ) {
        MayaRuleScriptBuilder.buildScript(persona, customPersonaNote, config)
    }
    val effectiveScript = remember(generatedScript, config.customScriptOverride) {
        config.customScriptOverride.ifBlank { generatedScript }
    }
    var scriptDraft by remember(effectiveScript) { mutableStateOf(effectiveScript) }
    val isCustomActive = config.customScriptOverride.isNotBlank()

    MayaGlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.rule_script_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                StatusPill(
                    label = if (isCustomActive) "CUSTOM" else "AUTO",
                    color = if (isCustomActive) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = stringResource(R.string.rule_script_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // 1. Style selectors: Tone, Depth, Language
            StyleSelectorRow(
                label = "Tone",
                options = MayaToneStyle.entries.map { it.label },
                selectedIndex = MayaToneStyle.entries.indexOf(config.toneStyle),
                tagPrefix = "rule_tone",
                onSelectIndex = { onSelectTone(MayaToneStyle.entries[it]) }
            )
            StyleSelectorRow(
                label = "Depth",
                options = MayaDepthStyle.entries.map { it.label },
                selectedIndex = MayaDepthStyle.entries.indexOf(config.depthStyle),
                tagPrefix = "rule_depth",
                onSelectIndex = { onSelectDepth(MayaDepthStyle.entries[it]) }
            )
            StyleSelectorRow(
                label = "Language",
                options = MayaLanguageStyle.entries.map { it.label },
                selectedIndex = MayaLanguageStyle.entries.indexOf(config.languageStyle),
                tagPrefix = "rule_lang",
                onSelectIndex = { onSelectLanguage(MayaLanguageStyle.entries[it]) }
            )

            // 2. Priority Behavioral Rules (1 -> 4)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            Text(
                text = "Priority Behavioral Rules (Order 1 → 4)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            RulePriorityToggleRow(
                priority = 1,
                title = "Safety & Boundaries",
                subtitle = "Decline risky requests calmly without lecturing",
                checked = config.ruleSafety,
                onCheckedChange = onToggleSafety,
                testTag = "rule_toggle_safety"
            )
            RulePriorityToggleRow(
                priority = 2,
                title = "Truth & Clarity",
                subtitle = "Admit uncertainty, ask when vague, flag bad assumptions",
                checked = config.ruleTruthClarity,
                onCheckedChange = onToggleTruth,
                testTag = "rule_toggle_truth"
            )
            RulePriorityToggleRow(
                priority = 3,
                title = "Formatting & Pacing",
                subtitle = "Direct answer first, short bullets, zero fluff",
                checked = config.ruleFormattingPacing,
                onCheckedChange = onToggleFormatting,
                testTag = "rule_toggle_format"
            )
            RulePriorityToggleRow(
                priority = 4,
                title = "Action & Follow-Through",
                subtitle = "End with a practical next step when useful",
                checked = config.ruleActionFollowThrough,
                onCheckedChange = onToggleAction,
                testTag = "rule_toggle_action"
            )
            RulePriorityToggleRow(
                priority = 5,
                title = "App & Task Execution",
                subtitle = "Verify app access, confirm high-impact actions, report real status",
                checked = config.ruleAppActions,
                onCheckedChange = onToggleAppActions,
                testTag = "rule_toggle_app_actions"
            )

            // 3. Starter Rule Script Preview & Editor
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            Text(
                text = "Starter Rule Script",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            OutlinedTextField(
                value = scriptDraft,
                onValueChange = { scriptDraft = it.take(2_500) },
                minLines = 6,
                maxLines = 12,
                textStyle = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rule_script_editor")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onCopyScript(scriptDraft) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("copy_rule_script_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.rule_script_copy), maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        scriptDraft = generatedScript
                        onResetScript()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("reset_rule_script_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.rule_script_reset), maxLines = 1)
                }
            }
            Button(
                onClick = { onSaveScript(scriptDraft) },
                enabled = scriptDraft.isNotBlank() && scriptDraft != effectiveScript,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_rule_script_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.rule_script_save))
            }
        }
    }
}

@Composable
private fun StyleSelectorRow(
    label: String,
    options: List<String>,
    selectedIndex: Int,
    tagPrefix: String,
    onSelectIndex: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, title ->
                SegmentedButton(
                    selected = index == selectedIndex,
                    onClick = { onSelectIndex(index) },
                    shape = SegmentedButtonDefaults.itemShape(index, options.size),
                    modifier = Modifier.testTag("${tagPrefix}_$index")
                ) {
                    Text(title, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun RulePriorityToggleRow(
    priority: Int,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(
                    if (checked) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = priority.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = if (checked) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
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
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}
