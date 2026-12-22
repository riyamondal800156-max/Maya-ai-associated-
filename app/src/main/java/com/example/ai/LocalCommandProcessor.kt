package com.example.ai

import com.example.data.CustomCommandEntity
import com.example.data.DeviceGroupEntity
import com.example.data.DeviceType
import com.example.data.LocalNlpModelEntity
import com.example.data.SceneEntity
import com.example.data.SmartDeviceEntity
import com.example.security.EncryptionStatus
import com.example.system.AppTaskIntent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface LocalAction {
    data class UpdateDevices(val updated: List<SmartDeviceEntity>) : LocalAction
    data class TriggerScene(val sceneName: String) : LocalAction
    data class StartTimer(val label: String, val durationSeconds: Int) : LocalAction
    data object CancelTimer : LocalAction
    data object StartDiscoveryScan : LocalAction
    data object OpenAccessibilitySettings : LocalAction
    data class SetPersona(val persona: MayaPersona) : LocalAction
    data class ExecuteAppTask(val task: AppTaskIntent) : LocalAction
    data class SetVolume(val percent: Int) : LocalAction
    data class AdjustVolume(val increase: Boolean) : LocalAction
}

data class LocalCommandResult(
    val reply: String,
    val category: String,
    val latencyMs: Long,
    val engineBadge: String,
    val actions: List<LocalAction> = emptyList()
)

class LocalCommandProcessor {

    private val percentRegex = Regex("(\\d{1,3})\\s*%?")
    private val tempRegex = Regex("(\\d{2})\\s*(?:°|degrees|f)?")
    private val timerRegex = Regex("(\\d+)\\s*(second|seconds|sec|secs|minute|minutes|min|mins|hour|hours|hr|hrs)")
    private val compoundSplitRegex = Regex("\\s+(?:and then|then|and)\\s+|,\\s+(?:then\\s+)?", RegexOption.IGNORE_CASE)

    fun process(
        rawInput: String,
        devices: List<SmartDeviceEntity>,
        groups: List<DeviceGroupEntity>,
        scenes: List<SceneEntity>,
        encryptionStatus: EncryptionStatus,
        activeModel: LocalNlpModelEntity?,
        persona: MayaPersona = MayaPersona.ALL_ROUNDER,
        customPersonaInstruction: String = "",
        ruleConfig: MayaRuleConfig = MayaRuleConfig(),
        customCommands: List<CustomCommandEntity> = emptyList()
    ): LocalCommandResult? {
        val startNs = System.nanoTime()
        val badge = "LOCAL · ${activeModel?.shortBadge ?: "CORE"}"
        val supportsCompound = activeModel?.supportsCompound ?: false
        val supportsFuzzy = activeModel?.supportsFuzzy ?: true
        val supportsGroups = activeModel?.supportsGroups ?: true

        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return null

        // Compound multi-command parsing when active model supports it
        if (supportsCompound && compoundSplitRegex.containsMatchIn(trimmed)) {
            val parts = trimmed.split(compoundSplitRegex).map { it.trim() }.filter { it.length >= 3 }
            if (parts.size >= 2) {
                var workingDevices = devices
                val replies = mutableListOf<String>()
                val combinedActions = mutableListOf<LocalAction>()
                var allMatched = true

                for (part in parts) {
                    val sub = processSingle(
                        rawInput = part,
                        devices = workingDevices,
                        groups = groups,
                        scenes = scenes,
                        encryptionStatus = encryptionStatus,
                        supportsFuzzy = supportsFuzzy,
                        supportsGroups = supportsGroups,
                        activeModel = activeModel,
                        persona = persona,
                        customPersonaInstruction = customPersonaInstruction,
                        ruleConfig = ruleConfig,
                        customCommands = customCommands
                    )
                    if (sub == null) {
                        allMatched = false
                        break
                    }
                    replies.add(sub.reply.trimEnd('.'))
                    combinedActions.addAll(sub.actions)
                    sub.actions.filterIsInstance<LocalAction.UpdateDevices>().forEach { update ->
                        val byId = update.updated.associateBy { it.id }
                        workingDevices = workingDevices.map { byId[it.id] ?: it }
                    }
                }
                if (allMatched && replies.isNotEmpty()) {
                    val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
                    return LocalCommandResult(
                        reply = replies.joinToString(". ") + ".",
                        category = "smart_home",
                        latencyMs = elapsedMs,
                        engineBadge = badge,
                        actions = combinedActions
                    )
                }
            }
        }

        val single = processSingle(
            rawInput = trimmed,
            devices = devices,
            groups = groups,
            scenes = scenes,
            encryptionStatus = encryptionStatus,
            supportsFuzzy = supportsFuzzy,
            supportsGroups = supportsGroups,
            activeModel = activeModel,
            persona = persona,
            customPersonaInstruction = customPersonaInstruction,
            ruleConfig = ruleConfig,
            customCommands = customCommands
        ) ?: return null

        val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
        return single.copy(latencyMs = elapsedMs, engineBadge = badge)
    }

