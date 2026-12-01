package com.example.viewmodel

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ArtistClientEntity
import com.example.data.local.DistributorConnectionEntity
import com.example.data.local.DistributorConnectionStatus
import com.example.data.local.DistributorIntegrationMode
import com.example.data.local.JarvisDatabase
import com.example.data.local.LabelEntity
import com.example.data.local.MusicReleaseEntity
import com.example.data.local.ReleaseStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class ReleaseValidationReport(
    val isValid: Boolean,
    val blockingErrors: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
    val duplicateConflict: String? = null
)

data class ReleaseDraftState(
    val title: String = "",
    val artistName: String = "",
    val clientName: String = "",
    val labelName: String = "ALPHA OMEGA BEATS",
    val distributorId: Long = 0L,
    val distributorName: String = "MusicSpark",
    val isrc: String = "",
    val upc: String = "",
    val releaseDate: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
    val genre: String = "Hip-Hop / Pop",
    val language: String = "Hindi",
    val audioUri: String = "",
    val audioFileName: String = "",
    val artworkUri: String = "",
    val artworkDimensions: String = "",
    val dspTargets: String = "Spotify, Apple Music, YouTube Music, JioSaavn, Wynk, Instagram"
)

class AlphaOmegaViewModel(application: Application) : AndroidViewModel(application) {

    private val db = JarvisDatabase.getInstance(application)
    private val labelDao = db.labelDao()
    private val artistDao = db.artistClientDao()
    private val distributorDao = db.distributorDao()
    private val releaseDao = db.musicReleaseDao()

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    val labels: StateFlow<List<LabelEntity>> = labelDao.observeLabels()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val artistsClients: StateFlow<List<ArtistClientEntity>> = artistDao.observeArtistsClients()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val distributors: StateFlow<List<DistributorConnectionEntity>> = distributorDao.observeDistributors()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val releases: StateFlow<List<MusicReleaseEntity>> = releaseDao.observeReleases()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _draft = MutableStateFlow(ReleaseDraftState())
    val draft: StateFlow<ReleaseDraftState> = _draft.asStateFlow()

    private val _activePortalUrl = MutableStateFlow("https://musicspark.io/")
    val activePortalUrl: StateFlow<String> = _activePortalUrl.asStateFlow()

    private val _activePortalDistributorName = MutableStateFlow("MusicSpark")
    val activePortalDistributorName: StateFlow<String> = _activePortalDistributorName.asStateFlow()

    private val _activeSubmissionRelease = MutableStateFlow<MusicReleaseEntity?>(null)
    val activeSubmissionRelease: StateFlow<MusicReleaseEntity?> = _activeSubmissionRelease.asStateFlow()

