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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.model.PendingActionConfirmation
import com.example.data.model.SensitiveActionType
import com.example.data.model.YesminStatus
import com.example.ui.components.FuturisticBackground
import com.example.ui.components.YesminConfirmationDialog
import com.example.ui.screens.AppsScreen
import com.example.ui.screens.AssistantToolsScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.CodingStudioScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.PhoneControlScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.YouTubeScreen
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.YesminAiTheme
import com.example.viewmodel.YesminViewModel

object Routes {
    const val HOME = "home"
    const val CHAT = "chat"
    const val YOUTUBE = "youtube"
    const val APPS = "apps"
    const val CODING = "coding"
    const val PHONE_CONTROL = "phone_control"
    const val TOOLS = "tools"
    const val MEMORY = "memory"
    const val SETTINGS = "settings"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            YesminAiTheme {
                YesminAppRoot()
            }
        }
    }
}

@Composable
fun YesminAppRoot(viewModel: YesminViewModel = viewModel()) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val status by viewModel.yesminStatus.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.voiceController.rmsLevel.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.voiceController.partialTranscript.collectAsStateWithLifecycle()
    val voiceDiagnostics by viewModel.voiceController.voiceDiagnostics.collectAsStateWithLifecycle()
    val greeting by viewModel.homeGreeting.collectAsStateWithLifecycle()
    val config by viewModel.config.collectAsStateWithLifecycle()
    val messages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val codeSnippets by viewModel.codeSnippets.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val hasApiKey by viewModel.hasApiKey.collectAsStateWithLifecycle()
    val maskedApiKey by viewModel.maskedApiKey.collectAsStateWithLifecycle()
    val connectionTestMsg by viewModel.connectionTestMessage.collectAsStateWithLifecycle()
    val isTestingConnection by viewModel.isTestingConnection.collectAsStateWithLifecycle()
    val isAccessibilityConnected by viewModel.isAccessibilityConnected.collectAsStateWithLifecycle()
    val lastScreenNodes by viewModel.lastScreenNodes.collectAsStateWithLifecycle()
    val isWakeWordRunning by viewModel.isWakeWordRunning.collectAsStateWithLifecycle()
    val wakeWordNote by viewModel.wakeWordStatusNote.collectAsStateWithLifecycle()
    val codingState by viewModel.codingState.collectAsStateWithLifecycle()
    val weatherReport by viewModel.weatherReport.collectAsStateWithLifecycle()
    val weatherError by viewModel.weatherError.collectAsStateWithLifecycle()
    val flashlightOn by viewModel.flashlightOn.collectAsStateWithLifecycle()
    val pendingImageUri by viewModel.pendingImageUri.collectAsStateWithLifecycle()
    val pendingConfirmation by viewModel.pendingConfirmation.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val navigateToCoding by viewModel.navigateToCodingEvent.collectAsStateWithLifecycle()

    var showMicRationale by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startVoiceInput()
        } else {
            viewModel.showSnackbar("Microphone permission nahi mili, aap text chat use kar sakte ho.")
        }
    }

    val handleMicAction: () -> Unit = {
        if (status == YesminStatus.LISTENING) {
            viewModel.stopVoiceInput()
        } else {
            val hasMic = ContextCompat.checkSelfPermission(
                context, Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasMic) {
                viewModel.startVoiceInput()
            } else {
                showMicRationale = true
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.triggerInitialGreetingIfNeeded()
    }

    LaunchedEffect(snackbarMsg) {
        val msg = snackbarMsg
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    LaunchedEffect(navigateToCoding) {
        if (navigateToCoding) {
            viewModel.consumeCodingNavigation()
            navController.navigate(Routes.CODING) { launchSingleTop = true }
        }
    }

    FuturisticBackground {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
                enterTransition = { fadeIn(tween(220)) },
                exitTransition = { fadeOut(tween(180)) }
            ) {
                composable(Routes.HOME) {
                    HomeScreen(
                        status = status,
                        rmsLevel = rmsLevel,
                        partialTranscript = partialTranscript,
                        greetingText = greeting,
                        recentMessages = messages,
                        hasApiKey = hasApiKey,
                        isWakeWordRunning = isWakeWordRunning,
                        onMicClick = handleMicAction,
                        onStopSpeaking = { viewModel.stopSpeaking() },
                        onRepeatLast = { viewModel.repeatLastResponse() },
                        onSendText = { viewModel.sendUserMessage(it) },
                        onNavigate = { route ->
                            navController.navigate(route) { launchSingleTop = true }
                        }
                    )
                }

                composable(Routes.CHAT) {
                    ChatScreen(
                        messages = messages,
                        status = status,
                        hasApiKey = hasApiKey,
                        pendingImageUri = pendingImageUri,
                        onBack = { navController.popBackStack() },
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                        onMicClick = handleMicAction,
                        onStopSpeaking = { viewModel.stopSpeaking() },
                        onSpeakMessage = { viewModel.speakMessage(it) },
                        onSelectImage = { viewModel.setPendingImage(it) },
                        onSummarizeDoc = { viewModel.summarizeDocumentUri(it) },
                        onSendMessage = { viewModel.sendUserMessage(it) },
                        onClearChat = { viewModel.requestClearChatHistory() }
                    )
                }

                composable(Routes.YOUTUBE) {
                    YouTubeScreen(
                        onBack = { navController.popBackStack() },
                        onSearchYouTube = { q, music -> viewModel.searchYouTube(q, music) },
                        onOpenYouTubeApp = { music -> viewModel.deviceController.launchYouTubeHome(music) },
                        onMediaCommand = { cmd -> viewModel.mediaControl(cmd) },
                        onVolumeAdjust = { dir ->
                            viewModel.showSnackbar(viewModel.deviceController.adjustVolume(dir))
                        }
                    )
                }

                composable(Routes.APPS) {
                    AppsScreen(
                        apps = installedApps,
                        onBack = { navController.popBackStack() },
                        onRefresh = { viewModel.refreshInstalledApps() },
                        onLaunchApp = { viewModel.launchApp(it) },
                        onToggleFavorite = { viewModel.toggleFavoriteApp(it) }
                    )
                }

                composable(Routes.CODING) {
                    CodingStudioScreen(
                        state = codingState,
                        savedSnippets = codeSnippets,
                        onBack = { navController.popBackStack() },
                        onUpdateEditor = { lang, file, code ->
                            viewModel.updateCodingEditor(lang, file, code)
                        },
                        onRunAiTask = { type, prompt -> viewModel.runCodingAiTask(type, prompt) },
                        onSaveSnippet = { viewModel.saveCurrentCodeSnippet() },
                        onLoadSnippet = { viewModel.loadCodeSnippet(it) },
                        onDeleteSnippet = { viewModel.deleteCodeSnippet(it) },
                        onShareCode = { viewModel.shareCurrentCode() },
                        onRunLocalCheck = { viewModel.checkLocalCodeExecution() },
                        onShowMessage = { viewModel.showSnackbar(it) }
                    )
                }

                composable(Routes.PHONE_CONTROL) {
                    PhoneControlScreen(
                        isAccessibilityConnected = isAccessibilityConnected,
                        lastNodes = lastScreenNodes,
                        onBack = { navController.popBackStack() },
                        onRunControl = { cmd, arg -> viewModel.runManualPhoneControl(cmd, arg) }
                    )
                }

                composable(Routes.TOOLS) {
                    var localToolConfirm by remember { mutableStateOf<PendingActionConfirmation?>(null) }

                    AssistantToolsScreen(
                        deviceController = viewModel.deviceController,
                        notes = notes,
                        reminders = reminders,
                        weatherReport = weatherReport,
                        weatherError = weatherError,
                        flashlightOn = flashlightOn,
                        futureModules = viewModel.futureRoadmapModules,
                        onBack = { navController.popBackStack() },
                        onToggleFlashlight = { viewModel.toggleFlashlight() },
                        onAdjustVolume = { dir ->
                            viewModel.showSnackbar(viewModel.deviceController.adjustVolume(dir))
                        },
                        onFetchWeather = { viewModel.fetchWeather(it) },
                        onAddNote = { t, b -> viewModel.addNote(t, b) },
                        onDeleteNote = { viewModel.deleteNote(it) },
                        onAddReminder = { t, time -> viewModel.addReminder(t, time) },
                        onToggleReminder = { viewModel.toggleReminder(it) },
                        onDeleteReminder = { viewModel.deleteReminder(it) },
                        onSummarizeDocUri = {
                            viewModel.summarizeDocumentUri(it)
                            navController.navigate(Routes.CHAT)
                        },
                        onOpenDialerConfirmed = { number ->
                            localToolConfirm = PendingActionConfirmation(
                                type = SensitiveActionType.MAKE_CALL_DIAL,
                                title = "Open Phone Dialer?",
                                descriptionHindi = "Kya main '$number' ke liye Phone Dialer khol doon?",
                                payload = number
                            )
                        },
                        onDraftSmsConfirmed = { number, msg ->
                            localToolConfirm = PendingActionConfirmation(
                                type = SensitiveActionType.SEND_SMS_DRAFT,
                                title = "Open SMS Draft?",
                                descriptionHindi = "Kya main '$number' ko SMS draft khol doon?",
                                payload = "$number||$msg"
                            )
                        },
                        onShowMessage = { viewModel.showSnackbar(it) }
                    )

                    localToolConfirm?.let { pending ->
                        YesminConfirmationDialog(
                            pending = pending,
                            onConfirm = {
                                localToolConfirm = null
                                when (pending.type) {
                                    SensitiveActionType.MAKE_CALL_DIAL ->
                                        viewModel.deviceController.openDialer(pending.payload)
                                    SensitiveActionType.SEND_SMS_DRAFT -> {
                                        val parts = pending.payload.split("||", limit = 2)
                                        viewModel.deviceController.openSmsDraft(
                                            parts.getOrNull(0).orEmpty(),
                                            parts.getOrNull(1).orEmpty()
                                        )
                                    }
                                    else -> Unit
                                }
                            },
                            onDismiss = { localToolConfirm = null }
                        )
                    }
                }

                composable(Routes.MEMORY) {
                    MemoryScreen(
                        memoryEnabled = config.memoryEnabled,
                        memories = memories,
                        onBack = { navController.popBackStack() },
                        onToggleMemoryEnabled = { enabled ->
                            viewModel.updateConfig { it.copy(memoryEnabled = enabled) }
                        },
                        onAddMemory = { cat, fact -> viewModel.addManualMemory(cat, fact) },
                        onDeleteMemory = { viewModel.deleteMemory(it) },
                        onClearAllMemories = { viewModel.requestClearAllMemories() },
                        onClearChatHistory = { viewModel.requestClearChatHistory() }
                    )
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        config = config,
                        hasApiKey = hasApiKey,
                        maskedApiKey = maskedApiKey,
                        connectionTestMessage = connectionTestMsg,
                        isTestingConnection = isTestingConnection,
                        voiceDiagnostics = voiceDiagnostics,
                        isWakeWordRunning = isWakeWordRunning,
                        wakeWordStatusNote = wakeWordNote,
                        onBack = { navController.popBackStack() },
                        onSaveApiKey = { viewModel.saveGeminiApiKey(it) },
                        onDeleteApiKey = { viewModel.deleteGeminiApiKey() },
                        onTestConnection = { viewModel.testGeminiConnection(it) },
                        onUpdateConfig = { viewModel.updateConfig(it) },
                        onTestVoice = {
                            viewModel.speakMessage(
                                "Hello ${config.preferredUserName.lowercase()}! Main Yesmin hoon. Meri awaaz ab kaisi lag rahi hai?"
                            )
                        },
                        onToggleWakeWord = { viewModel.setWakeWordEnabled(it) },
                        onOpenMemory = { navController.navigate(Routes.MEMORY) },
                        onClearChat = { viewModel.requestClearChatHistory() }
                    )
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 84.dp, start = 16.dp, end = 16.dp)
            )
        }
    }

    if (showMicRationale) {
        AlertDialog(
            onDismissRequest = { showMicRationale = false },
            containerColor = GlassSurfaceElevated,
            titleContentColor = NeonCyan,
            textContentColor = TextSecondary,
            title = { Text("Microphone Permission", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "Yesmin sirf tabhi sunegi jab aap Mic button dabayenge (ya jab aap khud Wake Word ON karenge). Hum kabhi chupke se audio record nahi karte.",
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showMicRationale = false
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBlack)
                ) {
                    Text("Allow Mic")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showMicRationale = false }) {
                    Text("Not Now", color = TextPrimary)
                }
            }
        )
    }

    pendingConfirmation?.let { pending ->
        YesminConfirmationDialog(
            pending = pending,
            onConfirm = { viewModel.confirmPendingAction() },
            onDismiss = { viewModel.dismissPendingAction() }
        )
    }
}
