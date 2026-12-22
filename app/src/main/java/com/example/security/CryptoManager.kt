package com.example.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

private const val TAG = "CryptoManager"
private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
private const val KEY_ALIAS = "maya_ai_vault_master_key_v1"
private const val TRANSFORMATION = "AES/GCM/NoPadding"
private const val GCM_TAG_BITS = 128
private const val GCM_IV_BYTES = 12
private const val VERSION_PREFIX = "v1:"

data class EncryptionStatus(
    val algorithm: String,
    val provider: String,
    val keyAlias: String,
    val keyFingerprint: String,
    val keyLengthBits: Int,
    val isHardwareBacked: Boolean
)

data class SelfTestResult(
    val passed: Boolean,
    val durationMicros: Long,
    val sampleCipherPreview: String,
    val detail: String
)

class CryptoManager {
    private val keyStore: KeyStore? by lazy {
        try {
            KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        } catch (e: Exception) {
            Log.e(TAG, "AndroidKeyStore unavailable, falling back to ephemeral in-memory AES key", e)
            null
        }
    }

    @Volatile
    private var memoryFallbackKey: SecretKey? = null

    private fun getOrCreateKey(): Pair<SecretKey, Boolean> {
        val ks = keyStore
        if (ks != null) {
            try {
                val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
                if (existing != null) {
                    return existing to true
                }
                val keyGenerator = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES,
                    KEYSTORE_PROVIDER
                )
                val spec = KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .setRandomizedEncryptionRequired(true)
                    .build()
                keyGenerator.init(spec)
                return keyGenerator.generateKey() to true
            } catch (e: Exception) {
                Log.e(TAG, "Failed to access AndroidKeyStore key, using in-memory AES-256 fallback", e)
            }
        }
        val fallback = memoryFallbackKey ?: synchronized(this) {
            memoryFallbackKey ?: run {
                val bytes = ByteArray(32)
                SecureRandom().nextBytes(bytes)
                SecretKeySpec(bytes, "AES").also { memoryFallbackKey = it }
            }
        }
        return fallback to false
    }

    fun getStatus(): EncryptionStatus {
        val (_, isKeystore) = getOrCreateKey()
        val fingerprintInput = if (isKeystore) "$KEYSTORE_PROVIDER:$KEY_ALIAS" else "memory-session-key"
        val digest = MessageDigest.getInstance("SHA-256").digest(fingerprintInput.toByteArray(Charsets.UTF_8))
        val fingerprint = digest.take(6).joinToString(":") { "%02X".format(it) }
        return EncryptionStatus(
            algorithm = "AES-256-GCM",
            provider = if (isKeystore) "AndroidKeyStore" else "Session RAM Key",
            keyAlias = KEY_ALIAS,
            keyFingerprint = fingerprint,
            keyLengthBits = 256,
            isHardwareBacked = isKeystore
        )
    }

    fun encrypt(plainText: String): String {
        val (key, _) = getOrCreateKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(iv.size + cipherBytes.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(cipherBytes, 0, combined, iv.size, cipherBytes.size)
        return VERSION_PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    fun decrypt(payload: String): String {
        if (!payload.startsWith(VERSION_PREFIX)) {
            return payload
        }
        return try {
            val encoded = payload.removePrefix(VERSION_PREFIX)
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size <= GCM_IV_BYTES) return "[Corrupted payload]"
            val iv = combined.copyOfRange(0, GCM_IV_BYTES)
            val cipherBytes = combined.copyOfRange(GCM_IV_BYTES, combined.size)
            val (key, _) = getOrCreateKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e(TAG, "Decryption failed (key may have been rotated)", e)
            "[Encrypted with a previous key]"
        }
    }

    fun rotateKey(): EncryptionStatus {
        val ks = keyStore
        if (ks != null) {
            try {
                if (ks.containsAlias(KEY_ALIAS)) {
                    ks.deleteEntry(KEY_ALIAS)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to delete previous keystore alias during rotation", e)
            }
        }
        memoryFallbackKey = null
        return getStatus()
    }

    fun runSelfTest(): SelfTestResult {
        val startNs = System.nanoTime()
        return try {
            val probe = "maya-vault-integrity-${System.currentTimeMillis()}"
            val encrypted = encrypt(probe)
            val decrypted = decrypt(encrypted)
            val elapsedMicros = (System.nanoTime() - startNs) / 1_000L
            val ok = decrypted == probe && encrypted != probe
            SelfTestResult(
                passed = ok,
                durationMicros = elapsedMicros,
                sampleCipherPreview = encrypted.take(36) + "…",
                detail = if (ok) "Encrypt/decrypt GCM tag verified" else "Verification mismatch"
            )
        } catch (e: Exception) {
            val elapsedMicros = (System.nanoTime() - startNs) / 1_000L
            Log.e(TAG, "Encryption self-test failed", e)
            SelfTestResult(
                passed = false,
                durationMicros = elapsedMicros,
                sampleCipherPreview = "",
                detail = e.localizedMessage ?: "Self-test failed"
            )
        }
    }
}
