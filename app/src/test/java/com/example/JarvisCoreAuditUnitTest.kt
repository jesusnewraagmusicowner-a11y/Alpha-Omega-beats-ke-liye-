package com.example

import com.example.data.ai.AiRequest
import com.example.data.ai.BusinessSnapshot
import com.example.data.ai.JarvisCommandAction
import com.example.data.ai.OfflineJarvisAiRepository
import com.example.data.local.AppLanguage
import com.example.data.local.AssistantMood
import com.example.data.local.DistributorConnectionEntity
import com.example.data.local.DistributorConnectionStatus
import com.example.data.local.MemoryEntity
import com.example.data.local.MusicReleaseEntity
import com.example.data.local.ReleaseStatus
import com.example.service.DeviceTelemetry
import com.example.service.WeatherUiData
import com.example.service.WhatsAppInboxStore
import com.example.service.WhatsAppNotificationItem
import com.example.viewmodel.ReleaseDraftState
import com.example.viewmodel.validateReleaseDraft
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Pure JVM unit audit suite (runs 100% offline with zero external Maven artifact downloads).
 */
class JarvisCoreAuditUnitTest {

    private val aiRepo = OfflineJarvisAiRepository()

    @Before
    fun setUp() {
        WhatsAppInboxStore.clearAll()
        WhatsAppInboxStore.setCapturePaused(false)
    }

