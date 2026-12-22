package com.example.jarvis.layers.layer10_infrastructure.providers

import com.example.jarvis.core.ActivityCategory
import com.example.jarvis.core.ActivityEvent
import com.example.jarvis.core.AiProviderId
import com.example.jarvis.core.ChatMessage
import com.example.jarvis.core.MessageRole
import com.example.jarvis.core.ProviderConnectionState
import com.example.jarvis.core.ProviderProfileUi
import com.example.jarvis.layers.layer03_agent.ActiveProviderDescriptor
import com.example.jarvis.layers.layer03_agent.AgentObservabilitySink
import com.example.jarvis.layers.layer03_agent.AiProviderGateway
import com.example.jarvis.layers.layer03_agent.ProviderStreamChunk
import com.example.jarvis.layers.layer10_infrastructure.security.ProviderSecretStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * LAYER 10 — EXTENSIBLE AI PROVIDER ADAPTERS
 *
 * Supports:
 *  - Google Gemini (Generative Language REST + SSE)
 *  - OpenAI (Chat Completions REST + SSE)
 *  - Groq (OpenAI-compatible REST + SSE)
 *  - OpenRouter (OpenAI-compatible REST + SSE)
 *
 * Security invariant: API keys are injected only into outbound Authorization / x-goog-api-key
 * HTTPS headers at request time and are NEVER logged or stored in plain text.
 */

sealed interface ConnectionTestResult {
    data class Success(val message: String) : ConnectionTestResult
    data class AuthFailure(val message: String) : ConnectionTestResult
    data class NetworkFailure(val message: String) : ConnectionTestResult
}

interface AiProviderAdapter {
    val providerId: AiProviderId
    suspend fun testConnection(apiKey: String, modelId: String): ConnectionTestResult
    fun streamChat(
        apiKey: String,
        modelId: String,
        systemPrompt: String,
        history: List<ChatMessage>,
        userPrompt: String
    ): Flow<ProviderStreamChunk>
}

class GeminiProviderAdapter(
    private val httpClient: OkHttpClient
) : AiProviderAdapter {

    override val providerId: AiProviderId = AiProviderId.GEMINI

    override suspend fun testConnection(apiKey: String, modelId: String): ConnectionTestResult =
        withContext(Dispatchers.IO) {
            val cleanModel = modelId.removePrefix("models/")
            val url = "${providerId.endpointBaseUrl}/models/$cleanModel"
            val request = Request.Builder()
                .url(url)
                .get()
                .addHeader("x-goog-api-key", apiKey)
                .build()

            try {
                httpClient.newCall(request).execute().use { response ->
                    val bodyStr = response.body?.string().orEmpty()
                    when {
                        response.isSuccessful ->
                            ConnectionTestResult.Success("Gemini model '$cleanModel' reachable.")
                        response.code in listOf(400, 401, 403) ->
                            ConnectionTestResult.AuthFailure(
                                extractApiError(bodyStr, "HTTP ${response.code}: Invalid or unauthorized Gemini API key.")
                            )
                        response.code == 404 ->
                            ConnectionTestResult.AuthFailure(
                                "Model '$cleanModel' not found (HTTP 404). Verify model ID."
                            )
                        else ->
                            ConnectionTestResult.NetworkFailure(
                                extractApiError(bodyStr, "Gemini HTTP ${response.code}")
                            )
                    }
                }
            } catch (e: IOException) {
                ConnectionTestResult.NetworkFailure(e.localizedMessage ?: "Network error contacting Gemini.")
            }
        }

    override fun streamChat(
        apiKey: String,
        modelId: String,
        systemPrompt: String,
        history: List<ChatMessage>,
        userPrompt: String
    ): Flow<ProviderStreamChunk> = flow {
        val cleanModel = modelId.removePrefix("models/")
        val url = "${providerId.endpointBaseUrl}/models/$cleanModel:streamGenerateContent?alt=sse"

        val contents = JSONArray()
        history.forEach { msg ->
            if (msg.role == MessageRole.USER || msg.role == MessageRole.JARVIS) {
                val role = if (msg.role == MessageRole.USER) "user" else "model"
                contents.put(
                    JSONObject().apply {
                        put("role", role)
                        put("parts", JSONArray().put(JSONObject().put("text", msg.content)))
                    }
                )
            }
        }
        // Ensure latest user prompt is included if not already trailing
        if (history.lastOrNull()?.let { it.role == MessageRole.USER && it.content == userPrompt } != true) {
            contents.put(
                JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
                }
            )
        }

        val payload = JSONObject().apply {
            if (systemPrompt.isNotBlank()) {
                put(
                    "system_instruction",
                    JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
                )
            }
            put("contents", contents)
            put("generationConfig", JSONObject().put("temperature", 0.7))
        }

        val request = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .addHeader("x-goog-api-key", apiKey)
            .addHeader("Accept", "text/event-stream")
            .build()

        val fullBuffer = StringBuilder()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val errorBody = response.body?.string().orEmpty()
                throw IOException(extractApiError(errorBody, "Gemini HTTP ${response.code}"))
            }

            val source = response.body?.source()
                ?: throw IOException("Empty response stream from Gemini.")

            while (!source.exhausted()) {
                currentCoroutineContext().ensureActive()
                val line = source.readUtf8Line() ?: break
                if (!line.startsWith("data:")) continue
                val jsonStr = line.removePrefix("data:").trim()
                if (jsonStr.isEmpty() || jsonStr == "[DONE]") continue

                val deltaText = parseGeminiChunkText(jsonStr)
                if (deltaText.isNotEmpty()) {
                    fullBuffer.append(deltaText)
                    emit(ProviderStreamChunk.Delta(deltaText))
                }
            }
        }
        emit(ProviderStreamChunk.Completed(fullBuffer.toString()))
    }.flowOn(Dispatchers.IO)

    private fun parseGeminiChunkText(jsonStr: String): String = runCatching {
        val obj = JSONObject(jsonStr)
        val candidates = obj.optJSONArray("candidates") ?: return ""
        val first = candidates.optJSONObject(0) ?: return ""
        val content = first.optJSONObject("content") ?: return ""
        val parts = content.optJSONArray("parts") ?: return ""
        buildString {
            for (i in 0 until parts.length()) {
                append(parts.optJSONObject(i)?.optString("text", "").orEmpty())
            }
        }
    }.getOrDefault("")
}

