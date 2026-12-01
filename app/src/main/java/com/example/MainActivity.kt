package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.AppLanguage
import com.example.data.local.ReleaseStatus
import com.example.ui.components.VoiceFallbackDialog
import com.example.ui.screens.AlphaOmegaBusinessScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.DistributorPortalScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.JarvisSplashScreen
import com.example.ui.screens.MemoriesScreen
import com.example.ui.screens.PhoneAssistantScreen
import com.example.ui.screens.ScanScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SocialStudioScreen
import com.example.ui.screens.VideoEditorScreen
import com.example.ui.screens.VoiceScreen
import com.example.ui.screens.WhatsAppAssistantScreen
import com.example.ui.screens.YouTubeStudioScreen
import com.example.ui.theme.JarvisAtmosphereBackground
import com.example.ui.theme.JarvisTheme
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.viewmodel.AlphaOmegaViewModel
import com.example.viewmodel.JarvisNavEvent
import com.example.viewmodel.JarvisViewModel
import com.example.viewmodel.ModulesViewModel

private const val ROUTE_HOME = "home"
private const val ROUTE_SCAN = "scan"
private const val ROUTE_VOICE = "voice"
private const val ROUTE_MEMORIES = "memories"
private const val ROUTE_CHAT = "chat"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_PHONE = "phone"
private const val ROUTE_WHATSAPP = "whatsapp"
private const val ROUTE_SOCIAL = "social"
private const val ROUTE_YOUTUBE = "youtube"
private const val ROUTE_VIDEO_EDITOR = "video_editor"
private const val ROUTE_AOB_BUSINESS = "aob_business"
private const val ROUTE_MUSICSPARK_PORTAL = "musicspark_portal"

private data class BottomTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            JarvisTheme {
                var showSplash by rememberSaveable { mutableStateOf(true) }
                if (showSplash) {
                    JarvisSplashScreen(onFinished = { showSplash = false })
                } else {
                    JarvisAppRoot()
                }
            }
        }
    }
}