    private fun normalize(raw: String, fuzzy: Boolean): String {
        var text = raw.trim().lowercase(Locale.ROOT)
        if (fuzzy) {
            text = text
                .replace("lites", "lights")
                .replace("lite", "light")
                .replace("cofee", "coffee")
                .replace("thermo ", "thermostat ")
                .replace("temprature", "temperature")
                .replace("brghtness", "brightness")
                .replace("unlok", "unlock")
                .replace("zigbe ", "zigbee ")
                .replace("mater ", "matter ")
        }
        return text
    }

    private fun processSingle(
        rawInput: String,
        devices: List<SmartDeviceEntity>,
        groups: List<DeviceGroupEntity>,
        scenes: List<SceneEntity>,
        encryptionStatus: EncryptionStatus,
        supportsFuzzy: Boolean,
        supportsGroups: Boolean,
        activeModel: LocalNlpModelEntity?,
        persona: MayaPersona,
        customPersonaInstruction: String,
        ruleConfig: MayaRuleConfig,
        customCommands: List<CustomCommandEntity>
    ): LocalCommandResult? {
        val text = normalize(rawInput, supportsFuzzy)
        if (text.isBlank()) return null

        fun finish(reply: String, category: String, actions: List<LocalAction> = emptyList()) =
            LocalCommandResult(reply, category, 1L, "LOCAL", actions)

        // 0. User-defined custom shortcuts (Room database)
        val matchedShortcut = customCommands.firstOrNull { cmd ->
            val trig = cmd.triggerPhrase.trim().lowercase(Locale.ROOT)
            trig.isNotBlank() && (text == trig || text.contains(trig))
        }
        if (matchedShortcut != null) {
            return when (matchedShortcut.actionType) {
                "SCENE" -> finish(
                    "Shortcut \"${matchedShortcut.triggerPhrase}\" → triggering scene ${matchedShortcut.actionTarget}.",
                    "smart_home",
                    listOf(LocalAction.TriggerScene(matchedShortcut.actionTarget))
                )
                "OPEN_APP" -> finish(
                    "",
                    "app_action",
                    listOf(
                        LocalAction.ExecuteAppTask(
                            AppTaskIntent(
                                targetApp = matchedShortcut.actionTarget,
                                requestedAction = "Open ${matchedShortcut.actionTarget}",
                                isHighImpact = false
                            )
                        )
                    )
                )
                else -> finish(matchedShortcut.actionTarget, "utility")
            }
        }

        // 1. Greeting, Rule Script, Persona Identity, Model Info & Help
        if (text in setOf("hi", "hello", "hey", "hey maya", "hello maya", "hi maya", "namaste", "namaste maya", "assalamu alaikum")) {
            val greeting = when (ruleConfig.languageStyle) {
                MayaLanguageStyle.HINGLISH ->
                    "Hey! Main Maya hoon (${persona.displayName}). Lights, timers, ya koi sawaal — bolo kya help karoon?"
                MayaLanguageStyle.BANGLISH ->
                    "Hey! Ami Maya (${persona.displayName}). Lights, timer, ba Wi-Fi settings — bolo ki help korbo?"
                MayaLanguageStyle.ENGLISH -> persona.greetingLine
            }
            return finish(greeting, "utility")
        }
        if ("rule script" in text || "your rules" in text || "show rules" in text || "system prompt" in text || "behavioral rules" in text) {
            return finish(
                "Active Rule Script: ${MayaRuleScriptBuilder.shortSummary(ruleConfig)} Edit or copy the full script in Themes & Voice.",
                "utility"
            )
        }
        if ("who are you" in text || "your persona" in text || "your role" in text || "introduce yourself" in text) {
            val detail = if (persona == MayaPersona.CUSTOM && customPersonaInstruction.isNotBlank()) {
                "I'm Maya with your custom persona: ${customPersonaInstruction.trim()}"
            } else {
                "I'm Maya, currently set to ${persona.displayName} — ${persona.tagline}. Say \"switch to study buddy\", \"coding helper\", \"focus coach\", or \"all-rounder\" anytime."
            }
            return finish(detail, "utility")
        }
        val switchPersonaIntent = "switch to " in text || "be my " in text || "act as " in text || "persona " in text
        if (switchPersonaIntent) {
            val targetPersona = when {
                "study" in text || "tutor" in text -> MayaPersona.STUDY_BUDDY
                "productivity" in text || "focus coach" in text || "coach" in text -> MayaPersona.PRODUCTIVITY_COACH
                "coding" in text || "coder" in text || "developer" in text || "programmer" in text -> MayaPersona.CODING_HELPER
                "all-rounder" in text || "all rounder" in text || "default" in text -> MayaPersona.ALL_ROUNDER
                "custom" in text -> MayaPersona.CUSTOM
                else -> null
            }
            if (targetPersona != null) {
                return finish(
                    "Switched to ${targetPersona.displayName}. ${targetPersona.greetingLine}",
                    "utility",
                    listOf(LocalAction.SetPersona(targetPersona))
                )
            }
        }
        if ("which model" in text || "active model" in text || "model status" in text) {
            val m = activeModel
            return if (m != null) {
                finish(
                    "Active local model: ${m.name} v${m.installedVersion ?: m.latestVersion}. Multi-command: ${if (m.supportsCompound) "on" else "off"}, Groups: ${if (m.supportsGroups) "on" else "off"}, Fuzzy matching: ${if (m.supportsFuzzy) "on" else "off"}.",
                    "utility"
                )
            } else {
                finish("Running built-in local rules engine.", "utility")
            }
        }
        if (text == "help" || "what can you do" in text || "commands" in text) {
            val compoundTip = if (activeModel?.supportsCompound == true) {
                "\n• Compound: \"Dim cove lights to 40% and lock front door\""
            } else {
                "\n• Tip: Activate Maya Lite NLU in Models for compound multi-commands"
            }
            return finish(
                "Offline commands run instantly on-device:\n• Groups: \"Turn off All Lighting\" or \"Dim Evening Ambience to 25%\"\n• Devices: \"Turn on coffee maker\", \"Set thermostat to 71\"\n• Protocols: \"Check Matter devices\" or \"Scan for Zigbee devices\"\n• System: \"Open accessibility settings\"\n• Scenes & timers: \"Movie night\", \"Set a timer for 5 minutes\"$compoundTip",
                "utility"
            )
        }

        // 2. Time & Date
        if ("what time" in text || text == "time" || "current time" in text) {
            val now = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
            return finish("It's $now.", "utility")
        }
        if ("what date" in text || "today's date" in text || "what day" in text || text == "date") {
            val today = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()).format(Date())
            return finish("Today is $today.", "utility")
        }

