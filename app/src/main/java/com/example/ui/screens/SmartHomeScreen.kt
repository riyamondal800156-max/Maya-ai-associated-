package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Blinds
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DeviceGroupEntity
import com.example.data.DeviceType
import com.example.data.SceneEntity
import com.example.data.SmartDeviceEntity
import com.example.smarthome.DiscoveredNode
import com.example.smarthome.DiscoveryState
import com.example.ui.MayaUiState
import com.example.ui.components.MayaGlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.MayaThemeTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartHomeScreen(
    uiState: MayaUiState,
    onSelectRoom: (String) -> Unit,
    onSelectProtocol: (String) -> Unit,
    onToggleDevice: (SmartDeviceEntity) -> Unit,
    onLevelChange: (SmartDeviceEntity, Int) -> Unit,
    onColorChange: (SmartDeviceEntity, String) -> Unit,
    onThermostatDelta: (SmartDeviceEntity, Int) -> Unit,
    onTriggerScene: (SceneEntity) -> Unit,
    onToggleGroup: (DeviceGroupEntity) -> Unit,
    onSaveGroup: (existingId: Long, name: String, room: String, memberIds: Set<Long>) -> Unit,
    onDeleteGroup: (DeviceGroupEntity) -> Unit,
    onStartDiscovery: () -> Unit,
    onStopDiscovery: () -> Unit,
    onCommissionNode: (DiscoveredNode) -> Unit,
    onAddDevice: (name: String, room: String, type: DeviceType, protocol: String, pairingCode: String) -> Unit,
    onDeleteDevice: (SmartDeviceEntity) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onNavigateBack)

    var showAddDeviceSheet by remember { mutableStateOf(false) }
    var showDiscoverSheet by remember { mutableStateOf(false) }
    var editingGroup by remember { mutableStateOf<DeviceGroupEntity?>(null) }
    var showGroupSheet by remember { mutableStateOf(false) }

    val rooms = remember(uiState.devices) {
        listOf("All") + uiState.devices.map { it.room }.distinct().sorted()
    }
    val protocolOptions = remember { listOf("All", "Matter", "Zigbee", "Thread") }
    val filteredDevices = remember(uiState.devices, uiState.selectedRoom, uiState.selectedProtocol) {
        uiState.devices.filter { d ->
            val roomOk = uiState.selectedRoom == "All" || d.room == uiState.selectedRoom
            val protoOk = uiState.selectedProtocol == "All" || d.protocol.startsWith(uiState.selectedProtocol, ignoreCase = true)
            roomOk && protoOk
        }
    }

    val lightsOn = uiState.devices.count { it.type == DeviceType.LIGHT.name && it.isOn }
    val totalLights = uiState.devices.count { it.type == DeviceType.LIGHT.name }
    val lockedCount = uiState.devices.count { it.type == DeviceType.LOCK.name && it.isLocked }
    val totalLocks = uiState.devices.count { it.type == DeviceType.LOCK.name }
    val matterCount = uiState.devices.count { it.protocol.startsWith("Matter") }
    val zigbeeCount = uiState.devices.count { it.protocol.startsWith("Zigbee") }
    val thermostat = uiState.devices.firstOrNull { it.type == DeviceType.THERMOSTAT.name }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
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
                            text = stringResource(R.string.smart_home_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "$matterCount Matter · $zigbeeCount Zigbee · local mesh control",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            showDiscoverSheet = true
                            onStartDiscovery()
                        },
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("discover_devices_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Radar,
                            contentDescription = stringResource(R.string.cd_discover_devices),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(stringResource(R.string.discover_devices))
                    }
                }
            }

            // Hero architectural smart home dusk banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(166.dp)
                        .clip(MaterialTheme.shapes.large)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_smart_home_dusk),
                        contentDescription = stringResource(R.string.cd_smart_home_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.14f),
                                        Color.Black.copy(alpha = 0.80f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Local Mesh Hub",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TelemetryBadge("$lightsOn/$totalLights lights", Icons.Default.Lightbulb)
                            thermostat?.let {
                                TelemetryBadge("${it.targetTemp}°F ${it.colorPreset}", Icons.Default.Thermostat)
                            }
                            TelemetryBadge(
                                if (lockedCount == totalLocks) "Secured" else "$lockedCount/$totalLocks locked",
                                Icons.Default.Shield
                            )
                        }
                    }
                }
            }

            // Device Groups Section
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.groups_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(
                        onClick = {
                            editingGroup = null
                            showGroupSheet = true
                        },
                        modifier = Modifier.testTag("create_group_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.cd_add_group),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("New Group")
                    }
                }
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(uiState.groups, key = { it.id }) { group ->
                        val memberDevices = uiState.devices.filter { it.id in group.deviceIds }
                        GroupCard(
                            group = group,
                            memberDevices = memberDevices,
                            onToggle = { onToggleGroup(group) },
                            onEdit = {
                                editingGroup = group
                                showGroupSheet = true
                            }
                        )
                    }
                }
            }

            // Quick Scenes strip
            item {
                Text(
                    text = stringResource(R.string.scenes_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(uiState.scenes, key = { it.id }) { scene ->
                        SceneCard(
                            scene = scene,
                            isActive = uiState.lastTriggeredSceneId == scene.id,
                            onClick = { onTriggerScene(scene) }
                        )
                    }
                }
            }

            // Room + Protocol filters
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.devices_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(protocolOptions) { proto ->
                            FilterChip(
                                selected = proto == uiState.selectedProtocol,
                                onClick = { onSelectProtocol(proto) },
                                label = { Text(proto, style = MaterialTheme.typography.labelLarge) },
                                leadingIcon = if (proto != "All") {
                                    {
                                        Icon(
                                            imageVector = if (proto == "Zigbee") Icons.Default.Hub else Icons.Default.Router,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ),
                                modifier = Modifier.testTag("proto_chip_$proto")
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(rooms) { room ->
                            FilterChip(
                                selected = room == uiState.selectedRoom,
                                onClick = { onSelectRoom(room) },
                                label = { Text(room, style = MaterialTheme.typography.labelLarge) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.testTag("room_chip_$room")
                            )
                        }
                    }
                }
            }

            // Device cards
            items(filteredDevices, key = { it.id }) { device ->
                DeviceCard(
                    device = device,
                    onToggle = { onToggleDevice(device) },
                    onLevelChange = { onLevelChange(device, it) },
                    onColorChange = { onColorChange(device, it) },
                    onThermostatDelta = { onThermostatDelta(device, it) },
                    onDelete = { onDeleteDevice(device) }
                )
            }
        }

        FloatingActionButton(
            onClick = { showAddDeviceSheet = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp)
                .testTag("add_device_fab")
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = stringResource(R.string.cd_add_device)
            )
        }
    }

    if (showDiscoverSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                onStopDiscovery()
                showDiscoverSheet = false
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            DiscoverySheetContent(
                state = uiState.discoveryState,
                onRescan = onStartDiscovery,
                onStop = onStopDiscovery,
                onCommission = onCommissionNode,
                onManualPair = { name, room, type, proto, code ->
                    onAddDevice(name, room, type, proto, code)
                    showDiscoverSheet = false
                }
            )
        }
    }

    if (showGroupSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showGroupSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            GroupEditorSheetContent(
                existing = editingGroup,
                allDevices = uiState.devices,
                onSave = { id, name, room, members ->
                    onSaveGroup(id, name, room, members)
                    showGroupSheet = false
                },
                onDelete = { group ->
                    onDeleteGroup(group)
                    showGroupSheet = false
                }
            )
        }
    }

    if (showAddDeviceSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAddDeviceSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            AddDeviceSheetContent(
                onSave = { name, room, type, protocol, code ->
                    onAddDevice(name, room, type, protocol, code)
                    showAddDeviceSheet = false
                }
            )
        }
    }
}

