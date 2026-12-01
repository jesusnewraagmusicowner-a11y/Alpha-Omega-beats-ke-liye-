package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiRepository
import com.example.data.ai.AiRequest
import com.example.data.ai.BusinessSnapshot
import com.example.data.ai.JarvisCommandAction
import com.example.data.ai.OfflineJarvisAiRepository
import com.example.data.local.AppLanguage
import com.example.data.local.AssistantMood
import com.example.data.local.ChatMessageEntity
import com.example.data.local.JarvisDatabase
import com.example.data.local.JarvisPreferencesRepository
import com.example.data.local.JarvisSettings
import com.example.data.local.MemoryEntity
import com.example.service.DeviceTelemetry
import com.example.service.DeviceTelemetryProvider
import com.example.service.GeocodingResultDto
import com.example.service.MusicControlManager
import com.example.service.MusicState
import com.example.service.VoiceEngineManager
import com.example.service.VoiceEngineState
import com.example.service.WeatherRepository
import com.example.service.WeatherUiData
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface JarvisNavEvent {
    data class OpenPhoneWithQuery(val query: String) : JarvisNavEvent
    data class OpenWhatsAppWithDraft(val recipient: String, val message: String) : JarvisNavEvent
    data class OpenSocialStudioWithTopic(val topic: String) : JarvisNavEvent
    data class OpenYouTubeStudioWithTopic(val topic: String) : JarvisNavEvent
    data object OpenVideoEditor : JarvisNavEvent
    data object OpenMusicSparkPortal : JarvisNavEvent
    data object OpenAlphaOmegaUpload : JarvisNavEvent
    data object OpenAlphaOmegaDistributors : JarvisNavEvent
    data object OpenAlphaOmegaPendingReleases : JarvisNavEvent
    data object OpenAlphaOmegaPanel : JarvisNavEvent
}

class JarvisViewModel(application: Application) : AndroidViewModel(application) {

    private val database = JarvisDatabase.getInstance(application)
    private val chatDao = database.chatMessageDao()
    private val memoryDao = database.memoryDao()
    private val prefsRepo = JarvisPreferencesRepository(application)
    private val weatherRepo = WeatherRepository(application)
    private val telemetryProvider = DeviceTelemetryProvider(application)
    val musicManager = MusicControlManager(application)
    private val aiRepository: AiRepository = OfflineJarvisAiRepository()

