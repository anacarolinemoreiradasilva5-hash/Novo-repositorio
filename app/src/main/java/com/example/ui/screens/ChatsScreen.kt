package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AutonomyMode
import com.example.data.Conversation
import com.example.data.MultiCharMode
import com.example.data.NarrativeStyle
import com.example.data.ProviderConfig
import com.example.data.RpgCharacter
import com.example.data.Universe
import com.example.ui.components.CharacterAvatar
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.NoctisCard
import com.example.ui.components.NoctisField
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalNoctisColors

@Composable
fun ChatsScreen(
    conversations: List<Conversation>,
    characters: List<RpgCharacter>,
    universes: List<Universe>,
    providers: List<ProviderConfig>,
    openNewSheetSignal: Int,
    preselectedCharacterId: String?,
    preselectedUniverseId: String?,
    onClearPreselection: () -> Unit,
    onOpenChat: (String) -> Unit,
    onCreateConversation: (
        title: String,
        universeId: String,
        chars: List<RpgCharacter>,
        personaName: String,
        personaDesc: String,
        style: String,
        narratorEnabled: Boolean,
        multiMode: String,
        autonomyMode: String,
        providerId: String,
        modelId: String
    ) -> Unit,
    onTogglePin: (Conversation) -> Unit,
    onToggleArchive: (Conversation) -> Unit,
    onDeleteConversation: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var search by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ATIVAS") }
    var showCreateSheet by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Conversation?>(null) }
    val ext = LocalNoctisColors.current

    // Trigger create sheet when navigated from Home/Characters/Universes
    val lastSignal = remember { mutableStateOf(0) }
    if (openNewSheetSignal != lastSignal.value) {
        lastSignal.value = openNewSheetSignal
        showCreateSheet = true
    }

    val filtered = remember(conversations, search, filterMode) {
        conversations.filter { conv ->
            val matchesFilter = when (filterMode) {
                "FIXADAS" -> conv.pinned && !conv.archived
                "ARQUIVADAS" -> conv.archived
                else -> !conv.archived
            }
            val q = search.trim().lowercase()
            val matchesSearch = q.isEmpty() ||
                conv.title.lowercase().contains(q) ||
                conv.lastMessagePreview.lowercase().contains(q) ||
                conv.modelId.lowercase().contains(q)
            matchesFilter && matchesSearch
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Chats & Histórias", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Buscar por título, cena ou modelo...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Buscar") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = ext.cardBorder,
                        focusedBorderColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("chats_search_input")
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("ATIVAS" to "Ativas", "FIXADAS" to "Fixadas", "ARQUIVADAS" to "Arquivadas").forEach { (key, label) ->
                        FilterChip(
                            selected = filterMode == key,
                            onClick = { filterMode = key },
                            label = { Text(label) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.ChatBubble,
                        title = "Nenhuma conversa aqui",
                        subtitle = "Crie uma nova história solo, em grupo ou vinculada a um universo.",
                        actionLabel = "Nova História",
                        onAction = { showCreateSheet = true }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { conv ->
                    val leadChar = characters.firstOrNull { conv.characterIds.contains(it.id) }
                    val univ = universes.firstOrNull { it.id == conv.universeId }
                    NoctisCard(onClick = { onOpenChat(conv.id) }) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CharacterAvatar(
                                name = leadChar?.name ?: conv.title,
                                emoji = leadChar?.avatarEmoji ?: "✦",
                                colorHex = leadChar?.avatarColor ?: "#7C4DFF",
                                avatarUrl = leadChar?.avatarUrl.orEmpty(),
                                size = 48.dp
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    conv.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    conv.lastMessagePreview.ifBlank { "Sem mensagens ainda · Toque para iniciar" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    StatusPill(
                                        text = conv.modelId.substringAfterLast("/").take(18),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (univ != null) {
                                        StatusPill(text = univ.name.take(16), color = MaterialTheme.colorScheme.secondary)
                                    }
                                    StatusPill(
                                        text = "${conv.messageCount} msgs",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            horizontalArrangement = Arrangement.End
                        ) {
                            IconButton(onClick = { onTogglePin(conv) }) {
                                Icon(
                                    Icons.Rounded.PushPin,
                                    contentDescription = if (conv.pinned) "Desafixar" else "Fixar",
                                    tint = if (conv.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = { onToggleArchive(conv) }) {
                                Icon(
                                    if (conv.archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                    contentDescription = if (conv.archived) "Restaurar" else "Arquivar",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = { pendingDelete = conv }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Excluir conversa",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateSheet = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 104.dp)
                .testTag("chats_new_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Nova conversa")
        }
    }

    if (showCreateSheet) {
        NewConversationSheet(
            characters = characters.filterNot { it.archived },
            universes = universes.filterNot { it.archived },
            providers = providers,
            preselectedCharId = preselectedCharacterId,
            preselectedUnivId = preselectedUniverseId,
            onDismiss = {
                showCreateSheet = false
                onClearPreselection()
            },
            onCreate = { title, uId, chars, pName, pDesc, style, narr, multi, auto, provId, modId ->
                showCreateSheet = false
                onClearPreselection()
                onCreateConversation(title, uId, chars, pName, pDesc, style, narr, multi, auto, provId, modId)
            }
        )
    }

    pendingDelete?.let { conv ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Excluir história?") },
            text = { Text("Todas as mensagens de \"${conv.title}\" serão removidas permanentemente.") },
            confirmButton = {
                Button(onClick = {
                    onDeleteConversation(conv.id)
                    pendingDelete = null
                }) { Text("Excluir") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewConversationSheet(
    characters: List<RpgCharacter>,
    universes: List<Universe>,
    providers: List<ProviderConfig>,
    preselectedCharId: String?,
    preselectedUnivId: String?,
    onDismiss: () -> Unit,
    onCreate: (String, String, List<RpgCharacter>, String, String, String, Boolean, String, String, String, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val defaultProvider = providers.firstOrNull { it.isDefault && it.enabled } ?: providers.firstOrNull()

    var title by remember { mutableStateOf("") }
    var universeId by remember { mutableStateOf(preselectedUnivId.orEmpty()) }
    val selectedCharIds = remember {
        mutableStateListOf<String>().apply {
            if (!preselectedCharId.isNullOrBlank()) add(preselectedCharId)
        }
    }
    var personaName by remember { mutableStateOf("Viajante") }
    var personaDesc by remember { mutableStateOf("") }
    var narrativeStyle by remember { mutableStateOf(NarrativeStyle.LITERARY.name) }
    var narratorEnabled by remember { mutableStateOf(true) }
    var multiMode by remember { mutableStateOf(MultiCharMode.GROUP_SCENE.name) }
    var autonomyMode by remember { mutableStateOf(AutonomyMode.STRICT.name) }
    var providerId by remember { mutableStateOf(defaultProvider?.id ?: "openrouter") }
    var modelId by remember { mutableStateOf(defaultProvider?.selectedModel ?: "deepseek/deepseek-chat-v3-0324") }

    val selectedProvider = providers.firstOrNull { it.id == providerId } ?: defaultProvider

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Nova História RPG", style = MaterialTheme.typography.headlineMedium)

            NoctisField(title, { title = it }, "Título da história", "Ex: Sombras da Cidadela")
            NoctisField(personaName, { personaName = it }, "Seu personagem (controlado por você)")
            NoctisField(personaDesc, { personaDesc = it }, "Resumo do seu personagem (opcional)", singleLine = false, maxLines = 3)

            if (characters.isNotEmpty()) {
                Text("Personagens da IA (um ou vários)", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    characters.forEach { ch ->
                        val selected = selectedCharIds.contains(ch.id)
                        FilterChip(
                            selected = selected,
                            onClick = { if (selected) selectedCharIds.remove(ch.id) else selectedCharIds.add(ch.id) },
                            label = { Text("${ch.avatarEmoji} ${ch.name}") }
                        )
                    }
                }
            }

            if (universes.isNotEmpty()) {
                Text("Universo (opcional)", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = universeId.isBlank(),
                        onClick = { universeId = "" },
                        label = { Text("Independente") }
                    )
                    universes.forEach { u ->
                        FilterChip(
                            selected = universeId == u.id,
                            onClick = { universeId = u.id },
                            label = { Text(u.name) }
                        )
                    }
                }
            }

            Text("Estilo Narrativo", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NarrativeStyle.entries.forEach { st ->
                    FilterChip(
                        selected = narrativeStyle == st.name,
                        onClick = { narrativeStyle = st.name },
                        label = { Text(st.label) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Narrador independente", style = MaterialTheme.typography.titleSmall)
                    Text("Controla ambientação e NPCs sem agir por você.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = narratorEnabled, onCheckedChange = { narratorEnabled = it })
            }

            Text("Autonomia do Usuário", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AutonomyMode.entries.forEach { am ->
                    FilterChip(
                        selected = autonomyMode == am.name,
                        onClick = { autonomyMode = am.name },
                        label = { Text(am.label) }
                    )
                }
            }

            Text("Dinâmica em Grupo", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MultiCharMode.entries.forEach { mm ->
                    FilterChip(
                        selected = multiMode == mm.name,
                        onClick = { multiMode = mm.name },
                        label = { Text(mm.label) }
                    )
                }
            }

            if (providers.isNotEmpty()) {
                Text("Provedor & Modelo", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    providers.filter { it.enabled }.forEach { p ->
                        FilterChip(
                            selected = providerId == p.id,
                            onClick = {
                                providerId = p.id
                                modelId = p.selectedModel
                            },
                            label = { Text(if (p.hasKey) "● ${p.label}" else p.label) }
                        )
                    }
                }
                if (selectedProvider != null) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        selectedProvider.allModels.forEach { m ->
                            FilterChip(
                                selected = modelId == m,
                                onClick = { modelId = m },
                                label = { Text(m.substringAfterLast("/").take(22)) }
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val chosen = characters.filter { selectedCharIds.contains(it.id) }
                    onCreate(title, universeId, chosen, personaName, personaDesc, narrativeStyle, narratorEnabled, multiMode, autonomyMode, providerId, modelId)
                },
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("create_conversation_confirm")
            ) {
                Text("Iniciar História", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}
