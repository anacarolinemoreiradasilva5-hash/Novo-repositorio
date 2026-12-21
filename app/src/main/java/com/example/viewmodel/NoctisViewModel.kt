package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiProviderEngine
import com.example.ai.PromptOrchestrator
import com.example.data.AiProviderType
import com.example.data.CharacterDraft
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.data.MemoryCategory
import com.example.data.MemoryEntry
import com.example.data.MemoryScopeType
import com.example.data.MessageRole
import com.example.data.NoctisRepository
import com.example.data.ProviderConfig
import com.example.data.RpgCharacter
import com.example.data.StreamEvent
import com.example.data.UiState
import com.example.data.Universe
import com.example.data.UserPreferences
import com.example.security.ByokVault
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StreamingState(
    val isGenerating: Boolean = false,
    val conversationId: String = "",
    val senderName: String = "",
    val partialText: String = "",
    val error: String? = null,
    val errorNeedsByok: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class NoctisViewModel(
    private val repository: NoctisRepository,
    val byokVault: ByokVault,
    private val aiEngine: AiProviderEngine,
    val currentUserId: String
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    val providers: StateFlow<List<ProviderConfig>> = byokVault.providers

    val preferences: StateFlow<UserPreferences> = repository.observePreferences(currentUserId)
        .catch { e ->
            unwrapFirestoreOrRethrow(e, "preferences")
            emit(UserPreferences())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserPreferences())

    val charactersState: StateFlow<UiState<List<RpgCharacter>>> =
        repository.observeCharacters(currentUserId).toUiState("characters")

    val universesState: StateFlow<UiState<List<Universe>>> =
        repository.observeUniverses(currentUserId).toUiState("universes")

    val conversationsState: StateFlow<UiState<List<Conversation>>> =
        repository.observeConversations(currentUserId).toUiState("conversations")

    val memoriesState: StateFlow<UiState<List<MemoryEntry>>> =
        repository.observeMemories(currentUserId).toUiState("memories")

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    val activeMessagesState: StateFlow<UiState<List<ChatMessage>>> = _activeConversationId
        .flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else repository.observeMessages(currentUserId, convId)
                .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                .catch { e ->
                    val root = unwrapFirestoreOrRethrow(e, "messages")
                    emit(UiState.Error(root.message ?: "Erro ao carregar mensagens."))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    private val _streamingState = MutableStateFlow(StreamingState())
    val streamingState: StateFlow<StreamingState> = _streamingState.asStateFlow()

    private val _testingProviderId = MutableStateFlow<String?>(null)
    val testingProviderId: StateFlow<String?> = _testingProviderId.asStateFlow()

    private val _isSummarizing = MutableStateFlow(false)
    val isSummarizing: StateFlow<Boolean> = _isSummarizing.asStateFlow()

    private val _isDraftingCharacter = MutableStateFlow(false)
    val isDraftingCharacter: StateFlow<Boolean> = _isDraftingCharacter.asStateFlow()

    private var streamJob: Job? = null

    fun setActiveConversation(conversationId: String?) {
        if (_activeConversationId.value != conversationId) {
            stopGeneration()
            _streamingState.value = StreamingState()
            _activeConversationId.value = conversationId
        }
    }

    fun clearStreamingError() {
        _streamingState.value = _streamingState.value.copy(error = null, errorNeedsByok = false)
    }

    // --- PREFERENCES ---
    fun updatePreferences(transform: (UserPreferences) -> UserPreferences) {
        val next = transform(preferences.value)
        viewModelScope.launch {
            repository.savePreferences(currentUserId, next)
                .onFailure { emitEvent("Não foi possível salvar preferência: ${it.localizedMessage}") }
        }
    }

    // --- BYOK PROVIDERS ---
    fun saveProvider(config: ProviderConfig, newApiKey: String?) {
        byokVault.upsertProvider(config, newApiKey)
        if (config.isDefault) {
            updatePreferences {
                it.copy(defaultProviderId = config.id, defaultModelId = config.selectedModel)
            }
        }
        emitEvent("Provedor ${config.label} salvo com segurança.")
    }

    fun setDefaultProvider(providerId: String, modelId: String?) {
        byokVault.setDefaultProvider(providerId, modelId)
        val p = byokVault.getProviderById(providerId)
        if (p != null) {
            updatePreferences { it.copy(defaultProviderId = p.id, defaultModelId = modelId ?: p.selectedModel) }
        }
    }

    fun removeProvider(providerId: String) {
        byokVault.removeProvider(providerId)
        emitEvent("Provedor removido.")
    }

    fun testProvider(config: ProviderConfig) {
        val key = byokVault.getApiKey(config.id)
        _testingProviderId.value = config.id
        viewModelScope.launch {
            val result = aiEngine.testConnection(config, key)
            byokVault.updateTestStatus(config.id, result.success, result.message, result.latencyMs)
            _testingProviderId.value = null
            emitEvent(result.message)
        }
    }

    // --- CHARACTERS ---
    fun saveCharacter(character: RpgCharacter, onSaved: (String) -> Unit = {}) {
        viewModelScope.launch {
            repository.saveCharacter(currentUserId, character)
                .onSuccess { id ->
                    emitEvent("Personagem salvo.")
                    onSaved(id)
                }
                .onFailure { emitEvent("Erro ao salvar personagem: ${it.localizedMessage}") }
        }
    }

    fun duplicateCharacter(character: RpgCharacter) {
        viewModelScope.launch {
            repository.duplicateCharacter(currentUserId, character)
                .onSuccess { emitEvent("Personagem duplicado.") }
                .onFailure { emitEvent("Erro ao duplicar: ${it.localizedMessage}") }
        }
    }

    fun archiveCharacter(characterId: String, archived: Boolean) {
        viewModelScope.launch {
            repository.toggleCharacterArchived(currentUserId, characterId, archived)
                .onSuccess { emitEvent(if (archived) "Personagem arquivado." else "Personagem restaurado.") }
        }
    }

    fun deleteCharacter(characterId: String) {
        viewModelScope.launch {
            repository.deleteCharacter(currentUserId, characterId)
                .onSuccess { emitEvent("Personagem excluído.") }
        }
    }

    fun importCharacterFromJson(json: String, onImported: (RpgCharacter) -> Unit) {
        repository.parseCharacterJson(json)
            .onSuccess { parsed ->
                saveCharacter(parsed) {
                    emitEvent("${parsed.name} importado!")
                    onImported(parsed)
                }
            }
            .onFailure { emitEvent(it.message ?: "JSON inválido.") }
    }

    fun exportCharacterJson(character: RpgCharacter): String =
        repository.exportCharacterJson(character)

    fun generateCharacterWithAi(concept: String, onDraft: (CharacterDraft) -> Unit) {
        val provider = resolveActiveProvider(null)
        if (provider == null || !provider.hasKey) {
            emitEvent("Configure uma API Key em Configurações → BYOK para gerar personagens com IA.")
            return
        }
        val key = byokVault.getApiKey(provider.id)
        _isDraftingCharacter.value = true
        viewModelScope.launch {
            aiEngine.generateCharacterDraft(provider, key, concept)
                .onSuccess { draft ->
                    emitEvent("Rascunho gerado por ${provider.selectedModel}!")
                    onDraft(draft)
                }
                .onFailure { emitEvent("Erro ao gerar personagem: ${it.localizedMessage}") }
            _isDraftingCharacter.value = false
        }
    }

    // --- UNIVERSES ---
    fun saveUniverse(universe: Universe, onSaved: (String) -> Unit = {}) {
        viewModelScope.launch {
            repository.saveUniverse(currentUserId, universe)
                .onSuccess { id ->
                    emitEvent("Universo salvo.")
                    onSaved(id)
                }
                .onFailure { emitEvent("Erro ao salvar universo: ${it.localizedMessage}") }
        }
    }

    fun deleteUniverse(universeId: String) {
        viewModelScope.launch {
            repository.deleteUniverse(currentUserId, universeId)
                .onSuccess { emitEvent("Universo excluído.") }
        }
    }

    // --- MEMORIES ---
    fun saveMemory(memory: MemoryEntry, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveMemory(currentUserId, memory)
                .onSuccess {
                    emitEvent("Memória salva.")
                    onSaved()
                }
                .onFailure { emitEvent("Erro ao salvar memória: ${it.localizedMessage}") }
        }
    }

    fun deleteMemory(memoryId: String) {
        viewModelScope.launch {
            repository.deleteMemory(currentUserId, memoryId)
                .onSuccess { emitEvent("Memória excluída.") }
        }
    }

    fun summarizeConversationToMemory(conversation: Conversation) {
        val messages = (activeMessagesState.value as? UiState.Success)?.data.orEmpty()
        if (messages.size < 2) {
            emitEvent("Adicione pelo menos algumas mensagens antes de gerar resumo.")
            return
        }
        val provider = resolveActiveProvider(conversation.providerId)
        if (provider == null || !provider.hasKey) {
            emitEvent("Configure uma API Key em Configurações → BYOK para resumir.")
            return
        }
        val key = byokVault.getApiKey(provider.id)
        _isSummarizing.value = true
        viewModelScope.launch {
            aiEngine.summarizeConversation(provider, key, messages)
                .onSuccess { summary ->
                    val entry = MemoryEntry(
                        scopeType = MemoryScopeType.CONVERSATION.name,
                        scopeId = conversation.id,
                        category = MemoryCategory.SUMMARY.name,
                        title = "Resumo automático (${messages.size} msgs)",
                        content = summary.take(5800),
                        autoGenerated = true
                    )
                    repository.saveMemory(currentUserId, entry)
                    emitEvent("Resumo salvo na memória da história.")
                }
                .onFailure { emitEvent("Erro ao resumir: ${it.localizedMessage}") }
            _isSummarizing.value = false
        }
    }

    // --- CONVERSATIONS ---
    fun createConversation(
        title: String,
        universeId: String,
        selectedCharacters: List<RpgCharacter>,
        userPersonaName: String,
        userPersonaDesc: String,
        narrativeStyle: String,
        narratorEnabled: Boolean,
        multiCharMode: String,
        autonomyMode: String,
        providerId: String,
        modelId: String,
        onCreated: (String) -> Unit
    ) {
        val defaultP = resolveActiveProvider(providerId)
        val finalProvider = providerId.ifBlank { defaultP?.id ?: "openrouter" }
        val finalModel = modelId.ifBlank { defaultP?.selectedModel ?: AiProviderType.OPENROUTER.defaultModels.first() }
        val conv = Conversation(
            title = title.ifBlank {
                selectedCharacters.joinToString(" & ") { it.name }.ifBlank { "Nova História" }
            },
            universeId = universeId,
            characterIds = selectedCharacters.map { it.id },
            userPersonaName = userPersonaName.ifBlank { "Viajante" },
            userPersonaDesc = userPersonaDesc,
            providerId = finalProvider,
            modelId = finalModel,
            narrativeStyle = narrativeStyle.ifBlank { preferences.value.defaultNarrativeStyle },
            narratorEnabled = narratorEnabled,
            multiCharMode = multiCharMode,
            autonomyMode = autonomyMode,
            userControlledNames = listOf(userPersonaName.ifBlank { "Viajante" }),
            aiControlledNames = selectedCharacters.map { it.name },
            autoScroll = preferences.value.autoScroll
        )
        viewModelScope.launch {
            repository.saveConversation(currentUserId, conv)
                .onSuccess { convId ->
                    // Seed opening message from first character if present
                    val opener = selectedCharacters.firstOrNull { it.openingMessage.isNotBlank() }
                    if (opener != null) {
                        repository.addMessage(
                            currentUserId,
                            convId,
                            ChatMessage(
                                role = MessageRole.ASSISTANT.name,
                                senderName = opener.name,
                                characterId = opener.id,
                                content = opener.openingMessage,
                                alternatives = listOf(opener.openingMessage),
                                activeAlternativeIndex = 0L,
                                orderIndex = 0L
                            )
                        )
                    } else if (narratorEnabled && selectedCharacters.firstOrNull()?.initialScenario?.isNotBlank() == true) {
                        val sc = selectedCharacters.first().initialScenario
                        repository.addMessage(
                            currentUserId,
                            convId,
                            ChatMessage(
                                role = MessageRole.NARRATOR.name,
                                senderName = "Narrador",
                                content = sc,
                                alternatives = listOf(sc),
                                orderIndex = 0L
                            )
                        )
                    }
                    onCreated(convId)
                }
                .onFailure { emitEvent("Erro ao criar conversa: ${it.localizedMessage}") }
        }
    }

    fun updateConversationSettings(conversationId: String, fields: Map<String, Any>) {
        viewModelScope.launch {
            repository.updateConversationFields(currentUserId, conversationId, fields)
                .onFailure { emitEvent("Erro ao atualizar conversa: ${it.localizedMessage}") }
        }
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
            repository.deleteConversation(currentUserId, conversationId)
                .onSuccess {
                    if (_activeConversationId.value == conversationId) _activeConversationId.value = null
                    emitEvent("Conversa excluída.")
                }
        }
    }

    fun exportConversationMarkdown(conv: Conversation): String {
        val msgs = (activeMessagesState.value as? UiState.Success)?.data.orEmpty()
        return repository.exportConversationMarkdown(conv, msgs)
    }

    // --- CHAT & STREAMING ---
    fun sendMessage(conversation: Conversation, userText: String, asNarrator: Boolean = false) {
        val trimmed = userText.trim()
        if (trimmed.isEmpty() || _streamingState.value.isGenerating) return
        val existingMessages = (activeMessagesState.value as? UiState.Success)?.data.orEmpty()
        val nextOrder = (existingMessages.maxOfOrNull { it.orderIndex } ?: -1L) + 1L

        viewModelScope.launch {
            val userMsg = ChatMessage(
                role = if (asNarrator) MessageRole.NARRATOR.name else MessageRole.USER.name,
                senderName = if (asNarrator) "Narrador" else conversation.userPersonaName.ifBlank { "Você" },
                content = trimmed,
                alternatives = listOf(trimmed),
                orderIndex = nextOrder,
                tokenEstimate = (trimmed.length / 4L).coerceAtLeast(1L)
            )
            val saved = repository.addMessage(currentUserId, conversation.id, userMsg)
            if (saved.isSuccess && !asNarrator) {
                triggerAiGeneration(
                    conversation = conversation,
                    history = existingMessages + userMsg,
                    targetMessageToUpdate = null,
                    orderIndex = nextOrder + 1L,
                    continueMode = false
                )
            }
        }
    }

    fun regenerateMessage(conversation: Conversation, message: ChatMessage) {
        if (_streamingState.value.isGenerating) return
        val existingMessages = (activeMessagesState.value as? UiState.Success)?.data.orEmpty()
        val historyBefore = existingMessages.filter { it.orderIndex < message.orderIndex }
        triggerAiGeneration(
            conversation = conversation,
            history = historyBefore,
            targetMessageToUpdate = message,
            orderIndex = message.orderIndex,
            continueMode = false
        )
    }

    fun continueMessage(conversation: Conversation, message: ChatMessage) {
        if (_streamingState.value.isGenerating) return
        val existingMessages = (activeMessagesState.value as? UiState.Success)?.data.orEmpty()
        val historyUpTo = existingMessages.filter { it.orderIndex <= message.orderIndex }
        triggerAiGeneration(
            conversation = conversation,
            history = historyUpTo,
            targetMessageToUpdate = message,
            orderIndex = message.orderIndex,
            continueMode = true
        )
    }

    fun resendFromUserMessage(conversation: Conversation, message: ChatMessage) {
        if (_streamingState.value.isGenerating) return
        val existingMessages = (activeMessagesState.value as? UiState.Success)?.data.orEmpty()
        val historyUpTo = existingMessages.filter { it.orderIndex <= message.orderIndex }
        val nextOrder = (existingMessages.maxOfOrNull { it.orderIndex } ?: 0L) + 1L
        triggerAiGeneration(
            conversation = conversation,
            history = historyUpTo,
            targetMessageToUpdate = null,
            orderIndex = nextOrder,
            continueMode = false
        )
    }

    fun editMessage(conversationId: String, message: ChatMessage, newContent: String) {
        val trimmed = newContent.trim()
        if (trimmed.isEmpty()) return
        val alts = message.alternatives.toMutableList()
        val idx = message.activeAlternativeIndex.toInt().coerceIn(0, (alts.size - 1).coerceAtLeast(0))
        if (alts.isEmpty()) alts.add(trimmed) else alts[idx] = trimmed
        viewModelScope.launch {
            repository.updateMessageFields(
                currentUserId,
                conversationId,
                message.id,
                mapOf("content" to trimmed, "alternatives" to alts.take(10))
            ).onSuccess { emitEvent("Mensagem atualizada.") }
        }
    }

    fun switchAlternative(conversationId: String, message: ChatMessage, newIndex: Int) {
        if (newIndex < 0 || newIndex >= message.alternatives.size) return
        val content = message.alternatives[newIndex]
        viewModelScope.launch {
            repository.updateMessageFields(
                currentUserId,
                conversationId,
                message.id,
                mapOf("content" to content, "activeAlternativeIndex" to newIndex.toLong())
            )
        }
    }

    fun togglePinMessage(conversationId: String, message: ChatMessage) {
        viewModelScope.launch {
            repository.updateMessageFields(
                currentUserId,
                conversationId,
                message.id,
                mapOf("pinned" to !message.pinned)
            )
        }
    }

    fun deleteMessage(conversationId: String, messageId: String) {
        viewModelScope.launch {
            repository.deleteMessage(currentUserId, conversationId, messageId)
        }
    }

    fun stopGeneration() {
        val current = _streamingState.value
        streamJob?.cancel()
        streamJob = null
        if (current.isGenerating && current.partialText.isNotBlank() && current.conversationId.isNotBlank()) {
            val existing = (activeMessagesState.value as? UiState.Success)?.data.orEmpty()
            val nextOrder = (existing.maxOfOrNull { it.orderIndex } ?: -1L) + 1L
            viewModelScope.launch {
                repository.addMessage(
                    currentUserId,
                    current.conversationId,
                    ChatMessage(
                        role = MessageRole.ASSISTANT.name,
                        senderName = current.senderName.ifBlank { "IA" },
                        content = current.partialText,
                        alternatives = listOf(current.partialText),
                        orderIndex = nextOrder,
                        interrupted = true
                    )
                )
            }
        }
        _streamingState.value = StreamingState()
    }

    private fun triggerAiGeneration(
        conversation: Conversation,
        history: List<ChatMessage>,
        targetMessageToUpdate: ChatMessage?,
        orderIndex: Long,
        continueMode: Boolean
    ) {
        val provider = resolveActiveProvider(conversation.providerId)
        if (provider == null || !provider.hasKey) {
            _streamingState.value = StreamingState(
                isGenerating = false,
                conversationId = conversation.id,
                error = "Nenhuma API Key configurada para ${provider?.label ?: "o provedor ativo"}. Adicione sua chave em Configurações → BYOK.",
                errorNeedsByok = true
            )
            return
        }

        val apiKey = byokVault.getApiKey(provider.id)
        val modelId = conversation.modelId.takeIf { it.isNotBlank() && conversation.providerId == provider.id }
            ?: provider.selectedModel
        val allChars = (charactersState.value as? UiState.Success)?.data.orEmpty()
        val activeChars = allChars.filter { conversation.characterIds.contains(it.id) }
        val allUniverses = (universesState.value as? UiState.Success)?.data.orEmpty()
        val activeUniverse = allUniverses.firstOrNull { it.id == conversation.universeId }
        val allMemories = (memoriesState.value as? UiState.Success)?.data.orEmpty()

        val systemPrompt = PromptOrchestrator.buildSystemPrompt(
            conversation, activeUniverse, activeChars, allMemories
        )
        val payloadMsgs = PromptOrchestrator.buildMessagesPayload(
            history,
            continueFromText = if (continueMode) targetMessageToUpdate?.content else null
        )
        val senderName = targetMessageToUpdate?.senderName?.takeIf { it.isNotBlank() }
            ?: activeChars.firstOrNull()?.name
            ?: if (conversation.narratorEnabled) "Narrador" else "IA"
        val characterId = targetMessageToUpdate?.characterId?.takeIf { it.isNotBlank() }
            ?: activeChars.firstOrNull()?.id.orEmpty()

        streamJob?.cancel()
        _streamingState.value = StreamingState(
            isGenerating = true,
            conversationId = conversation.id,
            senderName = senderName,
            partialText = if (continueMode && targetMessageToUpdate != null) targetMessageToUpdate.content else ""
        )

        streamJob = viewModelScope.launch {
            val baseText = if (continueMode && targetMessageToUpdate != null) {
                targetMessageToUpdate.content.trimEnd() + " "
            } else ""
            val streamed = StringBuilder()

            aiEngine.streamChat(provider, apiKey, modelId, systemPrompt, payloadMsgs, conversation)
                .collect { event ->
                    when (event) {
                        is StreamEvent.Delta -> {
                            streamed.append(event.text)
                            _streamingState.value = _streamingState.value.copy(
                                partialText = baseText + streamed.toString()
                            )
                        }
                        is StreamEvent.Completed -> {
                            val finalText = (baseText + event.fullText).trim().take(24000)
                            if (finalText.isNotBlank()) {
                                if (targetMessageToUpdate != null && targetMessageToUpdate.id.isNotBlank()) {
                                    val alts = if (continueMode) {
                                        val copy = targetMessageToUpdate.alternatives.toMutableList()
                                        val i = targetMessageToUpdate.activeAlternativeIndex.toInt()
                                            .coerceIn(0, (copy.size - 1).coerceAtLeast(0))
                                        if (copy.isEmpty()) copy.add(finalText) else copy[i] = finalText
                                        copy
                                    } else {
                                        (targetMessageToUpdate.alternatives.ifEmpty { listOf(targetMessageToUpdate.content) } + finalText)
                                            .takeLast(10)
                                    }
                                    val activeIdx = if (continueMode) {
                                        targetMessageToUpdate.activeAlternativeIndex
                                    } else (alts.size - 1).toLong()
                                    repository.updateMessageFields(
                                        currentUserId,
                                        conversation.id,
                                        targetMessageToUpdate.id,
                                        mapOf(
                                            "content" to finalText,
                                            "alternatives" to alts,
                                            "activeAlternativeIndex" to activeIdx,
                                            "modelUsed" to modelId,
                                            "providerUsed" to provider.id,
                                            "tokenEstimate" to event.estimatedTokens.toLong(),
                                            "interrupted" to false,
                                            "errorNote" to ""
                                        )
                                    )
                                } else {
                                    repository.addMessage(
                                        currentUserId,
                                        conversation.id,
                                        ChatMessage(
                                            role = MessageRole.ASSISTANT.name,
                                            senderName = senderName,
                                            characterId = characterId,
                                            content = finalText,
                                            alternatives = listOf(finalText),
                                            activeAlternativeIndex = 0L,
                                            modelUsed = modelId,
                                            providerUsed = provider.id,
                                            tokenEstimate = event.estimatedTokens.toLong(),
                                            orderIndex = orderIndex
                                        )
                                    )
                                    // Check auto-summary trigger
                                    val interval = preferences.value.autoSummaryInterval
                                    if (interval > 0L && (history.size + 1) % interval.toInt() == 0) {
                                        summarizeConversationToMemory(conversation)
                                    }
                                }
                            }
                            _streamingState.value = StreamingState()
                        }
                        is StreamEvent.Error -> {
                            _streamingState.value = StreamingState(
                                isGenerating = false,
                                conversationId = conversation.id,
                                error = event.message,
                                errorNeedsByok = event.code == 401 || event.code == 402 || event.code == 403
                            )
                        }
                    }
                }
        }
    }

    private fun resolveActiveProvider(preferredId: String?): ProviderConfig? {
        if (!preferredId.isNullOrBlank()) {
            val found = byokVault.getProviderById(preferredId)
            if (found != null && found.enabled) return found
        }
        return byokVault.getDefaultProvider()
    }

    private fun emitEvent(msg: String) {
        _events.tryEmit(msg)
    }

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreOrRethrow(error, label)
                emit(UiState.Error(root.message ?: "Erro ao carregar $label."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private fun unwrapFirestoreOrRethrow(error: Throwable, label: String): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "Stream error on $label", root)
        return root
    }

    companion object {
        private const val TAG = "NoctisVM"

        fun create(context: Context, db: com.google.firebase.firestore.FirebaseFirestore, userId: String): NoctisViewModel {
            val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
            return NoctisViewModel(
                repository = NoctisRepository(db, auth),
                byokVault = ByokVault(context.applicationContext, userId),
                aiEngine = AiProviderEngine(),
                currentUserId = userId
            )
        }
    }
}