    val settings: StateFlow<JarvisSettings> = prefsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), JarvisSettings())

    val chatMessages: StateFlow<List<ChatMessageEntity>> = chatDao.observeAllMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val memories: StateFlow<List<MemoryEntity>> = memoryDao.observeAllMemories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val telemetry: StateFlow<DeviceTelemetry> = telemetryProvider.observeTelemetry()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), telemetryProvider.snapshot())

    val isOnline: StateFlow<Boolean> = telemetryProvider.observeNetworkOnline()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val musicState: StateFlow<MusicState> = musicManager.state

    private val _weather = MutableStateFlow(WeatherUiData())
    val weather: StateFlow<WeatherUiData> = _weather.asStateFlow()

    private val _citySearchResults = MutableStateFlow<List<GeocodingResultDto>>(emptyList())
    val citySearchResults: StateFlow<List<GeocodingResultDto>> = _citySearchResults.asStateFlow()

    private val _isThinking = MutableStateFlow(false)
    val isThinking: StateFlow<Boolean> = _isThinking.asStateFlow()

    private val _lastAssistantReply = MutableStateFlow(
        "Good day, Sir. JARVIS AI is online and ready to assist you in English and Hindi."
    )
    val lastAssistantReply: StateFlow<String> = _lastAssistantReply.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _navEvents = MutableSharedFlow<JarvisNavEvent>(extraBufferCapacity = 4)
    val navEvents: SharedFlow<JarvisNavEvent> = _navEvents.asSharedFlow()

    val voiceEngine = VoiceEngineManager(application) { transcript, wakeTriggered ->
        handleSpokenInput(transcript, wakeTriggered)
    }
    val voiceState: StateFlow<VoiceEngineState> = voiceEngine.state

    init {
        viewModelScope.launch {
            settings.collect { cfg ->
                voiceEngine.updateVoiceConfig(
                    language = cfg.language,
                    rate = cfg.speechRate,
                    pitch = cfg.voicePitch,
                    wakeEnabled = cfg.wakeWordMode
                )
            }
        }
        refreshWeather()
        seedWelcomeMessageIfEmpty()
    }

    private fun seedWelcomeMessageIfEmpty() {
        viewModelScope.launch {
            val existing = chatDao.getRecentMessages(1)
            if (existing.isEmpty()) {
                chatDao.insertMessage(
                    ChatMessageEntity(
                        role = "ASSISTANT",
                        text = "Welcome back, Sir. I am JARVIS AI, your bilingual Hindi & English personal assistant. Tap the glowing microphone or ask me about weather, memories, calls, WhatsApp, Social Studio, YouTube, or Video Editing.",
                        language = "EN",
                        isOfflineSample = false
                    )
                )
            }
        }
    }

    private fun handleSpokenInput(transcript: String, wakeTriggered: Boolean) {
        val clean = transcript.trim()
        if (clean.isBlank()) return
        // In continuous wake-word mode, only respond if user addressed JARVIS or a direct command
        if (wakeTriggered) {
            val lower = clean.lowercase()
            val addressed = lower.contains("jarvis") || lower.contains("जार्विस") || lower.contains("hey")
            if (!addressed) {
                // Re-arm wake listening quietly
                voiceEngine.startListening()
                return
            }
        }
        sendMessage(clean, fromVoice = true)
    }

    fun sendMessage(prompt: String, fromVoice: Boolean = false) {
        val trimmed = prompt.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            val currentSettings = settings.value
            val userLang = if (trimmed.any { it in '\u0900'..'\u097F' }) "HI" else "EN"
            if (currentSettings.saveChatHistory) {
                chatDao.insertMessage(
                    ChatMessageEntity(
                        role = "USER",
                        text = trimmed,
                        language = userLang
                    )
                )
            }
            _isThinking.value = true
            try {
                val allMemories = memoryDao.getAllMemoriesOnce()
                val businessSnapshot = BusinessSnapshot(
                    distributors = database.distributorDao().getDistributorsOnce(),
                    releases = database.musicReleaseDao().getReleasesOnce(),
                    labelsCount = database.labelDao().getLabelsOnce().size,
                    clientsCount = database.artistClientDao().getArtistsClientsOnce().size
                )
                val reply = aiRepository.generateReply(
                    AiRequest(
                        prompt = trimmed,
                        preferredLanguage = currentSettings.language,
                        userName = currentSettings.userName,
                        telemetry = telemetry.value,
                        weather = weather.value,
                        memories = allMemories,
                        currentMood = currentSettings.currentMood,
                        business = businessSnapshot
                    )
                )
                _lastAssistantReply.value = reply.text
                if (currentSettings.saveChatHistory) {
                    chatDao.insertMessage(
                        ChatMessageEntity(
                            role = "ASSISTANT",
                            text = reply.text,
                            language = if (reply.isHindi) "HI" else "EN",
                            isOfflineSample = reply.isOfflineSample,
                            actionHint = actionLabel(reply.action)
                        )
                    )
                }
                executeAction(reply.action)
                if (currentSettings.autoSpeak || fromVoice) {
                    voiceEngine.speak(reply.text, isHindi = reply.isHindi)
                }
            } finally {
                _isThinking.value = false
            }
        }
    }

    private fun actionLabel(action: JarvisCommandAction): String? = when (action) {
        is JarvisCommandAction.SaveMemory -> "Saved to Memory Vault"
        is JarvisCommandAction.RequestPhoneCall -> "Phone Assistant Ready"
        is JarvisCommandAction.DraftWhatsApp, JarvisCommandAction.ReadWhatsAppInbox -> "WhatsApp Assistant"
        is JarvisCommandAction.OpenSocialStudio -> "Social Studio"
        is JarvisCommandAction.OpenYouTubeStudio -> "YouTube Studio"
        JarvisCommandAction.OpenVideoEditor -> "AI Video Editor"
        JarvisCommandAction.OpenMusicSparkPortal -> "MusicSpark Portal"
        JarvisCommandAction.OpenAlphaOmegaUpload -> "ALPHA OMEGA BEATS Upload"
        JarvisCommandAction.OpenAlphaOmegaDistributors -> "Distribution Connections"
        JarvisCommandAction.OpenAlphaOmegaPendingReleases -> "Pending Releases"
        JarvisCommandAction.OpenAlphaOmegaPanel -> "ALPHA OMEGA BEATS"
        JarvisCommandAction.ToggleMusic, JarvisCommandAction.NextTrack, JarvisCommandAction.PreviousTrack -> "Media Controls"
        JarvisCommandAction.RefreshWeather -> "Live Weather Telemetry"
        else -> null
    }

    private fun executeAction(action: JarvisCommandAction) {
        viewModelScope.launch {
            when (action) {
                is JarvisCommandAction.SaveMemory -> {
                    memoryDao.insertMemory(
                        MemoryEntity(
                            title = action.title,
                            content = action.content,
                            category = action.category
                        )
                    )
                }
                is JarvisCommandAction.RequestPhoneCall -> {
                    _navEvents.tryEmit(JarvisNavEvent.OpenPhoneWithQuery(action.query))
                }
                is JarvisCommandAction.DraftWhatsApp -> {
                    _navEvents.tryEmit(JarvisNavEvent.OpenWhatsAppWithDraft(action.recipient, action.message))
                }
                JarvisCommandAction.ReadWhatsAppInbox -> {
                    _navEvents.tryEmit(JarvisNavEvent.OpenWhatsAppWithDraft("", ""))
                }
                is JarvisCommandAction.OpenSocialStudio -> {
                    _navEvents.tryEmit(JarvisNavEvent.OpenSocialStudioWithTopic(action.topic))
                }
                is JarvisCommandAction.OpenYouTubeStudio -> {
                    _navEvents.tryEmit(JarvisNavEvent.OpenYouTubeStudioWithTopic(action.topic))
                }
                JarvisCommandAction.OpenVideoEditor -> {
                    _navEvents.tryEmit(JarvisNavEvent.OpenVideoEditor)
                }
                JarvisCommandAction.OpenMusicSparkPortal -> {
                    _navEvents.tryEmit(JarvisNavEvent.OpenMusicSparkPortal)
                }
                JarvisCommandAction.OpenAlphaOmegaUpload -> {
                    _navEvents.tryEmit(JarvisNavEvent.OpenAlphaOmegaUpload)
                }
                JarvisCommandAction.OpenAlphaOmegaDistributors -> {
                    _navEvents.tryEmit(JarvisNavEvent.OpenAlphaOmegaDistributors)
                }
                JarvisCommandAction.OpenAlphaOmegaPendingReleases -> {
                    _navEvents.tryEmit(JarvisNavEvent.OpenAlphaOmegaPendingReleases)
                }
                JarvisCommandAction.OpenAlphaOmegaPanel -> {
                    _navEvents.tryEmit(JarvisNavEvent.OpenAlphaOmegaPanel)
                }
                JarvisCommandAction.ToggleMusic -> musicManager.togglePlayPause()
                JarvisCommandAction.NextTrack -> musicManager.nextTrack()
                JarvisCommandAction.PreviousTrack -> musicManager.previousTrack()
                JarvisCommandAction.RefreshWeather -> refreshWeather()
                is JarvisCommandAction.SetMood -> prefsRepo.updateMood(action.mood)
                JarvisCommandAction.None -> Unit
            }
        }
    }

    fun refreshWeather() {
        viewModelScope.launch {
            val cfg = settings.value
            _weather.value = _weather.value.copy(isLoading = true, error = null)
            var lat = cfg.weatherLat
            var lon = cfg.weatherLon
            var cityLabel = cfg.weatherCity

            if (cfg.useLocationForWeather) {
                val gps = weatherRepo.getCoarseCoordinatesIfPermitted()
                if (gps != null) {
                    lat = gps.first
                    lon = gps.second
                    cityLabel = "Current Location"
                }
            }

            val result = weatherRepo.fetchWeather(cityLabel, lat, lon)
            result.onSuccess { data ->
                _weather.value = data
            }.onFailure { err ->
                _weather.value = _weather.value.copy(
                    city = cityLabel,
                    isLoading = false,
                    error = if (!isOnline.value) "Offline — using cached telemetry"
                    else (err.localizedMessage ?: "Weather unavailable")
                )
            }
        }
    }

    fun searchWeatherCity(query: String) {
        viewModelScope.launch {
            weatherRepo.searchCity(query).onSuccess {
                _citySearchResults.value = it
            }.onFailure {
                _citySearchResults.value = emptyList()
            }
        }
    }

    fun selectWeatherCity(city: GeocodingResultDto) {
        viewModelScope.launch {
            val label = listOfNotNull(city.name, city.country).joinToString(", ")
            prefsRepo.updateUseLocationWeather(false)
            prefsRepo.updateWeatherLocation(label, city.latitude, city.longitude)
            _citySearchResults.value = emptyList()
            refreshWeather()
            showToast("Weather updated to $label, Sir.")
        }
    }

    // Memory CRUD
    fun saveMemory(title: String, content: String, category: String, isPinned: Boolean = false, existingId: Long = 0L) {
        if (title.isBlank() && content.isBlank()) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val entity = MemoryEntity(
                id = existingId,
                title = title.trim().ifBlank { content.trim().take(36) },
                content = content.trim(),
                category = category,
                isPinned = isPinned,
                createdAt = now,
                updatedAt = now
            )
            if (existingId > 0L) memoryDao.updateMemory(entity) else memoryDao.insertMemory(entity)
            showToast("Memory saved locally, Sir.")
        }
    }

    fun toggleMemoryPin(memory: MemoryEntity) {
        viewModelScope.launch {
            memoryDao.updateMemory(memory.copy(isPinned = !memory.isPinned, updatedAt = System.currentTimeMillis()))
        }
    }

    fun deleteMemory(id: Long) {
        viewModelScope.launch {
            memoryDao.deleteMemoryById(id)
            showToast("Memory deleted.")
        }
    }

    fun clearAllMemories() {
        viewModelScope.launch {
            memoryDao.clearAllMemories()
            showToast("All personal memories cleared, Sir.")
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            chatDao.clearAllMessages()
            showToast("Conversation history cleared, Sir.")
        }
    }

    // Settings updates
    fun updateUserName(name: String) = viewModelScope.launch { prefsRepo.updateUserName(name) }
    fun updateLanguage(language: AppLanguage) = viewModelScope.launch { prefsRepo.updateLanguage(language) }
    fun updateAutoSpeak(enabled: Boolean) = viewModelScope.launch { prefsRepo.updateAutoSpeak(enabled) }
    fun updateVoiceTuning(rate: Float, pitch: Float) = viewModelScope.launch { prefsRepo.updateVoiceTuning(rate, pitch) }
    fun updateWakeWordMode(enabled: Boolean) = viewModelScope.launch { prefsRepo.updateWakeWordMode(enabled) }
    fun updateSaveChatHistory(enabled: Boolean) = viewModelScope.launch { prefsRepo.updateSaveChatHistory(enabled) }
    fun updateUseLocationWeather(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.updateUseLocationWeather(enabled)
        refreshWeather()
    }
    fun updateMood(mood: AssistantMood) = viewModelScope.launch {
        prefsRepo.updateMood(mood)
        showToast("Mood set to ${mood.label}, Sir.")
    }
    fun updateOfflineHologramAvatar(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.updateOfflineHologramAvatar(enabled)
    }

    fun startVoiceListening(languageOverride: AppLanguage? = null) {
        voiceEngine.startListening(languageOverride)
    }

    fun stopVoiceListening() {
        voiceEngine.stopListening()
    }

    fun speakMessage(text: String, isHindi: Boolean) {
        voiceEngine.speak(text, isHindi)
    }

    fun stopSpeaking() {
        voiceEngine.stopSpeaking()
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()
        voiceEngine.release()
        musicManager.releaseLocalPlayer()
    }
}