        // 3. Encryption & privacy check
        if ("encrypt" in text || "vault" in text || "security status" in text || "cipher" in text || "privacy" in text) {
            return finish(
                "Local vault is active with ${encryptionStatus.algorithm} via ${encryptionStatus.provider}. Key fingerprint: ${encryptionStatus.keyFingerprint}. All stored transcripts stay encrypted on this device.",
                "utility"
            )
        }

        // 3b. Device Accessibility Settings shortcut
        if ("accessibility" in text || "talkback" in text || "screen reader" in text || "live caption" in text) {
            return finish(
                "Opening your device's Accessibility Settings.",
                "utility",
                listOf(LocalAction.OpenAccessibilitySettings)
            )
        }

        // 3c. Safe non-root System Controls (Volume, Wi-Fi Panel, Bluetooth Settings)
        if ("volume" in text || text == "mute") {
            val pct = percentRegex.find(text)?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(0, 100)
            return when {
                text == "mute" || "mute volume" in text -> finish("", "system", listOf(LocalAction.SetVolume(0)))
                pct != null -> finish("", "system", listOf(LocalAction.SetVolume(pct)))
                "increase" in text || "up" in text || "louder" in text || "raise" in text ->
                    finish("", "system", listOf(LocalAction.AdjustVolume(increase = true)))
                "decrease" in text || "down" in text || "quieter" in text || "lower" in text ->
                    finish("", "system", listOf(LocalAction.AdjustVolume(increase = false)))
                else -> finish("Try \"set volume to 50%\", \"increase volume\", or \"mute\".", "system")
            }
        }
        if (("wifi" in text || "wi-fi" in text) && ("on" in text || "off" in text || "settings" in text || "panel" in text || "open" in text)) {
            return finish(
                "",
                "app_action",
                listOf(LocalAction.ExecuteAppTask(AppTaskIntent("wifi", "Open Wi-Fi Panel", false)))
            )
        }
        if ("bluetooth" in text && ("on" in text || "off" in text || "settings" in text || "open" in text)) {
            return finish(
                "",
                "app_action",
                listOf(LocalAction.ExecuteAppTask(AppTaskIntent("bluetooth", "Open Bluetooth Settings", false)))
            )
        }