@Composable
private fun JarvisAppRoot(
    jarvisViewModel: JarvisViewModel = viewModel(),
    modulesViewModel: ModulesViewModel = viewModel(),
    alphaOmegaViewModel: AlphaOmegaViewModel = viewModel()
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by jarvisViewModel.settings.collectAsStateWithLifecycle()
    val telemetry by jarvisViewModel.telemetry.collectAsStateWithLifecycle()
    val weather by jarvisViewModel.weather.collectAsStateWithLifecycle()
    val musicState by jarvisViewModel.musicState.collectAsStateWithLifecycle()
    val voiceState by jarvisViewModel.voiceState.collectAsStateWithLifecycle()
    val isThinking by jarvisViewModel.isThinking.collectAsStateWithLifecycle()
    val isOnline by jarvisViewModel.isOnline.collectAsStateWithLifecycle()
    val chatMessages by jarvisViewModel.chatMessages.collectAsStateWithLifecycle()
    val memories by jarvisViewModel.memories.collectAsStateWithLifecycle()
    val lastReply by jarvisViewModel.lastAssistantReply.collectAsStateWithLifecycle()
    val cityResults by jarvisViewModel.citySearchResults.collectAsStateWithLifecycle()
    val toastMsg by jarvisViewModel.toastMessage.collectAsStateWithLifecycle()

    val scannedBitmap by modulesViewModel.scannedBitmap.collectAsStateWithLifecycle()
    val scanAnalysis by modulesViewModel.scanAnalysis.collectAsStateWithLifecycle()
    val phoneCapabilities by modulesViewModel.phoneCapabilities.collectAsStateWithLifecycle()
    val contacts by modulesViewModel.contacts.collectAsStateWithLifecycle()
    val phoneQuery by modulesViewModel.phoneQuery.collectAsStateWithLifecycle()
    val whatsAppInbox by modulesViewModel.whatsAppInbox.collectAsStateWithLifecycle()
    val whatsAppPaused by modulesViewModel.isWhatsAppCapturePaused.collectAsStateWithLifecycle()
    val whatsAppAccess by modulesViewModel.isNotificationAccessGranted.collectAsStateWithLifecycle()
    val whatsAppRecipient by modulesViewModel.whatsAppRecipient.collectAsStateWithLifecycle()
    val whatsAppDraft by modulesViewModel.whatsAppDraft.collectAsStateWithLifecycle()
    val socialMediaUri by modulesViewModel.socialMediaUri.collectAsStateWithLifecycle()
    val socialMediaIsVideo by modulesViewModel.socialMediaIsVideo.collectAsStateWithLifecycle()
    val socialTopic by modulesViewModel.socialTopic.collectAsStateWithLifecycle()
    val socialDraft by modulesViewModel.socialDraft.collectAsStateWithLifecycle()
    val metaStatus by modulesViewModel.metaCheckStatus.collectAsStateWithLifecycle()
    val youtubeState by modulesViewModel.youtubeState.collectAsStateWithLifecycle()
    val videoEditorState by modulesViewModel.videoEditorState.collectAsStateWithLifecycle()
    val diagnostics by modulesViewModel.diagnostics.collectAsStateWithLifecycle()
    val isRunningDiagnostics by modulesViewModel.isRunningDiagnostics.collectAsStateWithLifecycle()
    val moduleStatus by modulesViewModel.moduleStatus.collectAsStateWithLifecycle()

    val aobLabels by alphaOmegaViewModel.labels.collectAsStateWithLifecycle()
    val aobArtistsClients by alphaOmegaViewModel.artistsClients.collectAsStateWithLifecycle()
    val aobDistributors by alphaOmegaViewModel.distributors.collectAsStateWithLifecycle()
    val aobReleases by alphaOmegaViewModel.releases.collectAsStateWithLifecycle()
    val aobDraft by alphaOmegaViewModel.draft.collectAsStateWithLifecycle()
    val aobStatusFilter by alphaOmegaViewModel.selectedStatusFilter.collectAsStateWithLifecycle()
    val aobPortalUrl by alphaOmegaViewModel.activePortalUrl.collectAsStateWithLifecycle()
    val aobPortalName by alphaOmegaViewModel.activePortalDistributorName.collectAsStateWithLifecycle()
    val aobActiveRelease by alphaOmegaViewModel.activeSubmissionRelease.collectAsStateWithLifecycle()
    val aobStatusMsg by alphaOmegaViewModel.statusMessage.collectAsStateWithLifecycle()

    var aobInitialTab by rememberSaveable { mutableStateOf(0) }
    var voiceFallbackReason by remember { mutableStateOf<String?>(null) }

    // Runtime Microphone Permission Launcher
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (voiceState.isSpeechAvailable) {
                jarvisViewModel.startVoiceListening()
            } else {
                voiceFallbackReason = "Android SpeechRecognizer service is unavailable on this device or emulator, Sir. Use instant text or quick commands below."
            }
        } else {
            voiceFallbackReason = "Microphone permission was declined, Sir. You can still type or tap bilingual quick commands below."
        }
    }

    val activateVoice: () -> Unit = {
        when {
            voiceState.isListening -> jarvisViewModel.stopVoiceListening()
            voiceState.isSpeaking -> jarvisViewModel.stopSpeaking()
            !voiceState.isSpeechAvailable -> {
                voiceFallbackReason = "Android SpeechRecognizer service is not installed on this device or emulator, Sir. Use instant text or bilingual quick commands below."
            }
            else -> {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    jarvisViewModel.startVoiceListening()
                } else {
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
        }
    }

    // Automatically surface fallback sheet if SpeechRecognizer reports an OS service error
    LaunchedEffect(voiceState.lastError) {
        val err = voiceState.lastError
        if (!err.isNullOrBlank() && (err.contains("unavailable", ignoreCase = true) || err.contains("busy", ignoreCase = true) || err.contains("permission", ignoreCase = true))) {
            voiceFallbackReason = "$err — Use instant text or bilingual quick commands below, Sir."
        }
    }

    voiceFallbackReason?.let { reason ->
        VoiceFallbackDialog(
            reason = reason,
            onDismiss = { voiceFallbackReason = null },
            onSubmitCommand = { cmd ->
                jarvisViewModel.sendMessage(cmd, fromVoice = true)
            }
        )
    }

    LaunchedEffect(toastMsg) {
        toastMsg?.let {
            snackbarHostState.showSnackbar(it)
            jarvisViewModel.clearToast()
        }
    }

    LaunchedEffect(moduleStatus) {
        moduleStatus?.let {
            snackbarHostState.showSnackbar(it)
            modulesViewModel.clearStatus()
        }
    }

    LaunchedEffect(aobStatusMsg) {
        aobStatusMsg?.let {
            snackbarHostState.showSnackbar(it)
            alphaOmegaViewModel.clearStatusMessage()
        }
    }

    // Route Voice Commands directly to the appropriate JARVIS module
    LaunchedEffect(Unit) {
        jarvisViewModel.navEvents.collect { event ->
            when (event) {
                is JarvisNavEvent.OpenPhoneWithQuery -> {
                    modulesViewModel.setPhoneQuery(event.query)
                    navController.navigate(ROUTE_PHONE)
                }
                is JarvisNavEvent.OpenWhatsAppWithDraft -> {
                    modulesViewModel.prefillWhatsAppDraft(event.recipient, event.message)
                    navController.navigate(ROUTE_WHATSAPP)
                }
                is JarvisNavEvent.OpenSocialStudioWithTopic -> {
                    if (event.topic.isNotBlank()) {
                        modulesViewModel.setSocialTopic(event.topic)
                        modulesViewModel.generateSocialDraft(
                            "Instagram Reels",
                            settings.language == AppLanguage.HINDI
                        )
                    }
                    navController.navigate(ROUTE_SOCIAL)
                }
                is JarvisNavEvent.OpenYouTubeStudioWithTopic -> {
                    if (event.topic.isNotBlank()) {
                        modulesViewModel.generateYouTubeDraft(
                            event.topic,
                            settings.language == AppLanguage.HINDI
                        )
                    }
                    navController.navigate(ROUTE_YOUTUBE)
                }
                JarvisNavEvent.OpenVideoEditor -> {
                    navController.navigate(ROUTE_VIDEO_EDITOR)
                }
                JarvisNavEvent.OpenMusicSparkPortal -> {
                    alphaOmegaViewModel.openPrimaryMusicSparkPortal()
                    navController.navigate(ROUTE_MUSICSPARK_PORTAL)
                }
                JarvisNavEvent.OpenAlphaOmegaUpload -> {
                    aobInitialTab = 1
                    navController.navigate(ROUTE_AOB_BUSINESS)
                }
                JarvisNavEvent.OpenAlphaOmegaDistributors -> {
                    aobInitialTab = 3
                    navController.navigate(ROUTE_AOB_BUSINESS)
                }
                JarvisNavEvent.OpenAlphaOmegaPendingReleases -> {
                    aobInitialTab = 0
                    alphaOmegaViewModel.setStatusFilter(ReleaseStatus.PENDING.name)
                    navController.navigate(ROUTE_AOB_BUSINESS)
                }
                JarvisNavEvent.OpenAlphaOmegaPanel -> {
                    aobInitialTab = 0
                    alphaOmegaViewModel.setStatusFilter("ALL")
                    navController.navigate(ROUTE_AOB_BUSINESS)
                }
            }
        }
    }

    val tabs = remember {
        listOf(
            BottomTab(ROUTE_HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
            BottomTab(ROUTE_SCAN, "Scan", Icons.Filled.QrCodeScanner, Icons.Outlined.QrCodeScanner),
            BottomTab(ROUTE_VOICE, "Voice", Icons.Filled.Mic, Icons.Outlined.Mic),
            BottomTab(ROUTE_MEMORIES, "Memories", Icons.Filled.Memory, Icons.Outlined.Memory),
            BottomTab(ROUTE_CHAT, "Chat", Icons.Filled.Chat, Icons.Outlined.Chat)
        )
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME
    val showTopLevelNav = currentRoute in setOf(ROUTE_HOME, ROUTE_SCAN, ROUTE_VOICE, ROUTE_MEMORIES, ROUTE_CHAT)

    val navigateTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    JarvisAtmosphereBackground(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (showTopLevelNav && !useNavRail) {
                        NavigationBar(
                            containerColor = NavyDeep.copy(alpha = 0.96f),
                            tonalElevation = 8.dp
                        ) {
                            tabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTab(tab.route) },
                                    modifier = Modifier.testTag("nav_${tab.route}"),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = NavyVoid,
                                        selectedTextColor = NeonCyan,
                                        indicatorColor = NeonCyan,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (showTopLevelNav && useNavRail) {
                        NavigationRail(containerColor = NavyDeep.copy(alpha = 0.94f)) {
                            tabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = NavyVoid,
                                        selectedTextColor = NeonCyan,
                                        indicatorColor = NeonCyan,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextPrimary
                                    )
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_HOME
                        ) {
                            composable(ROUTE_HOME) {
                                HomeScreen(
                                    settings = settings,
                                    telemetry = telemetry,
                                    weather = weather,
                                    musicState = musicState,
                                    voiceState = voiceState,
                                    isThinking = isThinking,
                                    isOnline = isOnline,
                                    memories = memories,
                                    lastReply = lastReply,
                                    onActivateVoice = activateVoice,
                                    onRefreshWeather = { jarvisViewModel.refreshWeather() },
                                    onSelectMood = { jarvisViewModel.updateMood(it) },
                                    onToggleMusic = {
                                        jarvisViewModel.showToast(jarvisViewModel.musicManager.togglePlayPause())
                                    },
                                    onNextMusic = {
                                        jarvisViewModel.showToast(jarvisViewModel.musicManager.nextTrack())
                                    },
                                    onPrevMusic = {
                                        jarvisViewModel.showToast(jarvisViewModel.musicManager.previousTrack())
                                    },
                                    onVolumeChange = { jarvisViewModel.musicManager.setVolumePercent(it) },
                                    onLoadLocalAudio = { uri -> jarvisViewModel.musicManager.loadLocalAudioTrack(uri) },
                                    onOpenMusicApp = {
                                        if (!jarvisViewModel.musicManager.openDeviceMusicApp()) {
                                            jarvisViewModel.showToast("No default music app found; pick a local audio file instead, Sir.")
                                        }
                                    },
                                    onOpenMemories = { navigateTab(ROUTE_MEMORIES) },
                                    onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                                    onOpenPhone = { navController.navigate(ROUTE_PHONE) },
                                    onOpenWhatsApp = { navController.navigate(ROUTE_WHATSAPP) },
                                    onOpenSocial = { navController.navigate(ROUTE_SOCIAL) },
                                    onOpenYouTube = { navController.navigate(ROUTE_YOUTUBE) },
                                    onOpenVideoEditor = { navController.navigate(ROUTE_VIDEO_EDITOR) },
                                    aobLiveCount = aobReleases.count { it.status == ReleaseStatus.LIVE.name },
                                    aobPendingCount = aobReleases.count {
                                        it.status == ReleaseStatus.PENDING.name || it.status == ReleaseStatus.PROCESSING.name
                                    },
                                    aobDistributorsCount = aobDistributors.size.coerceAtLeast(1),
                                    onOpenAlphaOmegaBusiness = {
                                        aobInitialTab = 0
                                        alphaOmegaViewModel.setStatusFilter("ALL")
                                        navController.navigate(ROUTE_AOB_BUSINESS)
                                    },
                                    onOpenMusicSparkPortal = {
                                        alphaOmegaViewModel.openPrimaryMusicSparkPortal()
                                        navController.navigate(ROUTE_MUSICSPARK_PORTAL)
                                    }
                                )
                            }

                            composable(ROUTE_SCAN) {
                                ScanScreen(
                                    telemetry = telemetry,
                                    voiceState = voiceState,
                                    scannedBitmap = scannedBitmap,
                                    scanAnalysis = scanAnalysis,
                                    onAnalyzeBitmap = { modulesViewModel.analyzeBitmap(it) },
                                    onAnalyzeImageUri = { modulesViewModel.analyzeImageUri(it) },
                                    onSaveScanToMemory = { summary ->
                                        jarvisViewModel.saveMemory("Visual Scan Report", summary, "Notes")
                                    },
                                    onShowMessage = { jarvisViewModel.showToast(it) }
                                )
                            }

                            composable(ROUTE_VOICE) {
                                VoiceScreen(
                                    settings = settings,
                                    voiceState = voiceState,
                                    isThinking = isThinking,
                                    isOnline = isOnline,
                                    lastReply = lastReply,
                                    batteryPercent = telemetry.batteryPercent,
                                    onToggleVoice = activateVoice,
                                    onSelectLanguage = { jarvisViewModel.updateLanguage(it) },
                                    onToggleWakeWord = { enabled ->
                                        jarvisViewModel.updateWakeWordMode(enabled)
                                        if (enabled) activateVoice()
                                    },
                                    onQuickVoiceCommand = { prompt -> jarvisViewModel.sendMessage(prompt, fromVoice = true) },
                                    onReplayLastReply = {
                                        jarvisViewModel.speakMessage(
                                            lastReply,
                                            isHindi = lastReply.any { it in '\u0900'..'\u097F' }
                                        )
                                    },
                                    onStopSpeaking = { jarvisViewModel.stopSpeaking() }
                                )
                            }

                            composable(ROUTE_MEMORIES) {
                                MemoriesScreen(
                                    memories = memories,
                                    onSaveMemory = { title, content, cat, pinned, id ->
                                        jarvisViewModel.saveMemory(title, content, cat, pinned, id)
                                    },
                                    onTogglePin = { jarvisViewModel.toggleMemoryPin(it) },
                                    onDeleteMemory = { jarvisViewModel.deleteMemory(it) }
                                )
                            }

                            composable(ROUTE_CHAT) {
                                ChatScreen(
                                    messages = chatMessages,
                                    language = settings.language,
                                    voiceState = voiceState,
                                    isThinking = isThinking,
                                    onSendMessage = { jarvisViewModel.sendMessage(it) },
                                    onVoiceInput = activateVoice,
                                    onSpeakMessage = { txt, hi -> jarvisViewModel.speakMessage(txt, hi) },
                                    onSaveMessageToMemory = { txt ->
                                        jarvisViewModel.saveMemory(txt.take(36), txt, "Notes")
                                    },
                                    onClearHistory = { jarvisViewModel.clearChatHistory() }
                                )
                            }

                            composable(ROUTE_SETTINGS) {
                                SettingsScreen(
                                    settings = settings,
                                    cityResults = cityResults,
                                    diagnostics = diagnostics,
                                    isRunningDiagnostics = isRunningDiagnostics,
                                    onRunDiagnostics = {
                                        modulesViewModel.runDiagnostics(
                                            voiceState = voiceState,
                                            ttsLocales = jarvisViewModel.voiceEngine.inspectTtsLocales(),
                                            isOnline = isOnline,
                                            weather = weather
                                        )
                                    },
                                    onBack = { navController.popBackStack() },
                                    onUpdateUserName = { jarvisViewModel.updateUserName(it) },
                                    onUpdateLanguage = { jarvisViewModel.updateLanguage(it) },
                                    onUpdateAutoSpeak = { jarvisViewModel.updateAutoSpeak(it) },
                                    onUpdateVoiceTuning = { r, p -> jarvisViewModel.updateVoiceTuning(r, p) },
                                    onUpdateWakeWord = { jarvisViewModel.updateWakeWordMode(it) },
                                    onUpdateSaveChatHistory = { jarvisViewModel.updateSaveChatHistory(it) },
                                    onUpdateUseLocationWeather = { jarvisViewModel.updateUseLocationWeather(it) },
                                    onUpdateOfflineHologram = { jarvisViewModel.updateOfflineHologramAvatar(it) },
                                    onSearchCity = { jarvisViewModel.searchWeatherCity(it) },
                                    onSelectCity = { jarvisViewModel.selectWeatherCity(it) },
                                    onTestEnglishVoice = {
                                        jarvisViewModel.speakMessage("Hello Sir! JARVIS AI English voice systems are operating at peak clarity.", isHindi = false)
                                    },
                                    onTestHindiVoice = {
                                        jarvisViewModel.speakMessage("नमस्ते सर! मैं जार्विस हूँ। हिंदी वॉयस सिस्टम पूरी तरह तैयार है।", isHindi = true)
                                    },
                                    onClearChat = { jarvisViewModel.clearChatHistory() },
                                    onClearMemories = { jarvisViewModel.clearAllMemories() }
                                )
                            }

                            composable(ROUTE_PHONE) {
                                PhoneAssistantScreen(
                                    phoneManager = modulesViewModel.phoneManager,
                                    capabilities = phoneCapabilities,
                                    contacts = contacts,
                                    query = phoneQuery,
                                    onBack = { navController.popBackStack() },
                                    onQueryChange = { modulesViewModel.setPhoneQuery(it) },
                                    onRefreshCapabilities = { modulesViewModel.refreshPhoneState() },
                                    onPickedContactUri = { modulesViewModel.onPickedContact(it) },
                                    onVoiceDialPrompt = activateVoice,
                                    onFeedback = { modulesViewModel.setStatus(it) }
                                )
                            }

                            composable(ROUTE_WHATSAPP) {
                                WhatsAppAssistantScreen(
                                    inbox = whatsAppInbox,
                                    isAccessEnabled = whatsAppAccess,
                                    isCapturePaused = whatsAppPaused,
                                    recipientPhone = whatsAppRecipient,
                                    draftMessage = whatsAppDraft,
                                    onBack = { navController.popBackStack() },
                                    onRefreshAccess = { modulesViewModel.refreshWhatsAppAccess() },
                                    onRecipientChange = { modulesViewModel.updateWhatsAppRecipient(it) },
                                    onDraftChange = { modulesViewModel.updateWhatsAppDraft(it) },
                                    onTogglePause = { modulesViewModel.toggleWhatsAppPause(it) },
                                    onClearInbox = { modulesViewModel.clearWhatsAppInbox() },
                                    onVoiceDraft = activateVoice,
                                    onFeedback = { modulesViewModel.setStatus(it) }
                                )
                            }

                            composable(ROUTE_SOCIAL) {
                                SocialStudioScreen(
                                    service = modulesViewModel.socialAndYouTubeService,
                                    mediaUri = socialMediaUri,
                                    mediaIsVideo = socialMediaIsVideo,
                                    topic = socialTopic,
                                    draft = socialDraft,
                                    metaCheckStatus = metaStatus,
                                    isHindiPreferred = settings.language == AppLanguage.HINDI,
                                    onBack = { navController.popBackStack() },
                                    onMediaSelected = { u, isVid -> modulesViewModel.setSocialMedia(u, isVid) },
                                    onTopicChange = { modulesViewModel.setSocialTopic(it) },
                                    onGenerateDraft = { plat, hi -> modulesViewModel.generateSocialDraft(plat, hi) },
                                    onUpdateDraft = { cap, desc, tags -> modulesViewModel.updateSocialDraft(cap, desc, tags) },
                                    onVerifyMetaToken = { modulesViewModel.verifyMetaToken(it) },
                                    onFeedback = { modulesViewModel.setStatus(it) }
                                )
                            }

                            composable(ROUTE_YOUTUBE) {
                                YouTubeStudioScreen(
                                    service = modulesViewModel.socialAndYouTubeService,
                                    state = youtubeState,
                                    onBack = { navController.popBackStack() },
                                    onPickVideo = { modulesViewModel.setYouTubeVideo(it) },
                                    onPickThumbnail = { modulesViewModel.setYouTubeThumbnail(it) },
                                    onUpdateFields = { t, d, tags, p -> modulesViewModel.updateYouTubeFields(t, d, tags, p) },
                                    onGenerateDraft = { topic, hi -> modulesViewModel.generateYouTubeDraft(topic, hi) },
                                    onDirectApiUpload = { token -> modulesViewModel.uploadToYouTubeDirect(token) },
                                    onFeedback = { modulesViewModel.setStatus(it) }
                                )
                            }

                            composable(ROUTE_VIDEO_EDITOR) {
                                VideoEditorScreen(
                                    state = videoEditorState,
                                    shareService = modulesViewModel.socialAndYouTubeService,
                                    onBack = { navController.popBackStack() },
                                    onImportClips = { modulesViewModel.importVideoClips(it) },
                                    onRemoveClip = { modulesViewModel.removeClip(it) },
                                    onUpdateTrim = { s, e -> modulesViewModel.updateTrimRange(s, e) },
                                    onSelectAspect = { modulesViewModel.updateAspectRatio(it) },
                                    onUpdateOverlayAndSubtitle = { ov, sub -> modulesViewModel.updateOverlayAndSubtitles(ov, sub) },
                                    onSelectTransition = { modulesViewModel.updateTransition(it) },
                                    onSelectMusic = { uri, name -> modulesViewModel.setBackgroundMusic(uri, name) },
                                    onExportVideo = { modulesViewModel.exportEditedVideo() },
                                    onFeedback = { modulesViewModel.setStatus(it) }
                                )
                            }

                            composable(ROUTE_AOB_BUSINESS) {
                                val validation = remember(aobDraft, aobReleases) {
                                    alphaOmegaViewModel.validateDraft(aobDraft, aobReleases)
                                }
                                AlphaOmegaBusinessScreen(
                                    initialTab = aobInitialTab,
                                    labels = aobLabels,
                                    artistsClients = aobArtistsClients,
                                    distributors = aobDistributors,
                                    releases = aobReleases,
                                    selectedStatusFilter = aobStatusFilter,
                                    draft = aobDraft,
                                    validation = validation,
                                    onBack = { navController.popBackStack() },
                                    onSetStatusFilter = { alphaOmegaViewModel.setStatusFilter(it) },
                                    onOpenDistributorPortal = { dist, rel ->
                                        alphaOmegaViewModel.openDistributorPortal(dist, rel)
                                        navController.navigate(ROUTE_MUSICSPARK_PORTAL)
                                    },
                                    onOpenMusicSparkPrimary = { rel ->
                                        alphaOmegaViewModel.openPrimaryMusicSparkPortal(rel)
                                        navController.navigate(ROUTE_MUSICSPARK_PORTAL)
                                    },
                                    onUpdateDraft = { alphaOmegaViewModel.updateDraft(it) },
                                    onAttachAudio = { alphaOmegaViewModel.attachMasterAudio(it) },
                                    onAttachArtwork = { alphaOmegaViewModel.attachCoverArtwork(it) },
                                    onApproveAndSubmitRelease = {
                                        alphaOmegaViewModel.approveAndPrepareRelease { saved ->
                                            val dist = aobDistributors.firstOrNull {
                                                it.name.equals(saved.distributorName, ignoreCase = true)
                                            }
                                            if (dist != null) {
                                                alphaOmegaViewModel.openDistributorPortal(dist, saved)
                                            } else {
                                                alphaOmegaViewModel.openPrimaryMusicSparkPortal(saved)
                                            }
                                            navController.navigate(ROUTE_MUSICSPARK_PORTAL)
                                        }
                                    },
                                    onUpdateReleaseStatus = { rel, status, reason ->
                                        alphaOmegaViewModel.updateReleaseStatus(rel, status, reason)
                                    },
                                    onDeleteRelease = { alphaOmegaViewModel.deleteRelease(it) },
                                    onAddLabel = { n, c -> alphaOmegaViewModel.addLabel(n, c) },
                                    onDeleteLabel = { alphaOmegaViewModel.deleteLabel(it) },
                                    onAddArtistClient = { s, l, r, lbl, c, sp, n ->
                                        alphaOmegaViewModel.addArtistOrClient(s, l, r, lbl, c, sp, n)
                                    },
                                    onDeleteArtistClient = { alphaOmegaViewModel.deleteArtistOrClient(it) },
                                    onAddDistributor = { n, u, m, a, notes ->
                                        alphaOmegaViewModel.addDistributorConnection(n, u, m, a, notes)
                                    },
                                    onUpdateDistributorStatus = { d, st ->
                                        alphaOmegaViewModel.updateDistributorStatus(d, st)
                                    },
                                    onVerifyPartnerApi = { d, tok ->
                                        alphaOmegaViewModel.verifyPartnerApiEndpoint(d, tok)
                                    },
                                    onDeleteDistributor = { alphaOmegaViewModel.deleteDistributor(it) },
                                    onExportReport = {
                                        val res = alphaOmegaViewModel.generateAndShareBusinessReport()
                                        jarvisViewModel.showToast(res.fold({ it }, { it.localizedMessage ?: "Report export error" }))
                                    }
                                )
                            }

                            composable(ROUTE_MUSICSPARK_PORTAL) {
                                DistributorPortalScreen(
                                    distributorName = aobPortalName,
                                    portalUrl = aobPortalUrl,
                                    activeRelease = aobActiveRelease,
                                    onBack = { navController.popBackStack() },
                                    onMarkSessionActive = {
                                        alphaOmegaViewModel.markPortalSessionActive(aobPortalName)
                                    },
                                    onCopyField = { label, value ->
                                        alphaOmegaViewModel.copyToClipboard(label, value)
                                    },
                                    onFeedback = { jarvisViewModel.showToast(it) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
