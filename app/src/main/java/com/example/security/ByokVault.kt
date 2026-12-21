package com.example.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.data.AiProviderType
import com.example.data.ProviderConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Per-user encrypted local vault for BYOK API keys and provider configurations.
 * Keys are encrypted with AES-256-GCM inside the Android Keystore, never stored in
 * Firestore, never logged, and strictly partitioned by authenticated Firebase UID.
 */
class ByokVault(
    context: Context,
    private val userId: String
) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "noctis_byok_vault_${sanitizeUid(userId)}",
        Context.MODE_PRIVATE
    )

    private val _providers = MutableStateFlow<List<ProviderConfig>>(loadProviders())
    val providers: StateFlow<List<ProviderConfig>> = _providers.asStateFlow()

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val alias = "${KEY_ALIAS_PREFIX}_${sanitizeUid(userId)}"
        val existing = ks.getKey(alias, null) as? SecretKey
        if (existing != null) return existing
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encrypt(plainText: String): String {
        if (plainText.isEmpty()) return ""
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(1 + iv.size + encrypted.size)
        combined[0] = iv.size.toByte()
        System.arraycopy(iv, 0, combined, 1, iv.size)
        System.arraycopy(encrypted, 0, combined, 1 + iv.size, encrypted.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String {
        if (encoded.isBlank()) return ""
        return try {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            val ivSize = combined[0].toInt() and 0xFF
            if (ivSize < 12 || combined.size <= 1 + ivSize) return ""
            val iv = combined.copyOfRange(1, 1 + ivSize)
            val cipherText = combined.copyOfRange(1 + ivSize, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(cipherText), Charsets.UTF_8)
        } catch (_: Exception) {
            ""
        }
    }

    private fun maskKey(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.length <= 8) return "••••" + trimmed.takeLast(2)
        return trimmed.take(4) + "••••" + trimmed.takeLast(4)
    }

    fun getApiKey(providerId: String): String {
        val encrypted = prefs.getString("key_$providerId", "") ?: ""
        return decrypt(encrypted).trim()
    }

    fun saveApiKey(providerId: String, rawApiKey: String) {
        val clean = rawApiKey.trim()
        if (clean.isEmpty()) {
            prefs.edit().remove("key_$providerId").apply()
        } else {
            prefs.edit().putString("key_$providerId", encrypt(clean)).apply()
        }
        refresh()
    }

    fun upsertProvider(config: ProviderConfig, newApiKey: String? = null) {
        val list = loadRawConfigList().toMutableList()
        val updatedConfig = if (config.isDefault) {
            list.replaceAll { it.copy(isDefault = false) }
            config
        } else {
            config
        }
        val idx = list.indexOfFirst { it.id == updatedConfig.id }
        if (idx >= 0) list[idx] = updatedConfig else list.add(updatedConfig)
        saveRawConfigList(list)
        if (newApiKey != null) {
            saveApiKey(updatedConfig.id, newApiKey)
        } else {
            refresh()
        }
    }

    fun setDefaultProvider(providerId: String, modelId: String? = null) {
        val list = loadRawConfigList().map { cfg ->
            if (cfg.id == providerId) {
                cfg.copy(
                    isDefault = true,
                    enabled = true,
                    selectedModel = modelId?.takeIf { it.isNotBlank() } ?: cfg.selectedModel
                )
            } else {
                cfg.copy(isDefault = false)
            }
        }
        saveRawConfigList(list)
        refresh()
    }

    fun updateTestStatus(providerId: String, success: Boolean, status: String, latencyMs: Long) {
        val list = loadRawConfigList().map { cfg ->
            if (cfg.id == providerId) {
                cfg.copy(lastTestSuccess = success, lastTestStatus = status.take(240), lastLatencyMs = latencyMs)
            } else cfg
        }
        saveRawConfigList(list)
        refresh()
    }

    fun removeProvider(providerId: String) {
        val list = loadRawConfigList().filterNot { it.id == providerId }
        val finalList = if (list.none { it.isDefault } && list.isNotEmpty()) {
            list.mapIndexed { idx, c -> if (idx == 0) c.copy(isDefault = true) else c }
        } else list
        saveRawConfigList(finalList)
        prefs.edit().remove("key_$providerId").apply()
        refresh()
    }

    fun getDefaultProvider(): ProviderConfig? {
        val all = _providers.value
        return all.firstOrNull { it.isDefault && it.enabled }
            ?: all.firstOrNull { it.hasKey && it.enabled }
            ?: all.firstOrNull()
    }

    fun getProviderById(providerId: String): ProviderConfig? =
        _providers.value.firstOrNull { it.id == providerId }

    fun clearAll() {
        prefs.edit().clear().apply()
        refresh()
    }

    private fun refresh() {
        _providers.value = loadProviders()
    }

    private fun loadProviders(): List<ProviderConfig> {
        return loadRawConfigList().map { cfg ->
            val key = getApiKey(cfg.id)
            cfg.copy(
                hasKey = key.isNotEmpty(),
                maskedKey = maskKey(key)
            )
        }
    }

    private fun loadRawConfigList(): List<ProviderConfig> {
        val raw = prefs.getString(PREF_CONFIGS, null)
        if (raw.isNullOrBlank()) {
            val defaults = defaultProviders()
            saveRawConfigList(defaults)
            return defaults
        }
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val type = AiProviderType.byId(obj.optString("type", "openrouter"))
                    val customArr = obj.optJSONArray("customModels") ?: JSONArray()
                    val customModels = buildList {
                        for (j in 0 until customArr.length()) {
                            val m = customArr.optString(j)
                            if (m.isNotBlank()) add(m)
                        }
                    }
                    val lastSuccess = if (obj.has("lastTestSuccess") && !obj.isNull("lastTestSuccess")) {
                        obj.optBoolean("lastTestSuccess")
                    } else null
                    add(
                        ProviderConfig(
                            id = obj.getString("id"),
                            type = type,
                            label = obj.optString("label", type.displayName),
                            baseUrl = obj.optString("baseUrl", type.defaultBaseUrl),
                            selectedModel = obj.optString("selectedModel", type.defaultModels.first()),
                            customModels = customModels,
                            enabled = obj.optBoolean("enabled", true),
                            isDefault = obj.optBoolean("isDefault", false),
                            lastTestStatus = obj.optString("lastTestStatus", ""),
                            lastTestSuccess = lastSuccess,
                            lastLatencyMs = obj.optLong("lastLatencyMs", 0L)
                        )
                    )
                }
            }.ifEmpty { defaultProviders() }
        } catch (_: Exception) {
            defaultProviders()
        }
    }

    private fun saveRawConfigList(list: List<ProviderConfig>) {
        val arr = JSONArray()
        list.forEach { cfg ->
            val obj = JSONObject().apply {
                put("id", cfg.id)
                put("type", cfg.type.id)
                put("label", cfg.label)
                put("baseUrl", cfg.baseUrl)
                put("selectedModel", cfg.selectedModel)
                put("customModels", JSONArray(cfg.customModels))
                put("enabled", cfg.enabled)
                put("isDefault", cfg.isDefault)
                put("lastTestStatus", cfg.lastTestStatus)
                if (cfg.lastTestSuccess != null) put("lastTestSuccess", cfg.lastTestSuccess)
                put("lastLatencyMs", cfg.lastLatencyMs)
            }
            arr.put(obj)
        }
        prefs.edit().putString(PREF_CONFIGS, arr.toString()).apply()
    }

    private fun defaultProviders(): List<ProviderConfig> = listOf(
        ProviderConfig(
            id = "openrouter",
            type = AiProviderType.OPENROUTER,
            label = "OpenRouter",
            baseUrl = AiProviderType.OPENROUTER.defaultBaseUrl,
            selectedModel = AiProviderType.OPENROUTER.defaultModels.first(),
            enabled = true,
            isDefault = true
        ),
        ProviderConfig(
            id = "openai",
            type = AiProviderType.OPENAI,
            label = "OpenAI",
            baseUrl = AiProviderType.OPENAI.defaultBaseUrl,
            selectedModel = "gpt-4.1-mini",
            enabled = true
        ),
        ProviderConfig(
            id = "gemini",
            type = AiProviderType.GEMINI,
            label = "Google Gemini",
            baseUrl = AiProviderType.GEMINI.defaultBaseUrl,
            selectedModel = "gemini-2.5-flash",
            enabled = true
        ),
        ProviderConfig(
            id = "deepseek",
            type = AiProviderType.DEEPSEEK,
            label = "DeepSeek",
            baseUrl = AiProviderType.DEEPSEEK.defaultBaseUrl,
            selectedModel = "deepseek-chat",
            enabled = true
        ),
        ProviderConfig(
            id = "anthropic",
            type = AiProviderType.ANTHROPIC,
            label = "Anthropic Claude",
            baseUrl = AiProviderType.ANTHROPIC.defaultBaseUrl,
            selectedModel = "claude-3-7-sonnet-20250219",
            enabled = true
        )
    )

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS_PREFIX = "noctis_byok_aes"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val PREF_CONFIGS = "provider_configs_v1"

        private fun sanitizeUid(uid: String): String =
            uid.replace(Regex("[^a-zA-Z0-9_]"), "_").take(36).ifBlank { "default" }
    }
}
