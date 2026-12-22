package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.FirebaseMayaAiRepository
import com.example.ai.LocalAction
import com.example.ai.LocalCommandProcessor
import com.example.ai.MayaAiRepository
import com.example.ai.MayaDepthStyle
import com.example.ai.MayaLanguageStyle
import com.example.ai.MayaPersona
import com.example.ai.MayaRuleScriptBuilder
import com.example.ai.MayaToneStyle
import com.example.ai.ModelOperationProgress
import com.example.ai.OfflineModelManager
import com.example.data.ChatMessage
import com.example.data.CustomCommandEntity
import com.example.data.DeviceGroupEntity
import com.example.data.DeviceType
import com.example.data.EncryptedMessageEntity
import com.example.data.LocalNlpModelEntity
import com.example.data.MayaDatabase
import com.example.data.MayaPreferences
import com.example.data.PreferencesRepository
import com.example.data.SceneEntity
import com.example.data.SmartDeviceEntity
import com.example.security.CryptoManager
import com.example.security.EncryptionStatus
import com.example.security.SelfTestResult
import com.example.smarthome.DiscoveredNode
import com.example.smarthome.DiscoveryState
import com.example.smarthome.ProtocolDiscoveryManager
import com.example.system.AppActionExecutor
import com.example.system.AppExecutionStatus
import com.example.system.AppTaskIntent
import com.example.ui.theme.MayaThemePreset
import com.example.ui.theme.ThemeMode
import com.example.voice.VoiceController
import com.example.voice.VoiceInputMode
import com.example.voice.VoicePhase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "MainViewModel"

enum class MayaTab {
    ASSISTANT,
    HOME,
    MODELS,
    VAULT,
    THEMES
}

data class ActiveTimer(
    val label: String,
    val totalSeconds: Int,
    val remainingSeconds: Int
)

