package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.R
import com.example.data.local.AppLanguage
import com.example.data.local.JarvisSettings
import com.example.service.DiagnosticCheckItem
import com.example.service.DiagnosticStatus
import com.example.service.GeocodingResultDto
import com.example.service.WhatsAppIntegrationHelper
import com.example.ui.theme.HudAmber
import com.example.ui.theme.HudCoral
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
fun SettingsScreen(
    settings: JarvisSettings,
    cityResults: List<GeocodingResultDto>,
    diagnostics: List<DiagnosticCheckItem>,
    isRunningDiagnostics: Boolean,
    onRunDiagnostics: () -> Unit,
    onBack: () -> Unit,
    onUpdateUserName: (String) -> Unit,
    onUpdateLanguage: (AppLanguage) -> Unit,
    onUpdateAutoSpeak: (Boolean) -> Unit,
    onUpdateVoiceTuning: (Float, Float) -> Unit,
    onUpdateWakeWord: (Boolean) -> Unit,
    onUpdateSaveChatHistory: (Boolean) -> Unit,
    onUpdateUseLocationWeather: (Boolean) -> Unit,
    onUpdateOfflineHologram: (Boolean) -> Unit,
    onSearchCity: (String) -> Unit,
    onSelectCity: (GeocodingResultDto) -> Unit,
    onTestEnglishVoice: () -> Unit,
    onTestHindiVoice: () -> Unit,
    onClearChat: () -> Unit,
    onClearMemories: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var nameInput by remember(settings.userName) { mutableStateOf(settings.userName) }
    var cityInput by remember { mutableStateOf(settings.weatherCity) }
    var permRefreshTick by remember { mutableIntStateOf(0) }
    var confirmWipeMemories by remember { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        permRefreshTick++
    }

    val micGranted = remember(permRefreshTick) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    }
    val locGranted = remember(permRefreshTick) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }
    val camGranted = remember(permRefreshTick) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    }
    val contactsGranted = remember(permRefreshTick) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
    }
    val notifAccessGranted = remember(permRefreshTick) {
        WhatsAppIntegrationHelper.isNotificationAccessEnabled(context)
    }

    if (confirmWipeMemories) {
        AlertDialog(
            onDismissRequest = { confirmWipeMemories = false },
            containerColor = NavySurface,
            title = { Text("Delete All Saved Memories?", color = TextPrimary) },
            text = { Text("This permanently deletes all local Room memories on this device, Sir.", color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    confirmWipeMemories = false
                    onClearMemories()
                }) { Text("Delete All", color = HudCoral) }
            },
            dismissButton = {
                TextButton(onClick = { confirmWipeMemories = false }) { Text("Cancel", color = NeonCyan) }
            }
        )
    }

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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back_content_desc),
                            tint = NeonCyan
                        )
                    }
                    Column {
                        Text("SETTINGS & PRIVACY", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text("Language, voice, permissions & local-only vault", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }

            // Personalization & Language
            item {
                JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("PERSONALIZATION & LANGUAGE", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            label = { Text("Greeting Name", color = TextSecondary) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_username_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )
                        Button(
                            onClick = { onUpdateUserName(nameInput) },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                            modifier = Modifier.testTag("settings_save_name_button")
                        ) {
                            Text("Save", color = NavyVoid)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Assistant Language (Hindi / English)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            val selected = settings.language == lang
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (selected) Brush.horizontalGradient(listOf(NeonCyan, NeonPurple))
                                        else Brush.horizontalGradient(listOf(NavyDeep, NavyDeep))
                                    )
                                    .border(1.dp, if (selected) NeonCyan else TextMuted.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                    .testTag("settings_lang_${lang.code.lowercase()}")
                                    .clickable { onUpdateLanguage(lang) }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = lang.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) NavyVoid else TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Voice & Avatar Settings
            item {
                JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("FEMALE VOICE & AVATAR ENGINE", style = MaterialTheme.typography.labelMedium, color = NeonPurpleGlow)
                    Spacer(modifier = Modifier.height(10.dp))

                    SettingToggleRow(
                        title = "Auto-Speak JARVIS Replies",
                        subtitle = "Speak replies naturally with animated lip-sync",
                        checked = settings.autoSpeak,
                        onCheckedChange = onUpdateAutoSpeak
                    )
                    SettingToggleRow(
                        title = "In-App Wake Mode (“Hey JARVIS”)",
                        subtitle = "Hands-free listening while app is open",
                        checked = settings.wakeWordMode,
                        onCheckedChange = onUpdateWakeWord
                    )
                    SettingToggleRow(
                        title = "Preview Offline Hologram Avatar",
                        subtitle = "Switch between photorealistic portrait and holographic fallback",
                        checked = settings.useOfflineHologramAvatar,
                        onCheckedChange = onUpdateOfflineHologram
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Speech Rate: ${"%.2f".format(settings.speechRate)}x", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Slider(
                        value = settings.speechRate,
                        onValueChange = { onUpdateVoiceTuning(it, settings.voicePitch) },
                        valueRange = 0.7f..1.4f,
                        colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                    )
                    Text("Female Voice Pitch: ${"%.2f".format(settings.voicePitch)}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Slider(
                        value = settings.voicePitch,
                        onValueChange = { onUpdateVoiceTuning(settings.speechRate, it) },
                        valueRange = 0.85f..1.35f,
                        colors = SliderDefaults.colors(thumbColor = NeonPurpleGlow, activeTrackColor = NeonPurpleGlow)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onTestEnglishVoice,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_test_en_voice")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = NeonCyan)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Test English", color = TextPrimary)
                        }
                        OutlinedButton(
                            onClick = onTestHindiVoice,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_test_hi_voice")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = NeonPurpleGlow)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("हिंदी टेस्ट", color = TextPrimary)
                        }
                    }
                }
            }

            // Weather Location
            item {
                JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("FREE OPEN-METEO WEATHER LOCATION", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingToggleRow(
                        title = "Use Coarse Location for Weather",
                        subtitle = "Optional GPS/Network location when permission granted",
                        checked = settings.useLocationForWeather,
                        onCheckedChange = onUpdateUseLocationWeather
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = cityInput,
                            onValueChange = { cityInput = it },
                            label = { Text("Search City (e.g. Mumbai, Delhi)", color = TextSecondary) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )
                        IconButton(
                            onClick = { onSearchCity(cityInput) },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(NeonCyan)
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = "Search city", tint = NavyVoid)
                        }
                    }
                    if (cityResults.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        cityResults.forEach { res ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectCity(res)
                                        cityInput = res.name
                                    }
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = listOfNotNull(res.name, res.admin1, res.country).joinToString(", "),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NeonCyan
                                )
                            }
                        }
                    }
                }
            }

            // Permissions & Privacy Control Center
            item {
                JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = HudEmerald)
                        Text("PERMISSIONS & PRIVACY CONTROLS", style = MaterialTheme.typography.labelMedium, color = HudEmerald)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Zero Firebase billing • Zero paid APIs • Zero secret call or message recording. Confirmation is required before calls, messages, or uploads.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    PermissionStatusRow("Microphone (Voice Assistant)", micGranted) {
                        permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                    PermissionStatusRow("Coarse Location (Weather)", locGranted) {
                        permLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    }
                    PermissionStatusRow("Camera (Visual Scan)", camGranted) {
                        permLauncher.launch(Manifest.permission.CAMERA)
                    }
                    PermissionStatusRow("Contacts (Phone Assistant)", contactsGranted) {
                        permLauncher.launch(Manifest.permission.READ_CONTACTS)
                    }
                    PermissionStatusRow("Notification Access (WhatsApp Reader)", notifAccessGranted) {
                        WhatsAppIntegrationHelper.openNotificationAccessSettings(context)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    SettingToggleRow(
                        title = "Save Local Chat History (Room)",
                        subtitle = "Disable for incognito conversation sessions",
                        checked = settings.saveChatHistory,
                        onCheckedChange = onUpdateSaveChatHistory
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onClearChat,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Clear Chats", color = HudAmber)
                        }
                        OutlinedButton(
                            onClick = { confirmWipeMemories = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = HudCoral)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Wipe Vault", color = HudCoral)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open Android App Permissions & Settings", color = NeonCyan)
                    }
                }
            }

            // Live 10-Point Functionality Audit & System Diagnostics Panel
            item {
                JarvisNeonCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentStart = NeonCyan,
                    accentEnd = HudEmerald
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("LIVE FUNCTIONALITY AUDIT (10-POINT)", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                            Text("Real-time on-device hardware, permission & module self-test", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Button(
                            onClick = {
                                permRefreshTick++
                                onRunDiagnostics()
                            },
                            enabled = !isRunningDiagnostics,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                            modifier = Modifier.testTag("settings_run_diagnostics_button")
                        ) {
                            Text(if (isRunningDiagnostics) "Testing..." else "Run Audit", color = NavyVoid)
                        }
                    }

                    if (diagnostics.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        diagnostics.forEach { item ->
                            val badgeColor = when (item.status) {
                                DiagnosticStatus.READY -> HudEmerald
                                DiagnosticStatus.ATTENTION -> HudAmber
                                DiagnosticStatus.FALLBACK -> NeonPurpleGlow
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(NavyDeep)
                                    .border(1.dp, badgeColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                    .padding(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, modifier = Modifier.weight(1f))
                                    Text(item.status.name, style = MaterialTheme.typography.labelSmall, color = badgeColor)
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(item.detail, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Tap 'Run Audit' to verify ASR, Hindi/English TTS, Room DB, Open-Meteo, Telecom, WhatsApp, Social, YouTube, and 1080p Video Engine on this device, Sir.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                }
            }

            // Build & APK Info Card
            item {
                JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("APPLICATION & APK BUILD INFO", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("App: JARVIS AI • Package: ${BuildConfig.APPLICATION_ID}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    Text("Version: ${BuildConfig.VERSION_NAME} (Code ${BuildConfig.VERSION_CODE}) • Local-Only Zero-Billing Build", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text("APK Export: Use the AI Studio Settings / Export menu to download the compiled Android APK or AAB.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = NavyVoid, checkedTrackColor = NeonCyan)
        )
    }
}

@Composable
private fun PermissionStatusRow(
    label: String,
    granted: Boolean,
    onRequest: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (granted) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                contentDescription = null,
                tint = if (granted) HudEmerald else HudAmber,
                modifier = Modifier.size(18.dp)
            )
            Text(label, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
        }
        if (granted) {
            Text("GRANTED", style = MaterialTheme.typography.labelSmall, color = HudEmerald)
        } else {
            TextButton(onClick = onRequest) {
                Text("Enable", color = NeonCyan)
            }
        }
    }
}