    private val _selectedStatusFilter = MutableStateFlow("ALL")
    val selectedStatusFilter: StateFlow<String> = _selectedStatusFilter.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        ensurePrimaryCompanyAndPartnerConfig()
    }

    /**
     * Initializes ONLY the owner's real company identity (ALPHA OMEGA BEATS) and
     * primary partner connection record (MusicSpark) if absent. Never inserts demo songs or fake clients.
     */
    private fun ensurePrimaryCompanyAndPartnerConfig() {
        viewModelScope.launch {
            if (labelDao.getLabelsOnce().isEmpty()) {
                labelDao.insertLabel(
                    LabelEntity(
                        name = "ALPHA OMEGA BEATS",
                        code = "AOB",
                        ownerName = "ALPHA OMEGA BEATS",
                        isPrimary = true
                    )
                )
            }
            if (distributorDao.getDistributorsOnce().isEmpty()) {
                distributorDao.insertDistributor(
                    DistributorConnectionEntity(
                        name = "MusicSpark",
                        dashboardUrl = "https://musicspark.io/",
                        integrationMode = DistributorIntegrationMode.WEB_PORTAL_MANUAL.name,
                        isPrimary = true,
                        connectionStatus = DistributorConnectionStatus.NEEDS_LOGIN.name,
                        accountDisplayName = "ALPHA OMEGA BEATS Primary Distribution",
                        notes = "Official MusicSpark web dashboard. No public developer REST API; uses secure manual login inside JARVIS WebView (respects 2FA & CAPTCHA)."
                    )
                )
            }
        }
    }

    fun clearStatusMessage() { _statusMessage.value = null }
    fun setStatusFilter(filter: String) { _selectedStatusFilter.value = filter }

    fun openDistributorPortal(distributor: DistributorConnectionEntity, release: MusicReleaseEntity? = null) {
        _activePortalUrl.value = distributor.dashboardUrl.ifBlank { "https://musicspark.io/" }
        _activePortalDistributorName.value = distributor.name
        _activeSubmissionRelease.value = release
    }

    fun openPrimaryMusicSparkPortal(release: MusicReleaseEntity? = null) {
        val ms = distributors.value.firstOrNull { it.isPrimary || it.name.equals("MusicSpark", ignoreCase = true) }
        _activePortalUrl.value = ms?.dashboardUrl ?: "https://musicspark.io/"
        _activePortalDistributorName.value = ms?.name ?: "MusicSpark"
        _activeSubmissionRelease.value = release
    }

    fun markPortalSessionActive(distributorName: String) {
        viewModelScope.launch {
            val match = distributorDao.getDistributorsOnce().firstOrNull {
                it.name.equals(distributorName, ignoreCase = true)
            } ?: return@launch
            distributorDao.updateDistributor(
                match.copy(
                    connectionStatus = DistributorConnectionStatus.PORTAL_ACTIVE.name,
                    lastUpdatedAt = System.currentTimeMillis()
                )
            )
            _statusMessage.value = "$distributorName dashboard session marked active, Sir."
        }
    }

    // === LABEL & ARTIST/CLIENT MANAGEMENT ===
    fun addLabel(name: String, code: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            labelDao.insertLabel(LabelEntity(name = name.trim(), code = code.trim().uppercase()))
            _statusMessage.value = "Label '${name.trim()}' added to ALPHA OMEGA BEATS, Sir."
        }
    }

    fun deleteLabel(id: Long) = viewModelScope.launch { labelDao.deleteLabel(id) }

    fun addArtistOrClient(
        stageName: String,
        legalName: String,
        roleType: String,
        labelName: String,
        contactInfo: String,
        royaltySplit: Int,
        notes: String
    ) {
        if (stageName.isBlank()) return
        viewModelScope.launch {
            artistDao.insertArtistClient(
                ArtistClientEntity(
                    stageName = stageName.trim(),
                    legalName = legalName.trim(),
                    roleType = roleType,
                    labelName = labelName.ifBlank { "ALPHA OMEGA BEATS" },
                    contactInfo = contactInfo.trim(),
                    royaltySplitPercent = royaltySplit.coerceIn(0, 100),
                    notes = notes.trim()
                )
            )
            _statusMessage.value = "$roleType '${stageName.trim()}' saved, Sir."
        }
    }

    fun deleteArtistOrClient(id: Long) = viewModelScope.launch { artistDao.deleteArtistClient(id) }

    // === MULTIPLE DISTRIBUTION CONNECTIONS ===
    fun addDistributorConnection(
        name: String,
        dashboardUrl: String,
        mode: DistributorIntegrationMode,
        accountDisplayName: String,
        notes: String
    ) {
        if (name.isBlank() || dashboardUrl.isBlank()) return
        val normalizedUrl = if (dashboardUrl.startsWith("http://") || dashboardUrl.startsWith("https://")) {
            dashboardUrl.trim()
        } else {
            "https://${dashboardUrl.trim()}"
        }
        viewModelScope.launch {
            distributorDao.insertDistributor(
                DistributorConnectionEntity(
                    name = name.trim(),
                    dashboardUrl = normalizedUrl,
                    integrationMode = mode.name,
                    isPrimary = false,
                    connectionStatus = DistributorConnectionStatus.NEEDS_LOGIN.name,
                    accountDisplayName = accountDisplayName.trim(),
                    notes = notes.trim().ifBlank { mode.requirementNote }
                )
            )
            _statusMessage.value = "Distributor '${name.trim()}' added, Sir."
        }
    }

    fun updateDistributorStatus(distributor: DistributorConnectionEntity, status: DistributorConnectionStatus) {
        viewModelScope.launch {
            distributorDao.updateDistributor(
                distributor.copy(
                    connectionStatus = status.name,
                    lastUpdatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun deleteDistributor(id: Long) = viewModelScope.launch { distributorDao.deleteDistributor(id) }

    /**
     * Verifies an authorized partner API endpoint using an in-memory session token (never stored to disk).
     */
    fun verifyPartnerApiEndpoint(distributor: DistributorConnectionEntity, sessionBearerToken: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val reqBuilder = Request.Builder().url(distributor.dashboardUrl).head()
                    if (sessionBearerToken.isNotBlank()) {
                        reqBuilder.header("Authorization", "Bearer ${sessionBearerToken.trim()}")
                    }
                    httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                        resp.code
                    }
                }
            }
            result.onSuccess { code ->
                if (code in 200..399) {
                    updateDistributorStatus(distributor, DistributorConnectionStatus.API_VERIFIED)
                    _statusMessage.value = "${distributor.name} endpoint reachable (HTTP $code), Sir."
                } else {
                    _statusMessage.value = "${distributor.name} returned HTTP $code — manual portal login or valid API key required."
                }
            }.onFailure { err ->
                _statusMessage.value = "Connection check failed for ${distributor.name}: ${err.localizedMessage}"
            }
        }
    }

    // === RELEASE DRAFT & VALIDATION (WITH DUPLICATE SUBMISSION GUARD) ===
    fun updateDraft(transform: (ReleaseDraftState) -> ReleaseDraftState) {
        _draft.value = transform(_draft.value)
    }

    fun attachMasterAudio(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val fileName = queryDisplayName(uri) ?: "MasterAudio.wav"
            _draft.value = _draft.value.copy(
                audioUri = uri.toString(),
                audioFileName = fileName
            )
            _statusMessage.value = "Master audio attached: $fileName"
        }
    }

    fun attachCoverArtwork(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val dims = inspectImageDimensions(uri)
            _draft.value = _draft.value.copy(
                artworkUri = uri.toString(),
                artworkDimensions = dims
            )
            _statusMessage.value = "Cover artwork attached ($dims)"
        }
    }

    fun validateDraft(
        draft: ReleaseDraftState = _draft.value,
        existingReleases: List<MusicReleaseEntity> = releases.value
    ): ReleaseValidationReport = validateReleaseDraft(draft, existingReleases)

    /**
     * Saves an owner-approved release record for the single selected distributor (MusicSpark by default)
     * and sets it as the active release for the MusicSpark submission helper bar.
     */
    fun approveAndPrepareRelease(onPrepared: (MusicReleaseEntity) -> Unit) {
        viewModelScope.launch {
            val d = _draft.value
            val validation = validateDraft(d, releaseDao.getReleasesOnce())
            if (!validation.isValid) {
                _statusMessage.value = validation.blockingErrors.first()
                return@launch
            }
            val now = System.currentTimeMillis()
            val entity = MusicReleaseEntity(
                title = d.title.trim(),
                artistName = d.artistName.trim(),
                clientName = d.clientName.trim(),
                labelName = d.labelName.trim(),
                distributorId = d.distributorId,
                distributorName = d.distributorName.trim(),
                isrc = d.isrc.trim().uppercase(),
                upc = d.upc.trim(),
                releaseDate = d.releaseDate.trim(),
                genre = d.genre.trim(),
                language = d.language.trim(),
                audioUri = d.audioUri,
                audioFileName = d.audioFileName,
                artworkUri = d.artworkUri,
                artworkDimensions = d.artworkDimensions,
                status = ReleaseStatus.PENDING.name,
                dspTargets = d.dspTargets.trim(),
                ownerApproved = true,
                createdAt = now,
                updatedAt = now
            )
            val id = releaseDao.insertRelease(entity)
            val saved = entity.copy(id = id)
            _activeSubmissionRelease.value = saved
            _draft.value = ReleaseDraftState(labelName = d.labelName, distributorName = d.distributorName, distributorId = d.distributorId)
            _statusMessage.value = "Approved '${saved.title}' for ${saved.distributorName}. Opening authorized dashboard, Sir."
            onPrepared(saved)
        }
    }

    fun updateReleaseStatus(release: MusicReleaseEntity, newStatus: ReleaseStatus, rejectionReason: String = "") {
        viewModelScope.launch {
            releaseDao.updateRelease(
                release.copy(
                    status = newStatus.name,
                    rejectionReason = if (newStatus == ReleaseStatus.REJECTED) rejectionReason else "",
                    updatedAt = System.currentTimeMillis()
                )
            )
            _statusMessage.value = "Updated '${release.title}' status to ${newStatus.label}, Sir."
        }
    }

    fun deleteRelease(id: Long) = viewModelScope.launch {
        releaseDao.deleteRelease(id)
        _statusMessage.value = "Release removed from local ledger."
    }

    fun copyToClipboard(label: String, value: String) {
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, value))
        _statusMessage.value = "Copied $label to clipboard, Sir."
    }

    fun generateAndShareBusinessReport(): Result<String> {
        val ctx = getApplication<Application>()
        val relList = releases.value
        val distList = distributors.value
        val clientList = artistsClients.value
        val labelList = labels.value

        val liveCount = relList.count { it.status == ReleaseStatus.LIVE.name }
        val pendingCount = relList.count { it.status == ReleaseStatus.PENDING.name || it.status == ReleaseStatus.PROCESSING.name }
        val rejectedCount = relList.count { it.status == ReleaseStatus.REJECTED.name }

        val report = buildString {
            appendLine("=== ALPHA OMEGA BEATS — DISTRIBUTION REPORT ===")
            appendLine("Generated: ${SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())}")
            appendLine("Labels: ${labelList.size} | Artists & Clients: ${clientList.size}")
            appendLine("Total Releases: ${relList.size} (Live: $liveCount, Pending/Processing: $pendingCount, Rejected: $rejectedCount)")
            appendLine()
            appendLine("-- DISTRIBUTION CONNECTIONS --")
            distList.forEach { d ->
                appendLine("• ${d.name}${if (d.isPrimary) " [PRIMARY]" else ""} — ${d.connectionStatus} (${d.dashboardUrl})")
            }
            appendLine()
            appendLine("-- CLIENT & RELEASE LEDGER --")
            if (relList.isEmpty()) {
                appendLine("No releases recorded yet.")
            } else {
                relList.forEach { r ->
                    appendLine("• ${r.title} | Artist: ${r.artistName} | Client: ${r.clientName.ifBlank { "In-House" }} | Label: ${r.labelName} | Dist: ${r.distributorName} | ISRC: ${r.isrc.ifBlank { "N/A" }} | UPC: ${r.upc.ifBlank { "N/A" }} | Status: ${r.status}")
                }
            }
        }

        return try {
            val intent = Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "ALPHA OMEGA BEATS Distribution Report")
                    putExtra(Intent.EXTRA_TEXT, report)
                },
                "Export ALPHA OMEGA BEATS Report"
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(intent)
            Result.success("Exported ALPHA OMEGA BEATS business report, Sir.")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun inspectImageDimensions(uri: Uri): String {
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            getApplication<Application>().contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
            if (opts.outWidth > 0 && opts.outHeight > 0) "${opts.outWidth}x${opts.outHeight}px" else "Attached"
        } catch (_: Exception) {
            "Attached"
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            getApplication<Application>().contentResolver
                .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
        } catch (_: Exception) {
            null
        }
    }
}

