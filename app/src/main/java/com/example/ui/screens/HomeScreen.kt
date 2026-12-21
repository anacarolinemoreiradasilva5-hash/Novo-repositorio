package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Conversation
import com.example.data.NarrativeStyle
import com.example.data.ProviderConfig
import com.example.data.RpgCharacter
import com.example.data.Universe
import com.example.ui.components.CharacterAvatar
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.NoctisCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.LocalNoctisColors

@Composable
fun HomeScreen(
    displayName: String,
    providers: List<ProviderConfig>,
    conversations: List<Conversation>,
    characters: List<RpgCharacter>,
    universes: List<Universe>,
    onOpenChat: (String) -> Unit,
    onNewChat: () -> Unit,
    onNewCharacter: () -> Unit,
    onNewUniverse: () -> Unit,
    onOpenByok: () -> Unit,
    onSeeAllChats: () -> Unit,
    onSeeAllCharacters: () -> Unit,
    onSeeAllUniverses: () -> Unit,
    onStartChatWithCharacter: (RpgCharacter) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeProvider = providers.firstOrNull { it.isDefault && it.hasKey && it.enabled }
        ?: providers.firstOrNull { it.hasKey && it.enabled }
    val activeChars = characters.filterNot { it.archived }
    val activeConvs = conversations.filterNot { it.archived }
    val activeUniverses = universes.filterNot { it.archived }
    val ext = LocalNoctisColors.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Greeting + BYOK status pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Olá, ${displayName.substringBefore(" ").ifBlank { "Viajante" }}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "Pronto para continuar sua crônica?",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    onClick = onOpenByok,
                    shape = RoundedCornerShape(50),
                    color = if (activeProvider != null) EmeraldOk.copy(alpha = 0.14f) else AmberWarn.copy(alpha = 0.14f),
                    border = BorderStroke(
                        1.dp,
                        if (activeProvider != null) EmeraldOk.copy(alpha = 0.45f) else AmberWarn.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.testTag("home_byok_status")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Key,
                            contentDescription = "Status BYOK",
                            tint = if (activeProvider != null) EmeraldOk else AmberWarn,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            activeProvider?.label?.take(10) ?: "Config. BYOK",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (activeProvider != null) EmeraldOk else AmberWarn,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Hero Portal Banner
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.dp, ext.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .clickable(onClick = if (activeProvider != null) onNewChat else onOpenByok)
                    .testTag("home_hero_banner")
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_portal),
                        contentDescription = "Portal narrativo NoctisRP",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xE60B0714),
                                        Color(0x990B0714),
                                        Color(0x220B0714)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(20.dp)
                            .fillMaxWidth(0.76f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(
                            text = if (activeProvider != null) activeProvider.selectedModel.substringAfterLast("/").take(22) else "BYOK NECESSÁRIO",
                            color = if (activeProvider != null) Color(0xFFD0B2FF) else AmberWarn
                        )
                        Text(
                            if (activeProvider != null) "Abra uma nova cena narrativa" else "Conecte sua API Key",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 2
                        )
                        Text(
                            if (activeProvider != null) {
                                "Controle absoluto do seu personagem, memória persistente e múltiplos modelos."
                            } else {
                                "Use OpenRouter, OpenAI, Gemini, DeepSeek ou Claude com total privacidade."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD7CEE8),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Quick Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Rounded.AddComment,
                    label = "Novo Chat",
                    onClick = onNewChat,
                    modifier = Modifier.weight(1f).testTag("home_quick_new_chat")
                )
                QuickActionTile(
                    icon = Icons.Rounded.PersonAdd,
                    label = "Personagem",
                    onClick = onNewCharacter,
                    modifier = Modifier.weight(1f).testTag("home_quick_new_char")
                )
                QuickActionTile(
                    icon = Icons.Rounded.Public,
                    label = "Universo",
                    onClick = onNewUniverse,
                    modifier = Modifier.weight(1f).testTag("home_quick_new_universe")
                )
            }
        }

        // Stats Summary
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricMiniCard("Histórias", activeConvs.size.toString(), Icons.Rounded.AutoStories, Modifier.weight(1f))
                MetricMiniCard("Elenco", activeChars.size.toString(), Icons.Rounded.PersonAdd, Modifier.weight(1f))
                MetricMiniCard("Chaves", providers.count { it.hasKey }.toString(), Icons.Rounded.Shield, Modifier.weight(1f))
            }
        }

        // Recent Chats
        item {
            SectionHeader("Conversas Recentes", actionLabel = "Ver todas", onAction = onSeeAllChats)
        }
        if (activeConvs.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.AddComment,
                    title = "Nenhuma história iniciada",
                    subtitle = "Crie um personagem e inicie seu primeiro RPG narrativo com autonomia total.",
                    actionLabel = "Começar agora",
                    onAction = onNewChat
                )
            }
        } else {
            items(activeConvs.take(4), key = { it.id }) { conv ->
                val leadChar = activeChars.firstOrNull { conv.characterIds.contains(it.id) }
                val univ = activeUniverses.firstOrNull { it.id == conv.universeId }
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
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    conv.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (conv.pinned) {
                                    Icon(
                                        Icons.Rounded.PushPin,
                                        contentDescription = "Fixada",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Text(
                                conv.lastMessagePreview.ifBlank {
                                    NarrativeStyle.safeParse(conv.narrativeStyle).label + (univ?.let { " · ${it.name}" } ?: "")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = "Abrir conversa",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Characters shelf
        item {
            SectionHeader("Personagens", actionLabel = "Elenco", onAction = onSeeAllCharacters)
        }
        if (activeChars.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.PersonAdd,
                    title = "Seu elenco está vazio",
                    subtitle = "Crie personagens manualmente, importe em JSON ou gere rascunhos com sua própria IA.",
                    actionLabel = "Criar personagem",
                    onAction = onNewCharacter
                )
            }
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(activeChars.take(8), key = { it.id }) { ch ->
                        NoctisCard(
                            onClick = { onStartChatWithCharacter(ch) },
                            modifier = Modifier.width(156.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CharacterAvatar(
                                    name = ch.name,
                                    emoji = ch.avatarEmoji,
                                    colorHex = ch.avatarColor,
                                    avatarUrl = ch.avatarUrl,
                                    size = 56.dp
                                )
                                Text(
                                    ch.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    ch.tagline.ifBlank { ch.temperament.ifBlank { "Personagem RPG" } },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Universes preview
        item {
            SectionHeader("Universos", actionLabel = "Gerenciar", onAction = onSeeAllUniverses)
        }
        if (activeUniverses.isNotEmpty()) {
            items(activeUniverses.take(3), key = { it.id }) { u ->
                NoctisCard(onClick = onSeeAllUniverses) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Public,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(u.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                u.setting.ifBlank { u.description.ifBlank { "${u.characterIds.size} personagem(ns) vinculado(s)" } },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalNoctisColors.current
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

@Composable
private fun MetricMiniCard(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val ext = LocalNoctisColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = ext.subtleSurface,
        border = BorderStroke(1.dp, ext.cardBorder.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            Column {
                Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