        // 3d. App & Task Intent Recognition -> handed to AppActionExecutor for real capability & confirmation check
        if (ruleConfig.ruleAppActions) {
            val appTask = parseAppTaskIntent(rawInput, text)
            if (appTask != null) {
                return finish(
                    "",
                    "app_action",
                    listOf(LocalAction.ExecuteAppTask(appTask))
                )
            }
        }

        // 4. Discovery & Protocol Audit
        if ("scan for" in text || "discover" in text || "find new device" in text || "pair device" in text) {
            return finish(
                "Starting local mDNS scan for Matter (_matter._tcp.) and Zigbee bridges on your Wi-Fi network.",
                "smart_home",
                listOf(LocalAction.StartDiscoveryScan)
            )
        }
        if (("check" in text || "list" in text || "status" in text || "show" in text) && ("matter" in text || "zigbee" in text || "thread" in text)) {
            val filter = when {
                "matter" in text -> "Matter"
                "zigbee" in text -> "Zigbee"
                else -> "Thread"
            }
            val matched = devices.filter { it.protocol.startsWith(filter, ignoreCase = true) }
            if (matched.isEmpty()) {
                return finish("No $filter devices are currently commissioned.", "smart_home")
            }
            val summary = matched.joinToString(", ") { d ->
                val st = when (d.type) {
                    DeviceType.LOCK.name -> if (d.isLocked) "locked" else "unlocked"
                    DeviceType.THERMOSTAT.name -> "${d.targetTemp}°F"
                    else -> if (d.isOn) "on" else "off"
                }
                "${d.name} ($st)"
            }
            return finish("${matched.size} $filter devices online: $summary.", "smart_home")
        }

