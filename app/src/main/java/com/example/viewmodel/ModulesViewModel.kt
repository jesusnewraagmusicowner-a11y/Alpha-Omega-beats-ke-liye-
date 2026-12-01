package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.service.ContactEntry
import com.example.service.PhoneAssistantManager
import com.example.service.PhoneCapabilitiesState
import com.example.service.SocialAndYouTubeService
import com.example.service.SocialDraft
import com.example.service.VideoAspectRatio
import com.example.service.VideoClipInfo
import com.example.service.VideoEditConfig
import com.example.service.VideoEditorEngine
import com.example.service.VideoExportResult
import com.example.service.VideoTransition
import com.example.service.WhatsAppInboxStore
import com.example.service.WhatsAppIntegrationHelper
import com.example.service.WhatsAppNotificationItem
import com.example.service.YouTubeDraft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class VisualScanAnalysis(
    val width: Int,
    val height: Int,
    val aspectLabel: String,
    val avgBrightnessPercent: Int,
    val dominantColors: List<Color>,
    val summaryText: String
)

data class VideoEditorUiState(
    val clips: List<VideoClipInfo> = emptyList(),
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 5000L,
    val aspectRatio: VideoAspectRatio = VideoAspectRatio.PORTRAIT_9_16,
    val overlayText: String = "",
    val subtitleText: String = "",
    val transition: VideoTransition = VideoTransition.FADE,
    val backgroundMusicUri: Uri? = null,
    val backgroundMusicName: String? = null,
    val isExporting: Boolean = false,
    val exportProgress: Float = 0f,
    val exportStage: String = "",
    val exportResult: VideoExportResult? = null,
    val error: String? = null
)

data class YouTubeUploadUiState(
    val videoUri: Uri? = null,
    val thumbnailUri: Uri? = null,
    val title: String = "",
    val description: String = "",
    val tagsText: String = "",
    val privacy: String = "Private",
    val isUploading: Boolean = false,
    val uploadProgress: Float = 0f,
    val statusText: String = "Ready to prepare YouTube release",
    val publishedVideoId: String? = null
)

class ModulesViewModel(application: Application) : AndroidViewModel(application) {

    val phoneManager = PhoneAssistantManager(application)
    val socialAndYouTubeService = SocialAndYouTubeService(application)
    val videoEditorEngine = VideoEditorEngine(application)
    val diagnosticsRunner = com.example.service.DiagnosticsRunner(
        context = application,
        phoneManager = phoneManager,
        socialService = socialAndYouTubeService,
        videoEditorEngine = videoEditorEngine
    )

    // --- LIVE SYSTEM AUDIT / DIAGNOSTICS ---
    private val _diagnostics = MutableStateFlow<List<com.example.service.DiagnosticCheckItem>>(emptyList())
    val diagnostics: StateFlow<List<com.example.service.DiagnosticCheckItem>> = _diagnostics.asStateFlow()

    private val _isRunningDiagnostics = MutableStateFlow(false)
    val isRunningDiagnostics: StateFlow<Boolean> = _isRunningDiagnostics.asStateFlow()

    fun runDiagnostics(
        voiceState: com.example.service.VoiceEngineState,
        ttsLocales: Pair<Boolean, Boolean>,
        isOnline: Boolean,
        weather: com.example.service.WeatherUiData
    ) {
        viewModelScope.launch {
            _isRunningDiagnostics.value = true
            try {
                _diagnostics.value = diagnosticsRunner.runFullAudit(
                    voiceState = voiceState,
                    ttsLocales = ttsLocales,
                    isOnline = isOnline,
                    weather = weather
                )
            } finally {
                _isRunningDiagnostics.value = false
            }
        }
    }

    // --- SCAN MODULE ---
    private val _scannedBitmap = MutableStateFlow<Bitmap?>(null)
    val scannedBitmap: StateFlow<Bitmap?> = _scannedBitmap.asStateFlow()

    private val _scanAnalysis = MutableStateFlow<VisualScanAnalysis?>(null)
    val scanAnalysis: StateFlow<VisualScanAnalysis?> = _scanAnalysis.asStateFlow()

    // --- PHONE ASSISTANT ---
    private val _phoneCapabilities = MutableStateFlow(phoneManager.inspectCapabilities())
    val phoneCapabilities: StateFlow<PhoneCapabilitiesState> = _phoneCapabilities.asStateFlow()

    private val _contacts = MutableStateFlow<List<ContactEntry>>(emptyList())
    val contacts: StateFlow<List<ContactEntry>> = _contacts.asStateFlow()

    private val _phoneQuery = MutableStateFlow("")
    val phoneQuery: StateFlow<String> = _phoneQuery.asStateFlow()

