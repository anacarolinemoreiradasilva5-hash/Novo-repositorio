package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.AiProviderType
import com.example.data.BubbleStyle
import com.example.data.ChatFont
import com.example.data.ChatWidth
import com.example.data.NarrativeStyle
import com.example.data.ProviderConfig
import com.example.data.ThemeMode
import com.example.data.UserPreferences
import com.example.ui.components.NoctisCard
import com.example.ui.components.NoctisField
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AccentPalette
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.LocalNoctisColors
import com.example.ui.theme.RoseError
import java.util.UUID
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    userEmail: String,
    userName: String,
    providers: List<ProviderConfig>,
    testingProviderId: String?,
    preferences: UserPreferences,
    onSaveProvider: (ProviderConfig, String?) -> Unit,
    onSetDefaultProvider: (String, String?) -> Unit,
    onRemoveProvider: (String) -> Unit,
    onTestProvider: (ProviderConfig) -> Unit,
    onUpdatePreferences: ((UserPreferences) -> UserPreferences) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var editingProvider by remember { mutableStateOf<ProviderConfig?>(null) }
    var showAddCustom by remember { mutableStateOf(false) }
    val ext = LocalNoctisColors.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Configurações & BYOK", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = EmeraldOk.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, EmeraldOk.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = EmeraldOk, modifier = Modifier.size(20.dp))
                    Text(
                        "Suas API Keys são criptografadas com AES-256 via Android Keystore, isoladas por conta e nunca enviadas para servidores intermediários ou logs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // BYOK Providers Section
        item {
            SectionHeader(
                title = "Provedores de IA (BYOK)",
                actionLabel = "+ Custom",
                onAction = { showAddCustom = true }
            )
        }

        items(providers, key = { it.id }) { p ->
            val isTesting = testingProviderId == p.id
            NoctisCard(onClick = { editingProvider = p }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(p.label, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            if (p.isDefault) StatusPill("Padrão", MaterialTheme.colorScheme.primary)
                        }
                        Text(
                            p.selectedModel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (p.hasKey) {
                                StatusPill(p.maskedKey, EmeraldOk)
                            } else {
                                StatusPill("Sem chave", AmberWarn)
                            }
                            if (!p.enabled) StatusPill("Pausado", RoseError)
                        }
                    }
                    Switch(
                        checked = p.enabled,
                        onCheckedChange = { onSaveProvider(p.copy(enabled = it), null) }
                    )
                }

                if (p.lastTestStatus.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        p.lastTestStatus,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (p.lastTestSuccess == true) EmeraldOk else RoseError
                    )
                }

                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = { onTestProvider(p) },
                        enabled = !isTesting && p.hasKey,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (isTesting) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                        }
                        Spacer(Modifier.width(4.dp))
                        Text("Testar", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { editingProvider = p },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (p.hasKey) "Editar" else "Configurar", style = MaterialTheme.typography.labelMedium)
                    }
                    if (!p.isDefault) {
                        IconButton(onClick = { onSetDefaultProvider(p.id, null) }) {
                            Icon(Icons.Rounded.Star, contentDescription = "Definir como padrão", tint = AmberWarn, modifier = Modifier.size(20.dp))
                        }
                    }
                    if (p.type == AiProviderType.CUSTOM) {
                        IconButton(onClick = { onRemoveProvider(p.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remover provedor", tint = RoseError, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }

        // Personalization Section
        item {
            SectionHeader("Personalização do Chat")
        }
        item {
            NoctisCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Tema & Cores", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = preferences.themeMode == mode.name,
                                onClick = { onUpdatePreferences { it.copy(themeMode = mode.name) } },
                                label = { Text(mode.label) }
                            )
                        }
                    }

                    Text("Cor de destaque", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AccentPalette.entries.forEach { pal ->
                            val selected = preferences.accentPalette == pal.name
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(pal.colors.glow)
                                    .border(
                                        width = if (selected) 3.dp else 0.dp,
                                        color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { onUpdatePreferences { it.copy(accentPalette = pal.name) } },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) Icon(Icons.Rounded.CheckCircle, contentDescription = pal.colors.displayName, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    Text("Estilo dos balões", style = MaterialTheme.typography.titleSmall)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BubbleStyle.entries.forEach { bs ->
                            FilterChip(
                                selected = preferences.bubbleStyle == bs.name,
                                onClick = { onUpdatePreferences { it.copy(bubbleStyle = bs.name) } },
                                label = { Text(bs.label) }
                            )
                        }
                    }

                    Text("Fonte das mensagens", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChatFont.entries.forEach { cf ->
                            FilterChip(
                                selected = preferences.chatFont == cf.name,
                                onClick = { onUpdatePreferences { it.copy(chatFont = cf.name) } },
                                label = { Text(cf.label) }
                            )
                        }
                    }

                    Text("Largura da conversa", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChatWidth.entries.forEach { cw ->
                            FilterChip(
                                selected = preferences.chatWidth == cw.name,
                                onClick = { onUpdatePreferences { it.copy(chatWidth = cw.name) } },
                                label = { Text(cw.label) }
                            )
                        }
                    }

                    Text("Tamanho do texto: ${preferences.fontSizeSp.roundToInt()} sp", style = MaterialTheme.typography.titleSmall)
                    Slider(
                        value = preferences.fontSizeSp.toFloat(),
                        onValueChange = { v -> onUpdatePreferences { it.copy(fontSizeSp = v.roundToInt().toDouble()) } },
                        valueRange = 12f..22f
                    )

                    Text("Espaçamento entre linhas: ${"%.2f".format(preferences.lineSpacing)}x", style = MaterialTheme.typography.titleSmall)
                    Slider(
                        value = preferences.lineSpacing.toFloat(),
                        onValueChange = { v -> onUpdatePreferences { it.copy(lineSpacing = v.toDouble()) } },
                        valueRange = 1.1f..2.0f
                    )

                    Text("Estilo narrativo padrão", style = MaterialTheme.typography.titleSmall)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NarrativeStyle.entries.forEach { ns ->
                            FilterChip(
                                selected = preferences.defaultNarrativeStyle == ns.name,
                                onClick = { onUpdatePreferences { it.copy(defaultNarrativeStyle = ns.name) } },
                                label = { Text(ns.label) }
                            )
                        }
                    }

                    Text("Resumo automático a cada ${if (preferences.autoSummaryInterval == 0L) "desativado" else "${preferences.autoSummaryInterval} msgs"}", style = MaterialTheme.typography.titleSmall)
                    Slider(
                        value = preferences.autoSummaryInterval.toFloat(),
                        onValueChange = { v -> onUpdatePreferences { it.copy(autoSummaryInterval = ((v / 5f).roundToInt() * 5).toLong()) } },
                        valueRange = 0f..50f
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Rolagem automática padrão", style = MaterialTheme.typography.titleSmall)
                        Switch(
                            checked = preferences.autoScroll,
                            onCheckedChange = { on -> onUpdatePreferences { it.copy(autoScroll = on) } }
                        )
                    }
                }
            }
        }

        // Account Section
        item {
            SectionHeader("Conta & Privacidade")
        }
        item {
            NoctisCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(userName.ifBlank { "Usuário NoctisRP" }, style = MaterialTheme.typography.titleMedium)
                        Text(userEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier.testTag("settings_sign_out_btn")
                    ) {
                        Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Sair")
                    }
                }
            }
        }
    }

    editingProvider?.let { prov ->
        ProviderEditorSheet(
            initial = prov,
            isNewCustom = false,
            onDismiss = { editingProvider = null },
            onSave = { updated, newKey ->
                onSaveProvider(updated, newKey)
                editingProvider = null
            }
        )
    }

    if (showAddCustom) {
        ProviderEditorSheet(
            initial = ProviderConfig(
                id = "custom_${UUID.randomUUID().toString().take(8)}",
                type = AiProviderType.CUSTOM,
                label = "API Customizada",
                baseUrl = "https://",
                selectedModel = "",
                enabled = true
            ),
            isNewCustom = true,
            onDismiss = { showAddCustom = false },
            onSave = { updated, newKey ->
                onSaveProvider(updated, newKey)
                showAddCustom = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProviderEditorSheet(
    initial: ProviderConfig,
    isNewCustom: Boolean,
    onDismiss: () -> Unit,
    onSave: (ProviderConfig, String?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var label by remember(initial) { mutableStateOf(initial.label) }
    var baseUrl by remember(initial) { mutableStateOf(initial.baseUrl) }
    var selectedModel by remember(initial) { mutableStateOf(initial.selectedModel) }
    var customModelEntry by remember { mutableStateOf("") }
    var apiKeyInput by remember { mutableStateOf("") }
    var revealKey by remember { mutableStateOf(false) }
    var setAsDefault by remember(initial) { mutableStateOf(initial.isDefault) }
    var removeExistingKey by remember { mutableStateOf(false) }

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
                if (isNewCustom) "Novo Provedor Compatível" else "Configurar ${initial.label}",
                style = MaterialTheme.typography.titleLarge
            )
            if (isNewCustom || initial.type == AiProviderType.CUSTOM) {
                NoctisField(label, { label = it }, "Nome de exibição", "Ex: Groq, Together, Mistral")
            }
            NoctisField(baseUrl, { baseUrl = it }, "URL base (HTTPS)", initial.type.defaultBaseUrl)

            OutlinedTextField(
                value = apiKeyInput,
                onValueChange = { apiKeyInput = it; removeExistingKey = false },
                label = { Text(if (initial.hasKey) "Nova API Key (deixe em branco p/ manter)" else "API Key (${initial.type.keyHint})") },
                singleLine = true,
                visualTransformation = if (revealKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { revealKey = !revealKey }) {
                        Icon(if (revealKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = "Mostrar ou ocultar chave")
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("byok_key_input")
            )

            if (initial.hasKey && apiKeyInput.isBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Chave salva: ${initial.maskedKey}", style = MaterialTheme.typography.bodySmall, color = EmeraldOk)
                    Switch(checked = removeExistingKey, onCheckedChange = { removeExistingKey = it })
                }
                if (removeExistingKey) {
                    Text("A chave será removida ao salvar.", style = MaterialTheme.typography.labelSmall, color = RoseError)
                }
            }

            if (initial.type != AiProviderType.CUSTOM) {
                Text("Modelos rápidos", style = MaterialTheme.typography.titleSmall)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    initial.allModels.forEach { m ->
                        FilterChip(
                            selected = selectedModel == m,
                            onClick = { selectedModel = m },
                            label = { Text(m.substringAfterLast("/").take(24)) }
                        )
                    }
                }
            }

            NoctisField(selectedModel, { selectedModel = it }, "ID do modelo selecionado", "Ex: deepseek/deepseek-chat-v3-0324")
            NoctisField(customModelEntry, { customModelEntry = it }, "Adicionar modelo extra à lista (opcional)")

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Definir como provedor padrão", style = MaterialTheme.typography.titleSmall)
                Switch(checked = setAsDefault, onCheckedChange = { setAsDefault = it })
            }

            Button(
                onClick = {
                    val extras = (initial.customModels + listOfNotNull(customModelEntry.trim().takeIf { it.isNotEmpty() })).distinct()
                    val finalModel = selectedModel.trim().ifBlank { customModelEntry.trim().ifBlank { initial.type.defaultModels.first() } }
                    val keyAction: String? = when {
                        removeExistingKey -> ""
                        apiKeyInput.isNotBlank() -> apiKeyInput.trim()
                        else -> null
                    }
                    onSave(
                        initial.copy(
                            label = label.trim().ifBlank { initial.type.displayName },
                            baseUrl = baseUrl.trim().trimEnd('/'),
                            selectedModel = finalModel,
                            customModels = extras,
                            isDefault = setAsDefault
                        ),
                        keyAction
                    )
                },
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("byok_save_btn")
            ) {
                Text("Salvar Provedor", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}
