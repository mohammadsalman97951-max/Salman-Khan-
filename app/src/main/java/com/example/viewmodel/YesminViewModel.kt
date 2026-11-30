package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.accessibility.YesminAccessibilityService
import com.example.assistant.DeviceAssistantController
import com.example.data.ai.AiActionCommand
import com.example.data.ai.AiProvider
import com.example.data.ai.ConnectionTestResult
import com.example.data.ai.GeminiRestProvider
import com.example.data.local.ApiKeyVault
import com.example.data.local.AssistantNoteEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.MemoryItemEntity
import com.example.data.local.ReminderTaskEntity
import com.example.data.local.SavedCodeSnippetEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.YesminDatabase
import com.example.data.local.YesminRepository
import com.example.data.model.AiBrainConfig
import com.example.data.model.FutureFeatureModule
import com.example.data.model.InstalledAppInfo
import com.example.data.model.PendingActionConfirmation
import com.example.data.model.ScreenNodeInfo
import com.example.data.model.SensitiveActionType
import com.example.data.model.WeatherReport
import com.example.data.model.YesminStatus
import com.example.voice.VoiceController
import com.example.voice.WakeWordService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CodingStudioState(
    val selectedLanguage: String = "Kotlin",
    val fileName: String = "YesminDemo.kt",
    val code: String = """
        fun main() {
            println("Namaste Jaan! Main Yesmin Coding Studio hoon.")
        }
    """.trimIndent(),
    val explanationHindi: String = "Apna code likho ya Yesmin se generate karwao. Main simple Hindi mein samjhaungi!",
    val outputLog: String = "Ready. Copy, Save, Share ya AI Explain/Fix buttons use karein.",
    val isGenerating: Boolean = false
)

class YesminViewModel(application: Application) : AndroidViewModel(application) {

    private val db = YesminDatabase.getInstance(application)
    private val settingsStore = SettingsDataStore(application)
    private val apiKeyVault = ApiKeyVault(application)
    private val repository = YesminRepository(db, settingsStore, apiKeyVault)
    private val aiProvider: AiProvider = GeminiRestProvider()
    val voiceController = VoiceController(application)
    val deviceController = DeviceAssistantController(application)

