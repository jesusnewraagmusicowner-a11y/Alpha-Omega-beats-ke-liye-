package com.example.service

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class SocialDraft(
    val caption: String,
    val description: String,
    val hashtags: List<String>
)

data class YouTubeDraft(
    val title: String,
    val description: String,
    val tags: List<String>
)

data class YouTubeUploadResult(
    val videoId: String,
    val statusMessage: String
)

class SocialAndYouTubeService(private val context: Context) {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(180, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    fun isPackageInstalled(packageName: String): Boolean {
        return try {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun generateSocialDraft(topic: String, platform: String, isHindi: Boolean): SocialDraft {
        val cleanTopic = topic.trim().ifBlank { if (isHindi) "नया क्रिएटिव अपडेट" else "Daily Tech & Lifestyle" }
        return if (isHindi) {
            SocialDraft(
                caption = "✨ $cleanTopic — भविष्य की सोच और क्रिएटिविटी का नया अंदाज़! आपको कैसा लगा, कमेंट में ज़रूर बताएं।",
                description = "$platform के लिए तैयार किया गया खास वीडियो/रील: $cleanTopic। लाइक, शेयर और फॉलो करना न भूलें!",
                hashtags = listOf("#JarvisAI", "#TrendingIndia", "#ReelsIndia", "#CreatorLife", "#HindiContent", "#TechAndStyle")
            )
        } else {
            SocialDraft(
                caption = "Elevating the vibe with $cleanTopic. Crafted for high-impact storytelling — drop your thoughts below!",
                description = "Featured $platform release: $cleanTopic. Save this for inspiration and share with someone who builds boldly.",
                hashtags = listOf("#Reels", "#CreatorStudio", "#Trending", "#Innovation", "#ViralVideo", "#DailyCreation")
            )
        }
    }

    fun generateYouTubeMetadata(topic: String, isHindi: Boolean): YouTubeDraft {
        val cleanTopic = topic.trim().ifBlank { if (isHindi) "JARVIS AI व्लॉग" else "Smart Workflow Guide" }
        return if (isHindi) {
            YouTubeDraft(
                title = "$cleanTopic | पूरा गाइड और प्रो टिप्स (2026)",
                description = "नमस्कार दोस्तों!\n\nइस वीडियो में हम $cleanTopic के बारे में विस्तार से जानेंगे।\n\nटाइमस्टैम्प्स:\n00:00 परिचय\n01:00 मुख्य बिंदु\n03:00 निष्कर्ष\n\nअगर वीडियो पसंद आए तो Like और Subscribe ज़रूर करें!",
                tags = listOf(cleanTopic, "Hindi Tutorial", "Tech India", "Creator Guide", "2026")
            )
        } else {
            YouTubeDraft(
                title = "$cleanTopic — Complete Walkthrough & Pro Tips",
                description = "Welcome back!\n\nIn this video, we break down $cleanTopic step-by-step so you can get real results quickly.\n\nChapters:\n00:00 Intro\n00:45 Deep Dive\n03:00 Key Takeaways\n\nSubscribe for more high-signal videos every week.",
                tags = listOf(cleanTopic, "tutorial", "guide", "productivity", "creator")
            )
        }
    }

    fun copyTextToClipboard(label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun shareMediaToApp(
        mediaUri: Uri?,
        mimeType: String,
        captionText: String,
        targetPackage: String?,
        chooserTitle: String
    ): Result<String> {
        return try {
            copyTextToClipboard("JARVIS Caption", captionText)
            val baseIntent = Intent(Intent.ACTION_SEND).apply {
                if (mediaUri != null) {
                    type = mimeType
                    putExtra(Intent.EXTRA_STREAM, mediaUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } else {
                    type = "text/plain"
                }
                putExtra(Intent.EXTRA_TEXT, captionText)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            if (!targetPackage.isNullOrBlank() && isPackageInstalled(targetPackage)) {
                baseIntent.setPackage(targetPackage)
                context.startActivity(baseIntent)
                Result.success("Caption copied to clipboard & launched target app composer, Sir.")
            } else {
                val chooser = Intent.createChooser(baseIntent, chooserTitle).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
                Result.success("Caption copied to clipboard & opened Android Share Sheet, Sir.")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Validates an official Meta Graph API session token in memory (never stored on disk).
     */
    suspend fun verifyMetaGraphToken(sessionAccessToken: String): Result<String> = withContext(Dispatchers.IO) {
        val token = sessionAccessToken.trim()
        if (token.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Enter a session Meta Graph API token to verify eligibility."))
        }
        try {
            val request = Request.Builder()
                .url("https://graph.facebook.com/v21.0/me?fields=id,name")
                .header("Authorization", "Bearer $token")
                .get()
                .build()
            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    val name = JSONObject(body).optString("name", "Verified Meta Account")
                    Result.success("Meta Graph API connected in memory for: $name")
                } else {
                    val errMsg = runCatching {
                        JSONObject(body).optJSONObject("error")?.optString("message")
                    }.getOrNull() ?: "HTTP ${response.code}"
                    Result.failure(IllegalStateException("Meta Graph API check failed: $errMsg"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Performs a real YouTube Data API v3 resumable video upload using an in-memory OAuth 2.0
     * access token (never persisted to disk or logged) with real streaming byte progress.
     */
    suspend fun uploadVideoToYouTube(
        videoUri: Uri,
        title: String,
        description: String,
        tags: List<String>,
        privacyStatus: String,
        sessionOAuthAccessToken: String,
        onProgress: (Float, String) -> Unit
    ): Result<YouTubeUploadResult> = withContext(Dispatchers.IO) {
        val token = sessionOAuthAccessToken.trim()
        if (token.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("Google OAuth access token with youtube.upload scope is required for direct API upload. Use 'Share to YouTube' for free manual upload.")
            )
        }
        try {
            onProgress(0.05f, "Initializing YouTube resumable upload session...")
            val mimeType = context.contentResolver.getType(videoUri) ?: "video/mp4"
            val fileSize = context.contentResolver.openAssetFileDescriptor(videoUri, "r")?.use { it.length } ?: -1L
            if (fileSize <= 0L) {
                return@withContext Result.failure(IllegalStateException("Unable to determine selected video file size."))
            }

            val metadataJson = JSONObject().apply {
                put("snippet", JSONObject().apply {
                    put("title", title.ifBlank { "JARVIS AI Upload" })
                    put("description", description)
                    put("tags", JSONArray(tags.filter { it.isNotBlank() }))
                    put("categoryId", "22")
                })
                put("status", JSONObject().apply {
                    put("privacyStatus", privacyStatus.lowercase())
                })
            }

            val initRequest = Request.Builder()
                .url("https://www.googleapis.com/upload/youtube/v3/videos?uploadType=resumable&part=snippet,status")
                .header("Authorization", "Bearer $token")
                .header("X-Upload-Content-Length", fileSize.toString())
                .header("X-Upload-Content-Type", mimeType)
                .post(metadataJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            val uploadUrl = httpClient.newCall(initRequest).execute().use { initResp ->
                if (!initResp.isSuccessful) {
                    val err = initResp.body?.string().orEmpty().take(240)
                    return@withContext Result.failure(
                        IllegalStateException("YouTube API rejected session (HTTP ${initResp.code}): $err")
                    )
                }
                initResp.header("Location")
                    ?: return@withContext Result.failure(IllegalStateException("Missing resumable upload Location header."))
            }

            onProgress(0.12f, "Uploading video stream to YouTube...")

            val streamingBody = object : RequestBody() {
                override fun contentType() = mimeType.toMediaType()
                override fun contentLength(): Long = fileSize
                override fun writeTo(sink: BufferedSink) {
                    context.contentResolver.openInputStream(videoUri)?.use { input ->
                        val buffer = ByteArray(64 * 1024)
                        var uploaded = 0L
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            sink.write(buffer, 0, read)
                            uploaded += read
                            val fraction = 0.12f + (uploaded.toFloat() / fileSize.toFloat()) * 0.85f
                            onProgress(fraction.coerceIn(0.12f, 0.97f), "Uploading ${(fraction * 100).toInt()}%...")
                        }
                    } ?: throw IllegalStateException("Cannot read selected video stream.")
                }
            }

            val uploadReq = Request.Builder()
                .url(uploadUrl)
                .header("Authorization", "Bearer $token")
                .put(streamingBody)
                .build()

            httpClient.newCall(uploadReq).execute().use { uploadResp ->
                val body = uploadResp.body?.string().orEmpty()
                if (!uploadResp.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("YouTube upload failed (HTTP ${uploadResp.code}): ${body.take(220)}")
                    )
                }
                val videoId = runCatching { JSONObject(body).optString("id", "published") }.getOrDefault("published")
                onProgress(1f, "Published to YouTube (ID: $videoId)")
                Result.success(
                    YouTubeUploadResult(
                        videoId = videoId,
                        statusMessage = "Uploaded successfully to YouTube (Video ID: $videoId), Sir."
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