fun validateReleaseDraft(
    draft: ReleaseDraftState,
    existingReleases: List<MusicReleaseEntity>
): ReleaseValidationReport {
    val errors = mutableListOf<String>()
    val warnings = mutableListOf<String>()

    if (draft.title.isBlank()) errors += "Song title is required."
    if (draft.artistName.isBlank()) errors += "Primary artist must be selected or entered."
    if (draft.labelName.isBlank()) errors += "Label name is required."
    if (draft.distributorName.isBlank()) errors += "Select a single target distributor (e.g. MusicSpark)."

    val cleanIsrc = draft.isrc.trim().replace("-", "").uppercase()
    if (cleanIsrc.isNotBlank() && !cleanIsrc.matches(Regex("^[A-Z]{2}[A-Z0-9]{3}[0-9]{7}$"))) {
        errors += "Invalid ISRC format (expected 12 chars like IN-AOB-26-00001)."
    }
    val cleanUpc = draft.upc.trim()
    if (cleanUpc.isNotBlank() && !cleanUpc.matches(Regex("^[0-9]{12,13}$"))) {
        errors += "Invalid UPC/EAN format (expected 12 or 13 digits)."
    }
    if (draft.releaseDate.isNotBlank() && !draft.releaseDate.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) {
        errors += "Release date must be YYYY-MM-DD."
    }

    if (draft.audioUri.isBlank()) warnings += "Master audio file not yet attached (WAV/FLAC recommended)."
    if (draft.artworkUri.isBlank()) {
        warnings += "Cover artwork not yet attached (3000×3000px square recommended)."
    } else if (draft.artworkDimensions.isNotBlank() && !draft.artworkDimensions.startsWith("3000x3000")) {
        warnings += "Artwork is ${draft.artworkDimensions} — DSPs recommend 3000×3000px square JPG/PNG."
    }

    // Duplicate submission guard across ALL distributors
    var duplicateConflict: String? = null
    val dupByIsrc = if (cleanIsrc.isNotBlank()) {
        existingReleases.firstOrNull {
            it.isrc.replace("-", "").equals(cleanIsrc, ignoreCase = true)
        }
    } else null
    val dupByUpc = if (cleanUpc.isNotBlank()) {
        existingReleases.firstOrNull { it.upc.equals(cleanUpc, ignoreCase = true) }
    } else null
    val dupByTitleArtist = if (draft.title.isNotBlank() && draft.artistName.isNotBlank()) {
        existingReleases.firstOrNull {
            it.title.equals(draft.title.trim(), ignoreCase = true) &&
                it.artistName.equals(draft.artistName.trim(), ignoreCase = true)
        }
    } else null

    when {
        dupByIsrc != null -> duplicateConflict = "Duplicate ISRC detected on '${dupByIsrc.title}' (${dupByIsrc.distributorName}). Blocked to prevent duplicate delivery."
        dupByUpc != null -> duplicateConflict = "Duplicate UPC detected on '${dupByUpc.title}' (${dupByUpc.distributorName}). Blocked to prevent accidental multi-distribution."
        dupByTitleArtist != null -> duplicateConflict = "Song '${dupByTitleArtist.title}' by ${dupByTitleArtist.artistName} already exists under ${dupByTitleArtist.distributorName} (${dupByTitleArtist.status})."
    }
    if (duplicateConflict != null) {
        errors += duplicateConflict
    }

    return ReleaseValidationReport(
        isValid = errors.isEmpty(),
        blockingErrors = errors,
        warnings = warnings,
        duplicateConflict = duplicateConflict
    )
}

