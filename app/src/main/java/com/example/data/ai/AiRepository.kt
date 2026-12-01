package com.example.data.ai

import com.example.data.local.AppLanguage
import com.example.data.local.AssistantMood
import com.example.data.local.DistributorConnectionEntity
import com.example.data.local.MemoryEntity
import com.example.data.local.MusicReleaseEntity
import com.example.data.local.ReleaseStatus
import com.example.service.DeviceTelemetry
import com.example.service.WeatherUiData
import kotlinx.coroutines.delay

sealed interface JarvisCommandAction {
    data object None : JarvisCommandAction
    data class SaveMemory(val title: String, val content: String, val category: String) : JarvisCommandAction
    data class RequestPhoneCall(val query: String) : JarvisCommandAction
    data class DraftWhatsApp(val recipient: String, val message: String) : JarvisCommandAction
    data object ReadWhatsAppInbox : JarvisCommandAction
    data class OpenSocialStudio(val topic: String) : JarvisCommandAction
    data class OpenYouTubeStudio(val topic: String) : JarvisCommandAction
    data object OpenVideoEditor : JarvisCommandAction
    data object OpenMusicSparkPortal : JarvisCommandAction
    data object OpenAlphaOmegaUpload : JarvisCommandAction
    data object OpenAlphaOmegaDistributors : JarvisCommandAction
    data object OpenAlphaOmegaPendingReleases : JarvisCommandAction
    data object OpenAlphaOmegaPanel : JarvisCommandAction
    data object ToggleMusic : JarvisCommandAction
    data object NextTrack : JarvisCommandAction
    data object PreviousTrack : JarvisCommandAction
    data object RefreshWeather : JarvisCommandAction
    data class SetMood(val mood: AssistantMood) : JarvisCommandAction
}

data class BusinessSnapshot(
    val distributors: List<DistributorConnectionEntity> = emptyList(),
    val releases: List<MusicReleaseEntity> = emptyList(),
    val labelsCount: Int = 0,
    val clientsCount: Int = 0
)

data class AiRequest(
    val prompt: String,
    val preferredLanguage: AppLanguage,
    val userName: String,
    val telemetry: DeviceTelemetry,
    val weather: WeatherUiData,
    val memories: List<MemoryEntity>,
    val currentMood: AssistantMood,
    val business: BusinessSnapshot = BusinessSnapshot()
)

data class AiReply(
    val text: String,
    val isHindi: Boolean,
    val isOfflineSample: Boolean,
    val action: JarvisCommandAction = JarvisCommandAction.None
)

/**
 * Single AI repository abstraction. Currently backed by [OfflineJarvisAiRepository]
 * because Firebase setup was declined; can be swapped to Firebase AI Logic (Gemini)
 * without changing any ViewModel or UI code.
 */
interface AiRepository {
    suspend fun generateReply(request: AiRequest): AiReply
}

class OfflineJarvisAiRepository : AiRepository {

