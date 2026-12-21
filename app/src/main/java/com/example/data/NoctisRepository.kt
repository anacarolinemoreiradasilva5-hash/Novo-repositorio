package com.example.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class NoctisRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private fun requireUserId(expectedUid: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Sessão expirada. Entre com sua conta Google.")
        check(uid == expectedUid) { "Conta alterada; operação cancelada para isolar seus dados." }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    // --- PREFERENCES ---
    fun observePreferences(userId: String): Flow<UserPreferences> = flow {
        val path = "users/$userId/preferences/default"
        emitAll(
            userDoc(userId).collection("preferences").document("default")
                .snapshots()
                .map { snap ->
                    snap.toObject(UserPreferences::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: UserPreferences()
                }
                .catch { e ->
                    handleFlowError(e, OperationType.GET, path, userId)
                    throw e
                }
        )
    }

    suspend fun savePreferences(userId: String, prefs: UserPreferences): Result<Unit> =
        runMutation(OperationType.WRITE, "users/$userId/preferences/default") {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid).collection("preferences").document("default")
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(prefs.toUpdateMap()).await()
            } else {
                docRef.set(prefs.toCreateMap()).await()
            }
        }

    // --- CHARACTERS ---
    fun observeCharacters(userId: String): Flow<List<RpgCharacter>> = flow {
        val path = "users/$userId/characters"
        emitAll(
            userDoc(userId).collection("characters")
                .snapshots()
                .map { snap ->
                    snap.toObjects(RpgCharacter::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { e ->
                    handleFlowError(e, OperationType.LIST, path, userId)
                    throw e
                }
        )
    }

    suspend fun saveCharacter(userId: String, character: RpgCharacter): Result<String> =
        runMutationWithId(OperationType.WRITE, "users/$userId/characters/${character.id}") {
            val uid = requireUserId(userId)
            val col = userDoc(uid).collection("characters")
            if (character.id.isBlank()) {
                val docRef = col.document()
                docRef.set(character.toCreateMap()).await()
                docRef.id
            } else {
                val docRef = col.document(character.id)
                docRef.update(character.toUpdateMap()).await()
                character.id
            }
        }

    suspend fun toggleCharacterArchived(userId: String, characterId: String, archived: Boolean): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/$userId/characters/$characterId") {
            val uid = requireUserId(userId)
            userDoc(uid).collection("characters").document(characterId)
                .update(mapOf("archived" to archived, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
        }

    suspend fun duplicateCharacter(userId: String, source: RpgCharacter): Result<String> =
        saveCharacter(userId, source.copy(id = "", name = "${source.name.take(90)} (Cópia)", archived = false))

    suspend fun deleteCharacter(userId: String, characterId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "users/$userId/characters/$characterId") {
            val uid = requireUserId(userId)
            userDoc(uid).collection("characters").document(characterId).delete().await()
        }

    // --- UNIVERSES ---
    fun observeUniverses(userId: String): Flow<List<Universe>> = flow {
        val path = "users/$userId/universes"
        emitAll(
            userDoc(userId).collection("universes")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Universe::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { e ->
                    handleFlowError(e, OperationType.LIST, path, userId)
                    throw e
                }
        )
    }

    suspend fun saveUniverse(userId: String, universe: Universe): Result<String> =
        runMutationWithId(OperationType.WRITE, "users/$userId/universes/${universe.id}") {
            val uid = requireUserId(userId)
            val col = userDoc(uid).collection("universes")
            if (universe.id.isBlank()) {
                val docRef = col.document()
                docRef.set(universe.toCreateMap()).await()
                docRef.id
            } else {
                val docRef = col.document(universe.id)
                docRef.update(universe.toUpdateMap()).await()
                universe.id
            }
        }

    suspend fun deleteUniverse(userId: String, universeId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "users/$userId/universes/$universeId") {
            val uid = requireUserId(userId)
            userDoc(uid).collection("universes").document(universeId).delete().await()
        }

    // --- CONVERSATIONS ---
    fun observeConversations(userId: String): Flow<List<Conversation>> = flow {
        val path = "users/$userId/conversations"
        emitAll(
            userDoc(userId).collection("conversations")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<Conversation> { it.pinned }
                                .thenByDescending { it.updatedAt?.seconds ?: 0L }
                        )
                }
                .catch { e ->
                    handleFlowError(e, OperationType.LIST, path, userId)
                    throw e
                }
        )
    }

    suspend fun saveConversation(userId: String, conversation: Conversation): Result<String> =
        runMutationWithId(OperationType.WRITE, "users/$userId/conversations/${conversation.id}") {
            val uid = requireUserId(userId)
            val col = userDoc(uid).collection("conversations")
            if (conversation.id.isBlank()) {
                val docRef = col.document()
                docRef.set(conversation.toCreateMap()).await()
                docRef.id
            } else {
                val docRef = col.document(conversation.id)
                docRef.update(conversation.toUpdateMap()).await()
                conversation.id
            }
        }

    suspend fun updateConversationFields(
        userId: String,
        conversationId: String,
        fields: Map<String, Any>
    ): Result<Unit> = runMutation(OperationType.UPDATE, "users/$userId/conversations/$conversationId") {
        val uid = requireUserId(userId)
        val payload = fields.toMutableMap().apply {
            remove("createdAt")
            put("updatedAt", FieldValue.serverTimestamp())
        }
        userDoc(uid).collection("conversations").document(conversationId).update(payload).await()
    }

    suspend fun deleteConversation(userId: String, conversationId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "users/$userId/conversations/$conversationId") {
            val uid = requireUserId(userId)
            val convRef = userDoc(uid).collection("conversations").document(conversationId)
            val msgs = convRef.collection("messages").get().await()
            val batch = db.batch()
            msgs.documents.take(450).forEach { batch.delete(it.reference) }
            batch.delete(convRef)
            batch.commit().await()
        }

    // --- MESSAGES ---
    fun observeMessages(userId: String, conversationId: String): Flow<List<ChatMessage>> = flow {
        val path = "users/$userId/conversations/$conversationId/messages"
        emitAll(
            userDoc(userId).collection("conversations").document(conversationId)
                .collection("messages")
                .orderBy("orderIndex", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { e ->
                    handleFlowError(e, OperationType.LIST, path, userId)
                    throw e
                }
        )
    }

    suspend fun addMessage(userId: String, conversationId: String, message: ChatMessage): Result<String> =
        runMutationWithId(OperationType.CREATE, "users/$userId/conversations/$conversationId/messages") {
            val uid = requireUserId(userId)
            val convRef = userDoc(uid).collection("conversations").document(conversationId)
            val msgRef = convRef.collection("messages").document()
            msgRef.set(message.toCreateMap()).await()
            convRef.update(
                mapOf(
                    "lastMessagePreview" to message.content.replace("\n", " ").take(280),
                    "messageCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            msgRef.id
        }

    suspend fun updateMessageFields(
        userId: String,
        conversationId: String,
        messageId: String,
        fields: Map<String, Any>
    ): Result<Unit> = runMutation(
        OperationType.UPDATE,
        "users/$userId/conversations/$conversationId/messages/$messageId"
    ) {
        val uid = requireUserId(userId)
        val payload = fields.toMutableMap().apply {
            remove("createdAt")
            put("updatedAt", FieldValue.serverTimestamp())
        }
        userDoc(uid).collection("conversations").document(conversationId)
            .collection("messages").document(messageId)
            .update(payload).await()
    }

    suspend fun deleteMessage(userId: String, conversationId: String, messageId: String): Result<Unit> =
        runMutation(
            OperationType.DELETE,
            "users/$userId/conversations/$conversationId/messages/$messageId"
        ) {
            val uid = requireUserId(userId)
            val convRef = userDoc(uid).collection("conversations").document(conversationId)
            convRef.collection("messages").document(messageId).delete().await()
            convRef.update(
                mapOf(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // --- MEMORIES ---
    fun observeMemories(userId: String): Flow<List<MemoryEntry>> = flow {
        val path = "users/$userId/memories"
        emitAll(
            userDoc(userId).collection("memories")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MemoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { e ->
                    handleFlowError(e, OperationType.LIST, path, userId)
                    throw e
                }
        )
    }

    suspend fun saveMemory(userId: String, memory: MemoryEntry): Result<String> =
        runMutationWithId(OperationType.WRITE, "users/$userId/memories/${memory.id}") {
            val uid = requireUserId(userId)
            val col = userDoc(uid).collection("memories")
            if (memory.id.isBlank()) {
                val docRef = col.document()
                docRef.set(memory.toCreateMap()).await()
                docRef.id
            } else {
                val docRef = col.document(memory.id)
                docRef.update(memory.toUpdateMap()).await()
                memory.id
            }
        }

    suspend fun deleteMemory(userId: String, memoryId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "users/$userId/memories/$memoryId") {
            val uid = requireUserId(userId)
            userDoc(uid).collection("memories").document(memoryId).delete().await()
        }

    // --- IMPORT / EXPORT ---
    fun exportCharacterJson(character: RpgCharacter): String = JSONObject().apply {
        put("format", "noctisrp_character_v1")
        put("name", character.name)
        put("tagline", character.tagline)
        put("description", character.description)
        put("avatarEmoji", character.avatarEmoji)
        put("avatarColor", character.avatarColor)
        put("personality", character.personality)
        put("temperament", character.temperament)
        put("backstory", character.backstory)
        put("appearance", character.appearance)
        put("mannerisms", character.mannerisms)
        put("speechStyle", character.speechStyle)
        put("preferences", character.preferences)
        put("knowledge", character.knowledge)
        put("limitations", character.limitations)
        put("systemInstructions", character.systemInstructions)
        put("initialScenario", character.initialScenario)
        put("openingMessage", character.openingMessage)
        put("exampleDialogues", character.exampleDialogues)
        put("extraNotes", character.extraNotes)
        put("tags", JSONArray(character.tags))
    }.toString(2)

    fun parseCharacterJson(jsonText: String): Result<RpgCharacter> = try {
        val obj = JSONObject(jsonText)
        val tagsArr = obj.optJSONArray("tags") ?: JSONArray()
        val tags = buildList {
            for (i in 0 until tagsArr.length()) {
                val t = tagsArr.optString(i).trim()
                if (t.isNotEmpty()) add(t)
            }
        }.take(12)
        val name = obj.optString("name", "").trim()
        require(name.isNotEmpty()) { "JSON inválido: campo 'name' ausente." }
        Result.success(
            RpgCharacter(
                name = name.take(100),
                tagline = obj.optString("tagline", ""),
                description = obj.optString("description", ""),
                avatarEmoji = obj.optString("avatarEmoji", "✦").ifBlank { "✦" },
                avatarColor = obj.optString("avatarColor", "#7C4DFF"),
                personality = obj.optString("personality", ""),
                temperament = obj.optString("temperament", ""),
                backstory = obj.optString("backstory", ""),
                appearance = obj.optString("appearance", ""),
                mannerisms = obj.optString("mannerisms", ""),
                speechStyle = obj.optString("speechStyle", ""),
                preferences = obj.optString("preferences", ""),
                knowledge = obj.optString("knowledge", ""),
                limitations = obj.optString("limitations", ""),
                systemInstructions = obj.optString("systemInstructions", ""),
                initialScenario = obj.optString("initialScenario", ""),
                openingMessage = obj.optString("openingMessage", ""),
                exampleDialogues = obj.optString("exampleDialogues", ""),
                extraNotes = obj.optString("extraNotes", ""),
                tags = tags
            )
        )
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun exportConversationMarkdown(conv: Conversation, messages: List<ChatMessage>): String {
        val sb = StringBuilder()
        sb.appendLine("# ${conv.title}")
        sb.appendLine()
        sb.appendLine("- Estilo: ${NarrativeStyle.safeParse(conv.narrativeStyle).label}")
        sb.appendLine("- Modelo: `${conv.modelId}` (${conv.providerId})")
        sb.appendLine("- Controle Narrativo: ${AutonomyMode.safeParse(conv.autonomyMode).label}")
        sb.appendLine()
        sb.appendLine("---")
        sb.appendLine()
        messages.forEach { msg ->
            val label = when (MessageRole.safeParse(msg.role)) {
                MessageRole.USER -> "**${msg.senderName.ifBlank { conv.userPersonaName }}** (Você)"
                MessageRole.NARRATOR -> "*Narrador*"
                MessageRole.ASSISTANT -> "**${msg.senderName.ifBlank { "Personagem" }}**"
                MessageRole.SYSTEM -> "> Sistema"
            }
            sb.appendLine("### $label")
            sb.appendLine()
            sb.appendLine(msg.content)
            sb.appendLine()
        }
        return sb.toString()
    }

    private fun handleFlowError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        if (auth.currentUser?.uid == uid) {
            handleFirestoreError(firestoreError ?: error, op, path)
        }
    }

    private suspend fun runMutation(op: OperationType, path: String, block: suspend () -> Unit): Result<Unit> =
        try {
            block()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, op, path)
            Result.failure(e)
        }

    private suspend fun runMutationWithId(op: OperationType, path: String, block: suspend () -> String): Result<String> =
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, op, path)
            Result.failure(e)
        }
}