    private fun buildRequest(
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
            deviceModel = "Android Device",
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
    fun `bilingual hindi and english assistant commands respect sir persona`() = runBlocking {
        val weatherReply = aiRepo.generateReply(buildRequest("Hey JARVIS, what is the weather?"))
        assertFalse(weatherReply.isHindi)
        assertTrue(weatherReply.text.contains("Sir"))
        assertEquals(JarvisCommandAction.RefreshWeather, weatherReply.action)

        val hindiTime = aiRepo.generateReply(buildRequest("नमस्ते जार्विस, समय क्या है?"))
        assertTrue(hindiTime.isHindi)
        assertTrue(hindiTime.text.contains("सर"))

        val memSave = aiRepo.generateReply(buildRequest("JARVIS remember that my next master drops Friday"))
        assertTrue(memSave.action is JarvisCommandAction.SaveMemory)
        assertFalse(memSave.isOfflineSample)

        val callCmd = aiRepo.generateReply(buildRequest("Call Rohan"))
        assertTrue(callCmd.action is JarvisCommandAction.RequestPhoneCall)

        val waCmd = aiRepo.generateReply(buildRequest("Check my WhatsApp messages"))
        assertEquals(JarvisCommandAction.ReadWhatsAppInbox, waCmd.action)

        val ytCmd = aiRepo.generateReply(buildRequest("Prepare YouTube video about Beat Making"))
        assertTrue(ytCmd.action is JarvisCommandAction.OpenYouTubeStudio)

        val igCmd = aiRepo.generateReply(buildRequest("Draft Instagram reel caption about Alpha Omega Beats"))
        assertTrue(igCmd.action is JarvisCommandAction.OpenSocialStudio)

        val editorCmd = aiRepo.generateReply(buildRequest("Open video editor"))
        assertEquals(JarvisCommandAction.OpenVideoEditor, editorCmd.action)

        val openEnded = aiRepo.generateReply(buildRequest("Explain string theory in detail"))
        assertTrue(openEnded.isOfflineSample)
        assertTrue(openEnded.text.contains("Offline Sample Reply"))
    }

    @Test
    fun `alpha omega beats and musicspark voice commands route accurately with real counts`() = runBlocking {
        val snapshot = BusinessSnapshot(
            distributors = listOf(
                DistributorConnectionEntity(
                    id = 1,
                    name = "MusicSpark",
                    dashboardUrl = "https://musicspark.io/",
                    isPrimary = true,
                    connectionStatus = DistributorConnectionStatus.PORTAL_ACTIVE.name
                ),
                DistributorConnectionEntity(
                    id = 2,
                    name = "Believe Backstage",
                    dashboardUrl = "https://www.believemusic.com/",
                    isPrimary = false,
                    connectionStatus = DistributorConnectionStatus.NEEDS_LOGIN.name
                )
            ),
            releases = listOf(
                MusicReleaseEntity(id = 1, title = "Midnight Vibe", artistName = "AOB Artist", status = ReleaseStatus.LIVE.name),
                MusicReleaseEntity(id = 2, title = "Neon Pulse", artistName = "AOB Artist", status = ReleaseStatus.PENDING.name),
                MusicReleaseEntity(id = 3, title = "Bassline", artistName = "AOB Artist", status = ReleaseStatus.LIVE.name)
            ),
            labelsCount = 1,
            clientsCount = 2
        )

        val openMs = aiRepo.generateReply(buildRequest("JARVIS, MusicSpark dashboard kholo.", business = snapshot))
        assertEquals(JarvisCommandAction.OpenMusicSparkPortal, openMs.action)
        assertTrue(openMs.isHindi)

        val distStatus = aiRepo.generateReply(buildRequest("JARVIS, mere sabhi distributors ka connection status batao.", business = snapshot))
        assertEquals(JarvisCommandAction.OpenAlphaOmegaDistributors, distStatus.action)
        assertTrue(distStatus.text.contains("MusicSpark"))
        assertTrue(distStatus.text.contains("Believe Backstage"))

        val uploadNew = aiRepo.generateReply(buildRequest("JARVIS, ALPHA OMEGA BEATS ke liye naya song upload karo.", business = snapshot))
        assertEquals(JarvisCommandAction.OpenAlphaOmegaUpload, uploadNew.action)

        val uploadLatest = aiRepo.generateReply(buildRequest("JARVIS, Alpha Omega Beats ka latest song upload karo.", business = snapshot))
        assertEquals(JarvisCommandAction.OpenAlphaOmegaUpload, uploadLatest.action)

        val liveSongs = aiRepo.generateReply(buildRequest("JARVIS, kitne songs live hain?", business = snapshot))
        assertEquals(JarvisCommandAction.OpenAlphaOmegaPanel, liveSongs.action)
        assertTrue(liveSongs.text.contains("2"))

        val pendingSongs = aiRepo.generateReply(buildRequest("JARVIS, sabhi pending releases dikhao.", business = snapshot))
        assertEquals(JarvisCommandAction.OpenAlphaOmegaPendingReleases, pendingSongs.action)
        assertTrue(pendingSongs.text.contains("Neon Pulse"))
    }

    @Test
    fun `release validation and duplicate submission guard prevents duplicate distribution`() {
        val existing = listOf(
            MusicReleaseEntity(
                id = 1,
                title = "Skyline Anthem",
                artistName = "DJ Nova",
                labelName = "ALPHA OMEGA BEATS",
                distributorName = "MusicSpark",
                isrc = "IN-AOB-26-00001",
                upc = "123456789012",
                status = ReleaseStatus.PENDING.name
            )
        )

        // Duplicate ISRC (even without hyphens)
        val dupIsrc = validateReleaseDraft(
            ReleaseDraftState(title = "Other Track", artistName = "New Artist", isrc = "INAOB2600001"),
            existing
        )
        assertFalse(dupIsrc.isValid)
        assertNotNull(dupIsrc.duplicateConflict)

        // Duplicate UPC
        val dupUpc = validateReleaseDraft(
            ReleaseDraftState(title = "Other Track", artistName = "New Artist", upc = "123456789012"),
            existing
        )
        assertFalse(dupUpc.isValid)
        assertNotNull(dupUpc.duplicateConflict)

        // Duplicate Title + Artist (case-insensitive)
        val dupTitleArtist = validateReleaseDraft(
            ReleaseDraftState(title = "skyline anthem", artistName = "dj nova"),
            existing
        )
        assertFalse(dupTitleArtist.isValid)
        assertNotNull(dupTitleArtist.duplicateConflict)

        // Invalid ISRC format rejected
        val badIsrc = validateReleaseDraft(
            ReleaseDraftState(title = "Fresh Track", artistName = "DJ Nova", isrc = "BAD-123"),
            existing
        )
        assertFalse(badIsrc.isValid)

        // Valid unique track accepted
        val valid = validateReleaseDraft(
            ReleaseDraftState(
                title = "Brand New Track",
                artistName = "DJ Nova",
                labelName = "ALPHA OMEGA BEATS",
                distributorName = "MusicSpark",
                isrc = "IN-AOB-26-00002",
                upc = "987654321098",
                releaseDate = "2026-12-20"
            ),
            existing
        )
        assertTrue(valid.isValid)
    }

    @Test
    fun `whatsapp inbox store capture pause and clear controls work safely`() {
        WhatsAppInboxStore.addIncoming(
            WhatsAppNotificationItem(
                id = "m1",
                sender = "Studio Client",
                message = "Send ISRC please",
                packageName = "com.whatsapp",
                timestamp = 1000L,
                canDirectReply = false,
                replyAction = null
            )
        )
        assertEquals(1, WhatsAppInboxStore.messages.value.size)

        WhatsAppInboxStore.setCapturePaused(true)
        WhatsAppInboxStore.addIncoming(
            WhatsAppNotificationItem(
                id = "m2",
                sender = "Ignored While Paused",
                message = "Should not capture",
                packageName = "com.whatsapp",
                timestamp = 5000L,
                canDirectReply = false,
                replyAction = null
            )
        )
        assertEquals(1, WhatsAppInboxStore.messages.value.size)

        WhatsAppInboxStore.clearAll()
        assertEquals(0, WhatsAppInboxStore.messages.value.size)
    }
}