        // 5. Timers
        if ("cancel timer" in text || "stop timer" in text || "clear timer" in text) {
            return finish("Timer cancelled.", "timer", listOf(LocalAction.CancelTimer))
        }
        if ("timer" in text || "remind me in" in text) {
            val match = timerRegex.find(text)
            if (match != null) {
                val amount = match.groupValues[1].toIntOrNull() ?: 1
                val unit = match.groupValues[2]
                val seconds = when {
                    unit.startsWith("h") -> amount * 3600
                    unit.startsWith("m") -> amount * 60
                    else -> amount
                }.coerceIn(5, 86_400)
                val friendly = when {
                    unit.startsWith("h") -> "$amount hour${if (amount == 1) "" else "s"}"
                    unit.startsWith("m") -> "$amount minute${if (amount == 1) "" else "s"}"
                    else -> "$amount second${if (amount == 1) "" else "s"}"
                }
                return finish(
                    "Local timer set for $friendly.",
                    "timer",
                    listOf(LocalAction.StartTimer("Maya Timer", seconds))
                )
            }
        }

        // 6. Device Groups voice control
        if (supportsGroups) {
            val matchedGroup = groups.firstOrNull { g ->
                text.contains(g.name.lowercase(Locale.ROOT))
            }
            if (matchedGroup != null) {
                val members = devices.filter { it.id in matchedGroup.deviceIds }
                if (members.isNotEmpty()) {
                    val turnOff = listOf("turn off", "switch off", "shut off", "off", "dim off", "close").any { it in text }
                    val isUnlock = "unlock" in text
                    val isLock = "lock" in text || "secure" in text
                    val explicitPercent = if ("dim" in text && percentRegex.find(text) == null) {
                        30
                    } else {
                        percentRegex.find(text)?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(0, 100)
                    }

                    val updated = members.map { d ->
                        when (d.type) {
                            DeviceType.LOCK.name -> d.copy(isLocked = if (isUnlock) false else true, lastUpdated = System.currentTimeMillis())
                            DeviceType.THERMOSTAT.name -> d
                            else -> {
                                val nextOn = when {
                                    explicitPercent != null -> explicitPercent > 0
                                    turnOff -> false
                                    else -> true
                                }
                                val nextLevel = explicitPercent ?: if (nextOn && d.level == 0) 80 else d.level
                                d.copy(isOn = nextOn, level = nextLevel, lastUpdated = System.currentTimeMillis())
                            }
                        }
                    }
                    val desc = when {
                        isUnlock -> "unlocked"
                        isLock && members.all { it.type == DeviceType.LOCK.name } -> "locked"
                        explicitPercent != null -> "set to $explicitPercent%"
                        turnOff -> "turned off"
                        else -> "turned on"
                    }
                    return finish(
                        "Group \"${matchedGroup.name}\" (${members.size} devices) $desc.",
                        "smart_home",
                        listOf(LocalAction.UpdateDevices(updated))
                    )
                }
            }
        }

        // 7. Scenes / Routines
        val matchedScene = scenes.firstOrNull { scene ->
            text.contains(scene.name.lowercase(Locale.ROOT))
        } ?: when {
            "i'm leaving" in text || "leaving home" in text || "arm away" in text || "good night" in text || "bedtime" in text ->
                scenes.firstOrNull { it.name.equals("Away Secure", ignoreCase = true) }
            "movie" in text || "cinema" in text ->
                scenes.firstOrNull { it.name.equals("Movie Night", ignoreCase = true) }
            "focus" in text || "work mode" in text || "study mode" in text ->
                scenes.firstOrNull { it.name.equals("Focus Mode", ignoreCase = true) }
            "morning" in text || "wake up" in text ->
                scenes.firstOrNull { it.name.equals("Good Morning", ignoreCase = true) }
            else -> null
        }
        if (matchedScene != null) {
            return finish(
                "Activated \"${matchedScene.name}\" locally — ${matchedScene.actionSummary}.",
                "smart_home",
                listOf(LocalAction.TriggerScene(matchedScene.name))
            )
        }