    // --- WHATSAPP ASSISTANT ---
    val whatsAppInbox: StateFlow<List<WhatsAppNotificationItem>> = WhatsAppInboxStore.messages
    val isWhatsAppCapturePaused: StateFlow<Boolean> = WhatsAppInboxStore.isCapturePaused

    private val _whatsAppRecipient = MutableStateFlow("")
    val whatsAppRecipient: StateFlow<String> = _whatsAppRecipient.asStateFlow()

    private val _whatsAppDraft = MutableStateFlow("")
    val whatsAppDraft: StateFlow<String> = _whatsAppDraft.asStateFlow()

    private val _isNotificationAccessGranted = MutableStateFlow(
        WhatsAppIntegrationHelper.isNotificationAccessEnabled(application)
    )
    val isNotificationAccessGranted: StateFlow<Boolean> = _isNotificationAccessGranted.asStateFlow()

    // --- SOCIAL STUDIO (INSTAGRAM & FACEBOOK) ---
    private val _socialMediaUri = MutableStateFlow<Uri?>(null)
    val socialMediaUri: StateFlow<Uri?> = _socialMediaUri.asStateFlow()

    private val _socialMediaIsVideo = MutableStateFlow(true)
    val socialMediaIsVideo: StateFlow<Boolean> = _socialMediaIsVideo.asStateFlow()

    private val _socialTopic = MutableStateFlow("")
    val socialTopic: StateFlow<String> = _socialTopic.asStateFlow()

    private val _socialDraft = MutableStateFlow(
        SocialDraft(
            caption = "",
            description = "",
            hashtags = listOf("#Reels", "#JarvisAI", "#CreatorStudio")
        )
    )
    val socialDraft: StateFlow<SocialDraft> = _socialDraft.asStateFlow()

    private val _metaCheckStatus = MutableStateFlow<String?>(null)
    val metaCheckStatus: StateFlow<String?> = _metaCheckStatus.asStateFlow()

    // --- YOUTUBE STUDIO ---
    private val _youtubeState = MutableStateFlow(YouTubeUploadUiState())
    val youtubeState: StateFlow<YouTubeUploadUiState> = _youtubeState.asStateFlow()

    // --- AI VIDEO EDITOR ---
    private val _videoEditorState = MutableStateFlow(VideoEditorUiState())
    val videoEditorState: StateFlow<VideoEditorUiState> = _videoEditorState.asStateFlow()

    // --- STATUS FEEDBACK ---
    private val _moduleStatus = MutableStateFlow<String?>(null)
    val moduleStatus: StateFlow<String?> = _moduleStatus.asStateFlow()

    fun clearStatus() {
        _moduleStatus.value = null
    }

    fun setStatus(msg: String) {
        _moduleStatus.value = msg
    }

    // === SCAN METHODS ===
    fun analyzeBitmap(bitmap: Bitmap) {
        viewModelScope.launch {
            _scannedBitmap.value = bitmap
            val analysis = withContext(Dispatchers.Default) { computeImageAnalysis(bitmap) }
            _scanAnalysis.value = analysis
        }
    }

    fun analyzeImageUri(uri: Uri) {
        viewModelScope.launch {
            val bmp = withContext(Dispatchers.IO) {
                try {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                } catch (_: Exception) {
                    null
                }
            }
            if (bmp != null) {
                analyzeBitmap(bmp)
            } else {
                _moduleStatus.value = "Unable to decode selected image, Sir."
            }
        }
    }

    private fun computeImageAnalysis(bitmap: Bitmap): VisualScanAnalysis {
        val w = bitmap.width
        val h = bitmap.height
        val aspect = when {
            w > h * 1.15f -> "Landscape"
            h > w * 1.15f -> "Portrait"
            else -> "Square"
        }
        val stepX = (w / 24).coerceAtLeast(1)
        val stepY = (h / 24).coerceAtLeast(1)
        var lumSum = 0.0
        var count = 0
        val samplePoints = listOf(
            (w * 0.25f).toInt() to (h * 0.25f).toInt(),
            (w * 0.5f).toInt() to (h * 0.5f).toInt(),
            (w * 0.75f).toInt() to (h * 0.35f).toInt(),
            (w * 0.35f).toInt() to (h * 0.75f).toInt()
        )
        val palette = samplePoints.mapNotNull { (px, py) ->
            runCatching {
                Color(bitmap.getPixel(px.coerceIn(0, w - 1), py.coerceIn(0, h - 1)))
            }.getOrNull()
        }
        var x = 0
        while (x < w) {
            var y = 0
            while (y < h) {
                val pixel = bitmap.getPixel(x, y)
                val r = android.graphics.Color.red(pixel)
                val g = android.graphics.Color.green(pixel)
                val b = android.graphics.Color.blue(pixel)
                lumSum += (0.299 * r + 0.587 * g + 0.114 * b)
                count++
                y += stepY
            }
            x += stepX
        }
        val avgBrightness = if (count > 0) ((lumSum / count) / 255.0 * 100.0).toInt().coerceIn(0, 100) else 50
        val lightingLabel = when {
            avgBrightness < 30 -> "Low-Light / Dark Aesthetic"
            avgBrightness < 68 -> "Balanced Studio Exposure"
            else -> "High-Key / Bright Lighting"
        }
        val summary = "Image $w×$h ($aspect) • $lightingLabel ($avgBrightness% luminance)"
        return VisualScanAnalysis(w, h, aspect, avgBrightness, palette, summary)
    }

