package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MayaDao {
    // Encrypted Messages
    @Query("SELECT * FROM encrypted_messages ORDER BY timestamp ASC")
    fun observeMessages(): Flow<List<EncryptedMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: EncryptedMessageEntity): Long

    @Query("DELETE FROM encrypted_messages")
    suspend fun clearAllMessages()

    // Smart Devices
    @Query("SELECT * FROM smart_devices ORDER BY room ASC, name ASC")
    fun observeDevices(): Flow<List<SmartDeviceEntity>>

    @Query("SELECT * FROM smart_devices")
    suspend fun getAllDevicesOnce(): List<SmartDeviceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDevice(device: SmartDeviceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDevices(devices: List<SmartDeviceEntity>)

    @Update
    suspend fun updateDevice(device: SmartDeviceEntity)

    @Query("DELETE FROM smart_devices WHERE id = :id")
    suspend fun deleteDeviceById(id: Long)

    @Query("SELECT COUNT(*) FROM smart_devices")
    suspend fun countDevices(): Int

    // Smart Device Groups
    @Query("SELECT * FROM smart_groups ORDER BY name ASC")
    fun observeGroups(): Flow<List<DeviceGroupEntity>>

    @Query("SELECT * FROM smart_groups")
    suspend fun getAllGroupsOnce(): List<DeviceGroupEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroup(group: DeviceGroupEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroups(groups: List<DeviceGroupEntity>)

    @Update
    suspend fun updateGroup(group: DeviceGroupEntity)

    @Query("DELETE FROM smart_groups WHERE id = :id")
    suspend fun deleteGroupById(id: Long)

    @Query("SELECT COUNT(*) FROM smart_groups")
    suspend fun countGroups(): Int

    // Scenes
    @Query("SELECT * FROM smart_scenes ORDER BY id ASC")
    fun observeScenes(): Flow<List<SceneEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScenes(scenes: List<SceneEntity>)

    @Query("UPDATE smart_scenes SET lastTriggered = :timestamp WHERE id = :sceneId")
    suspend fun markSceneTriggered(sceneId: Long, timestamp: Long)

    // Offline Local NLP Models
    @Query("SELECT * FROM local_nlp_models ORDER BY isActive DESC, isBuiltIn DESC, estimatedSizeBytes ASC")
    fun observeModels(): Flow<List<LocalNlpModelEntity>>

    @Query("SELECT * FROM local_nlp_models")
    suspend fun getAllModelsOnce(): List<LocalNlpModelEntity>

    @Query("SELECT * FROM local_nlp_models WHERE modelId = :modelId LIMIT 1")
    suspend fun getModelById(modelId: String): LocalNlpModelEntity?

    @Query("SELECT * FROM local_nlp_models WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveModelOnce(): LocalNlpModelEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertModels(models: List<LocalNlpModelEntity>)

    @Update
    suspend fun updateModel(model: LocalNlpModelEntity)

    @Query("UPDATE local_nlp_models SET isActive = CASE WHEN modelId = :activeId THEN 1 ELSE 0 END")
    suspend fun setActiveModel(activeId: String)

    @Query("SELECT COUNT(*) FROM local_nlp_models")
    suspend fun countModels(): Int

    // Custom Voice Commands / Shortcuts
    @Query("SELECT * FROM custom_commands ORDER BY triggerPhrase ASC")
    fun observeCustomCommands(): Flow<List<CustomCommandEntity>>

    @Query("SELECT * FROM custom_commands")
    suspend fun getCustomCommandsOnce(): List<CustomCommandEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomCommand(command: CustomCommandEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomCommands(commands: List<CustomCommandEntity>)

    @Query("DELETE FROM custom_commands WHERE id = :id")
    suspend fun deleteCustomCommandById(id: Long)

    @Query("SELECT COUNT(*) FROM custom_commands")
    suspend fun countCustomCommands(): Int
}
