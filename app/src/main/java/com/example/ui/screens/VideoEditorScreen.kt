package com.example.ui.screens

import android.net.Uri
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.service.SocialAndYouTubeService
import com.example.service.VideoAspectRatio
import com.example.service.VideoTransition
import com.example.ui.theme.HudCoral
import com.example.ui.theme.HudEmerald
import com.example.ui.theme.JarvisNeonCard
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonPurpleGlow
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.VideoEditorUiState

@Composable
fun VideoEditorScreen(
    state: VideoEditorUiState,
    shareService: SocialAndYouTubeService,
    onBack: () -> Unit,
    onImportClips: (List<Uri>) -> Unit,
    onRemoveClip: (Uri) -> Unit,
    onUpdateTrim: (Long, Long) -> Unit,
    onSelectAspect: (VideoAspectRatio) -> Unit,
    onUpdateOverlayAndSubtitle: (String, String) -> Unit,
    onSelectTransition: (VideoTransition) -> Unit,
    onSelectMusic: (Uri?, String?) -> Unit,
    onExportVideo: () -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val multiVideoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        if (uris.isNotEmpty()) onImportClips(uris)
    }

    val musicPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onSelectMusic(uri, uri.lastPathSegment ?: "Background Track")
        }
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
                        Text("AI VIDEO EDITOR • 1080P", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text("On-device MediaExtractor, MediaMuxer & H.264 Canvas Export", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }

            // Video Preview Stage with Live Aspect Ratio & Overlays
            item {
                JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
                    val primaryClip = state.clips.firstOrNull()
                    if (primaryClip == null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Filled.MovieCreation, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(44.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Import 1 to 5 video clips to trim, merge & edit", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    multiVideoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                                modifier = Modifier.testTag("editor_import_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, tint = NavyVoid)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Import Videos (Photo Picker)", color = NavyVoid)
                            }
                        }
                    } else {
                        var isPreviewPlaying by remember(primaryClip.uri) { mutableStateOf(true) }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.Black),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .aspectRatio(state.aspectRatio.ratio, matchHeightConstraintsFirst = true)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.5.dp, NeonCyan, RoundedCornerShape(10.dp))
                            ) {
                                AndroidView(
                                    factory = { ctx ->
                                        VideoView(ctx).apply {
                                            setVideoURI(primaryClip.uri)
                                            setOnPreparedListener { mp ->
                                                mp.isLooping = true
                                                if (isPreviewPlaying) start()
                                            }
                                        }
                                    },
                                    update = { vv ->
                                        if (vv.tag != primaryClip.uri) {
                                            vv.tag = primaryClip.uri
                                            vv.setVideoURI(primaryClip.uri)
                                            if (isPreviewPlaying) vv.start()
                                        } else {
                                            if (isPreviewPlaying && !vv.isPlaying) vv.start()
                                            else if (!isPreviewPlaying && vv.isPlaying) vv.pause()
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )

                                IconButton(
                                    onClick = { isPreviewPlaying = !isPreviewPlaying },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(NavyVoid.copy(alpha = 0.72f))
                                        .testTag("editor_preview_play_pause_button")
                                ) {
                                    Icon(
                                        imageVector = if (isPreviewPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = if (isPreviewPlaying) "Pause preview" else "Play preview",
                                        tint = NeonCyan
                                    )
                                }

                                if (state.overlayText.isNotBlank()) {
                                    Text(
                                        text = state.overlayText,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .padding(top = 12.dp, start = 8.dp, end = 8.dp)
                                    )
                                }
                                if (state.subtitleText.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(bottom = 12.dp, start = 8.dp, end = 8.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(NavyVoid.copy(alpha = 0.78f))
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = state.subtitleText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NeonCyan
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("MERGE QUEUE (${state.clips.size} clip(s))", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                            OutlinedButton(
                                onClick = {
                                    multiVideoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                }
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, tint = NeonCyan)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Clip", color = TextPrimary)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        state.clips.forEach { clip ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${clip.displayName} (${clip.durationMs / 1000}s • ${clip.width}x${clip.height})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onRemoveClip(clip.uri) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove clip", tint = HudCoral, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Aspect Ratio, Trim & Transition Controls
            item {
                JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("FORMAT & ASPECT RATIO (1080P)", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VideoAspectRatio.entries.forEach { ratio ->
                            val sel = state.aspectRatio == ratio
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (sel) Brush.horizontalGradient(listOf(NeonCyan, NeonPurple))
                                        else Brush.horizontalGradient(listOf(NavyDeep, NavyDeep))
                                    )
                                    .border(1.dp, if (sel) NeonCyan else TextMuted.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                    .clickable { onSelectAspect(ratio) }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(ratio.label, style = MaterialTheme.typography.labelSmall, color = if (sel) NavyVoid else TextPrimary)
                            }
                        }
                    }

                    val maxDur = (state.clips.firstOrNull()?.durationMs ?: 10_000L).coerceAtLeast(1000L)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "TRIM RANGE: ${state.trimStartMs / 1000}s — ${state.trimEndMs / 1000}s",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonPurpleGlow
                    )
                    RangeSlider(
                        value = state.trimStartMs.toFloat().coerceIn(0f, maxDur.toFloat())..state.trimEndMs.toFloat().coerceIn(0f, maxDur.toFloat()),
                        onValueChange = { range ->
                            onUpdateTrim(range.start.toLong(), range.endInclusive.toLong())
                        },
                        valueRange = 0f..maxDur.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = NeonCyan,
                            activeTrackColor = NeonCyan
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("TRANSITIONS", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VideoTransition.entries.forEach { tr ->
                            val sel = state.transition == tr
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (sel) NeonPurple else NavyDeep)
                                    .border(1.dp, if (sel) NeonCyan else TextMuted.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                                    .clickable { onSelectTransition(tr) }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(tr.label, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                        }
                    }
                }
            }

            // Music, Text & Subtitles
            item {
                JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("MUSIC, TEXT OVERLAY & SUBTITLES", style = MaterialTheme.typography.labelMedium, color = NeonPurpleGlow)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = state.overlayText,
                        onValueChange = { onUpdateOverlayAndSubtitle(it, state.subtitleText) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Top Title Text Overlay", color = TextSecondary) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonCyan, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = state.subtitleText,
                        onValueChange = { onUpdateOverlayAndSubtitle(state.overlayText, it) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Bottom Subtitle Caption (EN / हिंदी)", color = TextSecondary) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonCyan, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(onClick = { musicPicker.launch(arrayOf("audio/*")) }) {
                            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = NeonCyan)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(state.backgroundMusicName ?: "Add Background Music", color = TextPrimary)
                        }
                        if (state.backgroundMusicUri != null) {
                            IconButton(onClick = { onSelectMusic(null, null) }) {
                                Icon(Icons.Filled.Close, contentDescription = "Remove music", tint = HudCoral)
                            }
                        }
                    }
                }
            }

            // 1080p Export Engine Controls
            item {
                JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onExportVideo,
                        enabled = !state.isExporting && state.clips.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("editor_export_1080p_button")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, tint = NavyVoid)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (state.isExporting) "EXPORTING 1080P MP4..." else "EXPORT 1080P VIDEO TO GALLERY",
                            color = NavyVoid,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    if (state.isExporting || state.exportProgress > 0f) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { state.exportProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            color = HudEmerald,
                            trackColor = NavyDeep
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(state.exportStage, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }

                    state.error?.let { err ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(err, style = MaterialTheme.typography.bodySmall, color = HudCoral)
                    }

                    state.exportResult?.let { res ->
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Saved: ${res.displayName} (${res.resolutionLabel})", style = MaterialTheme.typography.labelMedium, color = HudEmerald)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                val r = shareService.shareMediaToApp(
                                    mediaUri = res.outputUri,
                                    mimeType = "video/mp4",
                                    captionText = "Edited with JARVIS AI 1080p Video Editor",
                                    targetPackage = null,
                                    chooserTitle = "Share Exported 1080p Video"
                                )
                                onFeedback(r.fold({ it }, { it.localizedMessage ?: "Share error" }))
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, tint = NeonCyan)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share Exported 1080p Video", color = NeonCyan)
                        }
                    }
                }
            }
        }
    }
}