class OpenAiCompatibleAdapter(
    override val providerId: AiProviderId,
    private val httpClient: OkHttpClient,
    private val extraHeaders: Map<String, String> = emptyMap()
) : AiProviderAdapter {

    override suspend fun testConnection(apiKey: String, modelId: String): ConnectionTestResult =
        withContext(Dispatchers.IO) {
            val url = "${providerId.endpointBaseUrl}/models"
            val builder = Request.Builder()
                .url(url)
                .get()
                .addHeader("Authorization", "Bearer $apiKey")
            extraHeaders.forEach { (k, v) -> builder.addHeader(k, v) }

            try {
                httpClient.newCall(builder.build()).execute().use { response ->
                    val bodyStr = response.body?.string().orEmpty()
                    when {
                        response.isSuccessful ->
                            ConnectionTestResult.Success("${providerId.displayName} authenticated (model: $modelId).")
                        response.code in listOf(401, 403) ->
                            ConnectionTestResult.AuthFailure(
                                extractApiError(bodyStr, "HTTP ${response.code}: Invalid ${providerId.displayName} API key.")
                            )
                        else ->
                            ConnectionTestResult.NetworkFailure(
                                extractApiError(bodyStr, "${providerId.displayName} HTTP ${response.code}")
                            )
                    }
                }
            } catch (e: IOException) {
                ConnectionTestResult.NetworkFailure(
                    e.localizedMessage ?: "Network error contacting ${providerId.displayName}."
                )
            }
        }

    override fun streamChat(
        apiKey: String,
        modelId: String,
        systemPrompt: String,
        history: List<ChatMessage>,
        userPrompt: String
    ): Flow<ProviderStreamChunk> = flow {
        val url = "${providerId.endpointBaseUrl}/chat/completions"

        val messages = JSONArray()
        if (systemPrompt.isNotBlank()) {
            messages.put(JSONObject().put("role", "system").put("content", systemPrompt))
        }
        history.forEach { msg ->
            if (msg.role == MessageRole.USER || msg.role == MessageRole.JARVIS) {
                val role = if (msg.role == MessageRole.USER) "user" else "assistant"
                messages.put(JSONObject().put("role", role).put("content", msg.content))
            }
        }
        if (history.lastOrNull()?.let { it.role == MessageRole.USER && it.content == userPrompt } != true) {
            messages.put(JSONObject().put("role", "user").put("content", userPrompt))
        }

        val payload = JSONObject().apply {
            put("model", modelId)
            put("messages", messages)
            put("stream", true)
            put("temperature", 0.7)
        }

        val builder = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Accept", "text/event-stream")
        extraHeaders.forEach { (k, v) -> builder.addHeader(k, v) }

        val fullBuffer = StringBuilder()
        httpClient.newCall(builder.build()).execute().use { response ->
            if (!response.isSuccessful) {
                val errorBody = response.body?.string().orEmpty()
                throw IOException(extractApiError(errorBody, "${providerId.displayName} HTTP ${response.code}"))
            }

            val source = response.body?.source()
                ?: throw IOException("Empty response stream from ${providerId.displayName}.")

            while (!source.exhausted()) {
                currentCoroutineContext().ensureActive()
                val line = source.readUtf8Line() ?: break
                if (!line.startsWith("data:")) continue
                val data = line.removePrefix("data:").trim()
                if (data.isEmpty()) continue
                if (data == "[DONE]") break

                val delta = parseOpenAiDelta(data)
                if (delta.isNotEmpty()) {
                    fullBuffer.append(delta)
                    emit(ProviderStreamChunk.Delta(delta))
                }
            }
        }
        emit(ProviderStreamChunk.Completed(fullBuffer.toString()))
    }.flowOn(Dispatchers.IO)

    private fun parseOpenAiDelta(jsonStr: String): String = runCatching {
        val obj = JSONObject(jsonStr)
        val choices = obj.optJSONArray("choices") ?: return ""
        val first = choices.optJSONObject(0) ?: return ""
        val delta = first.optJSONObject("delta") ?: return ""
        delta.optString("content", "")
    }.getOrDefault("")
}

