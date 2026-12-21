package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ThemeMode(val label: String) {
    DARK("Escuro"),
    LIGHT("Claro");
    companion object {
        fun safeParse(raw: String?) = entries.firstOrNull { it.name == raw } ?: DARK
    }
}

enum class BubbleStyle(val label: String) {
    ROUNDED("Arredondado"),
    GLASS("Vidro"),
    EDITORIAL("Editorial"),
    MINIMAL("Minimalista");
    companion object {
        fun safeParse(raw: String?) = entries.firstOrNull { it.name == raw } ?: ROUNDED
    }
}

enum class ChatFont(val label: String) {
    SANS("Moderna"),
    SERIF("Literária"),
    DISPLAY("Display");
    companion object {
        fun safeParse(raw: String?) = entries.firstOrNull { it.name == raw } ?: SANS
    }
}

enum class ChatWidth(val label: String) {
    COMPACT("Compacta"),
    NORMAL("Normal"),
    WIDE("Ampla");
    companion object {
        fun safeParse(raw: String?) = entries.firstOrNull { it.name == raw } ?: NORMAL
    }
}

enum class NarrativeStyle(val label: String, val instruction: String) {
    FIRST_PERSON("1ª Pessoa", "Escreva em primeira pessoa do ponto de vista do personagem controlado pela IA, usando voz interna e percepções imediatas."),
    THIRD_PERSON("3ª Pessoa", "Escreva em terceira pessoa narrativa, descrevendo ações, expressões e diálogos com clareza."),
    LITERARY("Prosa Literária", "Escreva em prosa literária rica, sensorial, expressiva e imersiva, equilibrando atmosfera e diálogo."),
    CINEMATIC("Cinematográfica", "Escreva com ritmo cinematográfico: planos visuais marcantes, tensão, linguagem corporal e diálogos incisivos."),
    DIALOGUE("Diálogo Direto", "Priorize diálogos naturais e ágeis, com ações curtas e objetivas entre colchetes ou asteriscos.");
    companion object {
        fun safeParse(raw: String?) = entries.firstOrNull { it.name == raw } ?: LITERARY
    }
}

enum class MultiCharMode(val label: String, val desc: String) {
    TURN_BASED("Por Turno", "Um personagem responde por vez, mantendo foco."),
    GROUP_SCENE("Cena em Grupo", "Múltiplos personagens interagem na mesma cena."),
    DIRECTOR("Diretor + Elenco", "O narrador rege o ambiente e alterna o elenco.");
    companion object {
        fun safeParse(raw: String?) = entries.firstOrNull { it.name == raw } ?: GROUP_SCENE
    }
}

enum class AutonomyMode(val label: String, val desc: String) {
    STRICT("Estrito", "Bloqueio total: a IA nunca age, fala ou sente pelo usuário."),
    BALANCED("Equilibrado", "Pode reagir ao contexto, mas nunca toma decisões pelo usuário.");
    companion object {
        fun safeParse(raw: String?) = entries.firstOrNull { it.name == raw } ?: STRICT
    }
}

enum class UserControlDomain(val key: String, val label: String) {
    ACTIONS("ACTIONS", "Ações"),
    THOUGHTS("THOUGHTS", "Pensamentos"),
    SPEECH("SPEECH", "Falas"),
    EMOTIONS("EMOTIONS", "Emoções"),
    DECISIONS("DECISIONS", "Decisões");
    companion object {
        val defaultKeys: List<String> = entries.map { it.key }
        fun labelFor(key: String) = entries.firstOrNull { it.key == key }?.label ?: key
    }
}

enum class MessageRole {
    USER, ASSISTANT, NARRATOR, SYSTEM;
    companion object {
        fun safeParse(raw: String?) = entries.firstOrNull { it.name == raw } ?: ASSISTANT
    }
}

enum class MemoryScopeType(val label: String) {
    UNIVERSE("Universo"),
    CONVERSATION("História"),
    CHARACTER("Personagem");
    companion object {
        fun safeParse(raw: String?) = entries.firstOrNull { it.name == raw } ?: CONVERSATION
    }
}

