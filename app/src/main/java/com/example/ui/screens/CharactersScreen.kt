package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CharacterDraft
import com.example.data.RpgCharacter
import com.example.ui.components.AvatarGlyphs
import com.example.ui.components.AvatarPaletteHexes
import com.example.ui.components.CharacterAvatar
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.NoctisCard
import com.example.ui.components.NoctisField
import com.example.ui.components.StatusPill
import com.example.ui.components.parseHexColor
import com.example.ui.theme.LocalNoctisColors

@Composable
fun CharactersScreen(
    characters: List<RpgCharacter>,
    isDraftingWithAi: Boolean,
    openCreateSignal: Int,
    onSaveCharacter: (RpgCharacter) -> Unit,
    onDuplicate: (RpgCharacter) -> Unit,
    onArchive: (String, Boolean) -> Unit,
    onDelete: (String) -> Unit,
    onStartChat: (RpgCharacter) -> Unit,
    onExportJson: (RpgCharacter) -> String,
    onImportJson: (String, (RpgCharacter) -> Unit) -> Unit,
    onGenerateWithAi: (String, (CharacterDraft) -> Unit) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var showArchived by remember { mutableStateOf(false) }
    var editingChar by remember { mutableStateOf<RpgCharacter?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var exportPreview by remember { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<RpgCharacter?>(null) }
    val ext = LocalNoctisColors.current

    val lastSignal = remember { mutableStateOf(0) }
    if (openCreateSignal != lastSignal.value) {
        lastSignal.value = openCreateSignal
        editingChar = RpgCharacter()
        showEditor = true
    }

    val filtered = remember(characters, search, showArchived) {
        characters.filter { ch ->
            ch.archived == showArchived && (
                search.isBlank() ||
                    ch.name.contains(search, ignoreCase = true) ||
                    ch.tagline.contains(search, ignoreCase = true) ||
                    ch.tags.any { it.contains(search, ignoreCase = true) }
                )
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Personagens", style = MaterialTheme.typography.headlineMedium)
                    TextButton(
                        onClick = { showImportDialog = true },
                        modifier = Modifier.testTag("char_import_btn")
                    ) {
                        Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Importar")
                    }
                }
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Buscar por nome, tag ou arquétipo...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Buscar") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = ext.cardBorder,
                        focusedBorderColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !showArchived, onClick = { showArchived = false }, label = { Text("Ativos") })
                    FilterChip(selected = showArchived, onClick = { showArchived = true }, label = { Text("Arquivados") })
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.Person,
                        title = if (showArchived) "Nenhum arquivado" else "Crie seu primeiro personagem",
                        subtitle = "Configure personalidade, voz, história, limitações e instruções permanentes — ou gere com IA via BYOK.",
                        actionLabel = "Novo Personagem",
                        onAction = {
                            editingChar = RpgCharacter()
                            showEditor = true
                        }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { ch ->
                    NoctisCard(onClick = {
                        editingChar = ch
                        showEditor = true
                    }) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CharacterAvatar(ch.name, ch.avatarEmoji, ch.avatarColor, ch.avatarUrl, size = 54.dp)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(ch.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    ch.tagline.ifBlank { ch.description.ifBlank { "Sem descrição" } },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (ch.tags.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        ch.tags.take(4).forEach { tag ->
                                            StatusPill(tag, MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = { onStartChat(ch) },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.ChatBubble, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    Text("Interpretar", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Row {
                                IconButton(onClick = { editingChar = ch; showEditor = true }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Editar", modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { onDuplicate(ch) }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicar", modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { exportPreview = onExportJson(ch) }) {
                                    Icon(Icons.Rounded.Download, contentDescription = "Exportar JSON", modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { onArchive(ch.id, !ch.archived) }) {
                                    Icon(if (ch.archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive, contentDescription = "Arquivar", modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { pendingDelete = ch }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingChar = RpgCharacter()
                showEditor = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 104.dp)
                .testTag("characters_new_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Criar personagem")
        }
    }

    if (showEditor && editingChar != null) {
        CharacterEditorSheet(
            initial = editingChar!!,
            isDraftingWithAi = isDraftingWithAi,
            onDismiss = { showEditor = false },
            onSave = {
                onSaveCharacter(it)
                showEditor = false
            },
            onGenerateWithAi = onGenerateWithAi
        )
    }

    if (showImportDialog) {
        var jsonInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Importar Personagem (JSON)") },
            text = {
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = { jsonInput = it },
                    placeholder = { Text("Cole o JSON exportado do NoctisRP...") },
                    minLines = 5,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onImportJson(jsonInput) { showImportDialog = false }
                }) { Text("Importar") }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancelar") }
            }
        )
    }

    exportPreview?.let { json ->
        AlertDialog(
            onDismissRequest = { exportPreview = null },
            title = { Text("Exportar Personagem (JSON)") },
            text = {
                OutlinedTextField(
                    value = json,
                    onValueChange = {},
                    readOnly = true,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cb.setPrimaryClip(ClipData.newPlainText("NoctisRP Character JSON", json))
                    onNotify("JSON copiado para a área de transferência!")
                    exportPreview = null
                }) { Text("Copiar JSON") }
            },
            dismissButton = {
                TextButton(onClick = { exportPreview = null }) { Text("Fechar") }
            }
        )
    }

    pendingDelete?.let { ch ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Excluir ${ch.name}?") },
            text = { Text("Essa ação remove o personagem permanentemente.") },
            confirmButton = {
                Button(onClick = {
                    onDelete(ch.id)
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
private fun CharacterEditorSheet(
    initial: RpgCharacter,
    isDraftingWithAi: Boolean,
    onDismiss: () -> Unit,
    onSave: (RpgCharacter) -> Unit,
    onGenerateWithAi: (String, (CharacterDraft) -> Unit) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(initial) { mutableStateOf(initial.name) }
    var tagline by remember(initial) { mutableStateOf(initial.tagline) }
    var avatarEmoji by remember(initial) { mutableStateOf(initial.avatarEmoji) }
    var avatarColor by remember(initial) { mutableStateOf(initial.avatarColor) }
    var avatarUrl by remember(initial) { mutableStateOf(initial.avatarUrl) }
    var description by remember(initial) { mutableStateOf(initial.description) }
    var personality by remember(initial) { mutableStateOf(initial.personality) }
    var temperament by remember(initial) { mutableStateOf(initial.temperament) }
    var backstory by remember(initial) { mutableStateOf(initial.backstory) }
    var appearance by remember(initial) { mutableStateOf(initial.appearance) }
    var mannerisms by remember(initial) { mutableStateOf(initial.mannerisms) }
    var speechStyle by remember(initial) { mutableStateOf(initial.speechStyle) }
    var preferences by remember(initial) { mutableStateOf(initial.preferences) }
    var knowledge by remember(initial) { mutableStateOf(initial.knowledge) }
    var limitations by remember(initial) { mutableStateOf(initial.limitations) }
    var systemInstructions by remember(initial) { mutableStateOf(initial.systemInstructions) }
    var initialScenario by remember(initial) { mutableStateOf(initial.initialScenario) }
    var openingMessage by remember(initial) { mutableStateOf(initial.openingMessage) }
    var exampleDialogues by remember(initial) { mutableStateOf(initial.exampleDialogues) }
    var extraNotes by remember(initial) { mutableStateOf(initial.extraNotes) }
    var tagsRaw by remember(initial) { mutableStateOf(initial.tags.joinToString(", ")) }
    var aiConcept by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                if (initial.id.isBlank()) "Novo Personagem" else "Editar Personagem",
                style = MaterialTheme.typography.headlineMedium
            )

            // AI-Assisted creation box
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text("Criar com auxílio da sua IA (BYOK)", style = MaterialTheme.typography.titleSmall)
                    }
                    NoctisField(aiConcept, { aiConcept = it }, "Conceito", "Ex: Alquimista cínica de uma cidade submersa...")
                    OutlinedButton(
                        onClick = {
                            if (aiConcept.isNotBlank()) {
                                onGenerateWithAi(aiConcept) { draft ->
                                    if (draft.name.isNotBlank()) name = draft.name
                                    if (draft.tagline.isNotBlank()) tagline = draft.tagline
                                    if (draft.description.isNotBlank()) description = draft.description
                                    if (draft.personality.isNotBlank()) personality = draft.personality
                                    if (draft.temperament.isNotBlank()) temperament = draft.temperament
                                    if (draft.backstory.isNotBlank()) backstory = draft.backstory
                                    if (draft.appearance.isNotBlank()) appearance = draft.appearance
                                    if (draft.mannerisms.isNotBlank()) mannerisms = draft.mannerisms
                                    if (draft.speechStyle.isNotBlank()) speechStyle = draft.speechStyle
                                    if (draft.preferences.isNotBlank()) preferences = draft.preferences
                                    if (draft.knowledge.isNotBlank()) knowledge = draft.knowledge
                                    if (draft.limitations.isNotBlank()) limitations = draft.limitations
                                    if (draft.systemInstructions.isNotBlank()) systemInstructions = draft.systemInstructions
                                    if (draft.initialScenario.isNotBlank()) initialScenario = draft.initialScenario
                                    if (draft.openingMessage.isNotBlank()) openingMessage = draft.openingMessage
                                    if (draft.exampleDialogues.isNotBlank()) exampleDialogues = draft.exampleDialogues
                                }
                            }
                        },
                        enabled = !isDraftingWithAi && aiConcept.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isDraftingWithAi) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.size(8.dp))
                            Text("Gerando ficha...")
                        } else {
                            Text("Preencher ficha com IA")
                        }
                    }
                }
            }

            // Avatar picker
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CharacterAvatar(name.ifBlank { "P" }, avatarEmoji, avatarColor, avatarUrl, size = 60.dp)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AvatarGlyphs.forEach { g ->
                            Surface(
                                shape = CircleShape,
                                color = if (avatarEmoji == g) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable { avatarEmoji = g }
                            ) {
                                Box(contentAlignment = Alignment.Center) { Text(g) }
                            }
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AvatarPaletteHexes.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(hex, Color.Magenta))
                                    .border(
                                        width = if (avatarColor == hex) 2.5.dp else 0.dp,
                                        color = if (avatarColor == hex) Color.White else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { avatarColor = hex }
                            )
                        }
                    }
                }
            }

            NoctisField(name, { name = it }, "Nome *", "Ex: Nyx Vane")
            NoctisField(tagline, { tagline = it }, "Subtítulo / Arquétipo", "Ex: Arquivista das Sombras")
            NoctisField(avatarUrl, { avatarUrl = it }, "URL do avatar (opcional, https://)")
            NoctisField(tagsRaw, { tagsRaw = it }, "Tags (separadas por vírgula)", "fantasia, mistério, cyberpunk")
            NoctisField(description, { description = it }, "Descrição geral", singleLine = false, maxLines = 4)
            NoctisField(personality, { personality = it }, "Personalidade", singleLine = false, maxLines = 4)
            NoctisField(temperament, { temperament = it }, "Temperamento")
            NoctisField(backstory, { backstory = it }, "História e antecedentes", singleLine = false, maxLines = 5)
            NoctisField(appearance, { appearance = it }, "Aparência física", singleLine = false, maxLines = 3)
            NoctisField(mannerisms, { mannerisms = it }, "Maneirismos e comportamento", singleLine = false, maxLines = 3)
            NoctisField(speechStyle, { speechStyle = it }, "Estilo de fala", singleLine = false, maxLines = 3)
            NoctisField(preferences, { preferences = it }, "Preferências e gostos", singleLine = false, maxLines = 3)
            NoctisField(knowledge, { knowledge = it }, "Conhecimentos", singleLine = false, maxLines = 3)
            NoctisField(limitations, { limitations = it }, "Limitações e fraquezas", singleLine = false, maxLines = 3)
            NoctisField(systemInstructions, { systemInstructions = it }, "Instruções permanentes de interpretação", singleLine = false, maxLines = 5)
            NoctisField(initialScenario, { initialScenario = it }, "Cenário inicial", singleLine = false, maxLines = 4)
            NoctisField(openingMessage, { openingMessage = it }, "Mensagem de abertura", singleLine = false, maxLines = 4)
            NoctisField(exampleDialogues, { exampleDialogues = it }, "Exemplos de diálogos", singleLine = false, maxLines = 4)
            NoctisField(extraNotes, { extraNotes = it }, "Campos personalizados / notas extras", singleLine = false, maxLines = 4)

            Button(
                onClick = {
                    val tags = tagsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(12)
                    onSave(
                        initial.copy(
                            name = name.trim(),
                            tagline = tagline,
                            avatarEmoji = avatarEmoji,
                            avatarColor = avatarColor,
                            avatarUrl = avatarUrl.trim().takeIf { it.startsWith("https://") }.orEmpty(),
                            description = description,
                            personality = personality,
                            temperament = temperament,
                            backstory = backstory,
                            appearance = appearance,
                            mannerisms = mannerisms,
                            speechStyle = speechStyle,
                            preferences = preferences,
                            knowledge = knowledge,
                            limitations = limitations,
                            systemInstructions = systemInstructions,
                            initialScenario = initialScenario,
                            openingMessage = openingMessage,
                            exampleDialogues = exampleDialogues,
                            extraNotes = extraNotes,
                            tags = tags
                        )
                    )
                },
                enabled = name.trim().isNotEmpty(),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("character_save_button")
            ) {
                Text("Salvar Personagem", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}
