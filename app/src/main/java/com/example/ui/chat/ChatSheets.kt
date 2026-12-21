package com.example.ui.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AutonomyMode
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.data.MemoryCategory
import com.example.data.MemoryEntry
import com.example.data.MemoryScopeType
import com.example.data.MultiCharMode
import com.example.data.NarrativeStyle
import com.example.data.ProviderConfig
import com.example.data.RpgCharacter
import com.example.data.Universe
import com.example.data.UserControlDomain
import com.example.ui.components.NoctisCard
import com.example.ui.components.NoctisField
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.LocalNoctisColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelSwitcherSheet(
    conversation: Conversation,
    providers: List<ProviderConfig>,
    onSelect: (providerId: String, modelId: String) -> Unit,
    onOpenByok: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var customModel by remember { mutableStateOf("") }
    var selectedProviderId by remember { mutableStateOf(conversation.providerId) }
    val activeProv = providers.firstOrNull { it.id == selectedProviderId } ?: providers.firstOrNull()
    val ext = LocalNoctisColors.current

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Trocar Modelo (sem perder contexto)", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = { onDismiss(); onOpenByok() }) {
                    Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("BYOK")
                }
            }

            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                providers.filter { it.enabled }.forEach { p ->
                    FilterChip(
                        selected = p.id == selectedProviderId,
                        onClick = { selectedProviderId = p.id },
                        label = {
                            Text(if (p.hasKey) "● ${p.label}" else p.label)
                        }
                    )
                }
            }

            activeProv?.let { prov ->
                if (!prov.hasKey) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AmberWarn.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, AmberWarn.copy(alpha = 0.4f))
                    ) {
                        Text(
                            "Este provedor ainda não tem API Key. Configure em Ajustes → BYOK.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberWarn,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                prov.allModels.forEach { m ->
                    val isCurrent = conversation.providerId == prov.id && conversation.modelId == m
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else ext.subtleSurface,
                        border = BorderStroke(1.dp, if (isCurrent) MaterialTheme.colorScheme.primary else ext.cardBorder),
                        modifier = Modifier.fillMaxWidth().clickable {
                            onSelect(prov.id, m)
                            onDismiss()
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(m, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            if (isCurrent) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Ativo", tint = EmeraldOk, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                NoctisField(customModel, { customModel = it }, "Outro ID de modelo", "Ex: anthropic/claude-sonnet-4")
                OutlinedButton(
                    onClick = {
                        if (customModel.isNotBlank()) {
                            onSelect(prov.id, customModel.trim())
                            onDismiss()
                        }
                    },
                    enabled = customModel.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Usar este modelo nesta conversa") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NarrativeControlSheet(
    conversation: Conversation,
    characters: List<RpgCharacter>,
    onSave: (Map<String, Any>) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var style by remember(conversation) { mutableStateOf(conversation.narrativeStyle) }
    var narrator by remember(conversation) { mutableStateOf(conversation.narratorEnabled) }
    var autonomy by remember(conversation) { mutableStateOf(conversation.autonomyMode) }
    var multiMode by remember(conversation) { mutableStateOf(conversation.multiCharMode) }
    var personaName by remember(conversation) { mutableStateOf(conversation.userPersonaName) }
    var personaDesc by remember(conversation) { mutableStateOf(conversation.userPersonaDesc) }
    var userControlledRaw by remember(conversation) {
        mutableStateOf(conversation.userControlledNames.ifEmpty { listOf(conversation.userPersonaName) }.joinToString(", "))
    }
    var aiControlledRaw by remember(conversation) {
        mutableStateOf(
            conversation.aiControlledNames.ifEmpty { characters.map { it.name } }.joinToString(", ")
        )
    }
    val exclusive = remember(conversation) {
        mutableStateListOf<String>().apply {
            addAll(conversation.exclusiveUserControls.ifEmpty { UserControlDomain.defaultKeys })
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Controle Narrativo & Autonomia", style = MaterialTheme.typography.titleLarge)
            }
            Text(
                "A IA respeitará rigorosamente o que pertence exclusivamente a você.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text("Estilo Narrativo", style = MaterialTheme.typography.titleSmall)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NarrativeStyle.entries.forEach { st ->
                    FilterChip(selected = style == st.name, onClick = { style = st.name }, label = { Text(st.label) })
                }
            }

            Text("Rigor de Autonomia", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AutonomyMode.entries.forEach { am ->
                    FilterChip(selected = autonomy == am.name, onClick = { autonomy = am.name }, label = { Text(am.label) })
                }
            }

            Text("Exclusivo do Usuário (IA proibida de assumir)", style = MaterialTheme.typography.titleSmall)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                UserControlDomain.entries.forEach { dom ->
                    val sel = exclusive.contains(dom.key)
                    FilterChip(
                        selected = sel,
                        onClick = { if (sel && exclusive.size > 1) exclusive.remove(dom.key) else if (!sel) exclusive.add(dom.key) },
                        label = { Text(dom.label) }
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Narrador independente", style = MaterialTheme.typography.titleSmall)
                    Text("Ambientação, eventos e NPCs secundários.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = narrator, onCheckedChange = { narrator = it })
            }

            Text("Cenas com Múltiplos Personagens", style = MaterialTheme.typography.titleSmall)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MultiCharMode.entries.forEach { mm ->
                    FilterChip(selected = multiMode == mm.name, onClick = { multiMode = mm.name }, label = { Text(mm.label) })
                }
            }

            NoctisField(personaName, { personaName = it }, "Seu personagem principal")
            NoctisField(personaDesc, { personaDesc = it }, "Descrição do seu personagem", singleLine = false, maxLines = 3)
            NoctisField(userControlledRaw, { userControlledRaw = it }, "Personagens controlados por você (vírgula)")
            NoctisField(aiControlledRaw, { aiControlledRaw = it }, "Personagens controlados pela IA (vírgula)")

            Button(
                onClick = {
                    val userNames = userControlledRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(15)
                    val aiNames = aiControlledRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(20)
                    onSave(
                        mapOf(
                            "narrativeStyle" to style,
                            "narratorEnabled" to narrator,
                            "autonomyMode" to autonomy,
                            "multiCharMode" to multiMode,
                            "userPersonaName" to personaName.trim().ifBlank { "Viajante" },
                            "userPersonaDesc" to personaDesc,
                            "userControlledNames" to userNames,
                            "aiControlledNames" to aiNames,
                            "exclusiveUserControls" to exclusive.toList()
                        )
                    )
                    onDismiss()
                },
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Aplicar Regras Narrativas", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemoryManagerSheet(
    conversation: Conversation,
    universe: Universe?,
    characters: List<RpgCharacter>,
    memories: List<MemoryEntry>,
    isSummarizing: Boolean,
    onSummarizeNow: () -> Unit,
    onSaveMemory: (MemoryEntry) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var scopeFilter by remember { mutableStateOf(MemoryScopeType.CONVERSATION) }
    var newCategory by remember { mutableStateOf(MemoryCategory.KEY_EVENTS) }
    var newTitle by remember { mutableStateOf("") }
    var newContent by remember { mutableStateOf("") }

    val filtered = remember(memories, scopeFilter, conversation, universe, characters) {
        memories.filter { m ->
            when (scopeFilter) {
                MemoryScopeType.CONVERSATION -> m.scopeType == MemoryScopeType.CONVERSATION.name && m.scopeId == conversation.id
                MemoryScopeType.UNIVERSE -> universe != null && m.scopeType == MemoryScopeType.UNIVERSE.name && m.scopeId == universe.id
                MemoryScopeType.CHARACTER -> m.scopeType == MemoryScopeType.CHARACTER.name && conversation.characterIds.contains(m.scopeId)
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Memória & Continuidade", style = MaterialTheme.typography.titleLarge)
            Text(
                "Isolada por história, universo e personagem para nunca misturar campanhas.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedButton(
                onClick = onSummarizeNow,
                enabled = !isSummarizing,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isSummarizing) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Gerando resumo...")
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Gerar resumo automático desta conversa")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MemoryScopeType.entries.forEach { sc ->
                    FilterChip(selected = scopeFilter == sc, onClick = { scopeFilter = sc }, label = { Text(sc.label) })
                }
            }

            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MemoryCategory.entries.forEach { cat ->
                    FilterChip(selected = newCategory == cat, onClick = { newCategory = cat }, label = { Text(cat.label) })
                }
            }

            val canCreateScope = when (scopeFilter) {
                MemoryScopeType.CONVERSATION -> true
                MemoryScopeType.UNIVERSE -> universe != null
                MemoryScopeType.CHARACTER -> characters.isNotEmpty()
            }

            if (canCreateScope) {
                NoctisField(newTitle, { newTitle = it }, "Título da memória", "Ex: Pacto na torre norte")
                NoctisField(newContent, { newContent = it }, "Conteúdo persistente", singleLine = false, maxLines = 4)
                Button(
                    onClick = {
                        val scopeId = when (scopeFilter) {
                            MemoryScopeType.CONVERSATION -> conversation.id
                            MemoryScopeType.UNIVERSE -> universe?.id.orEmpty()
                            MemoryScopeType.CHARACTER -> characters.firstOrNull()?.id.orEmpty()
                        }
                        if (newTitle.isNotBlank() && newContent.isNotBlank() && scopeId.isNotBlank()) {
                            onSaveMemory(
                                MemoryEntry(
                                    scopeType = scopeFilter.name,
                                    scopeId = scopeId,
                                    category = newCategory.name,
                                    title = newTitle.trim(),
                                    content = newContent.trim()
                                )
                            )
                            newTitle = ""
                            newContent = ""
                        }
                    },
                    enabled = newTitle.isNotBlank() && newContent.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Salvar em ${scopeFilter.label}") }
            }

            if (filtered.isEmpty()) {
                Text(
                    "Nenhuma memória registrada neste escopo ainda.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                filtered.forEach { mem ->
                    NoctisCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill(MemoryCategory.safeParse(mem.category).label, MaterialTheme.colorScheme.primary)
                                    if (mem.autoGenerated) StatusPill("Auto", MaterialTheme.colorScheme.tertiary)
                                }
                                Text(mem.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text(mem.content, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeleteMemory(mem.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir memória", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatParamsSheet(
    conversation: Conversation,
    onSave: (Map<String, Any>) -> Unit,
    onExportMarkdown: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var temperature by remember(conversation) { mutableDoubleStateOf(conversation.temperature) }
    var maxTokens by remember(conversation) { mutableFloatStateOf(conversation.maxTokens.toFloat()) }
    var freqPenalty by remember(conversation) { mutableDoubleStateOf(conversation.frequencyPenalty) }
    var repPenalty by remember(conversation) { mutableDoubleStateOf(conversation.repetitionPenalty) }
    var autoScroll by remember(conversation) { mutableStateOf(conversation.autoScroll) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Parâmetros da Conversa", style = MaterialTheme.typography.titleLarge)

            Text("Temperatura: ${"%.2f".format(temperature)}", style = MaterialTheme.typography.titleSmall)
            Slider(value = temperature.toFloat(), onValueChange = { temperature = it.toDouble() }, valueRange = 0f..2f)

            Text("Limite de Tokens: ${maxTokens.roundToInt()}", style = MaterialTheme.typography.titleSmall)
            Slider(value = maxTokens, onValueChange = { maxTokens = (it / 64f).roundToInt() * 64f }, valueRange = 128f..4096f)

            Text("Penalidade de Frequência: ${"%.2f".format(freqPenalty)}", style = MaterialTheme.typography.titleSmall)
            Slider(value = freqPenalty.toFloat(), onValueChange = { freqPenalty = it.toDouble() }, valueRange = 0f..2f)

            Text("Penalidade de Repetição: ${"%.2f".format(repPenalty)}", style = MaterialTheme.typography.titleSmall)
            Slider(value = repPenalty.toFloat(), onValueChange = { repPenalty = it.toDouble() }, valueRange = 0.5f..2f)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Rolagem automática", style = MaterialTheme.typography.titleSmall)
                Switch(checked = autoScroll, onCheckedChange = { autoScroll = it })
            }

            Button(
                onClick = {
                    onSave(
                        mapOf(
                            "temperature" to temperature.coerceIn(0.0, 2.0),
                            "maxTokens" to maxTokens.roundToInt().toLong().coerceIn(64L, 16384L),
                            "frequencyPenalty" to freqPenalty.coerceIn(0.0, 2.0),
                            "repetitionPenalty" to repPenalty.coerceIn(0.5, 2.0),
                            "autoScroll" to autoScroll
                        )
                    )
                    onDismiss()
                },
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Salvar Parâmetros") }

            OutlinedButton(
                onClick = { onExportMarkdown(); onDismiss() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Exportar conversa (Markdown)")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PinnedMessagesSheet(
    messages: List<ChatMessage>,
    onUnpin: (ChatMessage) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Mensagens Fixadas (${messages.size})", style = MaterialTheme.typography.titleLarge)
            if (messages.isEmpty()) {
                Text(
                    "Fixe cenas importantes no chat para consultá-las rapidamente.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                messages.forEach { m ->
                    NoctisCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(m.senderName.ifBlank { m.role }, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(4.dp))
                                Text(m.content, style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = { onUnpin(m) }) {
                                Icon(Icons.Rounded.PushPin, contentDescription = "Desafixar", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
