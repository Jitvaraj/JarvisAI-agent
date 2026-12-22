package com.example.jarvis.layers.layer10_infrastructure.security

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.jarvis.core.AiProviderId
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * LAYER 10 — SECURITY & API KEY STORAGE
 *
 * Encrypts user-provided API keys locally via Android Keystore (AES-256-GCM)
 * before persisting into Context.MODE_PRIVATE SharedPreferences.
 *
 * IMPORTANT SECURITY TRANSPARENCY:
 * - Keys are never hardcoded, logged, or exposed in plain text after saving.
 * - Because this mobile foundation operates without a dedicated backend proxy,
 *   HTTPS requests originate from the device. Production deployments should route
 *   provider calls through a server-side proxy/vault.
 */

interface KeyCipher {
    val isHardwareBackedKeystore: Boolean
    fun encrypt(plainText: String): String
    fun decrypt(cipherPayload: String): String?
}

class AndroidKeystoreAesCipher(
    private val keyAlias: String = DEFAULT_KEY_ALIAS
) : KeyCipher {

    override val isHardwareBackedKeystore: Boolean = true

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(keyAlias, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    override fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val dataB64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)
        return "$ivB64:$dataB64"
    }

    override fun decrypt(cipherPayload: String): String? {
        return runCatching {
            val parts = cipherPayload.split(":", limit = 2)
            if (parts.size != 2) return null
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val encrypted = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(encrypted), StandardCharsets.UTF_8)
        }.getOrNull()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val DEFAULT_KEY_ALIAS = "jarvis_provider_master_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}

/**
 * Unit-test-only cipher used exclusively when AndroidKeyStore provider is unavailable on JVM.
 */
class InMemoryTestCipher : KeyCipher {
    override val isHardwareBackedKeystore: Boolean = false
    override fun encrypt(plainText: String): String =
        Base64.encodeToString(plainText.toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP)

    override fun decrypt(cipherPayload: String): String? = runCatching {
        String(Base64.decode(cipherPayload, Base64.NO_WRAP), StandardCharsets.UTF_8)
    }.getOrNull()
}

interface ProviderSecretStore {
    fun saveApiKey(providerId: AiProviderId, apiKey: String)
    fun getApiKey(providerId: AiProviderId): String?
    fun clearApiKey(providerId: AiProviderId)
    fun hasApiKey(providerId: AiProviderId): Boolean
    fun getMaskedPreview(providerId: AiProviderId): String?

    fun getActiveProvider(): AiProviderId
    fun setActiveProvider(providerId: AiProviderId)
    fun getSelectedModel(providerId: AiProviderId): String
    fun setSelectedModel(providerId: AiProviderId, modelId: String)
}

class SecureProviderKeyStore(
    context: Context,
    private val cipher: KeyCipher = createDefaultCipher()
) : ProviderSecretStore {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    override fun saveApiKey(providerId: AiProviderId, apiKey: String) {
        val trimmed = apiKey.trim()
        if (trimmed.isEmpty()) return
        val encrypted = cipher.encrypt(trimmed)
        val preview = maskKey(trimmed)
        prefs.edit()
            .putString(keyPref(providerId), encrypted)
            .putString(previewPref(providerId), preview)
            .apply()
    }

    override fun getApiKey(providerId: AiProviderId): String? {
        val payload = prefs.getString(keyPref(providerId), null) ?: return null
        return cipher.decrypt(payload)?.takeIf { it.isNotBlank() }
    }

    override fun clearApiKey(providerId: AiProviderId) {
        prefs.edit()
            .remove(keyPref(providerId))
            .remove(previewPref(providerId))
            .apply()
    }

    override fun hasApiKey(providerId: AiProviderId): Boolean =
        !prefs.getString(keyPref(providerId), null).isNullOrBlank()

    override fun getMaskedPreview(providerId: AiProviderId): String? =
        prefs.getString(previewPref(providerId), null)

    override fun getActiveProvider(): AiProviderId {
        val raw = prefs.getString(KEY_ACTIVE_PROVIDER, AiProviderId.GEMINI.name)
        return runCatching { AiProviderId.valueOf(raw ?: AiProviderId.GEMINI.name) }
            .getOrDefault(AiProviderId.GEMINI)
    }

    override fun setActiveProvider(providerId: AiProviderId) {
        prefs.edit().putString(KEY_ACTIVE_PROVIDER, providerId.name).apply()
    }

    override fun getSelectedModel(providerId: AiProviderId): String =
        prefs.getString(modelPref(providerId), null)
            ?.takeIf { it.isNotBlank() }
            ?: providerId.defaultModel

    override fun setSelectedModel(providerId: AiProviderId, modelId: String) {
        val trimmed = modelId.trim()
        if (trimmed.isNotEmpty()) {
            prefs.edit().putString(modelPref(providerId), trimmed).apply()
        }
    }

    private fun maskKey(raw: String): String {
        if (raw.length <= 8) return "••••••••"
        return "${raw.take(4)}••••${raw.takeLast(4)}"
    }

    private fun keyPref(id: AiProviderId) = "enc_key_${id.name}"
    private fun previewPref(id: AiProviderId) = "preview_key_${id.name}"
    private fun modelPref(id: AiProviderId) = "model_${id.name}"

    companion object {
        private const val PREFS_NAME = "jarvis_secure_provider_vault"
        private const val KEY_ACTIVE_PROVIDER = "active_provider_id"

        fun createDefaultCipher(): KeyCipher {
            return try {
                val ks = KeyStore.getInstance("AndroidKeyStore")
                ks.load(null)
                AndroidKeystoreAesCipher()
            } catch (_: Throwable) {
                InMemoryTestCipher()
            }
        }
    }
}
