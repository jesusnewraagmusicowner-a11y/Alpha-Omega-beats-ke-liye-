package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.service.SocialAndYouTubeService
import com.example.ui.theme.HudAmber
import com.example.ui.theme.HudEmerald
import com.example.ui.theme.JarvisNeonCard
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonPurpleGlow
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.YouTubeUploadUiState

@Composable
fun YouTubeStudioScreen(
    service: SocialAndYouTubeService,
    state: YouTubeUploadUiState,
    onBack: () -> Unit,
    onPickVideo: (Uri?) -> Unit,
    onPickThumbnail: (Uri?) -> Unit,
    onUpdateFields: (title: String, description: String, tags: String, privacy: String) -> Unit,
    onGenerateDraft: (topic: String, isHindi: Boolean) -> Unit,
    onDirectApiUpload: (sessionOAuthToken: String) -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var topicInput by remember { mutableStateOf("") }
    var sessionOAuthToken by remember { mutableStateOf("") }
    var confirmAction by remember { mutableStateOf<String?>(null) }

    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onPickVideo(uri) }

    val thumbPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onPickThumbnail(uri) }

    confirmAction?.let { actionType ->
        AlertDialog(
            onDismissRequest = { confirmAction = null },
            containerColor = NavySurface,
            title = { Text("Confirm YouTube Publishing", color = TextPrimary) },
            text = {
                Text(
                    "Sir, confirm proceeding with:\nTitle: ${state.title.ifBlank { "Untitled Video" }}\nPrivacy: ${state.privacy}\nMode: $actionType",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmAction = null
                    if (actionType == "YouTube Data API v3 Upload") {
                        onDirectApiUpload(sessionOAuthToken)
                    } else {
                        val metadataSummary = "${state.title}\n\n${state.description}\n\nTags: ${state.tagsText}"
                        val res = service.shareMediaToApp(
                            mediaUri = state.videoUri,
                            mimeType = "video/*",
                            captionText = metadataSummary,
                            targetPackage = "com.google.android.youtube",
                            chooserTitle = "Upload to YouTube"
                        )
                        onFeedback(res.fold({ it }, { it.localizedMessage ?: "Share failed" }))
                    }
                }) { Text("Confirm", color = HudEmerald) }
            },
            dismissButton = {
                TextButton(onClick = { confirmAction = null }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = NeonCyan)
                    }
                    Column {
                        Text("YOUTUBE STUDIO ASSISTANT", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text("Video metadata, thumbnail, upload progress & confirmed publish", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }

            // Video & Thumbnail Picker
            item {
                JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("VIDEO & THUMBNAIL ASSETS", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("yt_pick_video_button")
                        ) {
                            Icon(Icons.Filled.VideoLibrary, contentDescription = null, tint = NavyVoid)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Select Video", color = NavyVoid)
                        }
                        OutlinedButton(
                            onClick = { thumbPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("yt_pick_thumb_button")
                        ) {
                            Icon(Icons.Filled.Image, contentDescription = null, tint = NeonPurpleGlow)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Thumbnail", color = TextPrimary)
                        }
                    }

                    if (state.videoUri != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Attached Video: ${state.videoUri.lastPathSegment ?: "Ready"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = HudEmerald
                        )
                    }
                    if (state.thumbnailUri != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        AsyncImage(
                            model = state.thumbnailUri,
                            contentDescription = "Selected YouTube thumbnail",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        )
                    }
                }
            }

            // Metadata Composer & Generator
            item {
                JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("TITLE, DESCRIPTION, TAGS & PRIVACY", style = MaterialTheme.typography.labelMedium, color = NeonPurpleGlow)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = topicInput,
                            onValueChange = { topicInput = it },
                            modifier = Modifier.weight(1f),
                            label = { Text("Topic to Auto-Draft", color = TextSecondary) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonCyan, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                        )
                        Button(
                            onClick = { onGenerateDraft(topicInput, false) },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                            modifier = Modifier.testTag("yt_draft_en_button")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = "Draft English", tint = TextPrimary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("EN", color = TextPrimary)
                        }
                        OutlinedButton(
                            onClick = { onGenerateDraft(topicInput, true) },
                            modifier = Modifier.testTag("yt_draft_hi_button")
                        ) {
                            Text("हिंदी", color = NeonCyan)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = state.title,
                        onValueChange = { onUpdateFields(it, state.description, state.tagsText, state.privacy) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Video Title", color = TextSecondary) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonCyan, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = state.description,
                        onValueChange = { onUpdateFields(state.title, it, state.tagsText, state.privacy) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Description", color = TextSecondary) },
                        minLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonCyan, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = state.tagsText,
                        onValueChange = { onUpdateFields(state.title, state.description, it, state.privacy) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Tags (comma-separated)", color = TextSecondary) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonCyan, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Privacy", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Private", "Unlisted", "Public").forEach { mode ->
                            val sel = state.privacy.equals(mode, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (sel) Brush.horizontalGradient(listOf(NeonCyan, NeonPurple))
                                        else Brush.horizontalGradient(listOf(NavyDeep, NavyDeep))
                                    )
                                    .border(1.dp, if (sel) NeonCyan else TextMuted.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                    .clickable { onUpdateFields(state.title, state.description, state.tagsText, mode) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(mode, style = MaterialTheme.typography.labelLarge, color = if (sel) NavyVoid else TextPrimary)
                            }
                        }
                    }
                }
            }

            // Publishing, Progress & OAuth Transparency
            item {
                JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = null, tint = HudAmber)
                        Text("YOUTUBE DATA API & OAUTH SECURITY", style = MaterialTheme.typography.labelMedium, color = HudAmber)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Direct YouTube Data API v3 upload requires a verified Google OAuth 2.0 access token (youtube.upload scope). JARVIS never stores passwords or writes access tokens to disk. You can also publish immediately via the official YouTube app share button below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = sessionOAuthToken,
                        onValueChange = { sessionOAuthToken = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("In-Memory OAuth 2.0 Token (optional, never saved)", color = TextSecondary) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonCyan, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                    if (sessionOAuthToken.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        TextButton(
                            onClick = {
                                sessionOAuthToken = ""
                                onFeedback("In-memory YouTube OAuth token cleared, Sir.")
                            }
                        ) {
                            Text("Clear Session Token", color = HudAmber)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Status: ${state.statusText}", style = MaterialTheme.typography.bodySmall, color = NeonCyan)
                    if (state.videoUri == null) {
                        Text(
                            text = "Select a video above to enable Share to YouTube or API Upload, Sir.",
                            style = MaterialTheme.typography.labelSmall,
                            color = HudAmber
                        )
                    }
                    if (state.isUploading || state.uploadProgress > 0f) {
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { state.uploadProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            color = HudEmerald,
                            trackColor = NavyDeep
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { confirmAction = "Official YouTube App Share" },
                            enabled = !state.isUploading && state.videoUri != null,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("yt_share_button")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, tint = NavyVoid)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share to YouTube", color = NavyVoid)
                        }
                        OutlinedButton(
                            onClick = { confirmAction = "YouTube Data API v3 Upload" },
                            enabled = !state.isUploading && state.videoUri != null && sessionOAuthToken.isNotBlank(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null, tint = HudAmber)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("API Upload", color = TextPrimary)
                        }
                    }
                }
            }
        }
    }
}