    val config: StateFlow<AiBrainConfig> = repository.configFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AiBrainConfig()
    )

    val chatMessages: StateFlow<List<ChatMessageEntity>> = repository.chatMessagesFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val memories: StateFlow<List<MemoryItemEntity>> = repository.memoriesFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val notes: StateFlow<List<AssistantNoteEntity>> = repository.notesFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val reminders: StateFlow<List<ReminderTaskEntity>> = repository.remindersFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val codeSnippets: StateFlow<List<SavedCodeSnippetEntity>> = repository.codeSnippetsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    private val _rawInstalledApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = combine(
        _rawInstalledApps,
        repository.appPreferencesFlow
    ) { apps, prefs ->
        val prefMap = prefs.associateBy { it.packageName }
        apps.map { app ->
            val p = prefMap[app.packageName]
            app.copy(
                isFavorite = p?.isFavorite ?: false,
                lastOpenedAt = p?.lastOpenedAt ?: 0L
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isThinking = MutableStateFlow(false)
    private val _isExecuting = MutableStateFlow(false)

    val yesminStatus: StateFlow<YesminStatus> = combine(
        voiceController.isListening,
        _isThinking,
        voiceController.isSpeaking,
        _isExecuting
    ) { listening, thinking, speaking, executing ->
        when {
            executing -> YesminStatus.EXECUTING
            listening -> YesminStatus.LISTENING
            thinking -> YesminStatus.THINKING
            speaking -> YesminStatus.SPEAKING
            else -> YesminStatus.READY
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), YesminStatus.READY)

    val isAccessibilityConnected: StateFlow<Boolean> = YesminAccessibilityService.isConnected
    val lastScreenNodes: StateFlow<List<ScreenNodeInfo>> = YesminAccessibilityService.lastReadNodes
    val isWakeWordRunning: StateFlow<Boolean> = WakeWordService.isRunning
    val wakeWordStatusNote: StateFlow<String> = WakeWordService.statusNote

    private val _hasApiKey = MutableStateFlow(apiKeyVault.hasGeminiApiKey())
    val hasApiKey: StateFlow<Boolean> = _hasApiKey.asStateFlow()

    private val _maskedApiKey = MutableStateFlow(apiKeyVault.getMaskedGeminiKey())
    val maskedApiKey: StateFlow<String> = _maskedApiKey.asStateFlow()

    private val _connectionTestMessage = MutableStateFlow<String?>(null)
    val connectionTestMessage: StateFlow<String?> = _connectionTestMessage.asStateFlow()

    private val _isTestingConnection = MutableStateFlow(false)
    val isTestingConnection: StateFlow<Boolean> = _isTestingConnection.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _pendingConfirmation = MutableStateFlow<PendingActionConfirmation?>(null)
    val pendingConfirmation: StateFlow<PendingActionConfirmation?> = _pendingConfirmation.asStateFlow()

    private val _homeGreeting = MutableStateFlow(
        "Hello jaan! Main Yesmin hoon. Main ready hoon. Batao, aaj tumhare liye kya karun?"
    )
    val homeGreeting: StateFlow<String> = _homeGreeting.asStateFlow()

    private val _codingState = MutableStateFlow(CodingStudioState())
    val codingState: StateFlow<CodingStudioState> = _codingState.asStateFlow()

    private val _weatherReport = MutableStateFlow<WeatherReport?>(null)
    val weatherReport: StateFlow<WeatherReport?> = _weatherReport.asStateFlow()

    private val _weatherError = MutableStateFlow<String?>(null)
    val weatherError: StateFlow<String?> = _weatherError.asStateFlow()

    private val _flashlightOn = MutableStateFlow(false)
    val flashlightOn: StateFlow<Boolean> = _flashlightOn.asStateFlow()

    private val _pendingImageUri = MutableStateFlow<Uri?>(null)
    val pendingImageUri: StateFlow<Uri?> = _pendingImageUri.asStateFlow()

    private val _navigateToCodingEvent = MutableStateFlow(false)
    val navigateToCodingEvent: StateFlow<Boolean> = _navigateToCodingEvent.asStateFlow()

    val futureRoadmapModules = listOf(
        FutureFeatureModule("cam_vision", "Live Camera Vision", "Real-time camera object & scene guidance (Planned)", "VisionStreamAdapter"),
        FutureFeatureModule("offline_llm", "Offline On-Device LLM", "Local GGUF/MediaPipe model slot without internet (Planned)", "AiProvider"),
        FutureFeatureModule("avatar_3d", "Animated 3D Companion", "Live lip-synced 3D female hologram avatar (Planned)", "AvatarRenderer"),
        FutureFeatureModule("smart_home", "Smart Home & Bluetooth IoT", "Lights, AC & Matter device automation bridge (Planned)", "SmartDeviceBridge"),
        FutureFeatureModule("email_wa", "WhatsApp & Email Agent", "Smart notification reply & inbox summary (Planned)", "NotificationAgentPlugin")
    )

    private var hasGreetedThisSession = false

    init {
        refreshInstalledApps()
        observeWakeEvents()
    }

    fun refreshInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            _rawInstalledApps.value = deviceController.getLaunchableApps()
        }
    }

    private fun observeWakeEvents() {
        viewModelScope.launch {
            WakeWordService.wakeEvents.collect {
                showSnackbar("Hey Yesmin sun liya! Bolo kya karna hai?")
                startVoiceInput()
            }
        }
    }

    fun triggerInitialGreetingIfNeeded() {
        if (hasGreetedThisSession) return
        hasGreetedThisSession = true
        viewModelScope.launch {
            val cfg = config.value
            val greeting = "Hello ${cfg.preferredUserName.lowercase()}! Main Yesmin hoon. Main ready hoon. Batao, aaj tumhare liye kya karun? Phone chalana hai, gana sunna hai, coding karni hai ya mujhse baatein karni hain?"
            _homeGreeting.value = greeting
            val existing = repository.getRecentChatHistory(1)
            if (existing.isEmpty()) {
                repository.addChatMessage(isUser = false, text = greeting)
            }
            if (cfg.autoSpeakResponses) {
                voiceController.speak(greeting, cfg.languageMode, cfg.voiceSpeed, cfg.voicePitch)
            }
        }
    }

    fun startVoiceInput() {
        val cfg = config.value
        voiceController.startListening(
            languageMode = cfg.languageMode,
            onResult = { spokenText ->
                sendUserMessage(spokenText)
            },
            onError = { errMsg ->
                showSnackbar(errMsg)
            }
        )
    }

    fun stopVoiceInput() = voiceController.stopListening()

    fun stopSpeaking() = voiceController.stopSpeaking()

    fun repeatLastResponse() {
        val cfg = config.value
        if (!voiceController.repeatLast(cfg.languageMode, cfg.voiceSpeed, cfg.voicePitch)) {
            val lastBot = chatMessages.value.lastOrNull { !it.isUser }?.text ?: _homeGreeting.value
            voiceController.speak(lastBot, cfg.languageMode, cfg.voiceSpeed, cfg.voicePitch)
        }
    }

    fun speakMessage(text: String) {
        val cfg = config.value
        voiceController.speak(text, cfg.languageMode, cfg.voiceSpeed, cfg.voicePitch)
    }

    fun setPendingImage(uri: Uri?) {
        _pendingImageUri.value = uri
    }

    fun sendUserMessage(rawInput: String) {
        val text = rawInput.trim()
        val imageUri = _pendingImageUri.value
        if (text.isEmpty() && imageUri == null) return
        _pendingImageUri.value = null

        viewModelScope.launch {
            repository.addChatMessage(
                isUser = true,
                text = text.ifEmpty { "Yeh image dekho aur samjhao." },
                imageUri = imageUri?.toString()
            )

            // First check immediate local device intents if API key is missing,
            // or handle direct instant hardware commands cleanly
            val key = apiKeyVault.getGeminiApiKey()
            if (key.isNullOrBlank()) {
                val localResult = tryHandleOfflineDeviceCommand(text)
                if (localResult != null) {
                    respondAsYesmin(localResult.first, localResult.second)
                } else {
                    respondAsYesmin(
                        "Jaan, Gemini AI brain connect karne ke liye pehle Settings > AI Brain mein apni Gemini API Key save karo. Tab tak main YouTube search, App launch, Flashlight, Volume, Battery aur Calculator commands bina key ke bhi chala sakti hoon!",
                        actionBadge = "API Key Required"
                    )
                }
                return@launch
            }

            _isThinking.value = true
            try {
                val cfg = config.value
                val history = repository.getRecentChatHistory(14)
                val mems = if (cfg.memoryEnabled) repository.getAllMemoriesOnce() else emptyList()
                val appNames = _rawInstalledApps.value.map { it.appName }
                val bitmap = imageUri?.let { decodeUriToBitmap(it) }

                val result = aiProvider.generateCompanionReply(
                    apiKey = key,
                    config = cfg,
                    userMessage = text,
                    history = history,
                    memories = mems,
                    installedAppNames = appNames,
                    attachedBitmap = bitmap
                )

                result.onSuccess { aiResp ->
                    if (cfg.memoryEnabled && aiResp.memoryToSave != null) {
                        repository.addMemory(aiResp.memoryToSave.first, aiResp.memoryToSave.second)
                    }
                    val badge = executeAiAction(aiResp.action)
                    respondAsYesmin(aiResp.replyText, badge)
                }.onFailure { err ->
                    Log.e(TAG, "Gemini failed", err)
                    respondAsYesmin(
                        "Sorry jaan, Gemini brain se connect hone mein dikkat aayi: ${err.localizedMessage ?: "Network/API error"}.",
                        actionBadge = "Error"
                    )
                }
            } finally {
                _isThinking.value = false
            }
        }
    }

    private suspend fun respondAsYesmin(reply: String, actionBadge: String? = null) {
        _homeGreeting.value = reply
        repository.addChatMessage(isUser = false, text = reply, actionBadge = actionBadge)
        val cfg = config.value
        if (cfg.autoSpeakResponses) {
            voiceController.speak(reply, cfg.languageMode, cfg.voiceSpeed, cfg.voicePitch)
        }
    }

    private suspend fun executeAiAction(action: AiActionCommand?): String? {
        if (action == null) return null
        _isExecuting.value = true
        return try {
            when (action) {
                is AiActionCommand.OpenApp -> {
                    val launched = deviceController.findAndLaunchApp(action.appQuery, _rawInstalledApps.value)
                    if (launched != null) {
                        repository.markAppOpened(launched.packageName)
                        "Opened ${launched.appName}"
                    } else "App '${action.appQuery}' not found"
                }
                is AiActionCommand.SearchYouTube -> {
                    deviceController.openYouTubeSearch(action.query, action.preferMusic)
                    if (action.preferMusic) "YT Music: ${action.query}" else "YouTube: ${action.query}"
                }
                is AiActionCommand.MediaControl -> {
                    deviceController.dispatchMediaControl(action.command)
                    "Media: ${action.command}"
                }
                is AiActionCommand.PhoneControl -> executeAccessibilityCommand(action.command, action.argument)
                is AiActionCommand.ToggleFlashlight -> {
                    deviceController.setFlashlight(action.turnOn).onSuccess {
                        _flashlightOn.value = it
                    }
                    if (action.turnOn) "Flashlight ON" else "Flashlight OFF"
                }
                is AiActionCommand.AdjustVolume -> {
                    deviceController.adjustVolume(action.direction)
                    "Volume ${action.direction}"
                }
                is AiActionCommand.SetAlarm -> {
                    deviceController.setAlarm(action.hour, action.minute, action.label)
                    "Alarm ${"%02d:%02d".format(action.hour, action.minute)}"
                }
                is AiActionCommand.AddNote -> {
                    repository.saveNote(action.title, action.body)
                    "Note Saved"
                }
                is AiActionCommand.AddReminder -> {
                    repository.addReminder(action.title, action.timeLabel)
                    "Reminder Saved"
                }
                is AiActionCommand.OpenDialer -> {
                    _pendingConfirmation.value = PendingActionConfirmation(
                        type = SensitiveActionType.MAKE_CALL_DIAL,
                        title = "Call Dial Confirmation",
                        descriptionHindi = "Kya main '${action.numberOrQuery}' ke liye Phone Dialer khol doon?",
                        payload = action.numberOrQuery
                    )
                    "Confirmation Required"
                }
                is AiActionCommand.DraftSms -> {
                    _pendingConfirmation.value = PendingActionConfirmation(
                        type = SensitiveActionType.SEND_SMS_DRAFT,
                        title = "SMS Draft Confirmation",
                        descriptionHindi = "Kya main '${action.number}' ko yeh message draft khol doon?\n\"${action.body}\"",
                        payload = "${action.number}||${action.body}"
                    )
                    "Confirmation Required"
                }
                is AiActionCommand.WebSearch -> {
                    deviceController.openWebSearch(action.query)
                    "Web Search"
                }
                is AiActionCommand.NavigateMaps -> {
                    deviceController.openMapsNavigation(action.destination)
                    "Maps: ${action.destination}"
                }
                is AiActionCommand.CheckWeather -> {
                    fetchWeather(action.city)
                    "Weather: ${action.city}"
                }
                AiActionCommand.CheckBattery -> {
                    showSnackbar(deviceController.getBatterySummary())
                    "Battery Info"
                }
                is AiActionCommand.OpenCodingStudio -> {
                    _codingState.update {
                        it.copy(
                            selectedLanguage = action.language,
                            code = action.code.ifBlank { it.code }
                        )
                    }
                    _navigateToCodingEvent.value = true
                    "Coding Studio"
                }
            }
        } finally {
            _isExecuting.value = false
        }
    }

    fun consumeCodingNavigation() {
        _navigateToCodingEvent.value = false
    }

    private fun executeAccessibilityCommand(command: String, argument: String): String {
        val service = YesminAccessibilityService.instance
            ?: return "Accessibility OFF (Phone Control tab mein enable karein)"
        val ok = when (command.lowercase()) {
            "scroll_down" -> service.scrollDown()
            "scroll_up" -> service.scrollUp()
            "go_back", "back" -> service.goBack()
            "go_home", "home" -> service.goHome()
            "open_recents", "recents" -> service.openRecents()
            "tap_text", "click" -> service.tapByText(argument)
            "type_text", "type" -> service.typeTextIntoFocused(argument)
            "read_screen" -> {
                service.readVisibleScreenNodes()
                true
            }
            else -> false
        }
        return if (ok) "Screen: $command" else "Screen command '$command' failed"
    }

    private suspend fun tryHandleOfflineDeviceCommand(input: String): Pair<String, String>? {
        val lower = input.lowercase().trim()
        return when {
            lower.contains("battery") -> deviceController.getBatterySummary() to "Battery"
            lower.contains("time") || lower.contains("samay") || lower.contains("tarikh") || lower.contains("date") ->
                "Abhi ${deviceController.getFormattedDateTime()} ho rahe hain." to "Date & Time"
            lower.contains("torch") || lower.contains("flashlight") -> {
                val turnOn = !lower.contains("off") && !lower.contains("band")
                val res = deviceController.setFlashlight(turnOn)
                if (res.isSuccess) {
                    _flashlightOn.value = turnOn
                    (if (turnOn) "Flashlight ON kar di hai." else "Flashlight band kar di hai.") to "Flashlight"
                } else {
                    "Flashlight control nahi chal paya: ${res.exceptionOrNull()?.localizedMessage}" to "Flashlight Error"
                }
            }
            lower.contains("volume") -> {
                val dir = when {
                    lower.contains("kam") || lower.contains("down") || lower.contains("low") -> "down"
                    lower.contains("mute") -> "mute"
                    else -> "up"
                }
                deviceController.adjustVolume(dir) to "Volume"
            }
            lower.contains("youtube") -> {
                val query = lower.replace("yesmin", "").replace("youtube", "")
                    .replace("par", "").replace("chalao", "").replace("kholo", "")
                    .replace("gana", "").replace("search", "").trim()
                if (query.isNotEmpty()) {
                    val msg = deviceController.openYouTubeSearch(query, lower.contains("music"))
                    msg to "YouTube"
                } else {
                    deviceController.launchYouTubeHome(lower.contains("music"))
                    "YouTube khol rahi hoon." to "YouTube"
                }
            }
            lower.contains("kholo") || lower.startsWith("open ") -> {
                val appQuery = lower.replace("yesmin", "").replace("kholo", "")
                    .replace("open", "").trim()
                val launched = deviceController.findAndLaunchApp(appQuery, _rawInstalledApps.value)
                if (launched != null) {
                    repository.markAppOpened(launched.packageName)
                    "Achha ji, ${launched.appName} khol diya hai." to "Opened ${launched.appName}"
                } else null
            }
            else -> null
        }
    }

    // --- Confirmation Dialog Handling ---

    fun requestClearAllMemories() {
        _pendingConfirmation.value = PendingActionConfirmation(
            type = SensitiveActionType.CLEAR_ALL_MEMORY,
            title = "Clear All Memories?",
            descriptionHindi = "Kya tum sach mein Yesmin ki saari saved yaadein (memories) delete karna chahte ho? Yeh wapas nahi aayengi."
        )
    }

    fun requestClearChatHistory() {
        _pendingConfirmation.value = PendingActionConfirmation(
            type = SensitiveActionType.CLEAR_CHAT_HISTORY,
            title = "Clear Chat History?",
            descriptionHindi = "Kya saari chat history delete kar doon?"
        )
    }

    fun confirmPendingAction() {
        val pending = _pendingConfirmation.value ?: return
        _pendingConfirmation.value = null
        viewModelScope.launch {
            when (pending.type) {
                SensitiveActionType.MAKE_CALL_DIAL -> deviceController.openDialer(pending.payload)
                SensitiveActionType.SEND_SMS_DRAFT -> {
                    val parts = pending.payload.split("||", limit = 2)
                    deviceController.openSmsDraft(parts.getOrNull(0).orEmpty(), parts.getOrNull(1).orEmpty())
                }
                SensitiveActionType.CLEAR_ALL_MEMORY -> {
                    repository.clearAllMemories()
                    showSnackbar("Saari memories delete ho gayi hain.")
                }
                SensitiveActionType.CLEAR_CHAT_HISTORY -> {
                    repository.clearChatHistory()
                    showSnackbar("Chat history clear ho gayi hai.")
                }
            }
        }
    }

    fun dismissPendingAction() {
        _pendingConfirmation.value = null
    }

    // --- Settings & Key Vault ---

    fun saveGeminiApiKey(rawKey: String) {
        val ok = apiKeyVault.saveGeminiApiKey(rawKey)
        _hasApiKey.value = apiKeyVault.hasGeminiApiKey()
        _maskedApiKey.value = apiKeyVault.getMaskedGeminiKey()
        if (ok) {
            _connectionTestMessage.value = "API Key securely Android Keystore mein save ho gayi hai."
        } else {
            _connectionTestMessage.value = "Valid API Key enter karein."
        }
    }

    fun deleteGeminiApiKey() {
        apiKeyVault.clearGeminiApiKey()
        _hasApiKey.value = false
        _maskedApiKey.value = ""
        _connectionTestMessage.value = "Saved API Key delete kar di gayi hai."
    }

    fun testGeminiConnection(optionalUnsavedKey: String = "") {
        viewModelScope.launch {
            _isTestingConnection.value = true
            _connectionTestMessage.value = "Testing Gemini connection..."
            val keyToTest = optionalUnsavedKey.trim().ifEmpty { apiKeyVault.getGeminiApiKey().orEmpty() }
            val result = aiProvider.testConnection(keyToTest, config.value.activeModelId)
            _connectionTestMessage.value = when (result) {
                is ConnectionTestResult.Success -> result.message
                is ConnectionTestResult.Failure -> result.message
            }
            _isTestingConnection.value = false
        }
    }

    fun updateConfig(transform: (AiBrainConfig) -> AiBrainConfig) {
        viewModelScope.launch {
            repository.updateConfig(transform)
        }
    }

    // --- Wake Word ---

    fun setWakeWordEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateConfig { it.copy(wakeWordEnabled = enabled) }
            if (enabled) {
                WakeWordService.start(getApplication())
            } else {
                WakeWordService.stop(getApplication())
            }
        }
    }

    // --- Apps & YouTube ---

    fun launchApp(app: InstalledAppInfo) {
        viewModelScope.launch {
            if (deviceController.launchAppByPackage(app.packageName)) {
                repository.markAppOpened(app.packageName)
            } else {
                showSnackbar("${app.appName} open nahi ho paya.")
            }
        }
    }

    fun toggleFavoriteApp(packageName: String) {
        viewModelScope.launch { repository.toggleFavoriteApp(packageName) }
    }

    fun searchYouTube(query: String, preferMusic: Boolean) {
        val msg = deviceController.openYouTubeSearch(query, preferMusic)
        showSnackbar(msg)
    }

    fun mediaControl(cmd: String) {
        showSnackbar(deviceController.dispatchMediaControl(cmd))
    }

    // --- Phone Control ---

    fun runManualPhoneControl(command: String, argument: String = "") {
        val status = executeAccessibilityCommand(command, argument)
        showSnackbar(status)
    }

    // --- Coding Studio ---

    fun updateCodingEditor(language: String? = null, fileName: String? = null, code: String? = null) {
        _codingState.update { state ->
            state.copy(
                selectedLanguage = language ?: state.selectedLanguage,
                fileName = fileName ?: state.fileName,
                code = code ?: state.code
            )
        }
    }

    fun runCodingAiTask(taskType: String, prompt: String) {
        val key = apiKeyVault.getGeminiApiKey()
        if (key.isNullOrBlank()) {
            _codingState.update {
                it.copy(outputLog = "Settings > AI Brain mein Gemini API Key save karein taaki AI code generate/explain/fix kar sake.")
            }
            return
        }
        viewModelScope.launch {
            _codingState.update { it.copy(isGenerating = true, outputLog = "Yesmin code par kaam kar rahi hai...") }
            val state = _codingState.value
            val fullTask = when (taskType) {
                "EXPLAIN" -> "Explain the existing ${state.selectedLanguage} code line by line in simple Hindi for a beginner, and keep the code clean."
                "FIX" -> "Find bugs/syntax errors in this ${state.selectedLanguage} code, fix them completely, and explain what was wrong in simple Hindi."
                else -> prompt.ifBlank { "Write a useful beginner-friendly ${state.selectedLanguage} example." }
            }
            val result = aiProvider.generateCodingAssistance(
                apiKey = key,
                config = config.value,
                language = state.selectedLanguage,
                taskPrompt = fullTask,
                existingCode = state.code
            )
            result.onSuccess { (newCode, explanation) ->
                _codingState.update {
                    it.copy(
                        code = if (newCode.isNotBlank()) newCode else it.code,
                        explanationHindi = explanation,
                        outputLog = "AI task ($taskType) complete!",
                        isGenerating = false
                    )
                }
            }.onFailure { err ->
                _codingState.update {
                    it.copy(
                        outputLog = "Error: ${err.localizedMessage}",
                        isGenerating = false
                    )
                }
            }
        }
    }

    fun saveCurrentCodeSnippet() {
        viewModelScope.launch {
            val s = _codingState.value
            repository.saveCodeSnippet(s.fileName, s.selectedLanguage, s.code, s.explanationHindi)
            _codingState.update { it.copy(outputLog = "Snippet '${s.fileName}' local database mein save ho gaya!") }
        }
    }

    fun loadCodeSnippet(snippet: SavedCodeSnippetEntity) {
        _codingState.update {
            it.copy(
                fileName = snippet.title,
                selectedLanguage = snippet.language,
                code = snippet.code,
                explanationHindi = snippet.explanation,
                outputLog = "Loaded '${snippet.title}'."
            )
        }
    }

    fun deleteCodeSnippet(id: Long) {
        viewModelScope.launch { repository.deleteCodeSnippet(id) }
    }

    fun shareCurrentCode() {
        val s = _codingState.value
        deviceController.saveAndShareCodeFile(s.fileName, s.code).onFailure {
            showSnackbar("Share failed: ${it.localizedMessage}")
        }
    }

    fun checkLocalCodeExecution() {
        val s = _codingState.value
        val lang = s.selectedLanguage.lowercase()
        if (lang.contains("math") || lang.contains("calc")) {
            val res = deviceController.evaluateMathExpression(s.code.trim())
            _codingState.update {
                it.copy(outputLog = res.fold(
                    onSuccess = { v -> "Evaluated Result: $v" },
                    onFailure = { e -> "Evaluation error: ${e.localizedMessage}" }
                ))
            }
        } else {
            _codingState.update {
                it.copy(
                    outputLog = "Honest Execution Note: Android app sandbox ke andar $lang compiler/runtime directly execute nahi hota. Termux mein run karne ke liye file Share/Save karke Termux mein chalayein (Settings > Termux Guide dekhein)."
                )
            }
        }
    }

    // --- Assistant Tools ---

    fun addNote(title: String, body: String) {
        if (title.isBlank() && body.isBlank()) return
        viewModelScope.launch {
            repository.saveNote(title.ifBlank { "Quick Note" }, body)
            showSnackbar("Note save ho gaya.")
        }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch { repository.deleteNote(id) }
    }

    fun addReminder(title: String, timeLabel: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addReminder(title, timeLabel.ifBlank { "Anytime" })
            showSnackbar("Reminder add ho gaya.")
        }
    }

    fun toggleReminder(task: ReminderTaskEntity) {
        viewModelScope.launch { repository.toggleReminderDone(task) }
    }

    fun deleteReminder(id: Long) {
        viewModelScope.launch { repository.deleteReminder(id) }
    }

    fun toggleFlashlight() {
        val next = !_flashlightOn.value
        deviceController.setFlashlight(next).onSuccess {
            _flashlightOn.value = it
        }.onFailure {
            showSnackbar(it.localizedMessage ?: "Flashlight error")
        }
    }

    fun fetchWeather(city: String) {
        viewModelScope.launch {
            _weatherError.value = null
            deviceController.fetchLiveWeather(city).onSuccess {
                _weatherReport.value = it
            }.onFailure {
                _weatherError.value = it.localizedMessage ?: "Weather load nahi ho paya."
            }
        }
    }

    fun summarizeDocumentUri(uri: Uri) {
        val docRes = deviceController.readDocumentText(uri)
        docRes.onSuccess { content ->
            sendUserMessage("Is document ko simple Hindi/Hinglish mein summarize karo:\n\n$content")
        }.onFailure {
            showSnackbar("Document read error: ${it.localizedMessage}")
        }
    }

    // --- Memory ---

    fun addManualMemory(category: String, fact: String) {
        viewModelScope.launch {
            repository.addMemory(category, fact)
            showSnackbar("Memory saved!")
        }
    }

    fun deleteMemory(id: Long) {
        viewModelScope.launch { repository.deleteMemory(id) }
    }

    // --- Utils ---

    fun showSnackbar(msg: String) {
        _snackbarMessage.value = msg
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    private suspend fun decodeUriToBitmap(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            getApplication<Application>().contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }.getOrNull()
    }

    override fun onCleared() {
        super.onCleared()
        voiceController.release()
    }

    companion object {
        private const val TAG = "YesminViewModel"
    }
}