data class MayaUiState(
    val currentTab: MayaTab = MayaTab.ASSISTANT,
    val messages: List<ChatMessage> = emptyList(),
    val streamingReply: String = "",
    val isGenerating: Boolean = false,
    val devices: List<SmartDeviceEntity> = emptyList(),
    val groups: List<DeviceGroupEntity> = emptyList(),
    val scenes: List<SceneEntity> = emptyList(),
    val selectedRoom: String = "All",
    val selectedProtocol: String = "All",
    val nlpModels: List<LocalNlpModelEntity> = emptyList(),
    val modelStorageBytes: Long = 0L,
    val modelOperationProgress: ModelOperationProgress? = null,
    val discoveryState: DiscoveryState = DiscoveryState(),
    val preferences: MayaPreferences = MayaPreferences(),
    val voicePhase: VoicePhase = VoicePhase.IDLE,
    val composerDraft: String = "",
    val partialTranscript: String = "",
    val rmsLevel: Float = 0f,
    val isSpeechAvailable: Boolean = true,
    val encryptionStatus: EncryptionStatus = EncryptionStatus("AES-256-GCM", "AndroidKeyStore", "", "", 256, true),
    val lastSelfTest: SelfTestResult? = null,
    val isCloudConfigured: Boolean = false,
    val activeTimer: ActiveTimer? = null,
    val statusBanner: String? = null,
    val lastTriggeredSceneId: Long? = null,
    val pendingConfirmation: AppTaskIntent? = null,
    val customCommands: List<CustomCommandEntity> = emptyList()
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = MayaDatabase.getInstance(application).mayaDao()
    private val crypto = CryptoManager()
    private val prefsRepo = PreferencesRepository(application)
    private val localProcessor = LocalCommandProcessor()
    private val modelManager = OfflineModelManager(application, dao)
    private val discoveryManager = ProtocolDiscoveryManager(application)
    private val appExecutor = AppActionExecutor(application)
    private val aiRepository: MayaAiRepository = FirebaseMayaAiRepository(application)

    private val _composerDraft = MutableStateFlow("")
    private val _openAccessibilityEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val openAccessibilityEvent: SharedFlow<Unit> = _openAccessibilityEvent.asSharedFlow()

    private val voiceController = VoiceController(
        context = application,
        onFinalTranscript = { transcript, mode ->
            if (mode == VoiceInputMode.LIVE_TYPE) {
                val existing = _composerDraft.value.trimEnd()
                _composerDraft.value = if (existing.isEmpty()) transcript else "$existing $transcript"
            } else {
                submitCommand(transcript)
            }
        },
        onVoiceError = { message -> showBanner(message) }
    )

    private val _currentTab = MutableStateFlow(MayaTab.ASSISTANT)
    private val _streamingReply = MutableStateFlow("")
    private val _isGenerating = MutableStateFlow(false)
    private val _selectedRoom = MutableStateFlow("All")
    private val _selectedProtocol = MutableStateFlow("All")
    private val _modelStorageBytes = MutableStateFlow(0L)
    private val _modelOperationProgress = MutableStateFlow<ModelOperationProgress?>(null)
    private val _encryptionStatus = MutableStateFlow(crypto.getStatus())
    private val _lastSelfTest = MutableStateFlow<SelfTestResult?>(null)
    private val _activeTimer = MutableStateFlow<ActiveTimer?>(null)
    private val _statusBanner = MutableStateFlow<String?>(null)
    private val _lastTriggeredSceneId = MutableStateFlow<Long?>(null)
    private val _pendingConfirmation = MutableStateFlow<AppTaskIntent?>(null)

    private var timerJob: Job? = null
    private var bannerJob: Job? = null
    private var generationJob: Job? = null
    private var scanTimeoutJob: Job? = null

    private val decryptedMessagesFlow = dao.observeMessages().combine(_encryptionStatus) { rows, _ ->
        withContext(Dispatchers.Default) {
            rows.map { row ->
                ChatMessage(
                    id = row.id,
                    role = row.role,
                    text = crypto.decrypt(row.encryptedContent),
                    cipherPreview = row.encryptedContent.take(44) + if (row.encryptedContent.length > 44) "…" else "",
                    isOfflineProcessed = row.isOfflineProcessed,
                    latencyMs = row.latencyMs,
                    engineLabel = row.engineLabel,
                    commandCategory = row.commandCategory,
                    timestamp = row.timestamp
                )
            }
        }
    }

    val uiState: StateFlow<MayaUiState> = combine(
        combine(
            _currentTab,
            decryptedMessagesFlow,
            _streamingReply,
            _isGenerating,
            dao.observeDevices()
        ) { tab, msgs, stream, gen, devs ->
            Quint(tab, msgs, stream, gen, devs)
        },
        combine(
            dao.observeGroups(),
            dao.observeScenes(),
            _selectedRoom,
            _selectedProtocol,
            combine(dao.observeModels(), dao.observeCustomCommands()) { models, shortcuts -> models to shortcuts }
        ) { groups, scenes, room, proto, modelsAndShortcuts ->
            Quint(groups, scenes, room, proto, modelsAndShortcuts)
        },
        combine(
            _modelStorageBytes,
            _modelOperationProgress,
            discoveryManager.state,
            prefsRepo.preferences,
            voiceController.phase
        ) { storage, progress, disc, prefs, vPhase ->
            Quint(storage, progress, disc, prefs, vPhase)
        },
        combine(
            voiceController.partialText,
            voiceController.rmsLevel,
            voiceController.isSpeechAvailable,
            _encryptionStatus,
            _lastSelfTest
        ) { partial, rms, avail, enc, test ->
            Quint(partial, rms, avail, enc, test)
        },
        combine(
            _composerDraft,
            _activeTimer,
            _statusBanner,
            _lastTriggeredSceneId,
            _pendingConfirmation
        ) { draft, timer, banner, sceneId, pending ->
            Quint(draft, timer, banner, sceneId, pending)
        }
    ) { g1, g2, g3, g4, g5 ->
        voiceController.updateConfig(
            preferOfflineSpeech = g3.fourth.preferOfflineSpeech,
            handsFreeContinuous = g3.fourth.handsFreeContinuous,
            mode = g3.fourth.voiceInputMode
        )
        MayaUiState(
            currentTab = g1.first,
            messages = g1.second,
            streamingReply = g1.third,
            isGenerating = g1.fourth,
            devices = g1.fifth,
            groups = g2.first,
            scenes = g2.second,
            selectedRoom = g2.third,
            selectedProtocol = g2.fourth,
            nlpModels = g2.fifth.first,
            customCommands = g2.fifth.second,
            modelStorageBytes = g3.first,
            modelOperationProgress = g3.second,
            discoveryState = g3.third,
            preferences = g3.fourth,
            voicePhase = g3.fifth,
            composerDraft = g5.first,
            partialTranscript = g4.first,
            rmsLevel = g4.second,
            isSpeechAvailable = g4.third,
            encryptionStatus = g4.fourth,
            lastSelfTest = g4.fifth,
            isCloudConfigured = aiRepository.isCloudConfigured(),
            activeTimer = g5.second,
            statusBanner = g5.third,
            lastTriggeredSceneId = g5.fourth,
            pendingConfirmation = g5.fifth
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = MayaUiState(
            encryptionStatus = _encryptionStatus.value,
            isCloudConfigured = aiRepository.isCloudConfigured()
        )
    )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            MayaDatabase.seedDefaultsIfEmpty(dao)
            modelManager.ensureSeeded()
            _modelStorageBytes.value = modelManager.totalStorageBytesOnDisk()
        }
    }

    fun selectTab(tab: MayaTab) {
        _currentTab.value = tab
    }

    fun selectRoom(room: String) {
        _selectedRoom.value = room
    }

    fun selectProtocol(protocol: String) {
        _selectedProtocol.value = protocol
    }

    fun updateDraft(text: String) {
        _composerDraft.value = text
    }

    fun clearDraft() {
        _composerDraft.value = ""
    }

    fun sendDraft() {
        val text = _composerDraft.value.trim()
        if (text.isBlank()) return
        _composerDraft.value = ""
        if (voiceController.phase.value == VoicePhase.LISTENING) {
            voiceController.stopListening()
        }
        submitCommand(text)
    }

    fun startListening() = voiceController.startListening()
    fun stopListening() = voiceController.stopListening()
    fun stopSpeaking() = voiceController.stopSpeaking()

    fun toggleListening() {
        when (voiceController.phase.value) {
            VoicePhase.LISTENING -> voiceController.stopListening()
            VoicePhase.SPEAKING -> voiceController.stopSpeaking()
            VoicePhase.PROCESSING -> Unit
            VoicePhase.IDLE -> voiceController.startListening()
        }
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }

    fun requestOpenAccessibilitySettings() {
        _openAccessibilityEvent.tryEmit(Unit)
    }

    fun notifyBanner(message: String) {
        showBanner(message)
    }

    private fun showBanner(message: String) {
        bannerJob?.cancel()
        _statusBanner.value = message
        bannerJob = viewModelScope.launch {
            delay(4_500L)
            if (_statusBanner.value == message) {
                _statusBanner.value = null
            }
        }
    }

    // Offline Model Management
    fun installOrUpdateModel(modelId: String) {
        if (_modelOperationProgress.value != null) return
        viewModelScope.launch {
            try {
                val updated = modelManager.installOrUpdate(modelId) { prog ->
                    _modelOperationProgress.value = prog
                }
                _modelStorageBytes.value = withContext(Dispatchers.IO) { modelManager.totalStorageBytesOnDisk() }
                showBanner("${updated.name} v${updated.installedVersion} ready on-device")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Model operation failed", e)
                showBanner(e.localizedMessage ?: "Failed updating local model.")
            } finally {
                _modelOperationProgress.value = null
            }
        }
    }

    fun activateModel(modelId: String) {
        viewModelScope.launch {
            try {
                val active = modelManager.activateModel(modelId)
                showBanner("Switched offline engine to ${active.name}")
            } catch (e: Exception) {
                Log.e(TAG, "Model activation failed", e)
                showBanner(e.localizedMessage ?: "Could not activate model.")
            }
        }
    }

    fun removeModel(modelId: String) {
        viewModelScope.launch {
            try {
                modelManager.removeModel(modelId)
                _modelStorageBytes.value = withContext(Dispatchers.IO) { modelManager.totalStorageBytesOnDisk() }
                showBanner("Removed local model pack")
            } catch (e: Exception) {
                Log.e(TAG, "Model removal failed", e)
                showBanner(e.localizedMessage ?: "Could not remove model.")
            }
        }
    }

    // Local Matter & Zigbee Discovery
    fun startDiscoveryScan() {
        scanTimeoutJob?.cancel()
        discoveryManager.startScan()
        scanTimeoutJob = viewModelScope.launch {
            delay(6_000L)
            discoveryManager.stopScan()
        }
    }

    fun stopDiscoveryScan() {
        scanTimeoutJob?.cancel()
        discoveryManager.stopScan()
    }

    fun commissionDiscoveredNode(node: DiscoveredNode) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertDevice(
                SmartDeviceEntity(
                    name = node.name,
                    room = node.suggestedRoom,
                    type = node.suggestedType.name,
                    isOn = node.suggestedType != DeviceType.LOCK,
                    level = if (node.suggestedType == DeviceType.LIGHT) 80 else 50,
                    targetTemp = 70,
                    colorPreset = if (node.suggestedType == DeviceType.THERMOSTAT) "Comfort" else "Warm",
                    isLocked = true,
                    protocol = node.protocol,
                    nodeAddress = node.nodeAddress,
                    firmwareVersion = "1.4.2",
                    signalDbm = node.signalDbm
                )
            )
            discoveryManager.removeNode(node.id)
            showBanner("Commissioned ${node.name} via ${node.protocol}")
        }
    }

    // Assistant Command Routing
    fun submitCommand(rawInput: String) {
        val text = rawInput.trim()
        if (text.isBlank()) return

        generationJob?.cancel()
        generationJob = viewModelScope.launch {
            _isGenerating.value = true
            _streamingReply.value = ""
            voiceController.setProcessing(true)

            try {
                persistEncryptedMessage(
                    role = "user",
                    plainText = text,
                    isOffline = true,
                    latencyMs = 0L,
                    engineLabel = "LOCAL",
                    category = "query"
                )

                val (devices, groups, activeModel) = withContext(Dispatchers.IO) {
                    Triple(
                        dao.getAllDevicesOnce(),
                        dao.getAllGroupsOnce(),
                        dao.getActiveModelOnce()
                    )
                }
                val customShortcuts = withContext(Dispatchers.IO) { dao.getCustomCommandsOnce() }
                val prefs = prefsRepo.preferences.value
                val scenes = uiState.value.scenes
                val localResult = localProcessor.process(
                    rawInput = text,
                    devices = devices,
                    groups = groups,
                    scenes = scenes,
                    encryptionStatus = _encryptionStatus.value,
                    activeModel = activeModel,
                    persona = prefs.mayaPersona,
                    customPersonaInstruction = prefs.customPersonaInstruction,
                    ruleConfig = prefs.ruleConfig,
                    customCommands = customShortcuts
                )

                if (localResult != null) {
                    val volSet = localResult.actions.filterIsInstance<LocalAction.SetVolume>().firstOrNull()
                    val volAdj = localResult.actions.filterIsInstance<LocalAction.AdjustVolume>().firstOrNull()
                    if (volSet != null || volAdj != null) {
                        val res = if (volSet != null) appExecutor.setVolumePercent(volSet.percent)
                        else appExecutor.adjustVolumeStep(volAdj!!.increase)
                        persistEncryptedMessage(
                            role = "assistant",
                            plainText = res.message,
                            isOffline = true,
                            latencyMs = localResult.latencyMs,
                            engineLabel = "SYSTEM",
                            category = "system"
                        )
                        if (prefsRepo.preferences.value.ttsEnabled) {
                            voiceController.speak(res.message)
                        }
                        return@launch
                    }

                    val appAction = localResult.actions.filterIsInstance<LocalAction.ExecuteAppTask>().firstOrNull()
                    if (appAction != null) {
                        val check = appExecutor.inspectCapability(appAction.task)
                        val replyText = when (check.status) {
                            AppExecutionStatus.UNAVAILABLE -> check.message
                            AppExecutionStatus.NEEDS_CONFIRMATION -> {
                                _pendingConfirmation.value = appAction.task
                                check.message
                            }
                            else -> appExecutor.execute(appAction.task).message
                        }
                        persistEncryptedMessage(
                            role = "assistant",
                            plainText = replyText,
                            isOffline = true,
                            latencyMs = localResult.latencyMs,
                            engineLabel = "APP CHECK",
                            category = "app_action"
                        )
                        if (prefsRepo.preferences.value.ttsEnabled) {
                            voiceController.speak(replyText)
                        }
                        return@launch
                    }

                    applyLocalActions(localResult.actions)
                    persistEncryptedMessage(
                        role = "assistant",
                        plainText = localResult.reply,
                        isOffline = true,
                        latencyMs = localResult.latencyMs,
                        engineLabel = localResult.engineBadge,
                        category = localResult.category
                    )
                    if (prefsRepo.preferences.value.ttsEnabled) {
                        voiceController.speak(localResult.reply)
                    }
                    return@launch
                }

                if (prefsRepo.preferences.value.offlineOnlyMode) {
                    val modelLabel = activeModel?.name ?: "Maya Core Rules"
                    val offlineMsg = "Disconnected mode ($modelLabel): I kept this on-device. Try a device/group command, \"check Matter devices\", \"scan for devices\", or type \"help\"."
                    persistEncryptedMessage(
                        role = "assistant",
                        plainText = offlineMsg,
                        isOffline = true,
                        latencyMs = 2L,
                        engineLabel = "LOCAL · ${activeModel?.shortBadge ?: "CORE"}",
                        category = "utility"
                    )
                    if (prefsRepo.preferences.value.ttsEnabled) {
                        voiceController.speak(offlineMsg)
                    }
                    return@launch
                }

                val homeSummary = buildHomeContext(devices, groups)
                val historyPairs = uiState.value.messages
                    .filter { it.role == "user" || it.role == "assistant" }
                    .takeLast(8)
                    .map { it.role to it.text }

                val systemInstruction = MayaRuleScriptBuilder.resolveEffectiveInstruction(
                    persona = prefs.mayaPersona,
                    customPersonaNote = prefs.customPersonaInstruction,
                    config = prefs.ruleConfig
                )
                val aiReply = aiRepository.streamReply(
                    userPrompt = text,
                    history = historyPairs,
                    homeContext = homeSummary,
                    systemInstruction = systemInstruction,
                    onPartial = { partial ->
                        _streamingReply.value = partial
                    }
                )
                _streamingReply.value = ""
                persistEncryptedMessage(
                    role = "assistant",
                    plainText = aiReply.fullText,
                    isOffline = false,
                    latencyMs = aiReply.latencyMs,
                    engineLabel = aiReply.modelUsed,
                    category = "chat"
                )
                if (prefsRepo.preferences.value.ttsEnabled) {
                    voiceController.speak(aiReply.fullText)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Command processing failed", e)
                _streamingReply.value = ""
                val errorMessage = e.localizedMessage ?: "Unable to reach cloud AI right now."
                persistEncryptedMessage(
                    role = "system_error",
                    plainText = errorMessage,
                    isOffline = false,
                    latencyMs = 0L,
                    engineLabel = "CLOUD",
                    category = "error"
                )
            } finally {
                _isGenerating.value = false
                _streamingReply.value = ""
                voiceController.setProcessing(false)
            }
        }
    }

    private suspend fun persistEncryptedMessage(
        role: String,
        plainText: String,
        isOffline: Boolean,
        latencyMs: Long,
        engineLabel: String,
        category: String
    ) {
        withContext(Dispatchers.IO) {
            val cipher = crypto.encrypt(plainText)
            dao.insertMessage(
                EncryptedMessageEntity(
                    role = role,
                    encryptedContent = cipher,
                    isOfflineProcessed = isOffline,
                    latencyMs = latencyMs,
                    engineLabel = engineLabel,
                    commandCategory = category
                )
            )
        }
    }

    private fun buildHomeContext(devices: List<SmartDeviceEntity>, groups: List<DeviceGroupEntity>): String {
        val devText = devices.joinToString("; ") { d ->
            when (d.type) {
                DeviceType.LOCK.name -> "${d.name} [${d.protocol}] (${d.room}): ${if (d.isLocked) "Locked" else "Unlocked"}"
                DeviceType.THERMOSTAT.name -> "${d.name} [${d.protocol}]: ${d.targetTemp}°F ${d.colorPreset}"
                DeviceType.LIGHT.name -> "${d.name} [${d.protocol}]: ${if (d.isOn) "${d.level}% ${d.colorPreset}" else "Off"}"
                DeviceType.BLINDS.name, DeviceType.FAN.name -> "${d.name} [${d.protocol}]: ${if (d.isOn) "${d.level}%" else "Off"}"
                else -> "${d.name} [${d.protocol}]: ${if (d.isOn) "On" else "Off"}"
            }
        }
        val groupText = groups.joinToString(", ") { "${it.name} (${it.deviceIds.size} nodes)" }
        return "Devices: $devText. Groups: $groupText."
    }

    private suspend fun applyLocalActions(actions: List<LocalAction>) {
        actions.forEach { action ->
            when (action) {
                is LocalAction.UpdateDevices -> {
                    withContext(Dispatchers.IO) {
                        action.updated.forEach { dao.updateDevice(it) }
                    }
                }
                is LocalAction.TriggerScene -> {
                    val scene = uiState.value.scenes.firstOrNull {
                        it.name.equals(action.sceneName, ignoreCase = true)
                    }
                    if (scene != null) triggerSceneInternal(scene)
                }
                is LocalAction.StartTimer -> startTimer(action.label, action.durationSeconds)
                LocalAction.CancelTimer -> cancelTimer()
                LocalAction.StartDiscoveryScan -> {
                    _currentTab.value = MayaTab.HOME
                    startDiscoveryScan()
                }
                LocalAction.OpenAccessibilitySettings -> {
                    _openAccessibilityEvent.tryEmit(Unit)
                }
                is LocalAction.SetPersona -> {
                    setMayaPersona(action.persona)
                }
                is LocalAction.ExecuteAppTask -> Unit
                is LocalAction.SetVolume -> Unit
                is LocalAction.AdjustVolume -> Unit
            }
        }
    }

    fun confirmPendingTask() {
        val task = _pendingConfirmation.value ?: return
        _pendingConfirmation.value = null
        viewModelScope.launch {
            val result = appExecutor.execute(task)
            persistEncryptedMessage(
                role = "assistant",
                plainText = result.message,
                isOffline = true,
                latencyMs = 1L,
                engineLabel = "APP CHECK",
                category = "app_action"
            )
            if (prefsRepo.preferences.value.ttsEnabled) {
                voiceController.speak(result.message)
            }
            showBanner(if (result.status == AppExecutionStatus.SUCCEEDED) "Confirmed & executed" else "Action could not complete")
        }
    }

    fun cancelPendingTask() {
        val task = _pendingConfirmation.value ?: return
        _pendingConfirmation.value = null
        viewModelScope.launch {
            val cancelMsg = "Cancelled: \"${task.requestedAction}\" was not executed."
            persistEncryptedMessage(
                role = "assistant",
                plainText = cancelMsg,
                isOffline = true,
                latencyMs = 1L,
                engineLabel = "APP CHECK",
                category = "app_action"
            )
            showBanner("High-impact action cancelled")
        }
    }

    private fun startTimer(label: String, totalSeconds: Int) {
        timerJob?.cancel()
        _activeTimer.value = ActiveTimer(label, totalSeconds, totalSeconds)
        timerJob = viewModelScope.launch {
            var remaining = totalSeconds
            while (remaining > 0) {
                delay(1_000L)
                remaining -= 1
                _activeTimer.value = ActiveTimer(label, totalSeconds, remaining)
            }
            _activeTimer.value = null
            showBanner("Timer complete: $label")
            if (prefsRepo.preferences.value.ttsEnabled) {
                voiceController.speak("Your timer is done.")
            }
        }
    }

    fun cancelTimer() {
        timerJob?.cancel()
        _activeTimer.value = null
    }

    // Smart Home Devices & Groups
    fun toggleDevicePower(device: SmartDeviceEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            if (device.type == DeviceType.LOCK.name) {
                dao.updateDevice(device.copy(isLocked = !device.isLocked, lastUpdated = System.currentTimeMillis()))
            } else {
                val nextOn = !device.isOn
                val nextLevel = if (nextOn && device.level == 0) 75 else device.level
                dao.updateDevice(device.copy(isOn = nextOn, level = nextLevel, lastUpdated = System.currentTimeMillis()))
            }
        }
    }

    fun updateDeviceLevel(device: SmartDeviceEntity, level: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val clamped = level.coerceIn(0, 100)
            dao.updateDevice(device.copy(level = clamped, isOn = clamped > 0, lastUpdated = System.currentTimeMillis()))
        }
    }

    fun updateDeviceColor(device: SmartDeviceEntity, preset: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.updateDevice(device.copy(colorPreset = preset, isOn = true, lastUpdated = System.currentTimeMillis()))
        }
    }

    fun adjustThermostat(device: SmartDeviceEntity, delta: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val next = (device.targetTemp + delta).coerceIn(58, 82)
            val mode = if (next <= 67) "Eco" else if (next >= 73) "Warm" else "Comfort"
            dao.updateDevice(device.copy(targetTemp = next, colorPreset = mode, isOn = true, lastUpdated = System.currentTimeMillis()))
        }
    }

    fun addDevice(
        name: String,
        room: String,
        type: DeviceType,
        protocol: String,
        pairingCode: String = ""
    ) {
        if (name.isBlank() || room.isBlank()) return
        val address = discoveryManager.parsePairingCode(pairingCode, protocol)
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertDevice(
                SmartDeviceEntity(
                    name = name.trim(),
                    room = room.trim(),
                    type = type.name,
                    isOn = type != DeviceType.LOCK,
                    level = if (type == DeviceType.LIGHT) 80 else 50,
                    targetTemp = 70,
                    colorPreset = if (type == DeviceType.THERMOSTAT) "Comfort" else "Warm",
                    isLocked = true,
                    protocol = protocol,
                    nodeAddress = address,
                    firmwareVersion = "1.4.2",
                    signalDbm = -52
                )
            )
            showBanner("Paired ${name.trim()} ($address)")
        }
    }

    fun deleteDevice(device: SmartDeviceEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteDeviceById(device.id)
            showBanner("Removed ${device.name}")
        }
    }

    fun toggleGroup(group: DeviceGroupEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val all = dao.getAllDevicesOnce()
            val members = all.filter { it.id in group.deviceIds }
            if (members.isEmpty()) return@launch
            val allLocks = members.all { it.type == DeviceType.LOCK.name }
            val now = System.currentTimeMillis()
            if (allLocks) {
                val shouldLock = members.any { !it.isLocked }
                members.forEach { dao.updateDevice(it.copy(isLocked = shouldLock, lastUpdated = now)) }
                showBanner("${group.name}: ${if (shouldLock) "locked" else "unlocked"}")
            } else {
                val anyOn = members.any { it.type != DeviceType.LOCK.name && it.type != DeviceType.THERMOSTAT.name && it.isOn }
                val targetOn = !anyOn
                members.filter { it.type != DeviceType.LOCK.name && it.type != DeviceType.THERMOSTAT.name }.forEach {
                    dao.updateDevice(it.copy(isOn = targetOn, lastUpdated = now))
                }
                showBanner("${group.name}: ${if (targetOn) "on" else "off"}")
            }
        }
    }

    fun saveGroup(existingId: Long, name: String, room: String, memberIds: Set<Long>) {
        if (name.isBlank() || memberIds.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val all = dao.getAllDevicesOnce()
            val protos = all.filter { it.id in memberIds }
                .map { it.protocol.substringBefore(" ") }
                .distinct()
                .joinToString(" · ")
                .ifBlank { "Local Mesh" }
            val entity = DeviceGroupEntity(
                id = existingId,
                name = name.trim(),
                room = room.trim().ifBlank { "Whole Home" },
                protocolSummary = protos,
                deviceIdsCsv = memberIds.sorted().joinToString(","),
                iconName = "hub"
            )
            if (existingId == 0L) dao.insertGroup(entity) else dao.updateGroup(entity)
            showBanner("Saved group \"${entity.name}\"")
        }
    }

    fun deleteGroup(group: DeviceGroupEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteGroupById(group.id)
            showBanner("Removed group \"${group.name}\"")
        }
    }

    fun triggerScene(scene: SceneEntity) {
        viewModelScope.launch {
            triggerSceneInternal(scene)
            showBanner("Scene \"${scene.name}\" activated locally")
        }
    }

    private suspend fun triggerSceneInternal(scene: SceneEntity) {
        withContext(Dispatchers.IO) {
            val all = dao.getAllDevicesOnce()
            val now = System.currentTimeMillis()
            val updated = when {
                scene.name.equals("Good Morning", ignoreCase = true) -> all.map { d ->
                    when (d.type) {
                        DeviceType.LIGHT.name -> d.copy(isOn = true, level = 90, colorPreset = "Daylight", lastUpdated = now)
                        DeviceType.BLINDS.name -> d.copy(isOn = true, level = 100, lastUpdated = now)
                        DeviceType.PLUG.name -> d.copy(isOn = true, lastUpdated = now)
                        DeviceType.THERMOSTAT.name -> d.copy(targetTemp = 71, colorPreset = "Comfort", isOn = true, lastUpdated = now)
                        else -> d
                    }
                }
                scene.name.equals("Focus Mode", ignoreCase = true) -> all.map { d ->
                    when {
                        d.room.equals("Studio", ignoreCase = true) && d.type == DeviceType.LIGHT.name ->
                            d.copy(isOn = true, level = 100, colorPreset = "Daylight", lastUpdated = now)
                        d.type == DeviceType.LIGHT.name ->
                            d.copy(isOn = false, lastUpdated = now)
                        d.type == DeviceType.THERMOSTAT.name ->
                            d.copy(targetTemp = 69, colorPreset = "Comfort", isOn = true, lastUpdated = now)
                        else -> d
                    }
                }
                scene.name.equals("Movie Night", ignoreCase = true) -> all.map { d ->
                    when {
                        d.name.contains("Accent", ignoreCase = true) ->
                            d.copy(isOn = true, level = 35, colorPreset = "Cyan", lastUpdated = now)
                        d.type == DeviceType.LIGHT.name ->
                            d.copy(isOn = d.room.equals("Living Room", ignoreCase = true), level = 20, colorPreset = "Amber", lastUpdated = now)
                        d.type == DeviceType.BLINDS.name ->
                            d.copy(isOn = false, level = 0, lastUpdated = now)
                        else -> d
                    }
                }
                scene.name.equals("Away Secure", ignoreCase = true) -> all.map { d ->
                    when (d.type) {
                        DeviceType.LOCK.name -> d.copy(isLocked = true, lastUpdated = now)
                        DeviceType.THERMOSTAT.name -> d.copy(targetTemp = 66, colorPreset = "Eco", isOn = true, lastUpdated = now)
                        DeviceType.LIGHT.name, DeviceType.PLUG.name, DeviceType.FAN.name ->
                            d.copy(isOn = false, lastUpdated = now)
                        else -> d
                    }
                }
                else -> all
            }
            updated.forEach { dao.updateDevice(it) }
            dao.markSceneTriggered(scene.id, now)
            _lastTriggeredSceneId.value = scene.id
        }
    }

    // Security Vault
    fun runEncryptionSelfTest() {
        viewModelScope.launch(Dispatchers.Default) {
            val result = crypto.runSelfTest()
            _lastSelfTest.value = result
            showBanner(if (result.passed) "AES-256-GCM verified in ${result.durationMicros}µs" else "Self-test failed")
        }
    }

    fun rotateMasterKey() {
        viewModelScope.launch(Dispatchers.IO) {
            dao.clearAllMessages()
            _encryptionStatus.value = crypto.rotateKey()
            _lastSelfTest.value = null
            showBanner("Master key rotated & vault cleared")
        }
    }

    fun clearEncryptedHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            dao.clearAllMessages()
            showBanner("Encrypted vault history wiped")
        }
    }

    // Preferences
    fun setThemePreset(preset: MayaThemePreset) = prefsRepo.setThemePreset(preset)
    fun setThemeMode(mode: ThemeMode) = prefsRepo.setThemeMode(mode)
    fun setAmbientGlow(enabled: Boolean) = prefsRepo.setAmbientGlow(enabled)
    fun setOfflineOnlyMode(enabled: Boolean) = prefsRepo.setOfflineOnlyMode(enabled)
    fun setPreferOfflineSpeech(enabled: Boolean) = prefsRepo.setPreferOfflineSpeech(enabled)
    fun setHandsFreeContinuous(enabled: Boolean) {
        prefsRepo.setHandsFreeContinuous(enabled)
        if (!enabled && voiceController.phase.value == VoicePhase.LISTENING) {
            voiceController.stopListening()
        }
    }
    fun setVoiceInputMode(mode: VoiceInputMode) {
        prefsRepo.setVoiceInputMode(mode)
        if (mode == VoiceInputMode.COMMAND && voiceController.phase.value == VoicePhase.LISTENING) {
            voiceController.stopListening()
        }
        showBanner(
            when (mode) {
                VoiceInputMode.LIVE_TYPE -> "Live Voice Type active — speak to type in real time"
                VoiceInputMode.COMMAND -> "Command mode — speak to run immediately"
                VoiceInputMode.HANDS_FREE -> "Hands-Free loop active"
            }
        )
    }
    fun setTtsEnabled(enabled: Boolean) {
        prefsRepo.setTtsEnabled(enabled)
        if (!enabled) voiceController.stopSpeaking()
    }
    fun setHapticsEnabled(enabled: Boolean) = prefsRepo.setHapticsEnabled(enabled)
    fun setShowQuickSuggestions(enabled: Boolean) = prefsRepo.setShowQuickSuggestions(enabled)
    fun setMayaPersona(persona: MayaPersona) {
        prefsRepo.setMayaPersona(persona)
        showBanner("Maya is now your ${persona.displayName}")
    }
    fun setCustomPersonaInstruction(instruction: String) {
        prefsRepo.setCustomPersonaInstruction(instruction)
        prefsRepo.setMayaPersona(MayaPersona.CUSTOM)
        showBanner("Saved custom persona for Maya")
    }
    fun setRuleTone(tone: MayaToneStyle) = prefsRepo.setRuleTone(tone)
    fun setRuleDepth(depth: MayaDepthStyle) = prefsRepo.setRuleDepth(depth)
    fun setRuleLanguage(lang: MayaLanguageStyle) = prefsRepo.setRuleLanguage(lang)
    fun setRuleSafety(enabled: Boolean) = prefsRepo.setRuleSafety(enabled)
    fun setRuleTruthClarity(enabled: Boolean) = prefsRepo.setRuleTruthClarity(enabled)
    fun setRuleFormattingPacing(enabled: Boolean) = prefsRepo.setRuleFormattingPacing(enabled)
    fun setRuleActionFollowThrough(enabled: Boolean) = prefsRepo.setRuleActionFollowThrough(enabled)
    fun setRuleAppActions(enabled: Boolean) = prefsRepo.setRuleAppActions(enabled)
    fun saveCustomRuleScript(script: String) {
        prefsRepo.setCustomRuleScript(script)
        showBanner("Saved custom rule script for Maya")
    }
    fun resetRuleScriptToStarter() {
        prefsRepo.resetCustomRuleScript()
        showBanner("Loaded Maya's structured starter rule script")
    }

    // Custom Voice Shortcuts (Room DB)
    fun addCustomCommand(triggerPhrase: String, actionType: String, actionTarget: String) {
        val cleanTrigger = triggerPhrase.trim()
        val cleanTarget = actionTarget.trim()
        if (cleanTrigger.isBlank() || cleanTarget.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertCustomCommand(
                CustomCommandEntity(
                    triggerPhrase = cleanTrigger,
                    actionType = actionType,
                    actionTarget = cleanTarget
                )
            )
            showBanner("Added shortcut \"$cleanTrigger\"")
        }
    }

    fun deleteCustomCommand(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteCustomCommandById(id)
            showBanner("Removed custom shortcut")
        }
    }

    override fun onCleared() {
        super.onCleared()
        scanTimeoutJob?.cancel()
        discoveryManager.release()
        voiceController.release()
    }

    private data class Quad<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D
    )

    private data class Quint<A, B, C, D, E>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
        val fifth: E
    )
}