        // 8. Home status summary
        if ("home status" in text || "status report" in text || "house status" in text || "are all doors locked" in text || "check locks" in text) {
            val onLights = devices.count { it.type == DeviceType.LIGHT.name && it.isOn }
            val totalLights = devices.count { it.type == DeviceType.LIGHT.name }
            val onPlugs = devices.count { it.type == DeviceType.PLUG.name && it.isOn }
            val thermostat = devices.firstOrNull { it.type == DeviceType.THERMOSTAT.name }
            val locks = devices.filter { it.type == DeviceType.LOCK.name }
            val unlocked = locks.filter { !it.isLocked }
            val lockSummary = if (unlocked.isEmpty()) {
                "all ${locks.size} doors locked"
            } else {
                "${unlocked.joinToString { it.name }} unlocked"
            }
            val tempText = thermostat?.let { " Thermostat ${it.targetTemp}°F (${it.colorPreset})." }.orEmpty()
            return finish(
                "Home check: $onLights/$totalLights lights on, $onPlugs plug on, $lockSummary across ${groups.size} groups.$tempText",
                "smart_home"
            )
        }

        // 9. Smart Locks
        if ("lock" in text || "door" in text || "garage" in text) {
            val isUnlock = "unlock" in text || "open door" in text
            val locks = devices.filter { it.type == DeviceType.LOCK.name }
            val targeted = when {
                "all" in text || "every" in text || "doors" in text -> locks
                "front" in text -> locks.filter { "front" in it.name.lowercase(Locale.ROOT) }
                "garage" in text -> locks.filter { "garage" in it.name.lowercase(Locale.ROOT) }
                else -> locks.filter { text.contains(it.name.lowercase(Locale.ROOT)) }.ifEmpty { locks }
            }
            if (targeted.isNotEmpty()) {
                val updated = targeted.map { it.copy(isLocked = !isUnlock, lastUpdated = System.currentTimeMillis()) }
                val names = updated.joinToString(" & ") { it.name }
                return finish(
                    if (isUnlock) "Unlocked $names." else "Secured and locked $names.",
                    "smart_home",
                    listOf(LocalAction.UpdateDevices(updated))
                )
            }
        }

        // 10. Thermostat / Climate
        val thermostat = devices.firstOrNull { it.type == DeviceType.THERMOSTAT.name }
        if (thermostat != null && ("thermostat" in text || "temp" in text || "warmer" in text || "cooler" in text || "colder" in text || "hotter" in text || "heat" in text || "ac " in text || "degrees" in text || "eco mode" in text || "chill" in text)) {
            if ("eco" in text) {
                val updated = thermostat.copy(targetTemp = 66, colorPreset = "Eco", isOn = true, lastUpdated = System.currentTimeMillis())
                return finish("Switched thermostat to Eco mode (66°F).", "smart_home", listOf(LocalAction.UpdateDevices(listOf(updated))))
            }
            val newTemp = when {
                "warmer" in text || "hotter" in text || "increase" in text || "raise" in text || "up" in text -> {
                    val delta = Regex("by\\s+(\\d)").find(text)?.groupValues?.get(1)?.toIntOrNull() ?: 2
                    (thermostat.targetTemp + delta).coerceIn(58, 82)
                }
                "cooler" in text || "colder" in text || "decrease" in text || "lower" in text || "down" in text || "chill" in text -> {
                    val delta = Regex("by\\s+(\\d)").find(text)?.groupValues?.get(1)?.toIntOrNull() ?: 2
                    (thermostat.targetTemp - delta).coerceIn(58, 82)
                }
                else -> {
                    tempRegex.find(text)?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(58, 82)
                }
            }
            if (newTemp != null) {
                val preset = if (newTemp <= 67) "Eco" else if (newTemp >= 73) "Warm" else "Comfort"
                val updated = thermostat.copy(targetTemp = newTemp, colorPreset = preset, isOn = true, lastUpdated = System.currentTimeMillis())
                return finish(
                    "Set ${thermostat.name} to ${newTemp}°F ($preset).",
                    "smart_home",
                    listOf(LocalAction.UpdateDevices(listOf(updated)))
                )
            }
        }

