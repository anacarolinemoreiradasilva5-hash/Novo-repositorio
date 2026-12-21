package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MemoryCategory
import com.example.data.MemoryEntry
import com.example.data.MemoryScopeType
import com.example.data.RpgCharacter
import com.example.data.Universe
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.NoctisCard
import com.example.ui.components.NoctisField
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalNoctisColors

@Composable
fun UniversesScreen(
    universes: List<Universe>,
    characters: List<RpgCharacter>,
    memories: List<MemoryEntry>,
    openCreateSignal: Int,
    onSaveUniverse: (Universe) -> Unit,
    onDeleteUniverse: (String) -> Unit,
    onStartCampaign: (Universe) -> Unit,
    onSaveMemory: (MemoryEntry) -> Unit,
    onDeleteMemory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var editingUniverse by remember { mutableStateOf<Universe?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var memoryUniverse by remember { mutableStateOf<Universe?>(null) }
    var pendingDelete by remember { mutableStateOf<Universe?>(null) }
    val ext = LocalNoctisColors.current

    val lastSignal = remember { mutableStateOf(0) }
    if (openCreateSignal != lastSignal.value) {
        lastSignal.value = openCreateSignal
        editingUniverse = Universe()
        showEditor = true
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("Universos & Campanhas", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth().height(148.dp)
                ) {
                    Box {
                        Image(
                            painter = painterResource(id = R.drawable.img_universe_banner),
                            contentDescription = "Cidadela de fantasia arcana",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0x330A0712), Color(0xDD0A0712))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                "Bíblias de Mundo Isoladas",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                "Regras, cronologia, locais, relações e memória sem mistura entre campanhas.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD6CDE6)
                            )
                        }
                    }
                }
            }

            if (universes.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.Public,
                        title = "Nenhum universo criado",
                        subtitle = "Construa seu mundo com regras próprias, organizações, locais e relações entre personagens.",
                        actionLabel = "Criar Universo",
                        onAction = {
                            editingUniverse = Universe()
                            showEditor = true
                        }
                    )
                }
            } else {
                items(universes, key = { it.id }) { u ->
                    val linkedChars = characters.filter { u.characterIds.contains(it.id) }
                    val univMemories = memories.count { it.scopeType == MemoryScopeType.UNIVERSE.name && it.scopeId == u.id }
                    NoctisCard(onClick = { editingUniverse = u; showEditor = true }) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(u.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    u.setting.ifBlank { u.description.ifBlank { "Toque para editar lore e regras" } },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusPill("${linkedChars.size} personagem(ns)", MaterialTheme.colorScheme.primary)
                            StatusPill("$univMemories memória(s)", MaterialTheme.colorScheme.secondary)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    onClick = { onStartCampaign(u) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Rounded.ChatBubble, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                        Text("Campanha", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                Surface(
                                    onClick = { memoryUniverse = u },
                                    shape = RoundedCornerShape(14.dp),
                                    color = ext.subtleSurface
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Rounded.Psychology, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                                        Text("Lore", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                            Row {
                                IconButton(onClick = { editingUniverse = u; showEditor = true }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Editar universo", modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { pendingDelete = u }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir universo", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { editingUniverse = Universe(); showEditor = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 104.dp)
                .testTag("universes_new_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Criar universo")
        }
    }

    if (showEditor && editingUniverse != null) {
        UniverseEditorSheet(
            initial = editingUniverse!!,
            characters = characters.filterNot { it.archived },
            onDismiss = { showEditor = false },
            onSave = {
                onSaveUniverse(it)
                showEditor = false
            }
        )
    }

    memoryUniverse?.let { u ->
        UniverseMemorySheet(
            universe = u,
            memories = memories.filter { it.scopeType == MemoryScopeType.UNIVERSE.name && it.scopeId == u.id },
            onDismiss = { memoryUniverse = null },
            onSave = onSaveMemory,
            onDelete = onDeleteMemory
        )
    }

    pendingDelete?.let { u ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Excluir ${u.name}?") },
            text = { Text("O universo será removido. Suas conversas existentes serão mantidas.") },
            confirmButton = {
                Button(onClick = { onDeleteUniverse(u.id); pendingDelete = null }) { Text("Excluir") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UniverseEditorSheet(
    initial: Universe,
    characters: List<RpgCharacter>,
    onDismiss: () -> Unit,
    onSave: (Universe) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(initial) { mutableStateOf(initial.name) }
    var description by remember(initial) { mutableStateOf(initial.description) }
    var setting by remember(initial) { mutableStateOf(initial.setting) }
    var rules by remember(initial) { mutableStateOf(initial.rules) }
    var history by remember(initial) { mutableStateOf(initial.history) }
    var organizations by remember(initial) { mutableStateOf(initial.organizations) }
    var locations by remember(initial) { mutableStateOf(initial.locations) }
    var events by remember(initial) { mutableStateOf(initial.events) }
    var relationships by remember(initial) { mutableStateOf(initial.relationships) }
    var continuity by remember(initial) { mutableStateOf(initial.continuityNotes) }
    val linked = remember(initial) { mutableStateListOf<String>().apply { addAll(initial.characterIds) } }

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
                if (initial.id.isBlank()) "Novo Universo" else "Editar Universo",
                style = MaterialTheme.typography.headlineMedium
            )
            NoctisField(name, { name = it }, "Nome do universo *", "Ex: Cidadela de Aether")
            NoctisField(description, { description = it }, "Descrição geral", singleLine = false, maxLines = 4)
            NoctisField(setting, { setting = it }, "Ambientação e atmosfera", singleLine = false, maxLines = 4)
            NoctisField(rules, { rules = it }, "Regras próprias (magia, física, leis)", singleLine = false, maxLines = 4)
            NoctisField(history, { history = it }, "Contexto histórico e cronologia", singleLine = false, maxLines = 5)
            NoctisField(organizations, { organizations = it }, "Organizações e facções", singleLine = false, maxLines = 4)
            NoctisField(locations, { locations = it }, "Locais importantes", singleLine = false, maxLines = 4)
            NoctisField(events, { events = it }, "Acontecimentos canônicos", singleLine = false, maxLines = 4)
            NoctisField(relationships, { relationships = it }, "Banco de relações entre personagens", singleLine = false, maxLines = 4)
            NoctisField(continuity, { continuity = it }, "Notas de continuidade", singleLine = false, maxLines = 4)

            if (characters.isNotEmpty()) {
                Text("Personagens vinculados", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    characters.forEach { ch ->
                        val sel = linked.contains(ch.id)
                        FilterChip(
                            selected = sel,
                            onClick = { if (sel) linked.remove(ch.id) else linked.add(ch.id) },
                            label = { Text("${ch.avatarEmoji} ${ch.name}") }
                        )
                    }
                }
            }

            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            name = name.trim(),
                            description = description,
                            setting = setting,
                            rules = rules,
                            history = history,
                            organizations = organizations,
                            locations = locations,
                            events = events,
                            relationships = relationships,
                            continuityNotes = continuity,
                            characterIds = linked.toList()
                        )
                    )
                },
                enabled = name.trim().isNotEmpty(),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("universe_save_button")
            ) {
                Text("Salvar Universo", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UniverseMemorySheet(
    universe: Universe,
    memories: List<MemoryEntry>,
    onDismiss: () -> Unit,
    onSave: (MemoryEntry) -> Unit,
    onDelete: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(MemoryCategory.WORLD_CONTEXT) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Memória de ${universe.name}", style = MaterialTheme.typography.titleLarge)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MemoryCategory.entries.forEach { cat ->
                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label) })
                }
            }
            NoctisField(title, { title = it }, "Título da nota")
            NoctisField(content, { content = it }, "Fato / continuidade", singleLine = false, maxLines = 4)
            Button(
                onClick = {
                    if (title.isNotBlank() && content.isNotBlank()) {
                        onSave(
                            MemoryEntry(
                                scopeType = MemoryScopeType.UNIVERSE.name,
                                scopeId = universe.id,
                                category = category.name,
                                title = title.trim(),
                                content = content.trim()
                            )
                        )
                        title = ""
                        content = ""
                    }
                },
                enabled = title.isNotBlank() && content.isNotBlank(),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Adicionar à Lore do Universo") }

            memories.forEach { m ->
                NoctisCard {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            StatusPill(MemoryCategory.safeParse(m.category).label, MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.height(4.dp))
                            Text(m.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(m.content, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onDelete(m.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
