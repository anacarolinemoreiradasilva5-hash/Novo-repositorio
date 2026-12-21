package com.example.ai

import com.example.data.AiProviderType
import com.example.data.CharacterDraft
import com.example.data.ChatMessage
import com.example.data.ConnectionTestResult
import com.example.data.Conversation
import com.example.data.MessageRole
import com.example.data.ProviderConfig
import com.example.data.StreamEvent
import com.example.security.SecurityUrlValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

/**
 * Modular real-API streaming engine for BYOK providers:
 * OpenRouter, OpenAI, Google Gemini, DeepSeek, Anthropic Claude, and Custom OpenAI-compatible APIs.
 * Never logs API keys or full authorization headers.
 */
class AiProviderEngine {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    fun streamChat(
        config: ProviderConfig,
        apiKey: String,
        modelId: String,
        systemPrompt: String,
        messages: List<PromptOrchestrator.PayloadMessage>,
        conversation: Conversation
    ): Flow<StreamEvent> = callbackFlow {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            trySend(StreamEvent.Error("Nenhuma API Key configurada para ${config.label}. Configure sua chave em Configurações → BYOK.", 401))
            close()
            return@callbackFlow
        }

        val urlCheck = SecurityUrlValidator.validateProviderBaseUrl(config.baseUrl)
        if (!urlCheck.valid) {
            trySend(StreamEvent.Error(urlCheck.error, 400))
            close()
            return@callbackFlow
        }

        val request = try {
            when (config.type) {
                AiProviderType.GEMINI -> buildGeminiRequest(
                    urlCheck.normalizedUrl, cleanKey, modelId, systemPrompt, messages, conversation, stream = true
                )
                AiProviderType.ANTHROPIC -> buildAnthropicRequest(
                    urlCheck.normalizedUrl, cleanKey, modelId, systemPrompt, messages, conversation, stream = true
                )
                else -> buildOpenAiCompatRequest(
                    config.type, urlCheck.normalizedUrl, cleanKey, modelId, systemPrompt, messages, conversation, stream = true
                )
            }
        } catch (e: Exception) {
            trySend(StreamEvent.Error("Erro ao montar requisição: ${e.message ?: "parâmetros inválidos"}"))
            close()
            return@callbackFlow
        }

