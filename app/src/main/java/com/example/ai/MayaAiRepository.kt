package com.example.ai

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "MayaAiRepository"
private const val MODEL_PRIMARY = "gemini-4-hydrogen"
private const val MODEL_BACKUP = "gemini-3.5-flash-lite"
private const val PRIMARY_BUDGET_MS = 25_000L
private const val BACKUP_BUDGET_MS = 35_000L

data class AiStreamResult(
    val fullText: String,
    val modelUsed: String,
    val latencyMs: Long
)

interface MayaAiRepository {
    fun isCloudConfigured(): Boolean
    suspend fun streamReply(
        userPrompt: String,
        history: List<Pair<String, String>>,
        homeContext: String,
        systemInstruction: String,
        onPartial: (String) -> Unit
    ): AiStreamResult
}

class FirebaseMayaAiRepository(private val appContext: Context) : MayaAiRepository {

    private val modelCache = mutableMapOf<Pair<String, String>, GenerativeModel>()

    private fun getOrBuildModel(name: String, level: ThinkingLevel, instruction: String): GenerativeModel {
        val key = name to instruction
        return synchronized(modelCache) {
            modelCache.getOrPut(key) {
                Firebase.ai.generativeModel(
                    modelName = name,
                    generationConfig = generationConfig {
                        thinkingConfig = thinkingConfig {
                            thinkingLevel = level
                        }
                    },
                    systemInstruction = content { text(instruction) }
                )
            }
        }
    }

    override fun isCloudConfigured(): Boolean = runCatching {
        FirebaseApp.getApps(appContext).isNotEmpty()
    }.getOrDefault(false)

    private fun canRetryOnBackup(error: Exception): Boolean {
        if (error is RequestTimeoutException || error is QuotaExceededException) return true
        if (error is ServerException) {
            val lower = error.message.orEmpty().lowercase()
            val blocked = lower.contains("app check") ||
                lower.contains("400") || lower.contains("401") || lower.contains("403")
            if (blocked) return false
            return lower.contains("429") || lower.contains("503") || lower.contains("504") ||
                lower.contains("unavailable") || lower.contains("overloaded") ||
                lower.contains("quota") || lower.contains("rate limit") ||
                lower.contains("deadline") || lower.contains("resource_exhausted")
        }
        return false
    }

    private suspend fun <T> executeWithFailover(
        systemInstruction: String,
        action: suspend (GenerativeModel, String) -> T
    ): T {
        val primary = getOrBuildModel(MODEL_PRIMARY, ThinkingLevel.LOW, systemInstruction)
        try {
            return withTimeout(PRIMARY_BUDGET_MS) { action(primary, MODEL_PRIMARY) }
        } catch (timeout: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model exceeded ${PRIMARY_BUDGET_MS}ms; switching to backup", timeout)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            if (!canRetryOnBackup(error)) throw error
            Log.w(TAG, "Primary model transient failure; switching to backup", error)
        }
        val backup = getOrBuildModel(MODEL_BACKUP, ThinkingLevel.MINIMAL, systemInstruction)
        return withTimeout(BACKUP_BUDGET_MS) { action(backup, MODEL_BACKUP) }
    }

    override suspend fun streamReply(
        userPrompt: String,
        history: List<Pair<String, String>>,
        homeContext: String,
        systemInstruction: String,
        onPartial: (String) -> Unit
    ): AiStreamResult {
        if (!isCloudConfigured()) {
            throw IllegalStateException(
                "Cloud AI requires Firebase AI Logic provisioning (google-services.json not found). Offline voice recognition and local smart home commands remain active."
            )
        }
        val startedAt = System.currentTimeMillis()
        val turns = history.takeLast(8).map { (role, message) ->
            content(if (role == "user") "user" else "model") { text(message) }
        }
        val fullPrompt = "Home state: $homeContext\nUser query: $userPrompt"

        val (reply, usedModel) = executeWithFailover(systemInstruction) { model, modelId ->
            val session = model.startChat(history = turns)
            val collected = StringBuilder()
            session.sendMessageStream(fullPrompt).collect { chunk ->
                val piece = chunk.text
                if (!piece.isNullOrEmpty()) {
                    collected.append(piece)
                    onPartial(collected.toString())
                }
            }
            collected.toString().trim() to modelId
        }

        if (reply.isBlank()) {
            throw IllegalStateException("The AI model returned an empty reply.")
        }
        val elapsedMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
        return AiStreamResult(
            fullText = reply,
            modelUsed = if (usedModel == MODEL_PRIMARY) "GEMINI" else "GEMINI LITE",
            latencyMs = elapsedMs
        )
    }
}
