package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.service.DeviceTelemetry
import com.example.service.VoiceEngineState
import com.example.ui.theme.HudEmerald
import com.example.ui.theme.JarvisNeonCard
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonPurpleGlow
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.VisualScanAnalysis

@Composable
fun ScanScreen(
    telemetry: DeviceTelemetry,
    voiceState: VoiceEngineState,
    scannedBitmap: Bitmap?,
    scanAnalysis: VisualScanAnalysis?,
    onAnalyzeBitmap: (Bitmap) -> Unit,
    onAnalyzeImageUri: (Uri) -> Unit,
    onSaveScanToMemory: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onAnalyzeImageUri(uri)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) onAnalyzeBitmap(bitmap)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraLauncher.launch(null)
        } else {
            onShowMessage("Camera permission denied. You can still pick a photo with zero permissions, Sir.")
        }
    }

    val infinite = rememberInfiniteTransition(label = "radar_sweep")
    val sweepAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar_angle"
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "JARVIS VISUAL & SYSTEM SCAN",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = "On-device image analyzer (zero-permission Photo Picker or Camera) + real hardware diagnostics",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            // Visual Scanner Card
            item {
                JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = NeonCyan)
                        Text("VISUAL COLOR & EXPOSURE SCANNER", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) cameraLauncher.launch(null)
                                else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("scan_camera_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = NavyVoid)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Camera Scan", color = NavyVoid)
                        }
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("scan_gallery_button")
                        ) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = NeonPurpleGlow)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Photo Picker", color = TextPrimary)
                        }
                    }

                    if (scannedBitmap != null && scanAnalysis != null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Image(
                            bitmap = scannedBitmap.asImageBitmap(),
                            contentDescription = "Scanned image preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, NeonCyan.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = scanAnalysis.summaryText,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Sampled Palette:", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            scanAnalysis.dominantColors.forEach { c ->
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                        .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { onSaveScanToMemory(scanAnalysis.summaryText) },
                            modifier = Modifier.testTag("scan_save_memory_button")
                        ) {
                            Icon(Icons.Filled.BookmarkAdd, contentDescription = null, tint = NeonCyan)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Scan Report to Memories", color = TextPrimary)
                        }
                    }
                }
            }

            // Live Device System Diagnostic Radar
            item {
                JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Radar, contentDescription = null, tint = NeonPurpleGlow)
                            Text("LIVE HARDWARE TELEMETRY SCAN", style = MaterialTheme.typography.labelMedium, color = NeonPurpleGlow)
                        }
                        Text("ACTIVE", style = MaterialTheme.typography.labelSmall, color = HudEmerald)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Animated Holographic Radar Canvas
                        Canvas(modifier = Modifier.size(96.dp)) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val r = size.minDimension / 2f - 4f
                            drawCircle(NeonCyan.copy(alpha = 0.25f), radius = r, center = center, style = Stroke(2f))
                            drawCircle(NeonPurple.copy(alpha = 0.25f), radius = r * 0.65f, center = center, style = Stroke(1.5f))
                            drawCircle(NeonCyan.copy(alpha = 0.25f), radius = r * 0.32f, center = center, style = Stroke(1.5f))
                            rotate(sweepAngle, pivot = center) {
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        listOf(Color.Transparent, NeonCyan.copy(alpha = 0.65f), Color.Transparent)
                                    ),
                                    startAngle = 0f,
                                    sweepAngle = 70f,
                                    useCenter = true
                                )
                            }
                            drawCircle(HudEmerald, radius = 4.dp.toPx(), center = center)
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            DiagnosticRow("Device", telemetry.deviceModel)
                            DiagnosticRow("OS", telemetry.androidVersion)
                            DiagnosticRow(
                                "Battery",
                                "${telemetry.batteryPercent}% • ${telemetry.batteryHealth} (${"%.1f".format(telemetry.batteryTempC)}°C)"
                            )
                            DiagnosticRow(
                                "RAM Free",
                                "${"%.1f".format(telemetry.availableRamGb)} / ${"%.1f".format(telemetry.totalRamGb)} GB"
                            )
                            DiagnosticRow(
                                "Storage Free",
                                "${"%.1f".format(telemetry.availableStorageGb)} / ${"%.1f".format(telemetry.totalStorageGb)} GB"
                            )
                            DiagnosticRow(
                                "Speech / TTS",
                                "${if (voiceState.isSpeechAvailable) "ASR Ready" else "ASR N/A"} • ${if (voiceState.isTtsReady) "TTS Ready" else "Loading"}"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(text = value, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
    }
}