class AiProviderRouter(
    private val secretStore: ProviderSecretStore,
    private val observability: AgentObservabilitySink,
    private val adapters: Map<AiProviderId, AiProviderAdapter> = createDefaultAdapters()
) : AiProviderGateway {

    private val connectionOverrides = mutableMapOf<AiProviderId, Pair<ProviderConnectionState, String?>>()

    private val _profiles = MutableStateFlow(buildProfiles())
    val profiles: StateFlow<List<ProviderProfileUi>> = _profiles.asStateFlow()

    override fun getActiveDescriptor(): ActiveProviderDescriptor {
        val activeId = secretStore.getActiveProvider()
        val model = secretStore.getSelectedModel(activeId)
        val hasKey = secretStore.hasApiKey(activeId)
        return ActiveProviderDescriptor(
            providerId = activeId,
            modelId = model,
            hasConfiguredKey = hasKey
        )
    }

    suspend fun selectProvider(providerId: AiProviderId) {
        secretStore.setActiveProvider(providerId)
        refreshProfiles()
        observability.logEvent(
            ActivityEvent(
                layerNumber = 10,
                layerName = "Infrastructure",
                category = ActivityCategory.PROVIDER,
                title = "Switched Provider -> ${providerId.displayName}",
                detail = "Active model: ${secretStore.getSelectedModel(providerId)}",
                isSimulated = false
            )
        )
    }

    suspend fun selectModel(providerId: AiProviderId, modelId: String) {
        secretStore.setSelectedModel(providerId, modelId)
        refreshProfiles()
        observability.logEvent(
            ActivityEvent(
                layerNumber = 10,
                layerName = "Infrastructure",
                category = ActivityCategory.PROVIDER,
                title = "Model Updated (${providerId.displayName})",
                detail = "Selected model: $modelId",
                isSimulated = false
            )
        )
    }

    suspend fun saveApiKey(providerId: AiProviderId, rawKey: String) {
        secretStore.saveApiKey(providerId, rawKey)
        connectionOverrides[providerId] = ProviderConnectionState.CONFIGURED_UNTESTED to "Encrypted key stored locally."
        refreshProfiles()
        observability.logEvent(
            ActivityEvent(
                layerNumber = 10,
                layerName = "Infrastructure",
                category = ActivityCategory.PROVIDER,
                title = "API Key Encrypted (${providerId.displayName})",
                detail = "Key saved via Android Keystore AES-GCM (never logged).",
                isSimulated = false
            )
        )
    }

    suspend fun clearApiKey(providerId: AiProviderId) {
        secretStore.clearApiKey(providerId)
        connectionOverrides.remove(providerId)
        refreshProfiles()
        observability.logEvent(
            ActivityEvent(
                layerNumber = 10,
                layerName = "Infrastructure",
                category = ActivityCategory.PROVIDER,
                title = "API Key Cleared (${providerId.displayName})",
                detail = "Removed stored credential for ${providerId.displayName}.",
                isSimulated = false
            )
        )
    }

    suspend fun testConnection(providerId: AiProviderId) {
        val key = secretStore.getApiKey(providerId)
        if (key.isNullOrBlank()) {
            connectionOverrides[providerId] =
                ProviderConnectionState.UNCONFIGURED to "Enter and save an API key first."
            refreshProfiles()
            return
        }

        val model = secretStore.getSelectedModel(providerId)
        connectionOverrides[providerId] = ProviderConnectionState.TESTING to "Contacting ${providerId.displayName}…"
        refreshProfiles()

        val adapter = adapters[providerId] ?: run {
            connectionOverrides[providerId] = ProviderConnectionState.NETWORK_ERROR to "Adapter missing."
            refreshProfiles()
            return
        }

        when (val result = adapter.testConnection(key, model)) {
            is ConnectionTestResult.Success -> {
                connectionOverrides[providerId] = ProviderConnectionState.CONNECTED to result.message
                observability.logEvent(
                    ActivityEvent(
                        layerNumber = 10,
                        layerName = "Infrastructure",
                        category = ActivityCategory.PROVIDER,
                        title = "Connection Verified: ${providerId.displayName}",
                        detail = result.message,
                        isSimulated = false
                    )
                )
            }
            is ConnectionTestResult.AuthFailure -> {
                connectionOverrides[providerId] = ProviderConnectionState.AUTH_ERROR to result.message
                observability.logEvent(
                    ActivityEvent(
                        layerNumber = 10,
                        layerName = "Infrastructure",
                        category = ActivityCategory.ERROR,
                        title = "Auth Error: ${providerId.displayName}",
                        detail = result.message,
                        isSimulated = false,
                        isError = true
                    )
                )
            }
            is ConnectionTestResult.NetworkFailure -> {
                connectionOverrides[providerId] = ProviderConnectionState.NETWORK_ERROR to result.message
                observability.logEvent(
                    ActivityEvent(
                        layerNumber = 10,
                        layerName = "Infrastructure",
                        category = ActivityCategory.ERROR,
                        title = "Network Error: ${providerId.displayName}",
                        detail = result.message,
                        isSimulated = false,
                        isError = true
                    )
                )
            }
        }
        refreshProfiles()
    }

    override suspend fun streamChatCompletion(
        systemPrompt: String,
        conversationHistory: List<ChatMessage>,
        userPrompt: String
    ): Flow<ProviderStreamChunk> {
        val active = secretStore.getActiveProvider()
        val model = secretStore.getSelectedModel(active)
        val key = secretStore.getApiKey(active)
            ?: throw IllegalStateException("No API key configured for ${active.displayName}.")
        val adapter = adapters[active]
            ?: throw IllegalStateException("No provider adapter registered for ${active.displayName}.")

        return adapter.streamChat(
            apiKey = key,
            modelId = model,
            systemPrompt = systemPrompt,
            history = conversationHistory,
            userPrompt = userPrompt
        )
    }

    private fun refreshProfiles() {
        _profiles.value = buildProfiles()
    }

    private fun buildProfiles(): List<ProviderProfileUi> {
        val activeId = secretStore.getActiveProvider()
        return AiProviderId.entries.map { id ->
            val hasKey = secretStore.hasApiKey(id)
            val selectedModel = secretStore.getSelectedModel(id)
            val override = connectionOverrides[id]
            val state = when {
                !hasKey -> ProviderConnectionState.UNCONFIGURED
                override != null -> override.first
                else -> ProviderConnectionState.CONFIGURED_UNTESTED
            }
            ProviderProfileUi(
                providerId = id,
                isActive = id == activeId,
                hasApiKey = hasKey,
                maskedKeyPreview = secretStore.getMaskedPreview(id),
                selectedModel = selectedModel,
                customModelId = if (selectedModel in id.availableModels) "" else selectedModel,
                connectionState = state,
                statusMessage = override?.second,
                lastCheckedMs = if (override != null) System.currentTimeMillis() else null
            )
        }
    }

    companion object {
        fun createDefaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()

        fun createDefaultAdapters(client: OkHttpClient = createDefaultHttpClient()): Map<AiProviderId, AiProviderAdapter> =
            mapOf(
                AiProviderId.GEMINI to GeminiProviderAdapter(client),
                AiProviderId.OPENAI to OpenAiCompatibleAdapter(AiProviderId.OPENAI, client),
                AiProviderId.GROQ to OpenAiCompatibleAdapter(AiProviderId.GROQ, client),
                AiProviderId.OPENROUTER to OpenAiCompatibleAdapter(
                    providerId = AiProviderId.OPENROUTER,
                    httpClient = client,
                    extraHeaders = mapOf(
                        "HTTP-Referer" to "https://jarvis.foundation.local",
                        "X-Title" to "JARVIS Modular Foundation"
                    )
                )
            )
    }
}

private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

private fun extractApiError(body: String, fallback: String): String {
    if (body.isBlank()) return fallback
    return runCatching {
        val obj = JSONObject(body)
        val err = obj.optJSONObject("error")
        err?.optString("message")?.takeIf { it.isNotBlank() }
            ?: obj.optString("message").takeIf { it.isNotBlank() }
            ?: fallback
    }.getOrDefault(fallback)
}