        // 11. Lights / Plugs / Blinds / Fans (supports protocol filters like "turn off all Zigbee plugs")
        val turnOff = listOf("turn off", "switch off", "shut off", "power off", "close ").any { it in text } || text.endsWith(" off")
        val turnOn = listOf("turn on", "switch on", "power on", "open ").any { it in text } || text.endsWith(" on")
        val isDim = "dim" in text || "bright" in text || "set " in text || "speed" in text

        if (turnOff || turnOn || isDim || "light" in text || "lamp" in text || "blind" in text || "fan" in text || "coffee" in text || "plug" in text || "matter" in text || "zigbee" in text) {
            val protoFilter = when {
                "zigbee" in text -> "Zigbee"
                "matter" in text -> "Matter"
                "thread" in text -> "Thread"
                else -> null
            }
            val matchedByRoom = devices.filter { text.contains(it.room.lowercase(Locale.ROOT)) }
            val matchedByName = devices.filter { d ->
                val lowerName = d.name.lowercase(Locale.ROOT)
                text.contains(lowerName) || lowerName.split(" ").any { word -> word.length > 3 && word in text }
            }
            val typeFilter = when {
                "light" in text || "lamp" in text || "lights" in text -> DeviceType.LIGHT.name
                "blind" in text || "shade" in text -> DeviceType.BLINDS.name
                "fan" in text -> DeviceType.FAN.name
                "coffee" in text || "plug" in text || "outlet" in text -> DeviceType.PLUG.name
                else -> null
            }

            var targets = when {
                matchedByName.isNotEmpty() -> if (typeFilter != null) matchedByName.filter { it.type == typeFilter }.ifEmpty { matchedByName } else matchedByName
                matchedByRoom.isNotEmpty() -> if (typeFilter != null) matchedByRoom.filter { it.type == typeFilter }.ifEmpty { matchedByRoom } else matchedByRoom
                typeFilter != null -> devices.filter { it.type == typeFilter }
                protoFilter != null -> devices.filter { it.type != DeviceType.LOCK.name }
                "all" in text -> devices.filter { it.type != DeviceType.LOCK.name }
                else -> emptyList()
            }
            if (protoFilter != null) {
                targets = targets.filter { it.protocol.startsWith(protoFilter, ignoreCase = true) }
            }

            if (targets.isNotEmpty()) {
                val explicitPercent = if ("dim" in text && percentRegex.find(text) == null) {
                    30
                } else {
                    percentRegex.find(text)?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(0, 100)
                }
                val colorOverride = when {
                    "warm" in text -> "Warm"
                    "daylight" in text || "cool" in text || "white" in text -> "Daylight"
                    "cyan" in text || "blue" in text -> "Cyan"
                    "amber" in text || "orange" in text -> "Amber"
                    else -> null
                }

                val updated = targets.map { d ->
                    val nextOn = when {
                        explicitPercent != null -> explicitPercent > 0
                        turnOff -> false
                        turnOn -> true
                        isDim -> true
                        else -> d.isOn
                    }
                    val nextLevel = when {
                        explicitPercent != null -> explicitPercent
                        turnOn && d.level == 0 -> 80
                        turnOff && d.type == DeviceType.BLINDS.name -> 0
                        turnOn && d.type == DeviceType.BLINDS.name -> 100
                        else -> d.level
                    }
                    d.copy(
                        isOn = nextOn,
                        level = nextLevel,
                        colorPreset = if (d.type == DeviceType.LIGHT.name && colorOverride != null) colorOverride else d.colorPreset,
                        lastUpdated = System.currentTimeMillis()
                    )
                }
                val summary = if (updated.size == 1) {
                    val d = updated.first()
                    if (d.type == DeviceType.LIGHT.name || d.type == DeviceType.BLINDS.name || d.type == DeviceType.FAN.name) {
                        if (d.isOn) "${d.name} (${d.protocol.substringBefore(" ")}) set to ${d.level}%${if (colorOverride != null) " ($colorOverride)" else ""}."
                        else "${d.name} turned off."
                    } else {
                        "${d.name} turned ${if (d.isOn) "on" else "off"}."
                    }
                } else {
                    val actionWord = if (explicitPercent != null) "set to $explicitPercent%" else if (turnOff) "turned off" else "turned on"
                    "${updated.size}${if (protoFilter != null) " $protoFilter" else ""} devices $actionWord."
                }
                return finish(summary, "smart_home", listOf(LocalAction.UpdateDevices(updated)))
            }
        }

