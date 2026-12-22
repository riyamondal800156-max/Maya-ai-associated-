package com.example

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.ui.MainViewModel
import com.example.ui.MayaTab
import com.example.ui.components.MayaBackdrop
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.OfflineModelsScreen
import com.example.ui.screens.RuleScriptCallbacks
import com.example.ui.screens.SecurityScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SmartHomeScreen
import com.example.ui.theme.MayaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before UI or ViewModel creation.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val viewModel: MainViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            MayaTheme(
                preset = uiState.preferences.themePreset,
                themeMode = uiState.preferences.themeMode,
                ambientGlowEnabled = uiState.preferences.ambientGlowEnabled
            ) {
                MayaAppRoot(viewModel = viewModel)
            }
        }
    }
}

private data class NavDestination(
    val tab: MayaTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navDestinations = listOf(
    NavDestination(MayaTab.ASSISTANT, R.string.nav_assistant, Icons.Filled.GraphicEq, Icons.Outlined.GraphicEq, "nav_assistant"),
    NavDestination(MayaTab.HOME, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    NavDestination(MayaTab.MODELS, R.string.nav_models, Icons.Filled.Memory, Icons.Outlined.Memory, "nav_models"),
    NavDestination(MayaTab.VAULT, R.string.nav_vault, Icons.Filled.Shield, Icons.Outlined.Shield, "nav_vault"),
    NavDestination(MayaTab.THEMES, R.string.nav_themes, Icons.Filled.Palette, Icons.Outlined.Palette, "nav_themes")
)

@Composable
private fun MayaAppRoot(viewModel: MainViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            viewModel.startListening()
        }
    }

    LaunchedEffect(uiState.statusBanner) {
        uiState.statusBanner?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.dismissBanner()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.openAccessibilityEvent.collect {
            openDeviceAccessibilitySettings(context) { fallbackMessage ->
                viewModel.notifyBanner(fallbackMessage)
            }
        }
    }

    fun triggerHaptic() {
        if (uiState.preferences.hapticsEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    MayaBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            navDestinations.forEach { dest ->
                                val selected = uiState.currentTab == dest.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        triggerHaptic()
                                        viewModel.selectTab(dest.tab)
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(dest.labelRes),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                            modifier = Modifier
                                .fillMaxHeight()
                                .windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            navDestinations.forEach { dest ->
                                val selected = uiState.currentTab == dest.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        triggerHaptic()
                                        viewModel.selectTab(dest.tab)
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                    ) {
                        when (uiState.currentTab) {
                            MayaTab.ASSISTANT -> AssistantScreen(
                                uiState = uiState,
                                hasMicPermission = hasMicPermission,
                                onRequestMicPermission = {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                },
                                onOrbClick = {
                                    triggerHaptic()
                                    viewModel.toggleListening()
                                },
                                onDraftChange = { viewModel.updateDraft(it) },
                                onClearDraft = {
                                    triggerHaptic()
                                    viewModel.clearDraft()
                                },
                                onSendDraft = {
                                    triggerHaptic()
                                    viewModel.sendDraft()
                                },
                                onSendText = {
                                    triggerHaptic()
                                    viewModel.submitCommand(it)
                                },
                                onSelectVoiceMode = {
                                    triggerHaptic()
                                    viewModel.setVoiceInputMode(it)
                                },
                                onSelectPersona = {
                                    triggerHaptic()
                                    viewModel.setMayaPersona(it)
                                },
                                onToggleOfflineOnly = {
                                    triggerHaptic()
                                    viewModel.setOfflineOnlyMode(it)
                                },
                                onToggleHandsFree = {
                                    triggerHaptic()
                                    viewModel.setHandsFreeContinuous(it)
                                },
                                onStopSpeaking = { viewModel.stopSpeaking() },
                                onCancelTimer = { viewModel.cancelTimer() },
                                onClearHistory = {
                                    triggerHaptic()
                                    viewModel.clearEncryptedHistory()
                                },
                                onConfirmTask = {
                                    triggerHaptic()
                                    viewModel.confirmPendingTask()
                                },
                                onCancelTask = {
                                    triggerHaptic()
                                    viewModel.cancelPendingTask()
                                }
                            )

                            MayaTab.HOME -> SmartHomeScreen(
                                uiState = uiState,
                                onSelectRoom = { viewModel.selectRoom(it) },
                                onSelectProtocol = { viewModel.selectProtocol(it) },
                                onToggleDevice = {
                                    triggerHaptic()
                                    viewModel.toggleDevicePower(it)
                                },
                                onLevelChange = { device, level ->
                                    viewModel.updateDeviceLevel(device, level)
                                },
                                onColorChange = { device, tone ->
                                    triggerHaptic()
                                    viewModel.updateDeviceColor(device, tone)
                                },
                                onThermostatDelta = { device, delta ->
                                    triggerHaptic()
                                    viewModel.adjustThermostat(device, delta)
                                },
                                onTriggerScene = {
                                    triggerHaptic()
                                    viewModel.triggerScene(it)
                                },
                                onToggleGroup = {
                                    triggerHaptic()
                                    viewModel.toggleGroup(it)
                                },
                                onSaveGroup = { id, name, room, members ->
                                    triggerHaptic()
                                    viewModel.saveGroup(id, name, room, members)
                                },
                                onDeleteGroup = {
                                    triggerHaptic()
                                    viewModel.deleteGroup(it)
                                },
                                onStartDiscovery = { viewModel.startDiscoveryScan() },
                                onStopDiscovery = { viewModel.stopDiscoveryScan() },
                                onCommissionNode = {
                                    triggerHaptic()
                                    viewModel.commissionDiscoveredNode(it)
                                },
                                onAddDevice = { name, room, type, proto, code ->
                                    triggerHaptic()
                                    viewModel.addDevice(name, room, type, proto, code)
                                },
                                onDeleteDevice = {
                                    triggerHaptic()
                                    viewModel.deleteDevice(it)
                                },
                                onNavigateBack = { viewModel.selectTab(MayaTab.ASSISTANT) }
                            )

                            MayaTab.MODELS -> OfflineModelsScreen(
                                uiState = uiState,
                                onInstallOrUpdate = {
                                    triggerHaptic()
                                    viewModel.installOrUpdateModel(it)
                                },
                                onActivateModel = {
                                    triggerHaptic()
                                    viewModel.activateModel(it)
                                },
                                onDeleteModel = {
                                    triggerHaptic()
                                    viewModel.removeModel(it)
                                },
                                onToggleOfflineOnly = {
                                    triggerHaptic()
                                    viewModel.setOfflineOnlyMode(it)
                                },
                                onSelectVoiceMode = {
                                    triggerHaptic()
                                    viewModel.setVoiceInputMode(it)
                                },
                                onNavigateBack = { viewModel.selectTab(MayaTab.ASSISTANT) }
                            )

                            MayaTab.VAULT -> SecurityScreen(
                                uiState = uiState,
                                onToggleOfflineOnly = {
                                    triggerHaptic()
                                    viewModel.setOfflineOnlyMode(it)
                                },
                                onRunSelfTest = {
                                    triggerHaptic()
                                    viewModel.runEncryptionSelfTest()
                                },
                                onRotateKey = {
                                    triggerHaptic()
                                    viewModel.rotateMasterKey()
                                },
                                onClearVault = {
                                    triggerHaptic()
                                    viewModel.clearEncryptedHistory()
                                },
                                onNavigateBack = { viewModel.selectTab(MayaTab.ASSISTANT) }
                            )

                            MayaTab.THEMES -> SettingsScreen(
                                uiState = uiState,
                                onSelectPreset = {
                                    triggerHaptic()
                                    viewModel.setThemePreset(it)
                                },
                                onSelectMode = {
                                    triggerHaptic()
                                    viewModel.setThemeMode(it)
                                },
                                onSelectPersona = {
                                    triggerHaptic()
                                    viewModel.setMayaPersona(it)
                                },
                                onSaveCustomPersona = {
                                    triggerHaptic()
                                    viewModel.setCustomPersonaInstruction(it)
                                },
                                ruleScriptCallbacks = RuleScriptCallbacks(
                                    onSelectTone = {
                                        triggerHaptic()
                                        viewModel.setRuleTone(it)
                                    },
                                    onSelectDepth = {
                                        triggerHaptic()
                                        viewModel.setRuleDepth(it)
                                    },
                                    onSelectLanguage = {
                                        triggerHaptic()
                                        viewModel.setRuleLanguage(it)
                                    },
                                    onToggleSafety = { viewModel.setRuleSafety(it) },
                                    onToggleTruth = { viewModel.setRuleTruthClarity(it) },
                                    onToggleFormatting = { viewModel.setRuleFormattingPacing(it) },
                                    onToggleAction = { viewModel.setRuleActionFollowThrough(it) },
                                    onToggleAppActions = { viewModel.setRuleAppActions(it) },
                                    onSaveScript = {
                                        triggerHaptic()
                                        viewModel.saveCustomRuleScript(it)
                                    },
                                    onResetScript = {
                                        triggerHaptic()
                                        viewModel.resetRuleScriptToStarter()
                                    },
                                    onCopyScript = { script ->
                                        triggerHaptic()
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("Maya Rule Script", script))
                                        viewModel.notifyBanner("Copied Maya rule script to clipboard")
                                    }
                                ),
                                onSelectVoiceMode = {
                                    triggerHaptic()
                                    viewModel.setVoiceInputMode(it)
                                },
                                onToggleAmbientGlow = { viewModel.setAmbientGlow(it) },
                                onToggleOfflineSpeech = { viewModel.setPreferOfflineSpeech(it) },
                                onToggleHandsFree = { viewModel.setHandsFreeContinuous(it) },
                                onToggleTts = { viewModel.setTtsEnabled(it) },
                                onToggleHaptics = { viewModel.setHapticsEnabled(it) },
                                onToggleSuggestions = { viewModel.setShowQuickSuggestions(it) },
                                onAddCustomCommand = { trigger, type, target ->
                                    triggerHaptic()
                                    viewModel.addCustomCommand(trigger, type, target)
                                },
                                onDeleteCustomCommand = { id ->
                                    triggerHaptic()
                                    viewModel.deleteCustomCommand(id)
                                },
                                onOpenAccessibilitySettings = {
                                    triggerHaptic()
                                    viewModel.requestOpenAccessibilitySettings()
                                },
                                onNavigateBack = { viewModel.selectTab(MayaTab.ASSISTANT) }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun openDeviceAccessibilitySettings(
    context: Context,
    onFallbackMessage: (String) -> Unit
) {
    val accessibilityIntent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(accessibilityIntent)
    } catch (_: Exception) {
        val generalSettingsIntent = Intent(Settings.ACTION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(generalSettingsIntent)
            onFallbackMessage("Opened device Settings — select Accessibility.")
        } catch (_: Exception) {
            onFallbackMessage("Unable to open device Settings on this device.")
        }
    }
}
