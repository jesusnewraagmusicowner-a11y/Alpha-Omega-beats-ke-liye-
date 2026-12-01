package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class ReleaseStatus(val label: String) {
    DRAFT("Draft"),
    PENDING("Pending"),
    PROCESSING("Processing"),
    LIVE("Live"),
    REJECTED("Rejected")
}

enum class DistributorIntegrationMode(val label: String, val requirementNote: String) {
    WEB_PORTAL_MANUAL(
        "Official Web Dashboard",
        "Manual secure login inside JARVIS WebView or browser (no public REST API; respects 2FA & CAPTCHA)."
    ),
    OFFICIAL_REST_API(
        "Authorized Partner API",
        "Requires approved partner API endpoint and in-memory session token (never stored on disk)."
    ),
    DDEX_PACKAGE_EXPORT(
        "Metadata Package Export",
        "Exports validated release metadata package for authorized delivery ingestion."
    )
}

enum class DistributorConnectionStatus(val label: String) {
    NOT_CONNECTED("Not Connected"),
    PORTAL_ACTIVE("Dashboard Session Active"),
    API_VERIFIED("API Connected"),
    NEEDS_LOGIN("Login Required")
}

@Entity(tableName = "aob_labels")
data class LabelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val code: String = "",
    val ownerName: String = "ALPHA OMEGA BEATS",
    val isPrimary: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "aob_artists_clients")
data class ArtistClientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val stageName: String,
    val legalName: String = "",
    val roleType: String = "Artist", // "Artist", "Client", "Producer"
    val labelName: String = "ALPHA OMEGA BEATS",
    val contactInfo: String = "",
    val royaltySplitPercent: Int = 50,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "aob_distributors")
data class DistributorConnectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val dashboardUrl: String,
    val integrationMode: String = DistributorIntegrationMode.WEB_PORTAL_MANUAL.name,
    val isPrimary: Boolean = false,
    val connectionStatus: String = DistributorConnectionStatus.NOT_CONNECTED.name,
    val accountDisplayName: String = "",
    val notes: String = "",
    val lastUpdatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "aob_releases")
data class MusicReleaseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val artistName: String,
    val clientName: String = "",
    val labelName: String = "ALPHA OMEGA BEATS",
    val distributorId: Long = 0,
    val distributorName: String = "MusicSpark",
    val isrc: String = "",
    val upc: String = "",
    val releaseDate: String = "",
    val genre: String = "Hip-Hop / Pop",
    val language: String = "Hindi / English",
    val audioUri: String = "",
    val audioFileName: String = "",
    val artworkUri: String = "",
    val artworkDimensions: String = "",
    val status: String = ReleaseStatus.DRAFT.name,
    val dspTargets: String = "Spotify, Apple Music, YouTube Music, JioSaavn, Wynk, Instagram",
    val rejectionReason: String = "",
    val ownerApproved: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