    override suspend fun generateReply(request: AiRequest): AiReply {
        // Brief natural thinking cadence
        delay(280L)
        val raw = request.prompt.trim()
        val lower = raw.lowercase()
        val isHindi = detectHindi(raw, request.preferredLanguage)

        // 0. ALPHA OMEGA BEATS & MusicSpark Distribution Commands (Real Room ledger counts)
        if (lower.contains("musicspark") || lower.contains("music spark")) {
            val isUpload = lower.contains("upload") || lower.contains("song") || lower.contains("release")
            val msg = if (isUpload) {
                if (isHindi) "जी सर, ALPHA OMEGA BEATS के लिए MusicSpark रिलीज़ विज़ार्ड खोल रही हूँ। कृपया आर्टिस्ट, लेबल, ऑडियो और कवर आर्ट चुनें — सबमिट करने से पहले मैं आपकी अनुमति लूँगी।"
                else "Right away, Sir. Opening the ALPHA OMEGA BEATS release preparation wizard for MusicSpark. I will validate metadata, guard against duplicates, and request your approval before opening the MusicSpark portal."
            } else {
                if (isHindi) "जी सर, मैं आधिकारिक MusicSpark डिस्ट्रीब्यूशन डैशबोर्ड खोल रही हूँ। सुरक्षा के लिए लॉगिन और 2FA मैन्युअल रहेगा।"
                else "Opening the official MusicSpark distribution dashboard for ALPHA OMEGA BEATS, Sir. Manual login and 2FA security remain fully protected."
            }
            return AiReply(
                text = msg,
                isHindi = isHindi,
                isOfflineSample = false,
                action = if (isUpload) JarvisCommandAction.OpenAlphaOmegaUpload else JarvisCommandAction.OpenMusicSparkPortal
            )
        }

        if (lower.contains("distributor") || lower.contains("distributors") || lower.contains("डिस्ट्रीब्यूटर")) {
            val dists = request.business.distributors
            val summary = if (dists.isEmpty()) {
                if (isHindi) "सर, अभी MusicSpark प्राथमिक पार्टनर कॉन्फ़िगर हो रहा है। मैं Distribution Connections पैनल खोल रही हूँ।"
                else "Opening Distribution Connections, Sir. MusicSpark is configured as your primary partner."
            } else {
                val lines = dists.joinToString("\n• ", prefix = "• ") { d ->
                    "${d.name}${if (d.isPrimary) " (Primary)" else ""}: ${d.connectionStatus.replace("_", " ")}"
                }
                if (isHindi) "जी सर, आपके सभी ${dists.size} डिस्ट्रीब्यूटर्स का कनेक्शन स्टेटस यह है:\n$lines"
                else "Here is the live connection status for your ${dists.size} distributor(s), Sir:\n$lines"
            }
            return AiReply(
                text = summary,
                isHindi = isHindi,
                isOfflineSample = false,
                action = JarvisCommandAction.OpenAlphaOmegaDistributors
            )
        }

        if ((lower.contains("alpha omega") || lower.contains("aob") || lower.contains("song upload") || lower.contains("naya song") || lower.contains("latest song")) &&
            (lower.contains("upload") || lower.contains("release") || lower.contains("naya") || lower.contains("latest") || lower.contains("new"))
        ) {
            val msg = if (isHindi) {
                "जी सर! ALPHA OMEGA BEATS के नए गाने के लिए MusicSpark अपलोड विज़ार्ड तैयार है। कृपया आर्टिस्ट, लेबल, मास्टर ऑडियो और कवर आर्ट चुनें — आपकी स्वीकृति के बाद ही इसे MusicSpark पर भेजा जाएगा।"
            } else {
                "Yes Sir! Launching the ALPHA OMEGA BEATS song upload workflow for MusicSpark. Please select artist, label, master audio, and cover artwork for validation and approval."
            }
            return AiReply(
                text = msg,
                isHindi = isHindi,
                isOfflineSample = false,
                action = JarvisCommandAction.OpenAlphaOmegaUpload
            )
        }

        if (lower.contains("live") && (lower.contains("song") || lower.contains("release") || lower.contains("kitne") || lower.contains("how many"))) {
            val liveReleases = request.business.releases.filter { it.status == ReleaseStatus.LIVE.name }
            val total = request.business.releases.size
            val msg = if (isHindi) {
                "सर, ALPHA OMEGA BEATS के कुल $total रिकॉर्डेड रिलीज़ में से अभी ${liveReleases.size} गाने LIVE हैं।"
            } else {
                "Sir, ALPHA OMEGA BEATS currently has ${liveReleases.size} LIVE song(s) out of $total tracked release(s)."
            }
            return AiReply(
                text = msg,
                isHindi = isHindi,
                isOfflineSample = false,
                action = JarvisCommandAction.OpenAlphaOmegaPanel
            )
        }

        if (lower.contains("pending") && (lower.contains("release") || lower.contains("song") || lower.contains("dikhao") || lower.contains("show"))) {
            val pending = request.business.releases.filter {
                it.status == ReleaseStatus.PENDING.name || it.status == ReleaseStatus.PROCESSING.name
            }
            val msg = if (pending.isEmpty()) {
                if (isHindi) "सर, अभी कोई भी pending या processing रिलीज़ रिकॉर्ड नहीं है। मैं ALPHA OMEGA BEATS पैनल खोल रही हूँ।"
                else "There are currently 0 pending or processing releases in your ALPHA OMEGA BEATS ledger, Sir. Opening the releases view."
            } else {
                val names = pending.take(5).joinToString(", ") { "${it.title} (${it.distributorName})" }
                if (isHindi) "जी सर, अभी ${pending.size} pending/processing रिलीज़ हैं: $names। मैं पेंडिंग लिस्ट खोल रही हूँ।"
                else "Sir, you have ${pending.size} pending/processing release(s): $names. Opening the pending releases list."
            }
            return AiReply(
                text = msg,
                isHindi = isHindi,
                isOfflineSample = false,
                action = JarvisCommandAction.OpenAlphaOmegaPendingReleases
            )
        }

        // 1. Save Personal Memory Command
        val rememberEn = Regex("^(?:hey\\s+)?(?:jarvis[,\\s]+)?(?:please\\s+)?remember(?:\\s+that)?\\s+(.+)", RegexOption.IGNORE_CASE)
        val rememberHi = Regex("^(?:नमस्ते\\s+)?(?:जार्विस[,\\s]+)?(?:याद\\s+रखो|याद\\s+रखना|मेमोरी\\s+सेव\\s+करो)\\s*(?:कि)?\\s*(.+)", RegexOption.IGNORE_CASE)
        rememberHi.find(raw)?.let { match ->
            val content = match.groupValues[1].trim()
            if (content.isNotBlank()) {
                return AiReply(
                    text = "जी सर, मैंने यह आपकी पर्सनल मेमोरी में सेव कर लिया है: \"$content\"।",
                    isHindi = true,
                    isOfflineSample = false,
                    action = JarvisCommandAction.SaveMemory(
                        title = content.take(36),
                        content = content,
                        category = "Personal"
                    )
                )
            }
        }
        rememberEn.find(raw)?.let { match ->
            val content = match.groupValues[1].trim()
            if (content.isNotBlank()) {
                return AiReply(
                    text = "Right away, Sir. I have stored that in your personal memory vault: \"$content\".",
                    isHindi = false,
                    isOfflineSample = false,
                    action = JarvisCommandAction.SaveMemory(
                        title = content.take(36),
                        content = content,
                        category = "Personal"
                    )
                )
            }
        }

        // 2. Recall Memories
        if (lower.contains("what do you remember") || lower.contains("my memories") ||
            lower.contains("मेरी याद") || lower.contains("मेमोरी बता") || lower.contains("yaad")
        ) {
            val summary = if (request.memories.isEmpty()) {
                if (isHindi) "सर, अभी आपकी मेमोरी वॉल्ट खाली है। आप कह सकते हैं 'याद रखो ...' और मैं सेव कर लूँगी।"
                else "Your personal memory vault is currently empty, Sir. Say 'Remember that...' anytime and I will store it securely on your device."
            } else {
                val top = request.memories.take(5).joinToString("\n• ", prefix = "• ") { "${it.title}: ${it.content}" }
                if (isHindi) "सर, आपकी सेव की गई प्रमुख यादें ये हैं:\n$top"
                else "Here are your saved personal memories, Sir:\n$top"
            }
            return AiReply(text = summary, isHindi = isHindi, isOfflineSample = false)
        }

        // 3. Phone Call Command
        val callEn = Regex("(?:call|dial|phone)\\s+([a-zA-Z0-9+\\s]{2,30})", RegexOption.IGNORE_CASE)
        val callHi = Regex("(?:कॉल\\s+करो|फोन\\s+लगाओ|call\\s+karo)\\s+(.+)", RegexOption.IGNORE_CASE)
        val callTarget = callHi.find(raw)?.groupValues?.get(1)?.trim()
            ?: callEn.find(raw)?.groupValues?.get(1)?.trim()
        if (!callTarget.isNullOrBlank() && !lower.contains("whatsapp")) {
            val msg = if (isHindi) {
                "जी सर, मैं $callTarget को कॉल करने के लिए Phone Assistant तैयार कर रही हूँ। कॉल शुरू करने से पहले कृपया पुष्टि करें।"
            } else {
                "Right away, Sir. Preparing Phone Assistant for $callTarget. I will ask for your confirmation before placing the call."
            }
            return AiReply(
                text = msg,
                isHindi = isHindi,
                isOfflineSample = false,
                action = JarvisCommandAction.RequestPhoneCall(callTarget)
            )
        }

        // 4. WhatsApp Assistant Command
        if (lower.contains("whatsapp") || lower.contains("व्हाट्सएप") || lower.contains("व्हाट्सऐप")) {
            if (lower.contains("read") || lower.contains("check") || lower.contains("पढ़") || lower.contains("मैसेज")) {
                val msg = if (isHindi) {
                    "जी सर, मैं WhatsApp Assistant खोल रही हूँ ताकि आप अपने नए नोटिफिकेशन संदेश देख सकें।"
                } else {
                    "Opening WhatsApp Assistant, Sir, so you can review incoming notifications and reply with confirmation."
                }
                return AiReply(text = msg, isHindi = isHindi, isOfflineSample = false, action = JarvisCommandAction.ReadWhatsAppInbox)
            }
            val msgDraft = raw.replace(Regex(".*?(?:saying|message|कि|मैसेज)\\s*", RegexOption.IGNORE_CASE), "").trim()
            val msg = if (isHindi) {
                "जी सर, मैंने आपका व्हाट्सएप संदेश ड्राफ्ट कर दिया है। भेजने से पहले कृपया पुष्टि करें।"
            } else {
                "I have prepared your WhatsApp draft, Sir. Please review and confirm before sending."
            }
            return AiReply(
                text = msg,
                isHindi = isHindi,
                isOfflineSample = false,
                action = JarvisCommandAction.DraftWhatsApp(recipient = "", message = msgDraft)
            )
        }

        // 5. YouTube Studio Command
        if (lower.contains("youtube") || lower.contains("यूट्यूब")) {
            val topic = raw.replace(Regex(".*?(?:about|for|on|पर)\\s*", RegexOption.IGNORE_CASE), "").trim()
            val msg = if (isHindi) {
                "जी सर, YouTube Studio Assistant खुल रहा है। टाइटल, टैग्स और डिस्क्रिप्शन तैयार हैं।"
            } else {
                "Opening YouTube Studio Assistant, Sir. Ready to generate titles, tags, thumbnail preview, and upload settings."
            }
            return AiReply(text = msg, isHindi = isHindi, isOfflineSample = false, action = JarvisCommandAction.OpenYouTubeStudio(topic))
        }

        // 6. Instagram / Facebook Social Studio
        if (lower.contains("instagram") || lower.contains("reel") || lower.contains("facebook") ||
            lower.contains("इंस्टाग्राम") || lower.contains("फेसबुक")
        ) {
            val topic = raw.replace(Regex(".*?(?:about|for|on|पर)\\s*", RegexOption.IGNORE_CASE), "").trim()
            val msg = if (isHindi) {
                "जी सर, Social Studio खोल रही हूँ — इंस्टाग्राम रील और फेसबुक कैप्शन व हैशटैग तैयार हैं।"
            } else {
                "Launching Social Studio for Instagram Reels & Facebook, Sir. Ready with captions, hashtags, and preview."
            }
            return AiReply(text = msg, isHindi = isHindi, isOfflineSample = false, action = JarvisCommandAction.OpenSocialStudio(topic))
        }

        // 7. Video Editor Command
        if (lower.contains("video editor") || lower.contains("edit video") || lower.contains("trim video") ||
            lower.contains("वीडियो एडिट")
        ) {
            val msg = if (isHindi) {
                "जी सर, AI Video Editor खोल रही हूँ — आप 9:16, 16:9 या 1:1 फॉर्मेट में ट्रिम, मर्ज और 1080p एक्सपोर्ट कर सकते हैं।"
            } else {
                "Opening AI Video Editor, Sir. You can trim, merge, add music or subtitles, and export in 1080p."
            }
            return AiReply(text = msg, isHindi = isHindi, isOfflineSample = false, action = JarvisCommandAction.OpenVideoEditor)
        }

        // 7.5 Generic ALPHA OMEGA BEATS Business Panel fallback (after Social/YouTube/Video Editor)
        if (lower.contains("alpha omega beats") || lower.contains("alpha omega")) {
            val msg = if (isHindi) "जी सर, ALPHA OMEGA BEATS बिज़नेस और MusicSpark डिस्ट्रीब्यूशन पैनल खोल रही हूँ।"
            else "Opening the ALPHA OMEGA BEATS Business & MusicSpark Distribution Panel, Sir."
            return AiReply(
                text = msg,
                isHindi = isHindi,
                isOfflineSample = false,
                action = JarvisCommandAction.OpenAlphaOmegaPanel
            )
        }

        // 8. Music Control Commands
        if (lower.contains("next song") || lower.contains("next track") || lower.contains("अगला गाना")) {
            return AiReply(
                text = if (isHindi) "जी सर, अगला गाना चला रही हूँ।" else "Skipping to the next track, Sir.",
                isHindi = isHindi,
                isOfflineSample = false,
                action = JarvisCommandAction.NextTrack
            )
        }
        if (lower.contains("previous song") || lower.contains("previous track") || lower.contains("पिछला गाना")) {
            return AiReply(
                text = if (isHindi) "जी सर, पिछला गाना चला रही हूँ।" else "Returning to the previous track, Sir.",
                isHindi = isHindi,
                isOfflineSample = false,
                action = JarvisCommandAction.PreviousTrack
            )
        }
        if (lower.contains("play music") || lower.contains("pause music") || lower.contains("stop music") ||
            lower.contains("गाना चलाओ") || lower.contains("म्यूजिक")
        ) {
            return AiReply(
                text = if (isHindi) "जी सर, म्यूज़िक प्लेबैक टॉगल कर दिया गया है।" else "Toggling music playback for you, Sir.",
                isHindi = isHindi,
                isOfflineSample = false,
                action = JarvisCommandAction.ToggleMusic
            )
        }

        // 9. Weather Command
        if (lower.contains("weather") || lower.contains("temperature") || lower.contains("मौसम") || lower.contains("mausam")) {
            val temp = request.weather.temperatureC
            val msg = if (temp != null) {
                if (isHindi) {
                    "सर, ${request.weather.city} में अभी तापमान ${temp.toInt()}°C है और मौसम '${request.weather.conditionHi}' है। आर्द्रता ${request.weather.humidityPercent ?: "--"}% है।"
                } else {
                    "Sir, it is currently ${temp.toInt()}°C in ${request.weather.city} with ${request.weather.conditionEn}. Humidity is ${request.weather.humidityPercent ?: "--"}% and wind speed is ${request.weather.windKmh ?: "--"} km/h."
                }
            } else {
                if (isHindi) "सर, मैं ${request.weather.city} का ताज़ा मौसम अपडेट कर रही हूँ।"
                else "Refreshing live Open-Meteo weather telemetry for ${request.weather.city}, Sir."
            }
            return AiReply(text = msg, isHindi = isHindi, isOfflineSample = false, action = JarvisCommandAction.RefreshWeather)
        }

        // 10. Time & Date Command
        if (lower.contains("time") || lower.contains("date") || lower.contains("समय") || lower.contains("तारीख") || lower.contains("samay")) {
            val msg = if (isHindi) {
                "सर, अभी समय ${request.telemetry.timeFormatted} है, और आज ${request.telemetry.dayOfWeek}, ${request.telemetry.dateFormatted} है।"
            } else {
                "Sir, the current time is ${request.telemetry.timeFormatted} on ${request.telemetry.dayOfWeek}, ${request.telemetry.dateFormatted}."
            }
            return AiReply(text = msg, isHindi = isHindi, isOfflineSample = false)
        }

        // 11. Battery & Device Telemetry
        if (lower.contains("battery") || lower.contains("device") || lower.contains("status") ||
            lower.contains("बैटरी") || lower.contains("सिस्टम")
        ) {
            val t = request.telemetry
            val chargeEn = if (t.isCharging) "charging" else "on battery"
            val chargeHi = if (t.isCharging) "चार्ज हो रही है" else "बैटरी पर चल रहा है"
            val msg = if (isHindi) {
                "सर, आपके ${t.deviceModel} की बैटरी ${t.batteryPercent}% है ($chargeHi), तापमान ${"%.1f".format(t.batteryTempC)}°C है, और नेटवर्क ${t.networkType} है।"
            } else {
                "All systems nominal, Sir. Your ${t.deviceModel} is at ${t.batteryPercent}% ($chargeEn), battery temperature ${"%.1f".format(t.batteryTempC)}°C, with ${"%.1f".format(t.availableRamGb)} GB RAM free on ${t.networkType}."
            }
            return AiReply(text = msg, isHindi = isHindi, isOfflineSample = false)
        }

        // 12. Direct JARVIS Greeting
        if (lower.contains("jarvis") || lower.contains("जार्विस") || lower.contains("hello") ||
            lower.contains("hi") || lower.contains("namaste") || lower.contains("नमस्ते") ||
            lower.contains("good morning") || lower.contains("good evening")
        ) {
            val msg = if (isHindi) {
                "नमस्ते सर! मैं जार्विस हूँ, आपकी पर्सनल एआई असिस्टेंट। मौसम, कॉल, व्हाट्सएप, वीडियो एडिटिंग या किसी भी मेमोरी के लिए बताइए, मैं आपकी क्या मदद करूँ?"
            } else {
                "At your service, Sir! I am JARVIS, your personal AI companion. I can help with voice commands, weather, personal memories, music, calls, WhatsApp, YouTube, Social Studio, and 1080p video editing. How may I assist you?"
            }
            return AiReply(text = msg, isHindi = isHindi, isOfflineSample = false)
        }

        // 13. General Open-Ended Query -> Clearly Labeled Offline Sample Response
        val sampleReply = if (isHindi) {
            "[ऑफलाइन लोकल उत्तर] सर, आपने पूछा: \"$raw\"। अभी मैं पूरी तरह ऑफलाइन लोकल मोड में काम कर रही हूँ (लाइव Google Gemini उत्तर के लिए Firebase AI Logic आवश्यक है)। फिर भी मैं आपके समय, लाइव मौसम, बैटरी, म्यूज़िक, पर्सनल मेमोरी, कॉल, व्हाट्सएप, सोशल स्टूडियो, यूट्यूब और वीडियो एडिटर में तुरंत मदद कर सकती हूँ!"
        } else {
            "[Offline Sample Reply] Understood, Sir — you asked: \"$raw\". JARVIS is currently running in local offline mode because Firebase AI Logic is not enabled (live Gemini generation requires Firebase AI Logic). Meanwhile, I can directly assist you with live weather, device telemetry, music playback, personal memories, Phone, WhatsApp, Social Studio, YouTube Studio, and the 1080p Video Editor."
        }
        return AiReply(text = sampleReply, isHindi = isHindi, isOfflineSample = true)
    }

    private fun detectHindi(text: String, preferred: AppLanguage): Boolean {
        if (preferred == AppLanguage.HINDI) return true
        if (preferred == AppLanguage.ENGLISH) {
            // Still reply in Hindi if user explicitly writes/speaks Devanagari script
            return text.any { it in '\u0900'..'\u097F' }
        }
        if (text.any { it in '\u0900'..'\u097F' }) return true
        val lower = text.lowercase()
        val hinglishSignals = listOf(
            "namaste", "kaise ho", "kya haal", "samay", "mausam", "yaad rakho",
            "batao", "karo", "bhejo", "gaana", "shukriya", "dhanyawad", "mera", "meri",
            "kholo", "dikhao", "kitne", "sabhi", "naya", "ke liye", "hain"
        )
        return hinglishSignals.any { lower.contains(it) }
    }
}