enum class MemoryCategory(val label: String) {
    WORLD_CONTEXT("Contexto do Universo"),
    CHARACTER_PROFILE("Perfil de Personagem"),
    RELATIONSHIPS("Relações"),
    KEY_EVENTS("Eventos Importantes"),
    TIMELINE("Cronologia"),
    DISCOVERIES("Descobertas"),
    CURRENT_STATE("Estado Atual"),
    SUMMARY("Resumo de Conversa");
    companion object {
        fun safeParse(raw: String?) = entries.firstOrNull { it.name == raw } ?: KEY_EVENTS
    }
}

@Keep
@IgnoreExtraProperties
data class UserPreferences(
    @DocumentId val id: String = "default",
    val themeMode: String = "DARK",
    val accentPalette: String = "VIOLET",
    val bubbleStyle: String = "ROUNDED",
    val chatFont: String = "SANS",
    val fontSizeSp: Double = 15.0,
    val lineSpacing: Double = 1.42,
    val chatWidth: String = "NORMAL",
    val autoScroll: Boolean = true,
    val defaultProviderId: String = "openrouter",
    val defaultModelId: String = "deepseek/deepseek-chat",
    val defaultNarrativeStyle: String = "LITERARY",
    val autoSummaryInterval: Long = 20L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "themeMode" to themeMode,
        "accentPalette" to accentPalette,
        "bubbleStyle" to bubbleStyle,
        "chatFont" to chatFont,
        "fontSizeSp" to fontSizeSp.coerceIn(12.0, 24.0),
        "lineSpacing" to lineSpacing.coerceIn(1.0, 2.2),
        "chatWidth" to chatWidth,
        "autoScroll" to autoScroll,
        "defaultProviderId" to defaultProviderId.take(80),
        "defaultModelId" to defaultModelId.take(160),
        "defaultNarrativeStyle" to defaultNarrativeStyle,
        "autoSummaryInterval" to autoSummaryInterval.coerceIn(0L, 100L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = toCreateMap().toMutableMap().apply {
        remove("createdAt")
    }
}

@Keep
@IgnoreExtraProperties
data class RpgCharacter(
    @DocumentId val id: String = "",
    val name: String = "",
    val tagline: String = "",
    val description: String = "",
    val avatarEmoji: String = "✦",
    val avatarColor: String = "#7C4DFF",
    val avatarUrl: String = "",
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
    val exampleDialogues: String = "",
    val extraNotes: String = "",
    val tags: List<String> = emptyList(),
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "name" to name.trim().take(100),
        "tagline" to tagline.take(200),
        "description" to description.take(4000),
        "avatarEmoji" to avatarEmoji.take(16),
        "avatarColor" to avatarColor.take(20),
        "avatarUrl" to avatarUrl.take(500),
        "personality" to personality.take(2000),
        "temperament" to temperament.take(500),
        "backstory" to backstory.take(6000),
        "appearance" to appearance.take(2000),
        "mannerisms" to mannerisms.take(2000),
        "speechStyle" to speechStyle.take(1500),
        "preferences" to preferences.take(2000),
        "knowledge" to knowledge.take(2000),
        "limitations" to limitations.take(2000),
        "systemInstructions" to systemInstructions.take(4000),
        "initialScenario" to initialScenario.take(3000),
        "openingMessage" to openingMessage.take(4000),
        "exampleDialogues" to exampleDialogues.take(4000),
        "extraNotes" to extraNotes.take(4000),
        "tags" to tags.filter { it.isNotBlank() }.take(12),
        "archived" to archived,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = toCreateMap().toMutableMap().apply {
        remove("createdAt")
    }
}

@Keep
@IgnoreExtraProperties
data class Universe(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val setting: String = "",
    val rules: String = "",
    val history: String = "",
    val organizations: String = "",
    val locations: String = "",
    val events: String = "",
    val continuityNotes: String = "",
    val relationships: String = "",
    val characterIds: List<String> = emptyList(),
    val accentColor: String = "#7C4DFF",
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "name" to name.trim().take(120),
        "description" to description.take(4000),
        "setting" to setting.take(4000),
        "rules" to rules.take(5000),
        "history" to history.take(6000),
        "organizations" to organizations.take(4000),
        "locations" to locations.take(4000),
        "events" to events.take(4000),
        "continuityNotes" to continuityNotes.take(4000),
        "relationships" to relationships.take(5000),
        "characterIds" to characterIds.distinct().take(50),
        "accentColor" to accentColor.take(20),
        "archived" to archived,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = toCreateMap().toMutableMap().apply {
        remove("createdAt")
    }
}

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val title: String = "",
    val universeId: String = "",
    val characterIds: List<String> = emptyList(),
    val userPersonaName: String = "Viajante",
    val userPersonaDesc: String = "",
    val providerId: String = "openrouter",
    val modelId: String = "deepseek/deepseek-chat",
    val narrativeStyle: String = "LITERARY",
    val narratorEnabled: Boolean = true,
    val multiCharMode: String = "GROUP_SCENE",
    val autonomyMode: String = "STRICT",
    val userControlledNames: List<String> = emptyList(),
    val aiControlledNames: List<String> = emptyList(),
    val exclusiveUserControls: List<String> = UserControlDomain.defaultKeys,
    val temperature: Double = 0.85,
    val maxTokens: Long = 1024L,
    val frequencyPenalty: Double = 0.15,
    val repetitionPenalty: Double = 1.05,
    val autoScroll: Boolean = true,
    val lastMessagePreview: String = "",
    val messageCount: Long = 0L,
    val pinned: Boolean = false,
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "title" to title.trim().take(140).ifBlank { "Nova História" },
        "universeId" to universeId.take(128),
        "characterIds" to characterIds.distinct().take(20),
        "userPersonaName" to userPersonaName.take(80),
        "userPersonaDesc" to userPersonaDesc.take(2000),
        "providerId" to providerId.take(80),
        "modelId" to modelId.take(160),
        "narrativeStyle" to narrativeStyle,
        "narratorEnabled" to narratorEnabled,
        "multiCharMode" to multiCharMode,
        "autonomyMode" to autonomyMode,
        "userControlledNames" to userControlledNames.take(15),
        "aiControlledNames" to aiControlledNames.take(20),
        "exclusiveUserControls" to exclusiveUserControls.take(10),
        "temperature" to temperature.coerceIn(0.0, 2.0),
        "maxTokens" to maxTokens.coerceIn(64L, 16384L),
        "frequencyPenalty" to frequencyPenalty.coerceIn(0.0, 2.0),
        "repetitionPenalty" to repetitionPenalty.coerceIn(0.5, 2.0),
        "autoScroll" to autoScroll,
        "lastMessagePreview" to lastMessagePreview.take(300),
        "messageCount" to messageCount.coerceAtLeast(0L),
        "pinned" to pinned,
        "archived" to archived,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = toCreateMap().toMutableMap().apply {
        remove("createdAt")
    }
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val role: String = "ASSISTANT",
    val senderName: String = "",
    val characterId: String = "",
    val content: String = "",
    val alternatives: List<String> = emptyList(),
    val activeAlternativeIndex: Long = 0L,
    val pinned: Boolean = false,
    val modelUsed: String = "",
    val providerUsed: String = "",
    val tokenEstimate: Long = 0L,
    val orderIndex: Long = 0L,
    val interrupted: Boolean = false,
    val errorNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "role" to role,
        "senderName" to senderName.take(100),
        "characterId" to characterId.take(128),
        "content" to content.take(24000),
        "alternatives" to alternatives.take(10).map { it.take(24000) },
        "activeAlternativeIndex" to activeAlternativeIndex.coerceIn(0L, 10L),
        "pinned" to pinned,
        "modelUsed" to modelUsed.take(160),
        "providerUsed" to providerUsed.take(80),
        "tokenEstimate" to tokenEstimate.coerceAtLeast(0L),
        "orderIndex" to orderIndex.coerceAtLeast(0L),
        "interrupted" to interrupted,
        "errorNote" to errorNote.take(500),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class MemoryEntry(
    @DocumentId val id: String = "",
    val scopeType: String = "CONVERSATION",
    val scopeId: String = "",
    val category: String = "KEY_EVENTS",
    val title: String = "",
    val content: String = "",
    val autoGenerated: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "scopeType" to scopeType,
        "scopeId" to scopeId.take(128),
        "category" to category,
        "title" to title.trim().take(140),
        "content" to content.take(6000),
        "autoGenerated" to autoGenerated,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = toCreateMap().toMutableMap().apply {
        remove("createdAt")
    }
}
