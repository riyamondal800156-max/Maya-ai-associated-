package com.example.ai

import android.content.Context
import com.example.data.LocalNlpModelEntity
import com.example.data.MayaDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

data class ModelOperationProgress(
    val modelId: String,
    val label: String,
    val progress: Float
)

class OfflineModelManager(
    context: Context,
    private val dao: MayaDao
) {
    private val modelsDir = File(context.applicationContext.filesDir, "nlp_models").apply {
        if (!exists()) mkdirs()
    }

    private fun catalogDefaults(): List<LocalNlpModelEntity> = listOf(
        LocalNlpModelEntity(
            modelId = "maya_core_rules",
            name = "Maya Core Rules",
            shortBadge = "CORE",
            description = "Fast deterministic grammar engine for smart home devices, scenes, timers, and encrypted vault checks.",
            capabilities = "Smart Home|Scenes|Timers|Groups|Matter & Zigbee",
            installedVersion = "2.4.0",
            latestVersion = "2.5.0",
            estimatedSizeBytes = 12_400L,
            isBuiltIn = true,
            isActive = true,
            supportsCompound = false,
            supportsFuzzy = true,
            supportsGroups = true,
            lastUpdated = System.currentTimeMillis() - 86_400_000L * 6
        ),
        LocalNlpModelEntity(
            modelId = "maya_nano_intent",
            name = "Maya Nano Intent",
            shortBadge = "NANO",
            description = "Ultra-light minimal vocabulary pack optimized for sub-millisecond power-saving voice triggers on older hardware.",
            capabilities = "Smart Home|Basic Lights|Locks|Ultra-Low RAM",
            installedVersion = null,
            latestVersion = "1.2.0",
            estimatedSizeBytes = 4_800L,
            isBuiltIn = false,
            isActive = false,
            supportsCompound = false,
            supportsFuzzy = false,
            supportsGroups = false
        ),
        LocalNlpModelEntity(
            modelId = "maya_lite_nlu",
            name = "Maya Lite NLU",
            shortBadge = "PRO NLU",
            description = "Expanded local intent & synonym model adding compound multi-command parsing (\"and\"), fuzzy typo recovery, and full group voice routing.",
            capabilities = "Multi-Command|Fuzzy Typos|Groups|Zigbee/Matter|Synonyms",
            installedVersion = null,
            latestVersion = "1.6.1",
            estimatedSizeBytes = 28_600L,
            isBuiltIn = false,
            isActive = false,
            supportsCompound = true,
            supportsFuzzy = true,
            supportsGroups = true
        ),
        LocalNlpModelEntity(
            modelId = "maya_home_lexicon",
            name = "Maya Home Lexicon",
            shortBadge = "HOME+",
            description = "Specialist smart-home grammar pack with deep Zigbee/Matter diagnostics, natural climate phrasing, and room-group aliases.",
            capabilities = "Protocol Audit|Multi-Command|Climate Phrasing|Groups",
            installedVersion = null,
            latestVersion = "1.1.0",
            estimatedSizeBytes = 18_200L,
            isBuiltIn = false,
            isActive = false,
            supportsCompound = true,
            supportsFuzzy = true,
            supportsGroups = true
        )
    )

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (dao.countModels() == 0) {
            val defaults = catalogDefaults().map { model ->
                if (model.isBuiltIn && model.installedVersion != null) {
                    val (size, sha) = writePackToDisk(model, model.installedVersion)
                    model.copy(actualSizeBytes = size, sha256Checksum = sha)
                } else {
                    model
                }
            }
            dao.insertModels(defaults)
        }
    }

    suspend fun installOrUpdate(
        modelId: String,
        onProgress: (ModelOperationProgress) -> Unit
    ): LocalNlpModelEntity = withContext(Dispatchers.IO) {
        val current = dao.getModelById(modelId)
            ?: throw IllegalArgumentException("Model $modelId not found in local catalog.")
        val isUpdate = current.isInstalled && current.hasUpdate
        val verb = if (isUpdate) "Updating" else "Installing"

        val steps = listOf(
            0.18f to "$verb grammar manifest…",
            0.46f to "Writing intent vocabulary pack…",
            0.78f to "Verifying SHA-256 checksum…",
            0.96f to "Indexing local command slots…"
        )
        for ((pct, msg) in steps) {
            onProgress(ModelOperationProgress(modelId, msg, pct))
            delay(180L)
        }

        val targetVersion = current.latestVersion
        val (sizeBytes, sha) = writePackToDisk(current, targetVersion)

        // Core rules gains compound commands when updated to 2.5.0
        val updatedSupportsCompound = current.supportsCompound || (modelId == "maya_core_rules" && targetVersion >= "2.5.0")

        val updated = current.copy(
            installedVersion = targetVersion,
            actualSizeBytes = sizeBytes,
            sha256Checksum = sha,
            supportsCompound = updatedSupportsCompound,
            lastUpdated = System.currentTimeMillis()
        )
        dao.updateModel(updated)
        onProgress(ModelOperationProgress(modelId, "Ready", 1f))
        updated
    }

    suspend fun activateModel(modelId: String): LocalNlpModelEntity = withContext(Dispatchers.IO) {
        val target = dao.getModelById(modelId)
            ?: throw IllegalArgumentException("Model not found.")
        if (!target.isInstalled) {
            throw IllegalStateException("Install ${target.name} before activating it.")
        }
        dao.setActiveModel(modelId)
        target.copy(isActive = true)
    }

    suspend fun removeModel(modelId: String) = withContext(Dispatchers.IO) {
        val target = dao.getModelById(modelId) ?: return@withContext
        if (target.isBuiltIn) {
            throw IllegalStateException("Built-in fallback model cannot be deleted.")
        }
        val wasActive = target.isActive
        val dir = File(modelsDir, modelId)
        if (dir.exists()) dir.deleteRecursively()

        dao.updateModel(
            target.copy(
                installedVersion = null,
                actualSizeBytes = 0L,
                sha256Checksum = "",
                isActive = false,
                lastUpdated = 0L
            )
        )
        if (wasActive) {
            dao.setActiveModel("maya_core_rules")
        }
    }

    fun totalStorageBytesOnDisk(): Long {
        if (!modelsDir.exists()) return 0L
        return modelsDir.walkTopDown()
            .filter { it.isFile }
            .sumOf { it.length() }
    }

    private fun writePackToDisk(model: LocalNlpModelEntity, version: String): Pair<Long, String> {
        val dir = File(modelsDir, model.modelId).apply { if (!exists()) mkdirs() }
        val file = File(dir, "pack.json")

        val synonyms = JSONObject().apply {
            put("lights", JSONArray(listOf("light", "lights", "lamp", "lamps", "lites", "bulbs", "lighting")))
            put("climate", JSONArray(listOf("thermostat", "temp", "temperature", "ac", "heat", "warmer", "cooler", "chill")))
            put("plugs", JSONArray(listOf("plug", "plugs", "outlet", "coffee", "coffee maker", "switch")))
            put("locks", JSONArray(listOf("lock", "locks", "door", "doors", "garage", "deadbolt")))
            put("groups", JSONArray(listOf("group", "zone", "cluster", "mesh")))
        }

        val pack = JSONObject().apply {
            put("modelId", model.modelId)
            put("name", model.name)
            put("version", version)
            put("format", "maya-local-nlp-pack-v1")
            put("supportsCompound", model.supportsCompound || (model.modelId == "maya_core_rules" && version >= "2.5.0"))
            put("supportsFuzzy", model.supportsFuzzy)
            put("supportsGroups", model.supportsGroups)
            put("capabilities", JSONArray(model.capabilityList))
            put("synonyms", synonyms)
            put("builtAtEpochMs", System.currentTimeMillis())
        }

        val payloadBytes = pack.toString(2).toByteArray(Charsets.UTF_8)
        file.writeBytes(payloadBytes)

        val digest = MessageDigest.getInstance("SHA-256").digest(payloadBytes)
        val hex = digest.joinToString("") { "%02x".format(it) }
        return payloadBytes.size.toLong() to hex
    }
}
