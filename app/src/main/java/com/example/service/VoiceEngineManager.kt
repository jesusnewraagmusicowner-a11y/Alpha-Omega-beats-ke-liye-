package com.example.service

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.local.AppLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.sin

data class VoiceEngineState(
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val isTtsReady: Boolean = false,
    val isSpeechAvailable: Boolean = true,
    val partialTranscript: String = "",
    val rmsLevel: Float = 0f, // 0f..1f normalized mic audio energy
    val mouthOpenness: Float = 0f, // 0f..1f animated lip-sync driver while speaking
    val wakeModeActive: Boolean = false,
    val activeSpeechLocale: String = "en-IN",
    val lastError: String? = null
)

class VoiceEngineManager(
    private val context: Context,
    private val onFinalTranscript: (transcript: String, wakeTriggered: Boolean) -> Unit
) : TextToSpeech.OnInitListener {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var lipSyncJob: Job? = null
    private var currentSpeechRate: Float = 1.0f
    private var currentVoicePitch: Float = 1.08f
    private var wakeListeningEnabled: Boolean = false
    private var preferredLanguage: AppLanguage = AppLanguage.AUTO

    private val _state = MutableStateFlow(
        VoiceEngineState(
            isSpeechAvailable = runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)
        )
    )
    val state: StateFlow<VoiceEngineState> = _state.asStateFlow()

    init {
        tts = runCatching { TextToSpeech(context.applicationContext, this) }.getOrNull()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    mainHandler.post {
                        _state.value = _state.value.copy(isSpeaking = true)
                        startLipSyncAnimation()
                    }
                }

                override fun onDone(utteranceId: String?) {
                    mainHandler.post {
                        stopLipSyncAnimation()
                        _state.value = _state.value.copy(isSpeaking = false, mouthOpenness = 0f)
                        if (wakeListeningEnabled) {
                            scheduleWakeRestart()
                        }
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    mainHandler.post {
                        stopLipSyncAnimation()
                        _state.value = _state.value.copy(isSpeaking = false, mouthOpenness = 0f)
                    }
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    mainHandler.post {
                        stopLipSyncAnimation()
                        _state.value = _state.value.copy(isSpeaking = false, mouthOpenness = 0f)
                    }
                }
            })
            _state.value = _state.value.copy(isTtsReady = true)
        } else {
            _state.value = _state.value.copy(
                isTtsReady = false,
                lastError = "Text-to-Speech engine unavailable on this device."
            )
        }
    }

    fun updateVoiceConfig(language: AppLanguage, rate: Float, pitch: Float, wakeEnabled: Boolean) {
        preferredLanguage = language
        currentSpeechRate = rate
        currentVoicePitch = pitch
        val wakeChanged = wakeListeningEnabled != wakeEnabled
        wakeListeningEnabled = wakeEnabled
        _state.value = _state.value.copy(wakeModeActive = wakeEnabled)
        if (wakeChanged && !wakeEnabled && _state.value.isListening) {
            stopListening()
        }
    }

    fun speak(text: String, isHindi: Boolean) {
        val engine = tts ?: return
        if (!_state.value.isTtsReady) return
        val cleanText = text
            .replace(Regex("\\[.*?\\]"), "")
            .replace("*", "")
            .trim()
        if (cleanText.isBlank()) return

        // Stop active mic listening to avoid echo
        if (_state.value.isListening) {
            stopListeningInternal()
        }

        val targetLocale = if (isHindi) Locale("hi", "IN") else Locale("en", "IN")
        val langResult = engine.setLanguage(targetLocale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(if (isHindi) Locale("hi") else Locale.US)
        }

        // Prefer natural female voice matching target locale when available
        selectBestFemaleVoice(engine, targetLocale)

        engine.setSpeechRate(currentSpeechRate)
        engine.setPitch(currentVoicePitch)

        val utteranceId = UUID.randomUUID().toString()
        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
        }
        engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
    }

    private fun selectBestFemaleVoice(engine: TextToSpeech, targetLocale: Locale) {
        try {
            val voices = engine.voices ?: return
            val langMatches = voices.filter { voice ->
                voice.locale.language.equals(targetLocale.language, ignoreCase = true) &&
                    !voice.isNetworkConnectionRequired
            }.ifEmpty {
                voices.filter { it.locale.language.equals(targetLocale.language, ignoreCase = true) }
            }
            if (langMatches.isEmpty()) return

            // Score voices: Indian region + female indicator + higher quality
            val preferred = langMatches.maxByOrNull { voice ->
                var score = 0
                if (voice.locale.country.equals("IN", ignoreCase = true)) score += 30
                val lowerName = voice.name.lowercase(Locale.ROOT)
                if (lowerName.contains("female") || lowerName.contains("f00") ||
                    lowerName.contains("hin-x-hia") || lowerName.contains("hid") ||
                    lowerName.contains("iob") || lowerName.contains("ena") ||
                    lowerName.contains("end") || lowerName.contains("sfg")
                ) {
                    score += 40
                }
                if (lowerName.contains("male") && !lowerName.contains("female")) score -= 35
                score += voice.quality / 10
                score
            }
            if (preferred != null) {
                engine.voice = preferred
            }
        } catch (e: Exception) {
            Log.w("VoiceEngine", "Unable to enumerate TTS voices: ${e.message}")
        }
    }

    fun inspectTtsLocales(): Pair<Boolean, Boolean> {
        val engine = tts ?: return false to false
        if (!_state.value.isTtsReady) return false to false
        val enOk = runCatching {
            val r = engine.isLanguageAvailable(Locale("en", "IN"))
            r >= TextToSpeech.LANG_AVAILABLE || engine.isLanguageAvailable(Locale.US) >= TextToSpeech.LANG_AVAILABLE
        }.getOrDefault(false)
        val hiOk = runCatching {
            engine.isLanguageAvailable(Locale("hi", "IN")) >= TextToSpeech.LANG_AVAILABLE ||
                engine.isLanguageAvailable(Locale("hi")) >= TextToSpeech.LANG_AVAILABLE
        }.getOrDefault(false)
        return enOk to hiOk
    }

    fun stopSpeaking() {
        tts?.stop()
        stopLipSyncAnimation()
        _state.value = _state.value.copy(isSpeaking = false, mouthOpenness = 0f)
    }

    fun startListening(languageOverride: AppLanguage? = null) {
        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _state.value = _state.value.copy(
                    isSpeechAvailable = false,
                    lastError = "Speech recognition service not available on this device."
                )
                return@post
            }

            stopSpeaking()
            stopListeningInternal()

            val lang = languageOverride ?: preferredLanguage
            val localeTag = when (lang) {
                AppLanguage.HINDI -> "hi-IN"
                AppLanguage.ENGLISH -> "en-IN"
                AppLanguage.AUTO -> "en-IN"
            }

            try {
                val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
                speechRecognizer = recognizer
                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _state.value = _state.value.copy(
                            isListening = true,
                            partialTranscript = "",
                            lastError = null,
                            activeSpeechLocale = localeTag
                        )
                    }

                    override fun onBeginningOfSpeech() {}

                    override fun onRmsChanged(rmsdB: Float) {
                        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                        _state.value = _state.value.copy(rmsLevel = normalized)
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        _state.value = _state.value.copy(rmsLevel = 0.08f)
                    }

                    override fun onError(error: Int) {
                        val message = when (error) {
                            SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required"
                            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                "Network issue during speech recognition"
                            SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that, Sir. Tap to speak again."
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected."
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer busy, retrying..."
                            else -> "Speech recognition unavailable (code $error)"
                        }
                        _state.value = _state.value.copy(
                            isListening = false,
                            rmsLevel = 0f,
                            lastError = if (wakeListeningEnabled &&
                                (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)
                            ) null else message
                        )
                        if (wakeListeningEnabled &&
                            error != SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS
                        ) {
                            scheduleWakeRestart()
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull()?.trim().orEmpty()
                        _state.value = _state.value.copy(
                            isListening = false,
                            rmsLevel = 0f,
                            partialTranscript = text
                        )
                        if (text.isNotBlank()) {
                            val isWake = wakeListeningEnabled
                            onFinalTranscript(text, isWake)
                        } else if (wakeListeningEnabled) {
                            scheduleWakeRestart()
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                        if (partial.isNotBlank()) {
                            _state.value = _state.value.copy(partialTranscript = partial)
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                    putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
                }
                recognizer.startListening(intent)
                _state.value = _state.value.copy(isListening = true, lastError = null)
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isListening = false,
                    lastError = "Unable to start microphone: ${e.localizedMessage}"
                )
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            stopListeningInternal()
        }
    }

    private fun stopListeningInternal() {
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
        _state.value = _state.value.copy(isListening = false, rmsLevel = 0f)
    }

    private fun scheduleWakeRestart() {
        scope.launch {
            delay(1400L)
            if (wakeListeningEnabled && !_state.value.isSpeaking && !_state.value.isListening) {
                startListening()
            }
        }
    }

    private fun startLipSyncAnimation() {
        lipSyncJob?.cancel()
        lipSyncJob = scope.launch {
            var tick = 0f
            while (isActive && _state.value.isSpeaking) {
                // Multi-harmonic speech cadence curve simulating natural syllable openness
                val primary = abs(sin(tick * 2.1f))
                val secondary = abs(sin(tick * 3.7f + 0.8f))
                val openness = (0.18f + primary * 0.52f + secondary * 0.30f).coerceIn(0.08f, 1.0f)
                _state.value = _state.value.copy(mouthOpenness = openness)
                tick += 0.35f
                delay(70L)
            }
            _state.value = _state.value.copy(mouthOpenness = 0f)
        }
    }

    private fun stopLipSyncAnimation() {
        lipSyncJob?.cancel()
        lipSyncJob = null
    }

    fun release() {
        wakeListeningEnabled = false
        stopLipSyncAnimation()
        stopListeningInternal()
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
