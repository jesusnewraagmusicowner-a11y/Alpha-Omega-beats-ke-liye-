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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.service.SocialDraft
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

@Composable
fun SocialStudioScreen(
    service: SocialAndYouTubeService,
    mediaUri: Uri?,
    mediaIsVideo: Boolean,
    topic: String,
    draft: SocialDraft,
    metaCheckStatus: String?,
    isHindiPreferred: Boolean,
    onBack: () -> Unit,
    onMediaSelected: (Uri?, Boolean) -> Unit,
    onTopicChange: (String) -> Unit,
    onGenerateDraft: (platform: String, isHindi: Boolean) -> Unit,
    onUpdateDraft: (caption: String, description: String, hashtagsLine: String) -> Unit,
    onVerifyMetaToken: (String) -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var platform by remember { mutableStateOf("Instagram Reels") }
    var captionText by remember(draft.caption) { mutableStateOf(draft.caption) }
    var descText by remember(draft.description) { mutableStateOf(draft.description) }
    var hashtagsText by remember(draft.hashtags) { mutableStateOf(draft.hashtags.joinToString(" ")) }
    var metaSessionToken by remember { mutableStateOf("") }
    var confirmShareTarget by remember { mutableStateOf<Pair<String, String?>?>(null) }

    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onMediaSelected(uri, true) }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onMediaSelected(uri, false) }

    confirmShareTarget?.let { (label, pkg) ->
        val fullPost = buildString {
            if (captionText.isNotBlank()) appendLine(captionText.trim())
            if (descText.isNotBlank()) appendLine("\n${descText.trim()}")
            if (hashtagsText.isNotBlank()) appendLine("\n${hashtagsText.trim()}")
        }.trim()

        AlertDialog(
            onDismissRequest = { confirmShareTarget = null },
            containerColor = NavySurface,
            title = { Text("Confirm Publishing to $label", color = TextPrimary) },
            text = {
                Text(
                    "Sir, JARVIS will copy your caption & hashtags to clipboard and open $label with your selected media. Proceed?",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmShareTarget = null
                    val res = service.shareMediaToApp(
                        mediaUri = mediaUri,
                        mimeType = if (mediaIsVideo) "video/*" else "image/*",
                        captionText = fullPost.ifBlank { "Created with JARVIS AI" },
                        targetPackage = pkg,
                        chooserTitle = "Share to $label"
                    )
                    onFeedback(res.fold({ it }, { it.localizedMessage ?: "Share failed" }))
                }) { Text("Confirm & Share", color = HudEmerald) }
            },
            dismissButton = {
                TextButton(onClick = { confirmShareTarget = null }) { Text("Cancel", color = TextSecondary) }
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
                        Text("INSTAGRAM & FACEBOOK STUDIO", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text("Prepare Reels, captions, hashtags & preview before publishing", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }

            // Platform Switcher & Media Picker
            item {
                JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Instagram Reels", "Facebook Video").forEach { item ->
                            val sel = platform == item
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (sel) Brush.horizontalGradient(listOf(NeonPurple, NeonCyan))
                                        else Brush.horizontalGradient(listOf(NavyDeep, NavyDeep))
                                    )
                                    .border(1.dp, if (sel) NeonCyan else TextMuted.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                    .clickable { platform = item }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(item, style = MaterialTheme.typography.labelLarge, color = if (sel) NavyVoid else TextPrimary)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("social_pick_video_button")
                        ) {
                            Icon(Icons.Filled.VideoLibrary, contentDescription = null, tint = NavyVoid)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pick Reel Video", color = NavyVoid)
                        }
                        OutlinedButton(
                            onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = NeonPurpleGlow)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pick Photo", color = TextPrimary)
                        }
                    }

                    if (mediaUri != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        if (!mediaIsVideo) {
                            AsyncImage(
                                model = mediaUri,
                                contentDescription = "Selected post media preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        } else {
                            Text(
                                text = "Reel Video Attached: ${mediaUri.lastPathSegment ?: "Selected Video"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = HudEmerald
                            )
                        }
                    }
                }
            }

            // Caption, Description & Hashtag Generator
            item {
                JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("CAPTION & HASHTAG GENERATOR", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = topic,
                        onValueChange = onTopicChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Video / Reel Topic (English or हिंदी)", color = TextSecondary) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onGenerateDraft(platform, false) },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("social_generate_en_button")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = TextPrimary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Generate EN", color = TextPrimary)
                        }
                        OutlinedButton(
                            onClick = { onGenerateDraft(platform, true) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("हिंदी कैप्शन", color = NeonCyan)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = captionText,
                        onValueChange = {
                            captionText = it
                            onUpdateDraft(it, descText, hashtagsText)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Caption", color = TextSecondary) },
                        minLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonCyan, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = descText,
                        onValueChange = {
                            descText = it
                            onUpdateDraft(captionText, it, hashtagsText)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Description", color = TextSecondary) },
                        minLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonCyan, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = hashtagsText,
                        onValueChange = {
                            hashtagsText = it
                            onUpdateDraft(captionText, descText, it)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Hashtags", color = TextSecondary) },
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonCyan, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                }
            }

            // Preview & Confirmed Manual Share Actions
            item {
                JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("POST PREVIEW & CONFIRMED PUBLISH", style = MaterialTheme.typography.labelMedium, color = HudEmerald)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = captionText.ifBlank { "Generate or type a caption above to preview your post, Sir." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    if (hashtagsText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(hashtagsText, style = MaterialTheme.typography.bodySmall, color = NeonCyan)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { confirmShareTarget = "Instagram" to "com.instagram.android" },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("social_share_instagram_button")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, tint = TextPrimary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Instagram", color = TextPrimary)
                        }
                        Button(
                            onClick = { confirmShareTarget = "Facebook" to "com.facebook.katana" },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("social_share_facebook_button")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, tint = NavyVoid)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Facebook", color = NavyVoid)
                        }
                    }
                }
            }

            // Official Meta Graph API Eligibility Notice (Session-only, Zero Stored Tokens)
            item {
                JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = null, tint = HudAmber)
                        Text("META GRAPH API REQUIREMENT", style = MaterialTheme.typography.labelMedium, color = HudAmber)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Direct automated Reel/Video publishing via Meta Graph API requires an approved Meta Business/Creator App and Instagram Professional account. Tokens entered below are verified in memory only and never saved to disk.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = metaSessionToken,
                        onValueChange = { metaSessionToken = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Optional Session Meta Token (never stored)", color = TextSecondary) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonCyan, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onVerifyMetaToken(metaSessionToken) }) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = NeonCyan)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Verify Token", color = NeonCyan)
                        }
                        if (metaSessionToken.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    metaSessionToken = ""
                                    onFeedback("In-memory Meta token cleared, Sir.")
                                }
                            ) {
                                Text("Clear Token", color = HudAmber)
                            }
                        }
                    }
                    if (!metaCheckStatus.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(metaCheckStatus, style = MaterialTheme.typography.bodySmall, color = HudEmerald)
                    }
                }
            }
        }
    }
}
