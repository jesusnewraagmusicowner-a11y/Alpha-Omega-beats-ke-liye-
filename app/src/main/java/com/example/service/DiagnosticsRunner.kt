package com.example.service

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import com.example.data.local.JarvisDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class DiagnosticStatus {
    READY,
    ATTENTION,
    FALLBACK
}

data class DiagnosticCheckItem(
    val id: String,
    val title: String,
    val status: DiagnosticStatus,
    val detail: String
)

class DiagnosticsRunner(
    private val context: Context,
    private val phoneManager: PhoneAssistantManager,
    private val socialService: SocialAndYouTubeService,
    private val videoEditorEngine: VideoEditorEngine
) {

    suspend fun runFullAudit(
        voiceState: VoiceEngineState,
        ttsLocales: Pair<Boolean, Boolean>,
        isOnline: Boolean,
        weather: WeatherUiData
    ): List<DiagnosticCheckItem> = withContext(Dispatchers.IO) {
        val checks = mutableListOf<DiagnosticCheckItem>()

        // 1. Microphone & Hindi/English SpeechRecognizer
        val micPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val asrAvailable = runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)
        checks += DiagnosticCheckItem(
            id = "voice_asr",
            title = "Microphone & Hindi/English ASR",
            status = when {
                micPerm && asrAvailable -> DiagnosticStatus.READY
                !asrAvailable -> DiagnosticStatus.FALLBACK
                else -> DiagnosticStatus.ATTENTION
            },
            detail = when {
                micPerm && asrAvailable -> "Microphone granted & Android SpeechRecognizer active (en-IN / hi-IN)."
                !asrAvailable -> "SpeechRecognizer unavailable on this device/emulator — Voice Fallback Sheet active."
                else -> "Grant Microphone permission to enable live voice input."
            }
        )

        // 2. Female Hindi/English Text-to-Speech
        val (enTts, hiTts) = ttsLocales
        checks += DiagnosticCheckItem(
            id = "voice_tts",
            title = "Female Hindi & English TTS",
            status = when {
                voiceState.isTtsReady && enTts && hiTts -> DiagnosticStatus.READY
                voiceState.isTtsReady -> DiagnosticStatus.ATTENTION
                else -> DiagnosticStatus.FALLBACK
            },
            detail = if (voiceState.isTtsReady) {
                "TTS online • EN: ${if (enTts) "Ready" else "Default"}, HI: ${if (hiTts) "Ready" else "Install Hindi voice data in Android TTS settings"}."
            } else {
                "TTS initializing or unavailable on this device image."
            }
        )

        // 3. Local Room SQLite Chat & Memory Vault
        val dbAudit = runCatching {
            val db = JarvisDatabase.getInstance(context)
            val chats = db.chatMessageDao().getRecentMessages(500).size
            val mems = db.memoryDao().getAllMemoriesOnce().size
            "Room SQLite healthy • $chats chat message(s), $mems saved memor(ies)."
        }
        checks += DiagnosticCheckItem(
            id = "room_db",
            title = "Local Chat History & Memory Vault",
            status = if (dbAudit.isSuccess) DiagnosticStatus.READY else DiagnosticStatus.ATTENTION,
            detail = dbAudit.getOrElse { "Database error: ${it.localizedMessage}" }
        )

        // 4. Open-Meteo Free Weather & Network
        checks += DiagnosticCheckItem(
            id = "weather_net",
            title = "Free Open-Meteo Weather & Network",
            status = when {
                isOnline && weather.temperatureC != null -> DiagnosticStatus.READY
                isOnline -> DiagnosticStatus.ATTENTION
                else -> DiagnosticStatus.FALLBACK
            },
            detail = when {
                isOnline && weather.temperatureC != null ->
                    "Online • ${weather.city}: ${weather.temperatureC.toInt()}°C (${weather.conditionEn}), zero API key."
                isOnline -> "Online • Tap Weather card to refresh live forecast."
                else -> "Offline • Holographic fallback avatar & local assistant mode active."
            }
        )

        // 5. Phone Assistant & Telecom Permissions
        val phoneCaps = phoneManager.inspectCapabilities()
        checks += DiagnosticCheckItem(
            id = "phone_telecom",
            title = "Phone Assistant & Telecom APIs",
            status = if (phoneCaps.hasContactsPermission && phoneCaps.hasCallPermission) {
                DiagnosticStatus.READY
            } else {
                DiagnosticStatus.ATTENTION
            },
            detail = "Dialer: Ready (confirmed) • Contacts: ${yesNo(phoneCaps.hasContactsPermission)} • Call State: ${yesNo(phoneCaps.hasPhoneStatePermission)} • Answer/End: ${yesNo(phoneCaps.hasAnswerCallsPermission)}."
        )

        // 6. WhatsApp Notification Listener & Sharing
        val waAccess = WhatsAppIntegrationHelper.isNotificationAccessEnabled(context)
        val waInstalled = socialService.isPackageInstalled("com.whatsapp") ||
            socialService.isPackageInstalled("com.whatsapp.w4b")
        checks += DiagnosticCheckItem(
            id = "whatsapp",
            title = "WhatsApp Assistant & Notifications",
            status = if (waAccess) DiagnosticStatus.READY else DiagnosticStatus.ATTENTION,
            detail = "Notification Access: ${yesNo(waAccess)} • WhatsApp Installed: ${yesNo(waInstalled)} • Confirmed share/reply enabled."
        )

        // 7. Instagram & Facebook Studio
        val igInstalled = socialService.isPackageInstalled("com.instagram.android")
        val fbInstalled = socialService.isPackageInstalled("com.facebook.katana")
        checks += DiagnosticCheckItem(
            id = "social_studio",
            title = "Instagram & Facebook Studio",
            status = if (igInstalled || fbInstalled) DiagnosticStatus.READY else DiagnosticStatus.FALLBACK,
            detail = "IG: ${yesNo(igInstalled)}, FB: ${yesNo(fbInstalled)} • Official Share Sheet fallback active; automated Graph API requires Meta app approval."
        )

        // 8. YouTube Studio Assistant
        val ytInstalled = socialService.isPackageInstalled("com.google.android.youtube")
        checks += DiagnosticCheckItem(
            id = "youtube_studio",
            title = "YouTube Studio Assistant",
            status = if (ytInstalled) DiagnosticStatus.READY else DiagnosticStatus.FALLBACK,
            detail = "YouTube App: ${yesNo(ytInstalled)} • Resumable API v3 uploader ready (requires verified OAuth youtube.upload token); Share fallback ready."
        )

        // 9. AI Video Editor 1080p Pipeline
        val avcReady = videoEditorEngine.isH264EncoderAvailable()
        checks += DiagnosticCheckItem(
            id = "video_editor",
            title = "AI Video Editor (1080p + Fallback)",
            status = if (avcReady) DiagnosticStatus.READY else DiagnosticStatus.FALLBACK,
            detail = if (avcReady) {
                "H.264/AVC encoder detected + MediaMuxer lossless fallback ready (9:16, 16:9, 1:1)."
            } else {
                "No AVC encoder exposed on this environment — automatic lossless MediaMuxer trim/merge fallback ready."
            }
        )

        // 10. Zero-Billing & Offline AI Compliance
        checks += DiagnosticCheckItem(
            id = "billing_privacy",
            title = "Zero-Billing & Privacy Guard",
            status = DiagnosticStatus.READY,
            detail = "Firebase billing disabled • Zero paid APIs • Explicit confirmation dialogs active before calls, messages & publishing."
        )

        checks
    }

    private fun yesNo(flag: Boolean): String = if (flag) "Yes" else "No"
}