        return null
    }

    private fun parseAppTaskIntent(rawInput: String, lower: String): AppTaskIntent? {
        val ignoredTargets = setOf(
            "door", "doors", "front door", "garage", "garage door",
            "blind", "blinds", "shade", "shades", "curtain", "curtains",
            "window", "light", "lights", "lamp", "plug", "fan",
            "accessibility", "accessibility settings", "talkback", "vault", "home", "models", "themes"
        )

        val highImpactReason = when {
            listOf("send message", "send a message", "send text", "text ", "message ", "whatsapp message", "send email", "send an email", "email ").any { it in lower } ->
                "Sending an external message or email"
            listOf("delete file", "remove file", "modify file", "edit file", "wipe file", "erase file").any { it in lower } ->
                "Modifying or deleting files"
            listOf("pay ", "make payment", "make a payment", "send money", "transfer money", "upi ", "buy ", "order ").any { it in lower } ->
                "Making a payment or financial transaction"
            listOf("account settings", "delete account", "change password", "reset password", "sign out", "logout", "log out").any { it in lower } ->
                "Changing account or security settings"
            else -> null
        }

        val launchRegex = Regex("""\b(?:open|launch|start|run)\s+(?:the\s+|my\s+)?([a-z0-9][a-z0-9\s\-+]{1,28}?)(?:\s+(?:app|application))?(?:\s+(?:and|to)\s+(.+))?$""")
        val launchMatch = launchRegex.find(lower)
        if (launchMatch != null) {
            val candidateApp = launchMatch.groupValues[1].trim()
            val subAction = launchMatch.groupValues[2].trim()
            if (candidateApp.isBlank() || candidateApp in ignoredTargets) return null
            // Avoid intercepting "start a timer" or "start scan"
            if (candidateApp.startsWith("timer") || candidateApp.startsWith("scan") || candidateApp.startsWith("discover")) return null
            return AppTaskIntent(
                targetApp = candidateApp,
                requestedAction = if (subAction.isNotBlank()) subAction else "Open $candidateApp",
                isHighImpact = highImpactReason != null,
                highImpactReason = highImpactReason,
                isInAppSubAction = subAction.isNotBlank()
            )
        }

        if (highImpactReason != null) {
            val onAppRegex = Regex("""\b(?:on|in|with|using|via)\s+([a-z0-9][a-z0-9\s\-+]{1,22})$""")
            val targetApp = onAppRegex.find(lower)?.groupValues?.get(1)?.trim()
                ?: when {
                    "email" in lower || "gmail" in lower -> "gmail"
                    "whatsapp" in lower -> "whatsapp"
                    "message" in lower || "text" in lower -> "messages"
                    "pay" in lower || "money" in lower || "upi" in lower -> "wallet"
                    "account" in lower || "password" in lower -> "settings"
                    "file" in lower -> "files"
                    else -> "settings"
                }
            return AppTaskIntent(
                targetApp = targetApp,
                requestedAction = rawInput.trim(),
                isHighImpact = true,
                highImpactReason = highImpactReason,
                isInAppSubAction = true
            )
        }

        return null
    }
}