@Composable
private fun GroupCard(
    group: DeviceGroupEntity,
    memberDevices: List<SmartDeviceEntity>,
    onToggle: () -> Unit,
    onEdit: () -> Unit
) {
    val tokens = MayaThemeTokens.colors
    val allLocks = memberDevices.isNotEmpty() && memberDevices.all { it.type == DeviceType.LOCK.name }
    val activeCount = if (allLocks) {
        memberDevices.count { it.isLocked }
    } else {
        memberDevices.count { it.isOn }
    }
    val isActive = activeCount > 0
    val icon = when (group.iconName) {
        "lightbulb" -> Icons.Default.Lightbulb
        "auto_awesome" -> Icons.Default.AutoAwesome
        "shield" -> Icons.Default.Shield
        else -> Icons.Default.Hub
    }

    Surface(
        onClick = onToggle,
        shape = MaterialTheme.shapes.medium,
        color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f) else tokens.glassSurface,
        border = BorderStroke(
            1.dp,
            if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else tokens.glassBorder
        ),
        modifier = Modifier
            .width(196.dp)
            .testTag("group_card_${group.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(
                            if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_group_${group.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit ${group.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = group.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$activeCount/${memberDevices.size} ${if (allLocks) "locked" else "on"} · ${group.protocolSummary}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TelemetryBadge(text: String, icon: ImageVector) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.Black.copy(alpha = 0.54f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SceneCard(
    scene: SceneEntity,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val icon = when (scene.iconName) {
        "wb_sunny" -> Icons.Default.WbSunny
        "bolt" -> Icons.Default.Bolt
        "movie" -> Icons.Default.Movie
        else -> Icons.Default.Shield
    }
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (isActive) MaterialTheme.colorScheme.primaryContainer else MayaThemeTokens.colors.glassSurface,
        border = BorderStroke(
            1.dp,
            if (isActive) MaterialTheme.colorScheme.primary else MayaThemeTokens.colors.glassBorder
        ),
        modifier = Modifier
            .width(156.dp)
            .testTag("scene_card_${scene.name}")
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
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(
                            if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (isActive) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Active scene",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = scene.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = scene.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DeviceCard(
    device: SmartDeviceEntity,
    onToggle: () -> Unit,
    onLevelChange: (Int) -> Unit,
    onColorChange: (String) -> Unit,
    onThermostatDelta: (Int) -> Unit,
    onDelete: () -> Unit
) {
    val type = runCatching { DeviceType.valueOf(device.type) }.getOrDefault(DeviceType.PLUG)
    val tokens = MayaThemeTokens.colors
    val active = if (type == DeviceType.LOCK) device.isLocked else device.isOn

    val icon = when (type) {
        DeviceType.LIGHT -> Icons.Default.Lightbulb
        DeviceType.THERMOSTAT -> Icons.Default.Thermostat
        DeviceType.LOCK -> if (device.isLocked) Icons.Default.Lock else Icons.Default.LockOpen
        DeviceType.PLUG -> Icons.Default.Power
        DeviceType.FAN -> Icons.Default.Air
        DeviceType.BLINDS -> Icons.Default.Blinds
    }

    MayaGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("device_card_${device.id}"),
        borderColor = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else tokens.glassBorder
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            RoundedCornerShape(14.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (type == DeviceType.LOCK && !device.isLocked) {
                            tokens.warning
                        } else if (active) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = device.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${device.room} · ${device.protocol.substringBefore(" ")} · ${device.nodeAddress}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (type == DeviceType.LOCK) {
                    Surface(
                        onClick = onToggle,
                        shape = RoundedCornerShape(12.dp),
                        color = if (device.isLocked) tokens.success.copy(alpha = 0.16f) else tokens.warning.copy(alpha = 0.18f),
                        border = BorderStroke(
                            1.dp,
                            if (device.isLocked) tokens.success.copy(alpha = 0.45f) else tokens.warning.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier.testTag("lock_toggle_${device.id}")
                    ) {
                        Text(
                            text = if (device.isLocked) "Locked" else "Unlocked",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (device.isLocked) tokens.success else tokens.warning,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        )
                    }
                } else if (type != DeviceType.THERMOSTAT) {
                    Switch(
                        checked = device.isOn,
                        onCheckedChange = { onToggle() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }

                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_device),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Signal strength & firmware chip row
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Wifi,
                    contentDescription = null,
                    tint = if (device.signalDbm >= -60) tokens.success else tokens.warning,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "${device.signalDbm} dBm · fw ${device.firmwareVersion}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            when (type) {
                DeviceType.THERMOSTAT -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "${device.targetTemp}°F",
                                style = MaterialTheme.typography.displayLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Mode: ${device.colorPreset}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                onClick = { onThermostatDelta(-1) },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Remove, contentDescription = "Decrease temperature")
                                }
                            }
                            Surface(
                                onClick = { onThermostatDelta(1) },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.Add,
                                        contentDescription = "Increase temperature",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
                DeviceType.LIGHT, DeviceType.FAN, DeviceType.BLINDS -> {
                    var sliderVal by remember(device.level) { mutableFloatStateOf(device.level.toFloat()) }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = when (type) {
                                    DeviceType.LIGHT -> "Brightness"
                                    DeviceType.FAN -> "Fan Speed"
                                    else -> "Openness"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${sliderVal.toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = sliderVal,
                            onValueChange = { sliderVal = it },
                            onValueChangeFinished = { onLevelChange(sliderVal.toInt()) },
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                        if (type == DeviceType.LIGHT) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Warm", "Daylight", "Cyan", "Amber").forEach { tone ->
                                    val isSelected = device.colorPreset == tone
                                    Surface(
                                        onClick = { onColorChange(tone) },
                                        shape = RoundedCornerShape(50),
                                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                                        )
                                    ) {
                                        Text(
                                            text = tone,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                else -> Unit
            }
        }
    }
}

@Composable
private fun DiscoverySheetContent(
    state: DiscoveryState,
    onRescan: () -> Unit,
    onStop: () -> Unit,
    onCommission: (DiscoveredNode) -> Unit,
    onManualPair: (name: String, room: String, type: DeviceType, protocol: String, pairingCode: String) -> Unit
) {
    var manualName by remember { mutableStateOf("") }
    var manualRoom by remember { mutableStateOf("Living Room") }
    var manualCode by remember { mutableStateOf("") }
    var manualProto by remember { mutableStateOf("Matter Local") }
    var manualType by remember { mutableStateOf(DeviceType.PLUG) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Local Protocol Discovery",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "mDNS scan: _matter._tcp · _matterc._udp · _hue._tcp",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (state.isScanning) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.5.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = state.statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = if (state.isScanning) onStop else onRescan) {
                    Text(if (state.isScanning) "Stop" else "Rescan")
                }
            }
        }

        AnimatedVisibility(visible = state.discoveredNodes.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Discovered on LAN", style = MaterialTheme.typography.labelLarge)
                state.discoveredNodes.forEach { node ->
                    MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(node.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${node.protocol} · ${node.nodeAddress}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = { onCommission(node) },
                                shape = RoundedCornerShape(10.dp)
                            ) { Text("Pair") }
                        }
                    }
                }
            }
        }

        // Manual Commissioning (Matter setup code or Zigbee IEEE address)
        Text(
            text = "Manual Matter / Zigbee Pairing",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(top = 6.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Matter Local", "Zigbee Local", "Thread Local").forEach { proto ->
                FilterChip(
                    selected = manualProto == proto,
                    onClick = { manualProto = proto },
                    label = { Text(proto.substringBefore(" ")) }
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = manualName,
                onValueChange = { manualName = it },
                label = { Text("Device name") },
                placeholder = { Text("Kitchen Plug") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = manualRoom,
                onValueChange = { manualRoom = it },
                label = { Text("Room") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = manualCode,
            onValueChange = { manualCode = it },
            label = {
                Text(
                    if (manualProto.startsWith("Matter")) "Matter Setup Code (11-digit)"
                    else "Zigbee / Thread Node Address"
                )
            },
            placeholder = { Text(if (manualProto.startsWith("Matter")) "3497-011-2332" else "0xE4B2") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(DeviceType.entries) { type ->
                FilterChip(
                    selected = manualType == type,
                    onClick = { manualType = type },
                    label = { Text(type.label) }
                )
            }
        }
        Button(
            onClick = { onManualPair(manualName, manualRoom, manualType, manualProto, manualCode) },
            enabled = manualName.isNotBlank() && manualRoom.isNotBlank(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("manual_commission_button")
        ) {
            Text("Commission Local Device")
        }
    }
}

@Composable
private fun GroupEditorSheetContent(
    existing: DeviceGroupEntity?,
    allDevices: List<SmartDeviceEntity>,
    onSave: (existingId: Long, name: String, room: String, memberIds: Set<Long>) -> Unit,
    onDelete: (DeviceGroupEntity) -> Unit
) {
    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var room by remember(existing) { mutableStateOf(existing?.room ?: "Whole Home") }
    var selectedIds by remember(existing) { mutableStateOf(existing?.deviceIds ?: emptySet()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (existing == null) "Create Device Group" else "Edit Device Group",
                style = MaterialTheme.typography.headlineMedium
            )
            if (existing != null) {
                IconButton(onClick = { onDelete(existing) }) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete group",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Group name (voice trigger)") },
            placeholder = { Text("e.g., Reading Zone") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = room,
            onValueChange = { room = it },
            label = { Text("Area / Room") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Text("Select Devices (${selectedIds.size})", style = MaterialTheme.typography.labelLarge)
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 240.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(allDevices, key = { it.id }) { dev ->
                val checked = dev.id in selectedIds
                Surface(
                    onClick = {
                        selectedIds = if (checked) selectedIds - dev.id else selectedIds + dev.id
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else Color.Transparent
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                selectedIds = if (checked) selectedIds - dev.id else selectedIds + dev.id
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(dev.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${dev.room} · ${dev.protocol.substringBefore(" ")} · ${dev.nodeAddress}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
        Button(
            onClick = { onSave(existing?.id ?: 0L, name, room, selectedIds) },
            enabled = name.isNotBlank() && selectedIds.isNotEmpty(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(if (existing == null) "Save Group" else "Update Group")
        }
    }
}

@Composable
private fun AddDeviceSheetContent(
    onSave: (name: String, room: String, type: DeviceType, protocol: String, pairingCode: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var room by remember { mutableStateOf("Living Room") }
    var pairingCode by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(DeviceType.LIGHT) }
    var selectedProtocol by remember { mutableStateOf("Matter Local") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.add_device),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Device name") },
            placeholder = { Text("e.g., Patio String Lights") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = room,
            onValueChange = { room = it },
            label = { Text("Room") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = pairingCode,
            onValueChange = { pairingCode = it },
            label = { Text("Node address / Pairing code (optional)") },
            placeholder = { Text("0x4A12 or 3497-011-2332") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Text("Type", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(DeviceType.entries) { type ->
                FilterChip(
                    selected = type == selectedType,
                    onClick = { selectedType = type },
                    label = { Text(type.label) }
                )
            }
        }
        Text("Protocol", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Matter Local", "Zigbee Local", "Thread Local").forEach { proto ->
                FilterChip(
                    selected = proto == selectedProtocol,
                    onClick = { selectedProtocol = proto },
                    label = { Text(proto.substringBefore(" ")) }
                )
            }
        }
        Button(
            onClick = { onSave(name, room, selectedType, selectedProtocol, pairingCode) },
            enabled = name.isNotBlank() && room.isNotBlank(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text("Save Local Device")
        }
    }
}