        val call = client.newCall(request)
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (!call.isCanceled()) {
                    trySend(StreamEvent.Error("Falha de conexão com ${config.label}: ${friendlyNetworkError(e)}"))
                }
                close()
            }

            override fun onResponse(call: Call, response: Response) {
                response.use { res ->
                    if (!res.isSuccessful) {
                        val bodySnippet = try {
                            res.body?.string()?.take(500).orEmpty()
                        } catch (_: Exception) { "" }
                        trySend(StreamEvent.Error(mapHttpError(config.label, res.code, bodySnippet), res.code))
                        close()
                        return
                    }
                    val bodyStream = res.body?.byteStream()
                    if (bodyStream == null) {
                        trySend(StreamEvent.Error("Resposta vazia do provedor ${config.label}.", res.code))
                        close()
                        return
                    }

                    val accumulated = StringBuilder()
                    try {
                        BufferedReader(InputStreamReader(bodyStream, Charsets.UTF_8)).use { reader ->
                            var line: String?
                            while (reader.readLine().also { line = it } != null) {
                                if (call.isCanceled()) break
                                val trimmed = line?.trim().orEmpty()
                                if (!trimmed.startsWith("data:")) continue
                                val payload = trimmed.removePrefix("data:").trim()
                                if (payload.isEmpty() || payload == "[DONE]") continue
                                val delta = extractDelta(config.type, payload)
                                if (delta.isNotEmpty()) {
                                    accumulated.append(delta)
                                    trySend(StreamEvent.Delta(delta))
                                }
                            }
                        }
                        val full = accumulated.toString()
                        val estTokens = (full.length / 4).coerceAtLeast(1)
                        trySend(StreamEvent.Completed(full, estTokens))
                    } catch (e: Exception) {
                        if (!call.isCanceled()) {
                            if (accumulated.isNotEmpty()) {
                                trySend(StreamEvent.Completed(accumulated.toString(), accumulated.length / 4))
                            } else {
                                trySend(StreamEvent.Error("Stream interrompido: ${friendlyNetworkError(e)}"))
                            }
                        }
                    } finally {
                        close()
                    }
                }
            }
        })

        awaitClose { call.cancel() }
    }

    suspend fun testConnection(config: ProviderConfig, apiKey: String): ConnectionTestResult =
        withContext(Dispatchers.IO) {
            val cleanKey = apiKey.trim()
            if (cleanKey.isEmpty()) {
                return@withContext ConnectionTestResult(false, "Adicione uma API Key antes de testar.")
            }
            val urlCheck = SecurityUrlValidator.validateProviderBaseUrl(config.baseUrl)
            if (!urlCheck.valid) {
                return@withContext ConnectionTestResult(false, urlCheck.error)
            }
            val started = System.currentTimeMillis()
            val dummyConv = Conversation(maxTokens = 64L, temperature = 0.0)
            val msgs = listOf(PromptOrchestrator.PayloadMessage("user", "Responda apenas: OK"))
            val request = try {
                when (config.type) {
                    AiProviderType.GEMINI -> buildGeminiRequest(
                        urlCheck.normalizedUrl, cleanKey, config.selectedModel, "", msgs, dummyConv, stream = false
                    )
                    AiProviderType.ANTHROPIC -> buildAnthropicRequest(
                        urlCheck.normalizedUrl, cleanKey, config.selectedModel, "", msgs, dummyConv, stream = false
                    )
                    else -> buildOpenAiCompatRequest(
                        config.type, urlCheck.normalizedUrl, cleanKey, config.selectedModel, "", msgs, dummyConv, stream = false
                    )
                }
            } catch (e: Exception) {
                return@withContext ConnectionTestResult(false, "Configuração inválida: ${e.message}")
            }

            try {
                client.newCall(request).execute().use { res ->
                    val latency = System.currentTimeMillis() - started
                    if (res.isSuccessful) {
                        ConnectionTestResult(
                            success = true,
                            message = "Conectado com sucesso (${latency}ms) · ${config.selectedModel}",
                            latencyMs = latency,
                            httpCode = res.code
                        )
                    } else {
                        val errBody = res.body?.string()?.take(400).orEmpty()
                        ConnectionTestResult(
                            success = false,
                            message = mapHttpError(config.label, res.code, errBody),
                            latencyMs = latency,
                            httpCode = res.code
                        )
                    }
                }
            } catch (e: Exception) {
                ConnectionTestResult(false, "Erro de rede: ${friendlyNetworkError(e)}")
            }
        }

    suspend fun generateCharacterDraft(
        config: ProviderConfig,
        apiKey: String,
        concept: String
    ): Result<CharacterDraft> = withContext(Dispatchers.IO) {
        val sys = """
            Você cria fichas completas de personagens de RPG em português.
            Responda APENAS com um objeto JSON válido contendo as chaves string:
            name, tagline, description, personality, temperament, backstory, appearance,
            mannerisms, speechStyle, preferences, knowledge, limitations,
            systemInstructions, initialScenario, openingMessage, exampleDialogues.
        """.trimIndent()
        val res = completeOnce(config, apiKey, sys, "Crie um personagem baseado neste conceito: $concept", maxTokens = 1600)
        res.mapCatching { text ->
            val start = text.indexOf('{')
            val end = text.lastIndexOf('}')
            require(start >= 0 && end > start) { "A IA não retornou um JSON válido. Tente novamente." }
            val obj = JSONObject(text.substring(start, end + 1))
            CharacterDraft(
                name = obj.optString("name"),
                tagline = obj.optString("tagline"),
                description = obj.optString("description"),
                personality = obj.optString("personality"),
                temperament = obj.optString("temperament"),
                backstory = obj.optString("backstory"),
                appearance = obj.optString("appearance"),
                mannerisms = obj.optString("mannerisms"),
                speechStyle = obj.optString("speechStyle"),
                preferences = obj.optString("preferences"),
                knowledge = obj.optString("knowledge"),
                limitations = obj.optString("limitations"),
                systemInstructions = obj.optString("systemInstructions"),
                initialScenario = obj.optString("initialScenario"),
                openingMessage = obj.optString("openingMessage"),
                exampleDialogues = obj.optString("exampleDialogues")
            )
        }
    }

    suspend fun summarizeConversation(
        config: ProviderConfig,
        apiKey: String,
        messages: List<ChatMessage>
    ): Result<String> = withContext(Dispatchers.IO) {
        val transcript = messages.takeLast(30).joinToString("\n\n") { msg ->
            val roleLabel = when (MessageRole.safeParse(msg.role)) {
                MessageRole.USER -> msg.senderName.ifBlank { "Usuário" }
                MessageRole.NARRATOR -> "Narrador"
                MessageRole.ASSISTANT -> msg.senderName.ifBlank { "Personagem" }
                MessageRole.SYSTEM -> "Sistema"
            }
            "$roleLabel: ${msg.content.take(700)}"
        }
        val sys = "Resuma os acontecimentos principais, relações, descobertas e estado atual deste RPG em tópicos objetivos em português (máximo 180 palavras)."
        completeOnce(config, apiKey, sys, transcript, maxTokens = 512)
    }

    private fun completeOnce(
        config: ProviderConfig,
        apiKey: String,
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Long
    ): Result<String> {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) return Result.failure(IllegalStateException("Configure uma API Key em Configurações → BYOK."))
        val urlCheck = SecurityUrlValidator.validateProviderBaseUrl(config.baseUrl)
        if (!urlCheck.valid) return Result.failure(IllegalArgumentException(urlCheck.error))

        val conv = Conversation(maxTokens = maxTokens, temperature = 0.7)
        val msgs = listOf(PromptOrchestrator.PayloadMessage("user", userPrompt))
        val request = when (config.type) {
            AiProviderType.GEMINI -> buildGeminiRequest(
                urlCheck.normalizedUrl, cleanKey, config.selectedModel, systemPrompt, msgs, conv, stream = false
            )
            AiProviderType.ANTHROPIC -> buildAnthropicRequest(
                urlCheck.normalizedUrl, cleanKey, config.selectedModel, systemPrompt, msgs, conv, stream = false
            )
            else -> buildOpenAiCompatRequest(
                config.type, urlCheck.normalizedUrl, cleanKey, config.selectedModel, systemPrompt, msgs, conv, stream = false
            )
        }
        return try {
            client.newCall(request).execute().use { res ->
                val rawBody = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return Result.failure(IOException(mapHttpError(config.label, res.code, rawBody.take(400))))
                }
                val text = extractNonStreamingText(config.type, rawBody)
                if (text.isBlank()) Result.failure(IOException("Resposta vazia do modelo."))
                else Result.success(text)
            }
        } catch (e: Exception) {
            Result.failure(IOException(friendlyNetworkError(e)))
        }
    }

    private fun buildOpenAiCompatRequest(
        type: AiProviderType,
        baseUrl: String,
        apiKey: String,
        modelId: String,
        systemPrompt: String,
        messages: List<PromptOrchestrator.PayloadMessage>,
        conv: Conversation,
        stream: Boolean
    ): Request {
        val endpoint = "$baseUrl/chat/completions"
        val msgArray = JSONArray()
        if (systemPrompt.isNotBlank()) {
            msgArray.put(JSONObject().put("role", "system").put("content", systemPrompt))
        }
        messages.forEach { m ->
            msgArray.put(JSONObject().put("role", m.role).put("content", m.content))
        }
        val body = JSONObject().apply {
            put("model", modelId)
            put("messages", msgArray)
            put("stream", stream)
            put("temperature", conv.temperature)
            put("max_tokens", conv.maxTokens)
            if (type.supportsFrequencyPenalty && conv.frequencyPenalty > 0.0) {
                put("frequency_penalty", conv.frequencyPenalty)
            }
            if (type.supportsRepetitionPenalty && conv.repetitionPenalty != 1.0) {
                put("repetition_penalty", conv.repetitionPenalty)
            }
        }
        return Request.Builder()
            .url(endpoint)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .apply {
                if (type == AiProviderType.OPENROUTER) {
                    addHeader("HTTP-Referer", "https://noctisrp.app")
                    addHeader("X-Title", "NoctisRP")
                }
            }
            .post(body.toString().toRequestBody(jsonMedia))
            .build()
    }

    private fun buildGeminiRequest(
        baseUrl: String,
        apiKey: String,
        modelId: String,
        systemPrompt: String,
        messages: List<PromptOrchestrator.PayloadMessage>,
        conv: Conversation,
        stream: Boolean
    ): Request {
        val cleanModel = modelId.removePrefix("models/")
        val action = if (stream) "streamGenerateContent?alt=sse" else "generateContent"
        val endpoint = "$baseUrl/models/$cleanModel:$action"

        val contents = JSONArray()
        messages.forEach { m ->
            val geminiRole = if (m.role == "assistant") "model" else "user"
            contents.put(
                JSONObject()
                    .put("role", geminiRole)
                    .put("parts", JSONArray().put(JSONObject().put("text", m.content)))
            )
        }
        val body = JSONObject().apply {
            put("contents", contents)
            if (systemPrompt.isNotBlank()) {
                put(
                    "systemInstruction",
                    JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
                )
            }
            put(
                "generationConfig",
                JSONObject()
                    .put("temperature", conv.temperature)
                    .put("maxOutputTokens", conv.maxTokens)
            )
        }
        return Request.Builder()
            .url(endpoint)
            .addHeader("x-goog-api-key", apiKey)
            .addHeader("Content-Type", "application/json")
            .post(body.toString().toRequestBody(jsonMedia))
            .build()
    }

    private fun buildAnthropicRequest(
        baseUrl: String,
        apiKey: String,
        modelId: String,
        systemPrompt: String,
        messages: List<PromptOrchestrator.PayloadMessage>,
        conv: Conversation,
        stream: Boolean
    ): Request {
        val endpoint = "$baseUrl/messages"
        val normalized = mutableListOf<Pair<String, String>>()
        messages.forEach { m ->
            val r = if (m.role == "assistant") "assistant" else "user"
            if (normalized.isNotEmpty() && normalized.last().first == r) {
                val prev = normalized.removeAt(normalized.lastIndex)
                normalized.add(r to "${prev.second}\n\n${m.content}")
            } else {
                normalized.add(r to m.content)
            }
        }
        if (normalized.isEmpty() || normalized.first().first != "user") {
            normalized.add(0, "user" to "Inicie ou continue a cena narrativa.")
        }
        val msgArray = JSONArray()
        normalized.forEach { (r, c) ->
            msgArray.put(JSONObject().put("role", r).put("content", c))
        }
        val body = JSONObject().apply {
            put("model", modelId)
            put("max_tokens", conv.maxTokens)
            put("temperature", conv.temperature.coerceIn(0.0, 1.0))
            put("stream", stream)
            if (systemPrompt.isNotBlank()) put("system", systemPrompt)
            put("messages", msgArray)
        }
        return Request.Builder()
            .url(endpoint)
            .addHeader("x-api-key", apiKey)
            .addHeader("anthropic-version", "2023-06-01")
            .addHeader("Content-Type", "application/json")
            .post(body.toString().toRequestBody(jsonMedia))
            .build()
    }

    private fun extractDelta(type: AiProviderType, jsonPayload: String): String = try {
        val obj = JSONObject(jsonPayload)
        when (type) {
            AiProviderType.GEMINI -> {
                val cands = obj.optJSONArray("candidates") ?: return ""
                val first = cands.optJSONObject(0) ?: return ""
                val parts = first.optJSONObject("content")?.optJSONArray("parts") ?: return ""
                buildString {
                    for (i in 0 until parts.length()) {
                        append(parts.optJSONObject(i)?.optString("text").orEmpty())
                    }
                }
            }
            AiProviderType.ANTHROPIC -> {
                if (obj.optString("type") == "content_block_delta") {
                    obj.optJSONObject("delta")?.optString("text").orEmpty()
                } else ""
            }
            else -> {
                val choices = obj.optJSONArray("choices") ?: return ""
                val delta = choices.optJSONObject(0)?.optJSONObject("delta") ?: return ""
                delta.optString("content").orEmpty()
            }
        }
    } catch (_: Exception) {
        ""
    }

    private fun extractNonStreamingText(type: AiProviderType, rawBody: String): String = try {
        val obj = JSONObject(rawBody)
        when (type) {
            AiProviderType.GEMINI -> {
                val parts = obj.optJSONArray("candidates")
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                parts?.optJSONObject(0)?.optString("text").orEmpty()
            }
            AiProviderType.ANTHROPIC -> {
                obj.optJSONArray("content")?.optJSONObject(0)?.optString("text").orEmpty()
            }
            else -> {
                obj.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content").orEmpty()
            }
        }
    } catch (_: Exception) {
        ""
    }

    private fun mapHttpError(providerLabel: String, code: Int, body: String): String {
        val detail = try {
            val obj = JSONObject(body)
            obj.optJSONObject("error")?.optString("message")
                ?.takeIf { it.isNotBlank() }
                ?: obj.optString("message").takeIf { it.isNotBlank() }
                ?: ""
        } catch (_: Exception) {
            ""
        }
        val base = when (code) {
            401 -> "Falha de autenticação (401): verifique sua API Key em $providerLabel."
            402 -> "Saldo ou créditos insuficientes (402) em $providerLabel."
            403 -> "Acesso negado (403): chave sem permissão para este modelo em $providerLabel."
            404 -> "Modelo ou endpoint não encontrado (404) em $providerLabel."
            429 -> "Limite de requisições atingido (429) em $providerLabel. Aguarde e tente novamente."
            in 500..599 -> "Provedor $providerLabel indisponível no momento ($code)."
            else -> "Erro HTTP $code em $providerLabel."
        }
        return if (detail.isNotBlank()) "$base ($detail)" else base
    }

    private fun friendlyNetworkError(e: Exception): String = when (e) {
        is java.net.UnknownHostException -> "Sem conexão com a internet ou domínio inacessível."
        is java.net.SocketTimeoutException -> "Tempo limite esgotado ao aguardar resposta do provedor."
        is javax.net.ssl.SSLException -> "Falha na validação do certificado TLS/HTTPS."
        else -> e.localizedMessage ?: "Erro inesperado de rede."
    }
}
