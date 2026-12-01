package com.example

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.AiRequest
import com.example.data.ai.BusinessSnapshot
import com.example.data.ai.JarvisCommandAction
import com.example.data.ai.OfflineJarvisAiRepository
import com.example.data.local.AppLanguage
import com.example.data.local.ArtistClientEntity
import com.example.data.local.AssistantMood
import com.example.data.local.ChatMessageEntity
import com.example.data.local.DistributorConnectionEntity
import com.example.data.local.DistributorConnectionStatus
import com.example.data.local.JarvisDatabase
import com.example.data.local.LabelEntity
import com.example.data.local.MemoryEntity
import com.example.data.local.MusicReleaseEntity
import com.example.data.local.ReleaseStatus
import com.example.service.DeviceTelemetry
import com.example.service.DiagnosticsRunner
import com.example.service.MusicControlManager
import com.example.service.PhoneAssistantManager
import com.example.service.SocialAndYouTubeService
import com.example.service.VideoAspectRatio
import com.example.service.VideoEditConfig
import com.example.service.VideoEditorEngine
import com.example.service.VideoTransition
import com.example.service.VoiceEngineState
import com.example.service.WeatherUiData
import com.example.service.WhatsAppInboxStore
import com.example.service.WhatsAppNotificationItem
import com.example.viewmodel.AlphaOmegaViewModel
import com.example.viewmodel.ReleaseDraftState
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class JarvisAuditRobolectricTest {

    private lateinit var app: Application
    private lateinit var db: JarvisDatabase
    private val aiRepo = OfflineJarvisAiRepository()

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(app, JarvisDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        WhatsAppInboxStore.clearAll()
        WhatsAppInboxStore.setCapturePaused(false)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun sampleRequest(
        prompt: String,
        lang: AppLanguage = AppLanguage.AUTO,
        business: BusinessSnapshot = BusinessSnapshot()
    ) = AiRequest(
        prompt = prompt,
        preferredLanguage = lang,
        userName = "Sir",
        telemetry = DeviceTelemetry(
            timeFormatted = "10:15 AM",
            dateFormatted = "1 Dec 2026",
            dayOfWeek = "Tuesday",
            batteryPercent = 88,
            isCharging = false,
            batteryTempC = 32.5f,
            availableRamGb = 4.2f,
            networkType = "Wi-Fi",
            deviceModel = "Pixel Test",
            hourOfDay = 10
        ),
        weather = WeatherUiData(
            city = "Mumbai",
            temperatureC = 29.0,
            conditionEn = "Clear Sky",
            conditionHi = "साफ़ आसमान",
            humidityPercent = 62,
            windKmh = 12.0
        ),
        memories = listOf(MemoryEntity(id = 1, title = "Studio", content = "Master at -14 LUFS", category = "Work")),
        currentMood = AssistantMood.FOCUSED,
        business = business
    )

    @Test
    fun `1_bilingual_hindi_english_commands_and_sir_persona`() = runBlocking {
        val enWeather = aiRepo.generateReply(sampleRequest("Hey JARVIS, what is the weather?"))
        assertFalse(enWeather.isHindi)
        assertTrue(enWeather.text.contains("Sir"))
        assertEquals(JarvisCommandAction.RefreshWeather, enWeather.action)

        val hiTime = aiRepo.generateReply(sampleRequest("नमस्ते जार्विस, समय क्या है?"))
        assertTrue(hiTime.isHindi)
        assertTrue(hiTime.text.contains("सर"))

        val saveMem = aiRepo.generateReply(sampleRequest("JARVIS remember that my master track is ready"))
        assertTrue(saveMem.action is JarvisCommandAction.SaveMemory)
        assertFalse(saveMem.isOfflineSample)

        val openEnded = aiRepo.generateReply(sampleRequest("Explain quantum entanglement"))
        assertTrue(openEnded.isOfflineSample)
        assertTrue(openEnded.text.contains("Offline Sample Reply"))
    }

    @Test
    fun `2_alpha_omega_beats_and_musicspark_voice_commands`() = runBlocking {
        val snapshot = BusinessSnapshot(
            distributors = listOf(
                DistributorConnectionEntity(
                    id = 1,
                    name = "MusicSpark",
                    dashboardUrl = "https://musicspark.io/",
                    isPrimary = true,
                    connectionStatus = DistributorConnectionStatus.PORTAL_ACTIVE.name
                )
            ),
            releases = listOf(
                MusicReleaseEntity(id = 1, title = "Midnight Vibe", artistName = "AOB Artist", status = ReleaseStatus.LIVE.name),
                MusicReleaseEntity(id = 2, title = "Neon Pulse", artistName = "AOB Artist", status = ReleaseStatus.PENDING.name)
            ),
            labelsCount = 1,
            clientsCount = 1
        )

        val openPortal = aiRepo.generateReply(sampleRequest("JARVIS, MusicSpark dashboard kholo.", business = snapshot))
        assertEquals(JarvisCommandAction.OpenMusicSparkPortal, openPortal.action)
        assertTrue(openPortal.isHindi)

        val distStatus = aiRepo.generateReply(sampleRequest("JARVIS, mere sabhi distributors ka connection status batao.", business = snapshot))
        assertEquals(JarvisCommandAction.OpenAlphaOmegaDistributors, distStatus.action)
        assertTrue(distStatus.text.contains("MusicSpark"))

        val uploadSong = aiRepo.generateReply(sampleRequest("JARVIS, ALPHA OMEGA BEATS ke liye naya song upload karo.", business = snapshot))
        assertEquals(JarvisCommandAction.OpenAlphaOmegaUpload, uploadSong.action)

        val liveCount = aiRepo.generateReply(sampleRequest("JARVIS, kitne songs live hain?", business = snapshot))
        assertEquals(JarvisCommandAction.OpenAlphaOmegaPanel, liveCount.action)
        assertTrue(liveCount.text.contains("1"))

        val pending = aiRepo.generateReply(sampleRequest("JARVIS, sabhi pending releases dikhao.", business = snapshot))
        assertEquals(JarvisCommandAction.OpenAlphaOmegaPendingReleases, pending.action)
        assertTrue(pending.text.contains("Neon Pulse"))
    }

    @Test
    fun `3_room_v2_database_crud_chat_memory_and_business_tables`() = runBlocking {
        db.chatMessageDao().insertMessage(ChatMessageEntity(role = "USER", text = "Hello JARVIS", language = "EN"))
        assertEquals(1, db.chatMessageDao().getRecentMessages(10).size)

        db.memoryDao().insertMemory(MemoryEntity(title = "Label", content = "ALPHA OMEGA BEATS", category = "Business"))
        assertEquals(1, db.memoryDao().getAllMemoriesOnce().size)

        db.labelDao().insertLabel(LabelEntity(name = "ALPHA OMEGA BEATS", code = "AOB", isPrimary = true))
        assertEquals("ALPHA OMEGA BEATS", db.labelDao().getLabelsOnce().first().name)

        db.artistClientDao().insertArtistClient(ArtistClientEntity(stageName = "DJ Nova", roleType = "Artist"))
        assertEquals(1, db.artistClientDao().getArtistsClientsOnce().size)

        db.distributorDao().insertDistributor(
            DistributorConnectionEntity(name = "MusicSpark", dashboardUrl = "https://musicspark.io/", isPrimary = true)
        )
        assertEquals("MusicSpark", db.distributorDao().getDistributorsOnce().first().name)

        db.musicReleaseDao().insertRelease(
            MusicReleaseEntity(title = "Skyline", artistName = "DJ Nova", isrc = "INAOB2600001", status = ReleaseStatus.PENDING.name)
        )
        assertEquals(1, db.musicReleaseDao().getReleasesOnce().size)
    }

    @Test
    fun `4_duplicate_submission_guard_blocks_isrc_upc_and_title_artist_conflicts`() {
        val vm = AlphaOmegaViewModel(app)
        val existing = listOf(
            MusicReleaseEntity(
                id = 10,
                title = "Skyline Anthem",
                artistName = "DJ Nova",
                labelName = "ALPHA OMEGA BEATS",
                distributorName = "MusicSpark",
                isrc = "IN-AOB-26-00001",
                upc = "123456789012",
                status = ReleaseStatus.PENDING.name
            )
        )

        val dupIsrc = vm.validateDraft(
            ReleaseDraftState(title = "Different Song", artistName = "Other Artist", isrc = "INAOB2600001"),
            existing
        )
        assertFalse(dupIsrc.isValid)
        assertNotNull(dupIsrc.duplicateConflict)

        val dupUpc = vm.validateDraft(
            ReleaseDraftState(title = "Different Song", artistName = "Other Artist", upc = "123456789012"),
            existing
        )
        assertFalse(dupUpc.isValid)
        assertNotNull(dupUpc.duplicateConflict)

        val dupTitleArtist = vm.validateDraft(
            ReleaseDraftState(title = "skyline anthem", artistName = "dj nova"),
            existing
        )
        assertFalse(dupTitleArtist.isValid)
        assertNotNull(dupTitleArtist.duplicateConflict)

        val cleanDraft = vm.validateDraft(
            ReleaseDraftState(
                title = "Brand New Track",
                artistName = "DJ Nova",
                labelName = "ALPHA OMEGA BEATS",
                distributorName = "MusicSpark",
                isrc = "IN-AOB-26-00002",
                upc = "987654321098",
                releaseDate = "2026-12-15"
            ),
            existing
        )
        assertTrue(cleanDraft.isValid)
    }

    @Test
    fun `5_music_phone_whatsapp_social_video_and_diagnostics_safety_audit`() = runBlocking {
        // MusicControlManager initializes without startup NPE
        val music = MusicControlManager(app)
        assertTrue(music.state.value.volumePercent in 0..100)

        // PhoneAssistantManager inspects safely without elevated permissions
        val phone = PhoneAssistantManager(app)
        val caps = phone.inspectCapabilities()
        assertFalse(caps.hasCallPermission)
        assertTrue(phone.searchContacts("Mom").isEmpty())

        // WhatsAppInboxStore captures, pauses, and clears cleanly
        WhatsAppInboxStore.addIncoming(
            WhatsAppNotificationItem(
                id = "k1",
                sender = "Studio Client",
                message = "Master file received!",
                packageName = "com.whatsapp",
                timestamp = System.currentTimeMillis(),
                canDirectReply = false,
                replyAction = null
            )
        )
        assertEquals(1, WhatsAppInboxStore.messages.value.size)
        WhatsAppInboxStore.setCapturePaused(true)
        WhatsAppInboxStore.addIncoming(
            WhatsAppNotificationItem(
                id = "k2",
                sender = "Paused",
                message = "Should ignore",
                packageName = "com.whatsapp",
                timestamp = System.currentTimeMillis(),
                canDirectReply = false,
                replyAction = null
            )
        )
        assertEquals(1, WhatsAppInboxStore.messages.value.size)
        WhatsAppInboxStore.clearAll()
        assertEquals(0, WhatsAppInboxStore.messages.value.size)

        // Social & YouTube metadata drafts & empty-token guards
        val social = SocialAndYouTubeService(app)
        val reelDraft = social.generateSocialDraft("Alpha Omega Beats Launch", "Instagram Reels", isHindi = true)
        assertTrue(reelDraft.hashtags.isNotEmpty())
        val ytDraft = social.generateYouTubeMetadata("Official Music Video", isHindi = false)
        assertTrue(ytDraft.title.contains("Official Music Video"))
        assertTrue(social.verifyMetaGraphToken("").isFailure)

        // VideoEditorEngine rejects empty clip list cleanly
        val editor = VideoEditorEngine(app)
        val emptyExport = editor.exportVideo(
            VideoEditConfig(
                clips = emptyList(),
                trimStartMs = 0L,
                trimEndMs = 5000L,
                aspectRatio = VideoAspectRatio.PORTRAIT_9_16,
                overlayText = "",
                subtitleText = "",
                transition = VideoTransition.NONE,
                backgroundMusicUri = null
            )
        ) { _, _ -> }
        assertTrue(emptyExport.isFailure)

        // 10-Point DiagnosticsRunner completes all 10 checks cleanly
        val diagnostics = DiagnosticsRunner(app, phone, social, editor).runFullAudit(
            voiceState = VoiceEngineState(isTtsReady = true, isSpeechAvailable = false),
            ttsLocales = true to true,
            isOnline = true,
            weather = WeatherUiData(city = "Mumbai", temperatureC = 29.0, conditionEn = "Clear")
        )
        assertEquals(10, diagnostics.size)
        assertTrue(diagnostics.any { it.id == "billing_privacy" })
    }
}