    // === PHONE METHODS ===
    fun refreshPhoneState() {
        _phoneCapabilities.value = phoneManager.inspectCapabilities()
        if (_phoneCapabilities.value.hasContactsPermission) {
            searchContacts(_phoneQuery.value)
        }
    }

    fun setPhoneQuery(query: String) {
        _phoneQuery.value = query
        searchContacts(query)
    }

    fun searchContacts(query: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val found = phoneManager.searchContacts(query)
            _contacts.value = found
        }
    }

    fun onPickedContact(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val entry = phoneManager.resolvePickedContact(uri)
            if (entry != null) {
                _phoneQuery.value = entry.phoneNumber
                _contacts.value = listOf(entry) + _contacts.value.filterNot { it.phoneNumber == entry.phoneNumber }
                _moduleStatus.value = "Selected ${entry.name} (${entry.phoneNumber}), Sir."
            }
        }
    }

    // === WHATSAPP METHODS ===
    fun refreshWhatsAppAccess() {
        _isNotificationAccessGranted.value =
            WhatsAppIntegrationHelper.isNotificationAccessEnabled(getApplication())
    }

    fun prefillWhatsAppDraft(recipient: String, message: String) {
        if (recipient.isNotBlank()) _whatsAppRecipient.value = recipient
        if (message.isNotBlank()) _whatsAppDraft.value = message
    }

    fun updateWhatsAppRecipient(value: String) { _whatsAppRecipient.value = value }
    fun updateWhatsAppDraft(value: String) { _whatsAppDraft.value = value }
    fun toggleWhatsAppPause(paused: Boolean) { WhatsAppInboxStore.setCapturePaused(paused) }
    fun clearWhatsAppInbox() { WhatsAppInboxStore.clearAll() }

    // === SOCIAL STUDIO METHODS ===
    fun setSocialMedia(uri: Uri?, isVideo: Boolean) {
        _socialMediaUri.value = uri
        _socialMediaIsVideo.value = isVideo
    }

    fun setSocialTopic(topic: String) {
        _socialTopic.value = topic
    }

    fun generateSocialDraft(platform: String, isHindi: Boolean) {
        _socialDraft.value = socialAndYouTubeService.generateSocialDraft(_socialTopic.value, platform, isHindi)
        _moduleStatus.value = "Generated $platform caption & hashtags, Sir."
    }

    fun updateSocialDraft(caption: String, description: String, hashtagsLine: String) {
        val tags = hashtagsLine.split(" ", ",", "\n").map { it.trim() }.filter { it.isNotBlank() }
        _socialDraft.value = SocialDraft(caption, description, tags)
    }

    fun verifyMetaToken(sessionToken: String) {
        viewModelScope.launch {
            _metaCheckStatus.value = "Checking Meta Graph API eligibility..."
            val result = socialAndYouTubeService.verifyMetaGraphToken(sessionToken)
            _metaCheckStatus.value = result.fold(
                onSuccess = { it },
                onFailure = { it.localizedMessage ?: "Meta verification failed" }
            )
        }
    }

    // === YOUTUBE STUDIO METHODS ===
    fun setYouTubeVideo(uri: Uri?) {
        _youtubeState.value = _youtubeState.value.copy(videoUri = uri, statusText = if (uri != null) "Video attached for YouTube release" else "No video selected")
    }

    fun setYouTubeThumbnail(uri: Uri?) {
        _youtubeState.value = _youtubeState.value.copy(thumbnailUri = uri)
    }

    fun updateYouTubeFields(title: String, description: String, tags: String, privacy: String) {
        _youtubeState.value = _youtubeState.value.copy(
            title = title,
            description = description,
            tagsText = tags,
            privacy = privacy
        )
    }

    fun generateYouTubeDraft(topic: String, isHindi: Boolean) {
        val draft: YouTubeDraft = socialAndYouTubeService.generateYouTubeMetadata(topic, isHindi)
        _youtubeState.value = _youtubeState.value.copy(
            title = draft.title,
            description = draft.description,
            tagsText = draft.tags.joinToString(", "),
            statusText = "Generated YouTube metadata draft"
        )
    }

    fun uploadToYouTubeDirect(sessionOAuthToken: String) {
        val st = _youtubeState.value
        val uri = st.videoUri
        if (uri == null) {
            _moduleStatus.value = "Select a video before uploading, Sir."
            return
        }
        viewModelScope.launch {
            _youtubeState.value = st.copy(isUploading = true, uploadProgress = 0.02f, statusText = "Starting upload...")
            val tags = st.tagsText.split(",").map { it.trim() }.filter { it.isNotBlank() }
            val result = socialAndYouTubeService.uploadVideoToYouTube(
                videoUri = uri,
                title = st.title,
                description = st.description,
                tags = tags,
                privacyStatus = st.privacy,
                sessionOAuthAccessToken = sessionOAuthToken
            ) { progress, stage ->
                _youtubeState.value = _youtubeState.value.copy(
                    uploadProgress = progress,
                    statusText = stage
                )
            }
            result.onSuccess { res ->
                _youtubeState.value = _youtubeState.value.copy(
                    isUploading = false,
                    uploadProgress = 1f,
                    publishedVideoId = res.videoId,
                    statusText = res.statusMessage
                )
                _moduleStatus.value = res.statusMessage
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "YouTube API upload failed."
                _youtubeState.value = _youtubeState.value.copy(
                    isUploading = false,
                    uploadProgress = 0f,
                    statusText = msg
                )
                _moduleStatus.value = msg
            }
        }
    }

    // === AI VIDEO EDITOR METHODS ===
    fun importVideoClips(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val inspected = uris.map { videoEditorEngine.inspectClip(it) }
            val merged = _videoEditorState.value.clips + inspected
            val firstDuration = merged.first().durationMs
            _videoEditorState.value = _videoEditorState.value.copy(
                clips = merged,
                trimStartMs = 0L,
                trimEndMs = firstDuration,
                exportResult = null,
                error = null
            )
            _moduleStatus.value = "Imported ${inspected.size} video clip(s), Sir."
        }
    }

    fun removeClip(uri: Uri) {
        val remaining = _videoEditorState.value.clips.filterNot { it.uri == uri }
        val endMs = remaining.firstOrNull()?.durationMs ?: 5000L
        _videoEditorState.value = _videoEditorState.value.copy(
            clips = remaining,
            trimStartMs = 0L,
            trimEndMs = endMs
        )
    }

    fun updateTrimRange(startMs: Long, endMs: Long) {
        _videoEditorState.value = _videoEditorState.value.copy(
            trimStartMs = startMs,
            trimEndMs = endMs.coerceAtLeast(startMs + 500L)
        )
    }

    fun updateAspectRatio(ratio: VideoAspectRatio) {
        _videoEditorState.value = _videoEditorState.value.copy(aspectRatio = ratio)
    }

    fun updateOverlayAndSubtitles(overlay: String, subtitle: String) {
        _videoEditorState.value = _videoEditorState.value.copy(overlayText = overlay, subtitleText = subtitle)
    }

    fun updateTransition(transition: VideoTransition) {
        _videoEditorState.value = _videoEditorState.value.copy(transition = transition)
    }

    fun setBackgroundMusic(uri: Uri?, name: String?) {
        _videoEditorState.value = _videoEditorState.value.copy(
            backgroundMusicUri = uri,
            backgroundMusicName = name
        )
    }

    fun exportEditedVideo() {
        val st = _videoEditorState.value
        if (st.clips.isEmpty()) {
            _moduleStatus.value = "Please import a video clip first, Sir."
            return
        }
        viewModelScope.launch {
            _videoEditorState.value = st.copy(
                isExporting = true,
                exportProgress = 0.02f,
                exportStage = "Preparing 1080p export pipeline...",
                error = null,
                exportResult = null
            )
            val result = videoEditorEngine.exportVideo(
                config = VideoEditConfig(
                    clips = st.clips,
                    trimStartMs = st.trimStartMs,
                    trimEndMs = st.trimEndMs,
                    aspectRatio = st.aspectRatio,
                    overlayText = st.overlayText,
                    subtitleText = st.subtitleText,
                    transition = st.transition,
                    backgroundMusicUri = st.backgroundMusicUri
                )
            ) { progress, stage ->
                _videoEditorState.value = _videoEditorState.value.copy(
                    exportProgress = progress,
                    exportStage = stage
                )
            }
            result.onSuccess { res ->
                _videoEditorState.value = _videoEditorState.value.copy(
                    isExporting = false,
                    exportProgress = 1f,
                    exportStage = res.note,
                    exportResult = res
                )
                _moduleStatus.value = "1080p video saved to Movies/JARVIS AI, Sir!"
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Export failed."
                _videoEditorState.value = _videoEditorState.value.copy(
                    isExporting = false,
                    exportProgress = 0f,
                    exportStage = "",
                    error = msg
                )
                _moduleStatus.value = msg
            }
        }
    }
}
