package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.ModelOperationProgress
import com.example.data.LocalNlpModelEntity
import com.example.ui.MayaUiState
import com.example.ui.components.MayaGlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.MayaThemeTokens
import com.example.voice.VoiceInputMode
import java.util.Locale

@Composable
fun OfflineModelsScreen(
    uiState: MayaUiState,
    onInstallOrUpdate: (String) -> Unit,
    onActivateModel: (String) -> Unit,
    onDeleteModel: (String) -> Unit,
    onToggleOfflineOnly: (Boolean) -> Unit,
    onSelectVoiceMode: (VoiceInputMode) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onNavigateBack)

    var pendingDelete by remember { mutableStateOf<LocalNlpModelEntity?>(null) }
    val tokens = MayaThemeTokens.colors
    val activeModel = uiState.nlpModels.firstOrNull { it.isActive }
    val installedCount = uiState.nlpModels.count { it.isInstalled }
    val updateCount = uiState.nlpModels.count { it.hasUpdate }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.models_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.models_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        label = "$installedCount READY",
                        color = tokens.success,
                        icon = Icons.Default.Memory
                    )
                }
            }

            // Active Engine Summary Card
            item {
                MayaGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ACTIVE ENGINE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = activeModel?.name ?: "Maya Core Rules",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "v${activeModel?.installedVersion ?: "—"} · ${formatBytes(uiState.modelStorageBytes)} total on disk",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ModelMetricChip(
                                icon = Icons.Default.Storage,
                                label = "Disk",
                                value = formatBytes(uiState.modelStorageBytes),
                                modifier = Modifier.weight(1f)
                            )
                            ModelMetricChip(
                                icon = Icons.Default.SystemUpdate,
                                label = "Updates",
                                value = if (updateCount == 0) "Up to date" else "$updateCount ready",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Quick disconnected toggle
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudOff,
                                    contentDescription = null,
                                    tint = if (uiState.preferences.offlineOnlyMode) tokens.success else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Fully Disconnected Mode",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Route 100% of voice & text to active local model",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = uiState.preferences.offlineOnlyMode,
                                    onCheckedChange = onToggleOfflineOnly,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                        checkedTrackColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier.testTag("models_offline_toggle")
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Voice Typing Mode",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                VoiceInputMode.entries.forEachIndexed { index, mode ->
                                    SegmentedButton(
                                        selected = uiState.preferences.voiceInputMode == mode,
                                        onClick = { onSelectVoiceMode(mode) },
                                        shape = SegmentedButtonDefaults.itemShape(index, VoiceInputMode.entries.size),
                                        modifier = Modifier.testTag("models_voice_mode_${mode.id}")
                                    ) {
                                        Text(mode.label, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Local NLP Pack Catalog",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(uiState.nlpModels, key = { it.modelId }) { model ->
                val opProgress = uiState.modelOperationProgress?.takeIf { it.modelId == model.modelId }
                ModelCatalogCard(
                    model = model,
                    progress = opProgress,
                    onInstallOrUpdate = { onInstallOrUpdate(model.modelId) },
                    onActivate = { onActivateModel(model.modelId) },
                    onDeleteRequest = { pendingDelete = model }
                )
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    pendingDelete?.let { model ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Remove ${model.name}?") },
            text = {
                Text(
                    if (model.isActive) {
                        "This removes the local grammar pack from storage and switches back to Maya Core Rules."
                    } else {
                        "This removes the local grammar pack (${formatBytes(model.actualSizeBytes)}) from device storage."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteModel(model.modelId)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ModelCatalogCard(
    model: LocalNlpModelEntity,
    progress: ModelOperationProgress?,
    onInstallOrUpdate: () -> Unit,
    onActivate: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    val tokens = MayaThemeTokens.colors
    val busy = progress != null

    MayaGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("model_card_${model.modelId}"),
        borderColor = when {
            model.isActive -> MaterialTheme.colorScheme.primary
            model.hasUpdate -> tokens.warning.copy(alpha = 0.6f)
            else -> tokens.glassBorder
        }
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = model.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        StatusPill(
                            label = model.shortBadge,
                            color = if (model.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    val versionText = when {
                        model.hasUpdate -> "v${model.installedVersion} → v${model.latestVersion} available"
                        model.isInstalled -> "Installed v${model.installedVersion}"
                        else -> "Available v${model.latestVersion}"
                    }
                    val sizeText = formatBytes(
                        if (model.actualSizeBytes > 0) model.actualSizeBytes else model.estimatedSizeBytes
                    )
                    Text(
                        text = "$versionText · $sizeText${if (model.isBuiltIn) " · Built-in" else ""}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (model.hasUpdate) tokens.warning else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (model.isInstalled && !model.isBuiltIn && !busy) {
                    IconButton(
                        onClick = onDeleteRequest,
                        modifier = Modifier.testTag("delete_model_${model.modelId}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Remove ${model.name}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = model.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Capability pills
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                model.capabilityList.forEach { cap ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = cap,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // SHA-256 verification hash when installed
            if (model.isInstalled && model.sha256Checksum.isNotBlank()) {
                Text(
                    text = "SHA-256: ${model.sha256Checksum.take(24)}…",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.success,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Live install/update progress bar
            AnimatedVisibility(visible = progress != null) {
                progress?.let { p ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LinearProgressIndicator(
                            progress = { p.progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Text(
                            text = "${p.label} ${(p.progress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Actions row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when {
                    !model.isInstalled -> {
                        Button(
                            onClick = onInstallOrUpdate,
                            enabled = !busy,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("download_model_${model.modelId}")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Download Pack")
                        }
                    }
                    model.hasUpdate -> {
                        Button(
                            onClick = onInstallOrUpdate,
                            enabled = !busy,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("update_model_${model.modelId}")
                        ) {
                            Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Update v${model.latestVersion}")
                        }
                        if (!model.isActive) {
                            OutlinedButton(
                                onClick = onActivate,
                                enabled = !busy,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("activate_model_${model.modelId}")
                            ) {
                                Text("Activate")
                            }
                        }
                    }
                    model.isActive -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = tokens.success.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, tokens.success.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = tokens.success,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    text = "Active Offline Engine",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = tokens.success
                                )
                            }
                        }
                    }
                    else -> {
                        Button(
                            onClick = onActivate,
                            enabled = !busy,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("activate_model_${model.modelId}")
                        ) {
                            Text("Switch to ${model.shortBadge}")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModelMetricChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

private fun formatBytes(bytes: Long): String {
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
    }
}
