package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutNoctis
import com.example.ui.chat.ChatScreen
import com.example.ui.components.MainTab
import com.example.ui.components.NoctisFloatingBottomBar
import com.example.ui.screens.CharactersScreen
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.UniversesScreen
import com.example.ui.theme.AccentPalette
import com.example.ui.theme.NoctisTheme
import com.example.viewmodel.NoctisViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NoctisRootApp()
        }
    }
}

@Composable
private fun NoctisRootApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        NoctisTheme(darkTheme = true, accentPalette = AccentPalette.VIOLET) {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        }
    } else {
        val user = currentUser!!
        key(user.uid) {
            AuthenticatedWorkspace(
                userId = user.uid,
                userName = user.displayName.orEmpty(),
                userEmail = user.email.orEmpty()
            )
        }
    }
}

@Composable
private fun AuthenticatedWorkspace(
    userId: String,
    userName: String,
    userEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val vm: NoctisViewModel = viewModel(
        key = userId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                NoctisViewModel.create(app, db, userId)
            }
        }
    )

    val preferences by vm.preferences.collectAsStateWithLifecycle()
    val providers by vm.providers.collectAsStateWithLifecycle()
    val charactersState by vm.charactersState.collectAsStateWithLifecycle()
    val universesState by vm.universesState.collectAsStateWithLifecycle()
    val conversationsState by vm.conversationsState.collectAsStateWithLifecycle()
    val memoriesState by vm.memoriesState.collectAsStateWithLifecycle()
    val activeConvId by vm.activeConversationId.collectAsStateWithLifecycle()
    val activeMessagesState by vm.activeMessagesState.collectAsStateWithLifecycle()
    val streamingState by vm.streamingState.collectAsStateWithLifecycle()
    val testingProviderId by vm.testingProviderId.collectAsStateWithLifecycle()
    val isSummarizing by vm.isSummarizing.collectAsStateWithLifecycle()
    val isDraftingCharacter by vm.isDraftingCharacter.collectAsStateWithLifecycle()

    val characters = (charactersState as? UiState.Success)?.data.orEmpty()
    val universes = (universesState as? UiState.Success)?.data.orEmpty()
    val conversations = (conversationsState as? UiState.Success)?.data.orEmpty()
    val memories = (memoriesState as? UiState.Success)?.data.orEmpty()
    val activeMessages = (activeMessagesState as? UiState.Success)?.data.orEmpty()
    val activeConversation = conversations.firstOrNull { it.id == activeConvId }

    val darkTheme = ThemeMode.safeParse(preferences.themeMode) == ThemeMode.DARK
    val accentPalette = AccentPalette.safeParse(preferences.accentPalette)

    var selectedTab by remember { mutableStateOf(MainTab.HOME) }
    var newChatSignal by remember { mutableIntStateOf(0) }
    var newCharSignal by remember { mutableIntStateOf(0) }
    var newUniverseSignal by remember { mutableIntStateOf(0) }
    var preselectedCharId by remember { mutableStateOf<String?>(null) }
    var preselectedUniverseId by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(vm) {
        vm.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    NoctisTheme(darkTheme = darkTheme, accentPalette = accentPalette) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            if (activeConversation != null) {
                ChatScreen(
                    conversation = activeConversation,
                    messages = activeMessages,
                    characters = characters,
                    universe = universes.firstOrNull { it.id == activeConversation.universeId },
                    memories = memories,
                    providers = providers,
                    preferences = preferences,
                    streamingState = streamingState,
                    isSummarizing = isSummarizing,
                    onBack = { vm.setActiveConversation(null) },
                    onOpenByokSettings = {
                        vm.setActiveConversation(null)
                        selectedTab = MainTab.SETTINGS
                    },
                    onSendMessage = { txt, asNarrator -> vm.sendMessage(activeConversation, txt, asNarrator) },
                    onStopGeneration = { vm.stopGeneration() },
                    onRegenerate = { msg -> vm.regenerateMessage(activeConversation, msg) },
                    onContinue = { msg -> vm.continueMessage(activeConversation, msg) },
                    onResend = { msg -> vm.resendFromUserMessage(activeConversation, msg) },
                    onEditMessage = { msg, txt -> vm.editMessage(activeConversation.id, msg, txt) },
                    onSwitchAlternative = { msg, idx -> vm.switchAlternative(activeConversation.id, msg, idx) },
                    onTogglePin = { msg -> vm.togglePinMessage(activeConversation.id, msg) },
                    onDeleteMessage = { msgId -> vm.deleteMessage(activeConversation.id, msgId) },
                    onUpdateConvSettings = { fields -> vm.updateConversationSettings(activeConversation.id, fields) },
                    onSummarizeNow = { vm.summarizeConversationToMemory(activeConversation) },
                    onSaveMemory = { vm.saveMemory(it) },
                    onDeleteMemory = { vm.deleteMemory(it) },
                    onExportMarkdown = { vm.exportConversationMarkdown(activeConversation) },
                    onNotify = { msg -> vm.viewModelScopeNotify(snackbarHostState, scope, msg) }
                )
            } else {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(top = innerPadding.calculateTopPadding())
                ) {
                    val isWide = maxWidth >= 840.dp
                    val contentBody: @Composable (Modifier) -> Unit = { mod ->
                        when (selectedTab) {
                            MainTab.HOME -> HomeScreen(
                                displayName = userName,
                                providers = providers,
                                conversations = conversations,
                                characters = characters,
                                universes = universes,
                                onOpenChat = { vm.setActiveConversation(it) },
                                onNewChat = {
                                    selectedTab = MainTab.CHATS
                                    newChatSignal++
                                },
                                onNewCharacter = {
                                    selectedTab = MainTab.CHARACTERS
                                    newCharSignal++
                                },
                                onNewUniverse = {
                                    selectedTab = MainTab.UNIVERSES
                                    newUniverseSignal++
                                },
                                onOpenByok = { selectedTab = MainTab.SETTINGS },
                                onSeeAllChats = { selectedTab = MainTab.CHATS },
                                onSeeAllCharacters = { selectedTab = MainTab.CHARACTERS },
                                onSeeAllUniverses = { selectedTab = MainTab.UNIVERSES },
                                onStartChatWithCharacter = { ch ->
                                    preselectedCharId = ch.id
                                    selectedTab = MainTab.CHATS
                                    newChatSignal++
                                },
                                modifier = mod
                            )
                            MainTab.CHATS -> ChatsScreen(
                                conversations = conversations,
                                characters = characters,
                                universes = universes,
                                providers = providers,
                                openNewSheetSignal = newChatSignal,
                                preselectedCharacterId = preselectedCharId,
                                preselectedUniverseId = preselectedUniverseId,
                                onClearPreselection = {
                                    preselectedCharId = null
                                    preselectedUniverseId = null
                                },
                                onOpenChat = { vm.setActiveConversation(it) },
                                onCreateConversation = { title, uId, chars, pName, pDesc, style, narr, multi, auto, provId, modId ->
                                    vm.createConversation(
                                        title, uId, chars, pName, pDesc, style, narr, multi, auto, provId, modId
                                    ) { createdId -> vm.setActiveConversation(createdId) }
                                },
                                onTogglePin = { conv -> vm.updateConversationSettings(conv.id, mapOf("pinned" to !conv.pinned)) },
                                onToggleArchive = { conv -> vm.updateConversationSettings(conv.id, mapOf("archived" to !conv.archived)) },
                                onDeleteConversation = { vm.deleteConversation(it) },
                                modifier = mod
                            )
                            MainTab.CHARACTERS -> CharactersScreen(
                                characters = characters,
                                isDraftingWithAi = isDraftingCharacter,
                                openCreateSignal = newCharSignal,
                                onSaveCharacter = { vm.saveCharacter(it) },
                                onDuplicate = { vm.duplicateCharacter(it) },
                                onArchive = { id, arch -> vm.archiveCharacter(id, arch) },
                                onDelete = { vm.deleteCharacter(it) },
                                onStartChat = { ch ->
                                    preselectedCharId = ch.id
                                    selectedTab = MainTab.CHATS
                                    newChatSignal++
                                },
                                onExportJson = { vm.exportCharacterJson(it) },
                                onImportJson = { json, cb -> vm.importCharacterFromJson(json) { imported -> cb(imported) } },
                                onGenerateWithAi = { concept, onDraft -> vm.generateCharacterWithAi(concept, onDraft) },
                                onNotify = { msg -> vm.viewModelScopeNotify(snackbarHostState, scope, msg) },
                                modifier = mod
                            )
                            MainTab.UNIVERSES -> UniversesScreen(
                                universes = universes,
                                characters = characters,
                                memories = memories,
                                openCreateSignal = newUniverseSignal,
                                onSaveUniverse = { vm.saveUniverse(it) },
                                onDeleteUniverse = { vm.deleteUniverse(it) },
                                onStartCampaign = { u ->
                                    preselectedUniverseId = u.id
                                    selectedTab = MainTab.CHATS
                                    newChatSignal++
                                },
                                onSaveMemory = { vm.saveMemory(it) },
                                onDeleteMemory = { vm.deleteMemory(it) },
                                modifier = mod
                            )
                            MainTab.SETTINGS -> SettingsScreen(
                                userEmail = userEmail,
                                userName = userName,
                                providers = providers,
                                testingProviderId = testingProviderId,
                                preferences = preferences,
                                onSaveProvider = { cfg, newKey -> vm.saveProvider(cfg, newKey) },
                                onSetDefaultProvider = { pId, mId -> vm.setDefaultProvider(pId, mId) },
                                onRemoveProvider = { vm.removeProvider(it) },
                                onTestProvider = { vm.testProvider(it) },
                                onUpdatePreferences = { transform -> vm.updatePreferences(transform) },
                                onSignOut = {
                                    vm.stopGeneration()
                                    vm.setActiveConversation(null)
                                    signOutNoctis(credentialManager, scope)
                                },
                                modifier = mod
                            )
                        }
                    }

                    if (isWide) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            NavigationRail(modifier = Modifier.statusBarsPadding()) {
                                MainTab.entries.forEach { tab ->
                                    NavigationRailItem(
                                        selected = selectedTab == tab,
                                        onClick = { selectedTab = tab },
                                        icon = {
                                            Icon(
                                                if (selectedTab == tab) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label) }
                                    )
                                }
                            }
                            contentBody(Modifier.weight(1f))
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            contentBody(Modifier.fillMaxSize())
                            NoctisFloatingBottomBar(
                                selectedTab = selectedTab,
                                onSelect = { selectedTab = it },
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun NoctisViewModel.viewModelScopeNotify(
    host: SnackbarHostState,
    scope: kotlinx.coroutines.CoroutineScope,
    message: String
) {
    scope.launch { host.showSnackbar(message) }
}
