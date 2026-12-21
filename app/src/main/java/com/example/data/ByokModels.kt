package com.example.data

enum class AiProviderType(
    val id: String,
    val displayName: String,
    val defaultBaseUrl: String,
    val defaultModels: List<String>,
    val supportsFrequencyPenalty: Boolean,
    val supportsRepetitionPenalty: Boolean,
    val keyHint: String
) {
    OPENROUTER(
        id = "openrouter",
        displayName = "OpenRouter",
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        defaultModels = listOf(
            "deepseek/deepseek-chat-v3-0324",
            "deepseek/deepseek-r1",
            "anthropic/claude-3.7-sonnet",
            "openai/gpt-4.1-mini",
            "google/gemini-2.5-flash",
            "meta-llama/llama-3.3-70b-instruct"
        ),
        supportsFrequencyPenalty = true,
        supportsRepetitionPenalty = true,
        keyHint = "sk-or-v1-..."
    ),
    OPENAI(
        id = "openai",
        displayName = "OpenAI",
        defaultBaseUrl = "https://api.openai.com/v1",
        defaultModels = listOf(
            "gpt-4.1",
            "gpt-4.1-mini",
            "gpt-4o",
            "gpt-4o-mini",
            "o4-mini"
        ),
        supportsFrequencyPenalty = true,
        supportsRepetitionPenalty = false,
        keyHint = "sk-proj-..."
    ),
    GEMINI(
        id = "gemini",
        displayName = "Google Gemini",
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
        defaultModels = listOf(
            "gemini-2.5-flash",
            "gemini-2.5-pro",
            "gemini-2.0-flash"
        ),
        supportsFrequencyPenalty = false,
        supportsRepetitionPenalty = false,
        keyHint = "AIza..."
    ),
    DEEPSEEK(
        id = "deepseek",
        displayName = "DeepSeek",
        defaultBaseUrl = "https://api.deepseek.com/v1",
        defaultModels = listOf(
            "deepseek-chat",
            "deepseek-reasoner"
        ),
        supportsFrequencyPenalty = true,
        supportsRepetitionPenalty = false,
        keyHint = "sk-..."
    ),
    ANTHROPIC(
        id = "anthropic",
        displayName = "Anthropic Claude",
        defaultBaseUrl = "https://api.anthropic.com/v1",
        defaultModels = listOf(
            "claude-3-7-sonnet-20250219",
            "claude-3-5-sonnet-20241022",
            "claude-3-5-haiku-20241022"
        ),
        supportsFrequencyPenalty = false,
        supportsRepetitionPenalty = false,
        keyHint = "sk-ant-..."
    ),
    CUSTOM(
        id = "custom",
        displayName = "API Customizada",
        defaultBaseUrl = "https://api.exemplo.com/v1",
        defaultModels = listOf("custom-model"),
        supportsFrequencyPenalty = true,
        supportsRepetitionPenalty = true,
        keyHint = "Bearer token / chave"
    );

    companion object {
        fun byId(id: String): AiProviderType = entries.firstOrNull { it.id == id } ?: OPENROUTER
    }
}

data class ProviderConfig(
    val id: String,
    val type: AiProviderType,
    val label: String,
    val baseUrl: String,
    val selectedModel: String,
    val customModels: List<String> = emptyList(),
    val enabled: Boolean = true,
    val isDefault: Boolean = false,
    val hasKey: Boolean = false,
    val maskedKey: String = "",
    val lastTestStatus: String = "",
    val lastTestSuccess: Boolean? = null,
    val lastLatencyMs: Long = 0L
) {
    val allModels: List<String>
        get() = (customModels + type.defaultModels).distinct().ifEmpty { listOf(selectedModel) }
}

sealed interface StreamEvent {
    data class Delta(val text: String) : StreamEvent
    data class Completed(val fullText: String, val estimatedTokens: Int) : StreamEvent
    data class Error(val message: String, val code: Int = 0) : StreamEvent
}

data class ConnectionTestResult(
    val success: Boolean,
    val message: String,
    val latencyMs: Long = 0L,
    val httpCode: Int = 0
)

data class CharacterDraft(
    val name: String = "",
    val tagline: String = "",
    val description: String = "",
    val personality: String = "",
    val temperament: String = "",
    val backstory: String = "",
    val appearance: String = "",
    val mannerisms: String = "",
    val speechStyle: String = "",
    val preferences: String = "",
    val knowledge: String = "",
    val limitations: String = "",
    val systemInstructions: String = "",
    val initialScenario: String = "",
    val openingMessage: String = "",
    val exampleDialogues: String = ""
)
