package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "encrypted_messages")
data class EncryptedMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // "user" | "assistant" | "system_error"
    val encryptedContent: String,
    val isOfflineProcessed: Boolean,
    val latencyMs: Long,
    val engineLabel: String, // "LOCAL" | "GEMINI" | "SYSTEM"
    val commandCategory: String, // "smart_home" | "timer" | "query" | "chat" | "utility" | "error"
    val timestamp: Long = System.currentTimeMillis()
)

enum class DeviceType(val label: String) {
    LIGHT("Light"),
    THERMOSTAT("Thermostat"),
    LOCK("Smart Lock"),
    PLUG("Smart Plug"),
    FAN("Fan"),
    BLINDS("Blinds")
}

@Entity(tableName = "smart_devices")
data class SmartDeviceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val room: String,
    val type: String, // DeviceType.name
    val isOn: Boolean,
    val level: Int, // 0..100 for light brightness / fan speed / blinds openness
    val targetTemp: Int = 70, // Fahrenheit for thermostat
    val colorPreset: String = "Warm", // Warm | Daylight | Cyan | Amber
    val isLocked: Boolean = true, // for LOCK type
    val protocol: String = "Matter Local", // "Matter Local" | "Zigbee Local" | "Thread Local"
    val nodeAddress: String = "0x0001", // Matter Node ID or Zigbee IEEE short address
    val firmwareVersion: String = "1.4.2",
    val signalDbm: Int = -54,
    val isReachable: Boolean = true,
    val lastUpdated: Long = System.currentTimeMillis()
)

@Entity(tableName = "smart_groups")
data class DeviceGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val room: String,
    val protocolSummary: String,
    val deviceIdsCsv: String, // comma-separated SmartDeviceEntity IDs
    val iconName: String = "hub"
) {
    val deviceIds: Set<Long>
        get() = deviceIdsCsv.split(",")
            .mapNotNull { it.trim().toLongOrNull() }
            .toSet()
}

@Entity(tableName = "smart_scenes")
data class SceneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val subtitle: String,
    val iconName: String,
    val actionSummary: String,
    val lastTriggered: Long = 0L
)

@Entity(tableName = "local_nlp_models")
data class LocalNlpModelEntity(
    @PrimaryKey val modelId: String,
    val name: String,
    val shortBadge: String, // e.g., "NANO", "CORE", "PRO", "SPEECH"
    val description: String,
    val capabilities: String, // pipe-separated capability tags
    val installedVersion: String?, // null when not downloaded yet
    val latestVersion: String,
    val estimatedSizeBytes: Long,
    val actualSizeBytes: Long = 0L,
    val sha256Checksum: String = "",
    val isBuiltIn: Boolean = false,
    val isActive: Boolean = false,
    val supportsCompound: Boolean = false,
    val supportsFuzzy: Boolean = false,
    val supportsGroups: Boolean = false,
    val lastUpdated: Long = 0L
) {
    val isInstalled: Boolean get() = installedVersion != null
    val hasUpdate: Boolean get() = installedVersion != null && installedVersion != latestVersion
    val capabilityList: List<String> get() = capabilities.split("|").filter { it.isNotBlank() }
}

data class ChatMessage(
    val id: Long,
    val role: String,
    val text: String,
    val cipherPreview: String,
    val isOfflineProcessed: Boolean,
    val latencyMs: Long,
    val engineLabel: String,
    val commandCategory: String,
    val timestamp: Long
)

@Entity(tableName = "custom_commands")
data class CustomCommandEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val triggerPhrase: String,
    val actionType: String, // "REPLY" | "SCENE" | "OPEN_APP"
    val actionTarget: String,
    val createdAt: Long = System.currentTimeMillis()
)
