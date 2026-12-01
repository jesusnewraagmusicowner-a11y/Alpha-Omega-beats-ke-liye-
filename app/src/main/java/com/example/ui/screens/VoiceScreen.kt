package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.AppLanguage
import com.example.data.local.JarvisSettings
import com.example.service.VoiceEngineState
import com.example.ui.components.JarvisAvatarStage
import com.example.ui.components.VoiceOrbButton
import com.example.ui.theme.HudAmber
import com.example.ui.theme.HudCoral
import com.example.ui.theme.JarvisNeonCard
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonPurpleGlow
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun VoiceScreen(
    settings: JarvisSettings,
    voiceState: VoiceEngineState,
    isThinking: Boolean,
    isOnline: Boolean,
    lastReply: String,
    batteryPercent: Int,
    onToggleVoice: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    onQuickVoiceCommand: (String) -> Unit,
    onReplayLastReply: () -> Unit,
    onStopSpeaking: () -> Unit,
    modifier: Modifier = Modifier
) {
    val quickPrompts = listOf(
        "Hey JARVIS, what's the weather?",
        "नमस्ते जार्विस, समय क्या है?",
        "Check battery and device status",
        "Remember that I prefer morning workouts",
        "Open video editor",
        "Open YouTube Studio",
        "Read WhatsApp messages"
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "VOICE COMPANION STAGE",
                style = MaterialTheme.typography.labelMedium,
                color = NeonCyan
            )

            // Language quick switch row (Auto / English / Hindi)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppLanguage.entries.forEach { lang ->
                    val selected = settings.language == lang
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (selected) Brush.horizontalGradient(listOf(NeonCyan, NeonPurple))
                                else Brush.horizontalGradient(listOf(NavyDeep, NavyDeep))
                            )
                            .border(
                                1.dp,
                                if (selected) NeonCyan else NeonPurple.copy(alpha = 0.4f),
                                RoundedCornerShape(999.dp)
                            )
                            .testTag("voice_lang_${lang.code.lowercase()}")
                            .clickable { onSelectLanguage(lang) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = lang.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) NavyVoid else TextPrimary
                        )
                    }
                }
            }

            // Large Centered Photorealistic Avatar with Talking & Listening Animations
            JarvisAvatarStage(
                isListening = voiceState.isListening,
                isSpeaking = voiceState.isSpeaking,
                isThinking = isThinking,
                isOnline = isOnline,
                useOfflineHologram = settings.useOfflineHologramAvatar,
                rmsLevel = voiceState.rmsLevel,
                mouthOpenness = voiceState.mouthOpenness,
                energyPercent = batteryPercent.coerceIn(72, 100),
                avatarSize = 248.dp
            )

            // Live Transcript & Reply Panel
            JarvisNeonCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                if (voiceState.partialTranscript.isNotBlank()) {
                    Text(
                        text = "YOU SAID",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan
                    )
                    Text(
                        text = voiceState.partialTranscript,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
                Text(
                    text = "JARVIS RESPONSE",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonPurpleGlow
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = lastReply,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary
                )
                if (voiceState.lastError != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = voiceState.lastError,
                        style = MaterialTheme.typography.bodySmall,
                        color = HudAmber
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onReplayLastReply,
                        modifier = Modifier.testTag("voice_replay_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Replay voice", tint = NeonCyan)
                        Spacer(modifier = Modifier.padding(3.dp))
                        Text("Speak Again", color = TextPrimary)
                    }
                    if (voiceState.isSpeaking) {
                        Button(
                            onClick = onStopSpeaking,
                            colors = ButtonDefaults.buttonColors(containerColor = HudCoral),
                            modifier = Modifier.testTag("voice_stop_tts_button")
                        ) {
                            Icon(Icons.Filled.StopCircle, contentDescription = "Stop speaking", tint = NavyVoid)
                            Spacer(modifier = Modifier.padding(3.dp))
                            Text("Stop", color = NavyVoid)
                        }
                    }
                }
            }

            // Central Large Voice Orb
            VoiceOrbButton(
                isListening = voiceState.isListening,
                isSpeaking = voiceState.isSpeaking,
                rmsLevel = voiceState.rmsLevel,
                onClick = onToggleVoice,
                size = 84.dp,
                tag = "voice_screen_orb_button"
            )

            // In-App Hands-Free "Hey JARVIS" Wake Mode Card
            JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "In-App “Hey JARVIS” Wake Mode",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = "Listens continuously while JARVIS AI is open. Android reserves always-on screen-off hotword DSP for system apps.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = settings.wakeWordMode,
                        onCheckedChange = onToggleWakeWord,
                        modifier = Modifier.testTag("voice_wake_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = NavyVoid,
                            checkedTrackColor = NeonCyan
                        )
                    )
                }
            }

            // Quick Bilingual Voice Command Suggestions
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "TRY VOICE OR TAP COMMANDS",
                    style = MaterialTheme.typography.labelMedium,
                    color = NeonCyan
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickPrompts.forEach { prompt ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(NavyDeep)
                                .border(1.dp, NeonPurple.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                .clickable { onQuickVoiceCommand(prompt) }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = prompt,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
