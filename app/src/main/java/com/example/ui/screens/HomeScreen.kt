package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.AppLanguage
import com.example.data.local.AssistantMood
import com.example.data.local.JarvisSettings
import com.example.data.local.MemoryEntity
import com.example.service.DeviceTelemetry
import com.example.service.MusicState
import com.example.service.VoiceEngineState
import com.example.service.WeatherUiData
import com.example.ui.components.JarvisAvatarStage
import com.example.ui.components.VoiceOrbButton
import com.example.ui.theme.HudAmber
import com.example.ui.theme.HudEmerald
import com.example.ui.theme.JarvisNeonCard
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonPurpleGlow
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    settings: JarvisSettings,
    telemetry: DeviceTelemetry,
    weather: WeatherUiData,
    musicState: MusicState,
    voiceState: VoiceEngineState,
    isThinking: Boolean,
    isOnline: Boolean,
    memories: List<MemoryEntity>,
    lastReply: String,
    onActivateVoice: () -> Unit,
    onRefreshWeather: () -> Unit,
    onSelectMood: (AssistantMood) -> Unit,
    onToggleMusic: () -> Unit,
    onNextMusic: () -> Unit,
    onPrevMusic: () -> Unit,
    onVolumeChange: (Int) -> Unit,
    onLoadLocalAudio: (android.net.Uri) -> Unit,
    onOpenMusicApp: () -> Unit,
    onOpenMemories: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPhone: () -> Unit,
    onOpenWhatsApp: () -> Unit,
    onOpenSocial: () -> Unit,
    onOpenYouTube: () -> Unit,
    onOpenVideoEditor: () -> Unit,
    aobLiveCount: Int = 0,
    aobPendingCount: Int = 0,
    aobDistributorsCount: Int = 1,
    onOpenAlphaOmegaBusiness: () -> Unit = {},
    onOpenMusicSparkPortal: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onLoadLocalAudio(uri)
    }

    val isHindiUi = settings.language == AppLanguage.HINDI
    val greeting = when {
        telemetry.hourOfDay < 12 -> stringResource(
            if (isHindiUi) R.string.greeting_morning_hi else R.string.greeting_morning,
            settings.userName
        )
        telemetry.hourOfDay < 17 -> stringResource(
            if (isHindiUi) R.string.greeting_afternoon_hi else R.string.greeting_afternoon,
            settings.userName
        )
        else -> stringResource(
            if (isHindiUi) R.string.greeting_evening_hi else R.string.greeting_evening,
            settings.userName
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Top Futuristic HUD Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "JARVIS AI",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    letterSpacing = 2.2.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = NeonCyan
                            )
                            StatusMiniChip(
                                icon = if (isOnline) Icons.Filled.Wifi else Icons.Filled.WifiOff,
                                label = if (isOnline) telemetry.networkType else "Offline",
                                tint = if (isOnline) HudEmerald else HudAmber
                            )
                            StatusMiniChip(
                                icon = if (telemetry.isCharging) Icons.Filled.BatteryChargingFull else Icons.Filled.BatteryStd,
                                label = "${telemetry.batteryPercent}%",
                                tint = if (telemetry.batteryPercent > 20) NeonCyan else HudAmber
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(
                                if (isHindiUi) R.string.assistant_subtitle_hi else R.string.assistant_subtitle
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(NavyDeep)
                            .border(1.dp, NeonCyan.copy(alpha = 0.45f), CircleShape)
                            .testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.settings_content_desc),
                            tint = NeonCyan
                        )
                    }
                }
            }

            // 2. Hero Photorealistic Animated Avatar + AI Energy Indicator + Glowing Voice Orb
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    JarvisAvatarStage(
                        isListening = voiceState.isListening,
                        isSpeaking = voiceState.isSpeaking,
                        isThinking = isThinking,
                        isOnline = isOnline,
                        useOfflineHologram = settings.useOfflineHologramAvatar,
                        rmsLevel = voiceState.rmsLevel,
                        mouthOpenness = voiceState.mouthOpenness,
                        energyPercent = telemetry.batteryPercent.coerceIn(72, 100),
                        avatarSize = 228.dp
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Live speech caption / companion reply strip
                    JarvisNeonCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        accentStart = NeonCyan,
                        accentEnd = NeonPurple
                    ) {
                        Text(
                            text = when {
                                voiceState.isListening && voiceState.partialTranscript.isNotBlank() ->
                                    "“${voiceState.partialTranscript}”"
                                voiceState.isListening ->
                                    if (isHindiUi) "मैं सुन रही हूँ, सर... हिंदी या अंग्रेज़ी में बोलें"
                                    else "Listening in Hindi & English, Sir..."
                                isThinking -> "Analyzing request, Sir..."
                                else -> lastReply
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Prominent Large Glowing Voice Assistant Button
                    VoiceOrbButton(
                        isListening = voiceState.isListening,
                        isSpeaking = voiceState.isSpeaking,
                        rmsLevel = voiceState.rmsLevel,
                        onClick = onActivateVoice,
                        size = 76.dp,
                        tag = "home_voice_orb_button"
                    )
                    Text(
                        text = when {
                            voiceState.isListening -> "Tap to Stop Listening"
                            voiceState.isSpeaking -> "Tap to Stop Speaking"
                            settings.wakeWordMode -> "Say “JARVIS” or Tap to Speak (EN / हिंदी)"
                            else -> "Tap to Talk with JARVIS (English / हिंदी)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan
                    )
                }
            }

            // 3. Weather + Date & Device Telemetry Dashboard Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Weather Card
                    JarvisNeonCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_weather_card"),
                        accentStart = NeonCyan,
                        accentEnd = NeonBlue,
                        onClick = onRefreshWeather
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.WbSunny,
                                    contentDescription = "Weather",
                                    tint = HudAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "WEATHER",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NeonCyan
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh weather",
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = weather.temperatureC?.let { "${it.toInt()}°C" } ?: "--°C",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = if (isHindiUi) weather.conditionHi else weather.conditionEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = weather.error ?: "${weather.city} • ${weather.humidityPercent ?: "--"}% RH",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (weather.error != null) HudAmber else TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Date, Time & Device Telemetry Card
                    JarvisNeonCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_date_card"),
                        accentStart = NeonPurple,
                        accentEnd = NeonCyan
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = "Date and time",
                                tint = NeonPurpleGlow,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "DATE & SYS",
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonPurpleGlow
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = telemetry.timeFormatted.ifBlank { "--:--" },
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = "${telemetry.dayOfWeek}, ${telemetry.dateFormatted}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${telemetry.deviceModel.take(14)} • ${"%.1f".format(telemetry.availableRamGb)}GB free",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 4. Music Playback Control Card (AudioManager + Local SAF Audio)
            item {
                JarvisNeonCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_music_card"),
                    accentStart = NeonPurple,
                    accentEnd = NeonCyan
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MusicNote,
                                contentDescription = "Music controls",
                                tint = NeonCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "MUSIC & AUDIO DECK",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NeonCyan
                                )
                                Text(
                                    text = musicState.currentTrackTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("music_pick_local_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FolderOpen,
                                    contentDescription = "Play local audio file",
                                    tint = NeonPurpleGlow
                                )
                            }
                            IconButton(
                                onClick = onOpenMusicApp,
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("music_open_app_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayCircle,
                                    contentDescription = "Open device music app",
                                    tint = NeonCyan
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IconButton(
                                onClick = onPrevMusic,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("music_prev_button")
                            ) {
                                Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous track", tint = TextPrimary)
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(NeonCyan, NeonPurple)))
                                    .testTag("music_play_pause_button")
                                    .clickable(onClick = onToggleMusic),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (musicState.isLocalPlaying || musicState.isSystemMusicActive) {
                                        Icons.Filled.Pause
                                    } else {
                                        Icons.Filled.PlayArrow
                                    },
                                    contentDescription = "Play or pause music",
                                    tint = NavyDeep
                                )
                            }
                            IconButton(
                                onClick = onNextMusic,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("music_next_button")
                            ) {
                                Icon(Icons.Filled.SkipNext, contentDescription = "Next track", tint = TextPrimary)
                            }
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Slider(
                                value = musicState.volumePercent / 100f,
                                onValueChange = { onVolumeChange((it * 100).toInt()) },
                                modifier = Modifier.weight(1f),
                                colors = SliderDefaults.colors(
                                    thumbColor = NeonCyan,
                                    activeTrackColor = NeonCyan,
                                    inactiveTrackColor = NavyDeep
                                )
                            )
                            Text(
                                text = "${musicState.volumePercent}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            // 5. Mood & Personal Memories Snapshot Row
            item {
                JarvisNeonCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_mood_card"),
                    accentStart = NeonCyan,
                    accentEnd = NeonPurple
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Psychology,
                            contentDescription = "Mood indicator",
                            tint = NeonPurpleGlow,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "MOOD & COMPANION STATE",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonPurpleGlow
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AssistantMood.entries.forEach { mood ->
                            val selected = settings.currentMood == mood
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (selected) Brush.horizontalGradient(listOf(NeonCyan, NeonPurple))
                                        else Brush.horizontalGradient(listOf(NavyDeep, NavyDeep))
                                    )
                                    .border(
                                        1.dp,
                                        if (selected) NeonCyan else TextMuted.copy(alpha = 0.35f),
                                        RoundedCornerShape(999.dp)
                                    )
                                    .clickable { onSelectMood(mood) }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = if (isHindiUi) mood.hindiLabel else mood.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) NavyDeep else TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // 6. Memories Summary Card
            item {
                JarvisNeonCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_memories_card"),
                    accentStart = NeonCyan,
                    accentEnd = NeonPurple,
                    onClick = onOpenMemories
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Memory,
                                contentDescription = "Memories",
                                tint = NeonCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "MEMORIES VAULT",
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonCyan
                            )
                        }
                        Text(
                            text = "${memories.size} SAVED",
                            style = MaterialTheme.typography.labelMedium,
                            color = HudEmerald
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    val latest = memories.firstOrNull()
                    Text(
                        text = latest?.let { "${it.title} — ${it.content}" }
                            ?: "Tap to store personal notes, goals, and preferences locally on your device, Sir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 6.5 ALPHA OMEGA BEATS • MusicSpark Primary Distribution Hub
            item {
                JarvisNeonCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_aob_business_card"),
                    accentStart = NeonCyan,
                    accentEnd = NeonPurple,
                    onClick = onOpenAlphaOmegaBusiness
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ALPHA OMEGA BEATS • BUSINESS",
                                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.4.sp, fontWeight = FontWeight.Bold),
                                color = NeonCyan
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "MusicSpark Primary Distribution Hub",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Live: $aobLiveCount • Pending: $aobPendingCount • Distributors: $aobDistributorsCount",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Brush.horizontalGradient(listOf(NeonCyan, NeonPurple)))
                                .testTag("home_musicspark_quick_button")
                                .clickable { onOpenMusicSparkPortal() }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "MusicSpark",
                                style = MaterialTheme.typography.labelMedium,
                                color = NavyDeep
                            )
                        }
                    }
                }
            }

            // 7. Advanced Personal Assistant Modules Hub
            item {
                Text(
                    text = "JARVIS COMMAND MODULES",
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.6.sp),
                    color = NeonCyan,
                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ModuleTile(
                            title = stringResource(R.string.module_phone_title),
                            subtitle = stringResource(R.string.module_phone_subtitle),
                            icon = Icons.Filled.Call,
                            accent = NeonCyan,
                            tag = "module_phone_card",
                            onClick = onOpenPhone,
                            modifier = Modifier.weight(1f)
                        )
                        ModuleTile(
                            title = stringResource(R.string.module_whatsapp_title),
                            subtitle = stringResource(R.string.module_whatsapp_subtitle),
                            icon = Icons.Filled.ChatBubble,
                            accent = HudEmerald,
                            tag = "module_whatsapp_card",
                            onClick = onOpenWhatsApp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ModuleTile(
                            title = stringResource(R.string.module_social_title),
                            subtitle = stringResource(R.string.module_social_subtitle),
                            icon = Icons.Filled.MovieCreation,
                            accent = NeonPurpleGlow,
                            tag = "module_social_card",
                            onClick = onOpenSocial,
                            modifier = Modifier.weight(1f)
                        )
                        ModuleTile(
                            title = stringResource(R.string.module_youtube_title),
                            subtitle = stringResource(R.string.module_youtube_subtitle),
                            icon = Icons.Filled.VideoLibrary,
                            accent = HudAmber,
                            tag = "module_youtube_card",
                            onClick = onOpenYouTube,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ModuleTile(
                            title = stringResource(R.string.module_video_title),
                            subtitle = stringResource(R.string.module_video_subtitle),
                            icon = Icons.Filled.MovieCreation,
                            accent = NeonCyan,
                            tag = "module_video_editor_card",
                            onClick = onOpenVideoEditor,
                            modifier = Modifier.weight(1f)
                        )
                        ModuleTile(
                            title = stringResource(R.string.module_privacy_title),
                            subtitle = stringResource(R.string.module_privacy_subtitle),
                            icon = Icons.Filled.Security,
                            accent = NeonPurple,
                            tag = "module_privacy_card",
                            onClick = onOpenSettings,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusMiniChip(
    icon: ImageVector,
    label: String,
    tint: Color
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(NavyDeep)
            .border(1.dp, tint.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(12.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
    }
}

@Composable
private fun ModuleTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    JarvisNeonCard(
        modifier = modifier.testTag(tag),
        accentStart = accent,
        accentEnd = NeonPurple,
        contentPadding = PaddingValues(13.dp),
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.16f))
                .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
