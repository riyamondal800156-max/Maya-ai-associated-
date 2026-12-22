package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CustomCommandEntity

@Composable
fun CustomShortcutsCard(
    shortcuts: List<CustomCommandEntity>,
    onAddShortcut: (triggerPhrase: String, actionType: String, actionTarget: String) -> Unit,
    onDeleteShortcut: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val actionTypes = listOf("SCENE" to "Scene", "OPEN_APP" to "Open App", "REPLY" to "Reply")
    var triggerInput by remember { mutableStateOf("") }
    var targetInput by remember { mutableStateOf("") }
    var selectedTypeIndex by remember { mutableStateOf(0) }
    val selectedTypeKey = actionTypes[selectedTypeIndex].first

    MayaGlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Custom Voice Shortcuts",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "Map your own phrase (English, Hinglish, or Banglish) to a local scene, app shortcut, or instant reply.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (shortcuts.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    shortcuts.forEach { cmd ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "\"${cmd.triggerPhrase}\"",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${cmd.actionType.replace('_', ' ')} → ${cmd.actionTarget}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteShortcut(cmd.id) },
                                    modifier = Modifier.testTag("delete_shortcut_${cmd.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete shortcut ${cmd.triggerPhrase}",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                actionTypes.forEachIndexed { idx, (_, label) ->
                    SegmentedButton(
                        selected = idx == selectedTypeIndex,
                        onClick = { selectedTypeIndex = idx },
                        shape = SegmentedButtonDefaults.itemShape(idx, actionTypes.size),
                        modifier = Modifier.testTag("shortcut_type_$idx")
                    ) {
                        Text(label, maxLines = 1)
                    }
                }
            }

            OutlinedTextField(
                value = triggerInput,
                onValueChange = { triggerInput = it.take(60) },
                label = { Text("Trigger phrase") },
                placeholder = { Text("e.g., movie time, wifi on koro") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shortcut_trigger_input")
            )

            OutlinedTextField(
                value = targetInput,
                onValueChange = { targetInput = it.take(140) },
                label = {
                    Text(
                        when (selectedTypeKey) {
                            "SCENE" -> "Scene name (e.g., Focus Mode)"
                            "OPEN_APP" -> "App or panel (e.g., wifi, camera)"
                            else -> "Instant reply text"
                        }
                    )
                },
                singleLine = selectedTypeKey != "REPLY",
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shortcut_target_input")
            )

            Button(
                onClick = {
                    onAddShortcut(triggerInput, selectedTypeKey, targetInput)
                    triggerInput = ""
                    targetInput = ""
                },
                enabled = triggerInput.isNotBlank() && targetInput.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("add_shortcut_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Shortcut")
            }
        }
    }
}
