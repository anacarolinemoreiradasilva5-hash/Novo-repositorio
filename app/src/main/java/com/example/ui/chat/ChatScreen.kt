package com.example.ui.chat

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BubbleStyle
import com.example.data.ChatFont
import com.example.data.ChatMessage
import com.example.data.ChatWidth
import com.example.data.Conversation
import com.example.data.MemoryEntry
import com.example.data.MessageRole
import com.example.data.ProviderConfig
import com.example.data.RpgCharacter
import com.example.data.Universe
import com.example.data.UserPreferences
import com.example.ui.components.CharacterAvatar
import com.example.ui.components.StatusPill
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LiteraryFontFamily
import com.example.ui.theme.LocalNoctisColors
import com.example.viewmodel.StreamingState

@Composable
fun ChatScreen(
    conversation: Conversation,
    messages: List<ChatMessage>,
    characters: List<RpgCharacter>,
    universe: Universe?,
    memories: List<MemoryEntry>,
    providers: List<ProviderConfig>,
    preferences: UserPreferences,
    streamingState: StreamingState,
    isSummarizing: Boolean,
    onBack: () -> Unit,
    onOpenByokSettings: () -> Unit,
    onSendMessage: (text: String, asNarrator: Boolean) -> Unit,
    onStopGeneration: () -> Unit,
    onRegenerate: (ChatMessage) -> Unit,
    onContinue: (ChatMessage) -> Unit,
    onResend: (ChatMessage) -> Unit,
    onEditMessage: (ChatMessage, String) -> Unit,
    onSwitchAlternative: (ChatMessage, Int) -> Unit,
    onTogglePin: (ChatMessage) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onUpdateConvSettings: (Map<String, Any>) -> Unit,
    onSummarizeNow: () -> Unit,
    onSaveMemory: (MemoryEntry) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onExportMarkdown: () -> String,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val ext = LocalNoctisColors.current
    val listState = rememberLazyListState()
    var inputText by remember { mutableStateOf("") }
    var sendAsNarrator by remember { mutableStateOf(false) }

    var showModelSheet by remember { mutableStateOf(false) }
    var showControlSheet by remember { mutableStateOf(false) }
    var showMemorySheet by remember { mutableStateOf(false) }
    var showParamsSheet by remember { mutableStateOf(false) }
    var showPinnedSheet by remember { mutableStateOf(false) }
    var editingMsg by remember { mutableStateOf<ChatMessage?>(null) }

    val activeChars = remember(characters, conversation.characterIds) {
        characters.filter { conversation.characterIds.contains(it.id) }
    }
    val leadChar = activeChars.firstOrNull()

    val chatFontFamily = when (ChatFont.safeParse(preferences.chatFont)) {
        ChatFont.SERIF -> LiteraryFontFamily
        ChatFont.DISPLAY -> DisplayFontFamily
        ChatFont.SANS -> BodyFontFamily
    }
    val bubbleStyle = BubbleStyle.safeParse(preferences.bubbleStyle)
    val maxBubbleWidth = when (ChatWidth.safeParse(preferences.chatWidth)) {
        ChatWidth.COMPACT -> 360.dp
        ChatWidth.NORMAL -> 540.dp
        ChatWidth.WIDE -> 860.dp
    }
    val textSize = preferences.fontSizeSp.toFloat().coerceIn(12f, 22f).sp
    val lineHeight = (preferences.fontSizeSp * preferences.lineSpacing).toFloat().sp

    LaunchedEffect(messages.size, streamingState.partialText.length) {
        if (conversation.autoScroll && (messages.isNotEmpty() || streamingState.isGenerating)) {
            val target = (messages.size + if (streamingState.isGenerating) 1 else 0).coerceAtLeast(0)
            listState.animateScrollToItem(target.coerceAtMost(messages.size))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Top Header
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            border = BorderStroke(0.5.dp, ext.cardBorder.copy(alpha = 0.6f))
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
                    }
                    CharacterAvatar(
                        name = leadChar?.name ?: conversation.title,
                        emoji = leadChar?.avatarEmoji ?: "✦",
                        colorHex = leadChar?.avatarColor ?: "#7C4DFF",
                        avatarUrl = leadChar?.avatarUrl.orEmpty(),
                        size = 38.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            conversation.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showModelSheet = true }
                                .padding(vertical = 2.dp)
                                .testTag("chat_model_switcher")
                        ) {
                            Text(
                                conversation.modelId.substringAfterLast("/").take(22),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text("▾", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    IconButton(onClick = { showControlSheet = true }, modifier = Modifier.testTag("chat_control_btn")) {
                        Icon(Icons.Rounded.Shield, contentDescription = "Controle narrativo", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(21.dp))
                    }
                    IconButton(onClick = { showMemorySheet = true }, modifier = Modifier.testTag("chat_memory_btn")) {
                        Icon(Icons.Rounded.Psychology, contentDescription = "Memória", modifier = Modifier.size(21.dp))
                    }
                    IconButton(onClick = { showPinnedSheet = true }) {
                        Icon(Icons.Rounded.PushPin, contentDescription = "Mensagens fixadas", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { showParamsSheet = true }, modifier = Modifier.testTag("chat_params_btn")) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Parâmetros", modifier = Modifier.size(21.dp))
                    }
                }
                if (streamingState.isGenerating) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(2.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.Transparent
                    )
                }
            }
        }

        // Error banner (real API / auth / BYOK missing)
        if (!streamingState.error.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    Text(
                        streamingState.error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f)
                    )
                    if (streamingState.errorNeedsByok) {
                        TextButton(onClick = onOpenByokSettings) {
                            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("BYOK")
                        }
                    }
                }
            }
        }

        // Message List
        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().widthIn(max = maxBubbleWidth),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (messages.isEmpty() && !streamingState.isGenerating) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = ext.narratorBg,
                            border = BorderStroke(1.dp, ext.narratorBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    "O palco está pronto",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    "Envie sua primeira fala ou ação abaixo. A IA respeitará estritamente o controle sobre ${conversation.userPersonaName}.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    ChatMessageBubble(
                        message = msg,
                        charAvatar = characters.firstOrNull { it.id == msg.characterId } ?: leadChar,
                        bubbleStyle = bubbleStyle,
                        fontFamily = chatFontFamily,
                        fontSize = textSize,
                        lineHeight = lineHeight,
                        onEdit = { editingMsg = msg },
                        onRegenerate = { onRegenerate(msg) },
                        onContinue = { onContinue(msg) },
                        onResend = { onResend(msg) },
                        onTogglePin = { onTogglePin(msg) },
                        onSwitchAlt = { idx -> onSwitchAlternative(msg, idx) },
                        onDelete = { onDeleteMessage(msg.id) },
                        onCopy = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("NoctisRP Message", msg.content))
                            onNotify("Mensagem copiada.")
                        }
                    )
                }

                if (streamingState.isGenerating) {
                    item(key = "streaming_active") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        streamingState.senderName.ifBlank { "Gerando..." },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    StatusPill("Escrevendo...", MaterialTheme.colorScheme.primary)
                                }
                                Text(
                                    streamingState.partialText.ifBlank { "Conectando ao provedor..." },
                                    fontFamily = chatFontFamily,
                                    fontSize = textSize,
                                    lineHeight = lineHeight,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Composer + Quick RPG Chips
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.5.dp, ext.cardBorder.copy(alpha = 0.7f))
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    QuickInsertChip("*ação*") { inputText += "* *" }
                    QuickInsertChip("\"fala\"") { inputText += "\" \"" }
                    QuickInsertChip("(pensamento)") { inputText += "( )" }
                    Surface(
                        onClick = { sendAsNarrator = !sendAsNarrator },
                        shape = RoundedCornerShape(50),
                        color = if (sendAsNarrator) MaterialTheme.colorScheme.primaryContainer else ext.subtleSurface,
                        border = BorderStroke(1.dp, if (sendAsNarrator) MaterialTheme.colorScheme.primary else ext.cardBorder)
                    ) {
                        Text(
                            if (sendAsNarrator) "Modo: Narrador" else "Modo: ${conversation.userPersonaName.take(12)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (sendAsNarrator) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = {
                            Text(
                                if (sendAsNarrator) "Descreva um evento como narrador..."
                                else "Escreva a ação ou fala de ${conversation.userPersonaName}..."
                            )
                        },
                        maxLines = 5,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = ext.cardBorder,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedContainerColor = ext.subtleSurface,
                            focusedContainerColor = ext.subtleSurface
                        ),
                        modifier = Modifier.weight(1f).testTag("chat_composer_input")
                    )
                    if (streamingState.isGenerating) {
                        Surface(
                            onClick = onStopGeneration,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(50.dp).testTag("chat_stop_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Stop, contentDescription = "Parar geração", tint = Color.White)
                            }
                        }
                    } else {
                        Surface(
                            onClick = {
                                if (inputText.isNotBlank()) {
                                    onSendMessage(inputText, sendAsNarrator)
                                    inputText = ""
                                }
                            },
                            shape = CircleShape,
                            color = if (inputText.isNotBlank()) MaterialTheme.colorScheme.primary else ext.subtleSurface,
                            modifier = Modifier.size(50.dp).testTag("chat_send_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Enviar",
                                    tint = if (inputText.isNotBlank()) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Sheets
    if (showModelSheet) {
        ModelSwitcherSheet(
            conversation = conversation,
            providers = providers,
            onSelect = { pId, mId -> onUpdateConvSettings(mapOf("providerId" to pId, "modelId" to mId)) },
            onOpenByok = onOpenByokSettings,
            onDismiss = { showModelSheet = false }
        )
    }
    if (showControlSheet) {
        NarrativeControlSheet(
            conversation = conversation,
            characters = activeChars,
            onSave = onUpdateConvSettings,
            onDismiss = { showControlSheet = false }
        )
    }
    if (showMemorySheet) {
        MemoryManagerSheet(
            conversation = conversation,
            universe = universe,
            characters = activeChars,
            memories = memories,
            isSummarizing = isSummarizing,
            onSummarizeNow = onSummarizeNow,
            onSaveMemory = onSaveMemory,
            onDeleteMemory = onDeleteMemory,
            onDismiss = { showMemorySheet = false }
        )
    }
    if (showParamsSheet) {
        ChatParamsSheet(
            conversation = conversation,
            onSave = onUpdateConvSettings,
            onExportMarkdown = {
                val md = onExportMarkdown()
                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cb.setPrimaryClip(ClipData.newPlainText("NoctisRP Export", md))
                onNotify("História exportada em Markdown para a área de transferência!")
            },
            onDismiss = { showParamsSheet = false }
        )
    }
    if (showPinnedSheet) {
        PinnedMessagesSheet(
            messages = messages.filter { it.pinned },
            onUnpin = onTogglePin,
            onDismiss = { showPinnedSheet = false }
        )
    }
    editingMsg?.let { msg ->
        var draft by remember(msg) { mutableStateOf(msg.content) }
        AlertDialog(
            onDismissRequest = { editingMsg = null },
            title = { Text("Editar Mensagem") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    minLines = 4,
                    maxLines = 12,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onEditMessage(msg, draft)
                    editingMsg = null
                }) { Text("Salvar") }
            },
            dismissButton = {
                TextButton(onClick = { editingMsg = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    charAvatar: RpgCharacter?,
    bubbleStyle: BubbleStyle,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    fontSize: androidx.compose.ui.unit.TextUnit,
    lineHeight: androidx.compose.ui.unit.TextUnit,
    onEdit: () -> Unit,
    onRegenerate: () -> Unit,
    onContinue: () -> Unit,
    onResend: () -> Unit,
    onTogglePin: () -> Unit,
    onSwitchAlt: (Int) -> Unit,
    onDelete: () -> Unit,
    onCopy: () -> Unit
) {
    val ext = LocalNoctisColors.current
    val role = MessageRole.safeParse(message.role)
    val radius = when (bubbleStyle) {
        BubbleStyle.ROUNDED -> 22.dp
        BubbleStyle.GLASS -> 18.dp
        BubbleStyle.EDITORIAL -> 10.dp
        BubbleStyle.MINIMAL -> 14.dp
    }

    when (role) {
        MessageRole.NARRATOR -> {
            Surface(
                shape = RoundedCornerShape(radius),
                color = ext.narratorBg,
                border = BorderStroke(1.dp, ext.narratorBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "✦ Narrador",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        message.content,
                        fontFamily = LiteraryFontFamily,
                        fontStyle = FontStyle.Italic,
                        fontSize = fontSize,
                        lineHeight = lineHeight,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    MessageActionStrip(message, isAssistant = false, onEdit, onRegenerate, onContinue, onResend, onTogglePin, onSwitchAlt, onCopy, onDelete)
                }
            }
        }
        MessageRole.USER -> {
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                Surface(
                    shape = RoundedCornerShape(topStart = radius, topEnd = radius, bottomStart = radius, bottomEnd = 6.dp),
                    color = Color.Transparent,
                    border = if (bubbleStyle == BubbleStyle.MINIMAL) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier.widthIn(max = 320.dp)
                ) {
                    Box(
                        modifier = Modifier.background(
                            if (bubbleStyle == BubbleStyle.MINIMAL) {
                                androidx.compose.ui.graphics.Brush.linearGradient(listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primaryContainer))
                            } else ext.accentGradient
                        )
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text(
                                message.senderName.ifBlank { "Você" },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (bubbleStyle == BubbleStyle.MINIMAL) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.85f)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                message.content,
                                fontFamily = fontFamily,
                                fontSize = fontSize,
                                lineHeight = lineHeight,
                                color = if (bubbleStyle == BubbleStyle.MINIMAL) MaterialTheme.colorScheme.onPrimaryContainer else Color.White
                            )
                        }
                    }
                }
                MessageActionStrip(message, isAssistant = false, onEdit, onRegenerate, onContinue, onResend, onTogglePin, onSwitchAlt, onCopy, onDelete)
            }
        }
        else -> {
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CharacterAvatar(
                        name = message.senderName.ifBlank { charAvatar?.name ?: "IA" },
                        emoji = charAvatar?.avatarEmoji ?: "✦",
                        colorHex = charAvatar?.avatarColor ?: "#7C4DFF",
                        avatarUrl = charAvatar?.avatarUrl.orEmpty(),
                        size = 34.dp
                    )
                    Surface(
                        shape = RoundedCornerShape(topStart = 6.dp, topEnd = radius, bottomEnd = radius, bottomStart = radius),
                        color = if (bubbleStyle == BubbleStyle.GLASS) MaterialTheme.colorScheme.surface.copy(alpha = 0.72f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.cardBorder.copy(alpha = 0.75f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    message.senderName.ifBlank { charAvatar?.name ?: "Personagem" },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (message.modelUsed.isNotBlank()) {
                                    Text(
                                        message.modelUsed.substringAfterLast("/").take(16),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                message.content,
                                fontFamily = fontFamily,
                                fontSize = fontSize,
                                lineHeight = lineHeight,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (message.interrupted) {
                                StatusPill("Interrompida · toque em Continuar", MaterialTheme.colorScheme.tertiary)
                            }
                            MessageActionStrip(message, isAssistant = true, onEdit, onRegenerate, onContinue, onResend, onTogglePin, onSwitchAlt, onCopy, onDelete)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageActionStrip(
    message: ChatMessage,
    isAssistant: Boolean,
    onEdit: () -> Unit,
    onRegenerate: () -> Unit,
    onContinue: () -> Unit,
    onResend: () -> Unit,
    onTogglePin: () -> Unit,
    onSwitchAlt: (Int) -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.horizontalScroll(rememberScrollState()).padding(top = 2.dp)
    ) {
        if (isAssistant && message.alternatives.size > 1) {
            val idx = message.activeAlternativeIndex.toInt()
            IconButton(onClick = { onSwitchAlt(idx - 1) }, enabled = idx > 0) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Versão anterior", modifier = Modifier.size(18.dp))
            }
            Text("${idx + 1}/${message.alternatives.size}", style = MaterialTheme.typography.labelSmall)
            IconButton(onClick = { onSwitchAlt(idx + 1) }, enabled = idx < message.alternatives.size - 1) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = "Próxima versão", modifier = Modifier.size(18.dp))
            }
        }
        IconButton(onClick = onEdit) {
            Icon(Icons.Rounded.Edit, contentDescription = "Editar", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (isAssistant) {
            IconButton(onClick = onRegenerate) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Regenerar", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onContinue) {
                Icon(Icons.Rounded.FastForward, contentDescription = "Continuar", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            IconButton(onClick = onResend) {
                Icon(Icons.Rounded.Replay, contentDescription = "Reenviar", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        IconButton(onClick = onTogglePin) {
            Icon(
                Icons.Rounded.PushPin,
                contentDescription = if (message.pinned) "Desafixar" else "Fixar",
                modifier = Modifier.size(16.dp),
                tint = if (message.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onCopy) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copiar", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f))
        }
    }
}

@Composable
private fun QuickInsertChip(label: String, onClick: () -> Unit) {
    val ext = LocalNoctisColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = ext.subtleSurface,
        border = BorderStroke(1.dp, ext.cardBorder.copy(alpha = 0.7f))
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}
